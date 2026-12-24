package com.wildlife.feasibility

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.content.ContextCompat
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.navigation.WildlifeBottomBar
import com.wildlife.feasibility.ui.navigation.WildlifeDestination
import com.wildlife.feasibility.ui.screens.celebration.CelebrationDialog
import com.wildlife.feasibility.ui.screens.collection.CollectionScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionMapScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionSection
import com.wildlife.feasibility.ui.screens.collection.CollectionSectionSelector
import com.wildlife.feasibility.ui.screens.collection.CollectionViewModel
import com.wildlife.feasibility.ui.screens.explore.ExploreScreen
import com.wildlife.feasibility.ui.screens.explore.ExploreSection
import com.wildlife.feasibility.ui.screens.explore.ExploreViewModel
import com.wildlife.feasibility.ui.screens.observations.ObservationsScreen
import com.wildlife.feasibility.ui.screens.observations.ObservationsViewModel
import com.wildlife.feasibility.ui.screens.shell.HomeScreen
import com.wildlife.feasibility.ui.screens.shell.ProfileScreen
import com.wildlife.feasibility.ui.screens.shell.ShellViewModel
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val shellViewModel by viewModels<ShellViewModel>()
    private val collectionViewModel by viewModels<CollectionViewModel>()
    private val exploreViewModel by viewModels<ExploreViewModel>()
    private val observationsViewModel by viewModels<ObservationsViewModel>()
    private var requestedDestination by mutableStateOf(WildlifeDestination.HOME)
    private var exploreSection by mutableStateOf(ExploreSection.GUIDE)
    private var collectionSection by mutableStateOf(CollectionSection.SPECIES)
    private var observationsRequest by mutableStateOf<ObservationsRequest?>(null)
    private var activeRoute = WildlifeDestination.HOME.route
    private var syncJob: Job? = null
    private val repository by lazy { WildlifeRepository.get(this) }
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) {
            requestCurrentLocation()
        } else {
            exploreViewModel.nearbyLocationFailed(
                "Location permission sets your current region and checks nearby wildlife.",
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            // A guide chosen in Explore is a browsing session, not the app's geographic context.
            // Every fresh app launch starts all regional surfaces from the current region.
            RegionContextStore(this).followCurrentRegion()
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.rgb(8, 11, 9)),
        )
        requestedDestination = destinationFrom(intent)
        observationsRequest = observationsRequestFrom(intent)
        setContent {
            WildlifeTheme {
                WildlifeShell(requestedDestination)
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { syncWhileVisible() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedDestination = destinationFrom(intent)
        observationsRequest = observationsRequestFrom(intent)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch(Dispatchers.IO) {
            ObservationSyncScheduler.schedule(this@MainActivity)
            // Older versions downloaded whole regions of photos in the background.
            MediaPrefetchScheduler.cancel(this@MainActivity)
        }
        refreshLocationContext()
    }

    /** Reads one last-known fix when permission already exists; never prompts or tracks. */
    @Suppress("MissingPermission")
    private fun refreshLocationContext() {
        if (!hasLocationPermission()) {
            RegionContextStore(this).markCurrentAsLastKnown()
            return
        }
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val location = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .asSequence()
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (location == null) RegionContextStore(this).markCurrentAsLastKnown()
        else updateCurrentRegion(location.latitude, location.longitude, location.time, isCurrentFix = false)
        if (activeRoute == WildlifeDestination.HOME.route ||
            activeRoute == WildlifeDestination.EXPLORE.route
        ) {
            exploreViewModel.refreshNearbyIfStale(
                latitude = location?.latitude,
                longitude = location?.longitude,
            )
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    @Composable
    private fun WildlifeShell(requestedDestination: WildlifeDestination) {
        val navController = rememberNavController()
        val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
        val selected = WildlifeDestination.entries.firstOrNull { it.route == currentRoute }
            ?: if (currentRoute == OBSERVATIONS_ROUTE) WildlifeDestination.COLLECTION
            else WildlifeDestination.HOME
        val bottomBar: @Composable () -> Unit = {
            WildlifeBottomBar(selected = selected) { destination ->
                if (destination == WildlifeDestination.CAPTURE) {
                    startActivity(Intent(this, CaptureActivity::class.java))
                } else {
                    navController.openDestination(destination)
                }
            }
        }

        val celebration by repository.celebration.collectAsState(initial = null)
        celebration?.let { shown ->
            val dismiss: () -> Unit = {
                lifecycleScope.launch { repository.celebrationSeen(shown) }
            }
            CelebrationDialog(
                celebration = shown,
                onDismiss = dismiss,
                onOpenCollection = {
                    dismiss()
                    collectionSection = CollectionSection.SPECIES
                    navController.openDestination(WildlifeDestination.COLLECTION)
                },
            )
        }

        LaunchedEffect(requestedDestination) {
            if (requestedDestination != WildlifeDestination.HOME) {
                navController.openDestination(requestedDestination)
            }
        }

        LaunchedEffect(currentRoute) {
            activeRoute = currentRoute ?: WildlifeDestination.HOME.route
        }

        LaunchedEffect(observationsRequest) {
            observationsRequest?.let { request ->
                observationsViewModel.setTaxonFilter(request.taxonId)
                navController.navigate(OBSERVATIONS_ROUTE) { launchSingleTop = true }
                observationsRequest = null
            }
        }

        NavHost(
            navController = navController,
            startDestination = WildlifeDestination.HOME.route,
        ) {
            composable(WildlifeDestination.HOME.route) {
                HomeScreen(
                    state = shellViewModel.uiState,
                    onCapture = { startActivity(Intent(this@MainActivity, CaptureActivity::class.java)) },
                    onCollection = { navController.openDestination(WildlifeDestination.COLLECTION) },
                    onExplore = { navController.openDestination(WildlifeDestination.EXPLORE) },
                    onMyMap = {
                        collectionSection = CollectionSection.MAP
                        navController.openDestination(WildlifeDestination.COLLECTION)
                    },
                    onObservations = { openObservations(navController) },
                    onOpenSpecies = { taxonId ->
                        // The latest discovery may come from any region; Near me is about this one.
                        val latest = shellViewModel.uiState.latestDiscovery
                            ?.takeIf { it.taxonId == taxonId }
                        startActivity(
                            SpeciesDetailActivity.intent(
                                this@MainActivity,
                                taxonId,
                                latest?.label,
                                shellViewModel.uiState.regionalProgress?.regionKey
                                    .takeIf { latest == null },
                            ),
                        )
                    },
                    mappedObservationCount = exploreViewModel.uiState.personalMap.mappedObservationCount,
                    nearby = exploreViewModel.uiState.nearby,
                    onDiscoverNearby = ::beginNearbyDiscovery,
                    onSeeAllNearby = {
                        exploreSection = ExploreSection.NEARBY
                        navController.openDestination(WildlifeDestination.EXPLORE)
                    },
                    onLinkAccount = ::openAccountManagement,
                    onOpenINaturalist = ::openINaturalist,
                    onDismissShared = shellViewModel::dismissSharedReminder,
                    bottomBar = bottomBar,
                )
            }
            composable(WildlifeDestination.COLLECTION.route) {
                when (collectionSection) {
                    CollectionSection.SPECIES -> CollectionScreen(
                        state = collectionViewModel.uiState,
                        onBack = null,
                        onOpenSpecies = { species ->
                            species.taxonId?.let { taxonId ->
                                startActivity(
                                    SpeciesDetailActivity.intent(
                                        this@MainActivity, taxonId, species.label, null,
                                    ),
                                )
                            } ?: openExternal(
                                "https://www.inaturalist.org/observations/${species.latestObservationUuid}",
                            )
                        },
                        onLinkAccount = ::openAccountManagement,
                        onRetry = collectionViewModel::load,
                        selectedSection = collectionSection,
                        onSectionChange = { collectionSection = it },
                        bottomBar = bottomBar,
                    )
                    CollectionSection.OBSERVATIONS -> ObservationsScreen(
                        state = observationsViewModel.uiState,
                        onBack = null,
                        onSync = observationsViewModel::sync,
                        onOpenObservation = { uuid ->
                            openExternal("https://www.inaturalist.org/observations/$uuid")
                        },
                        title = "Collection",
                        header = {
                            CollectionSectionSelector(
                                selected = collectionSection,
                                onSelected = { collectionSection = it },
                            )
                        },
                        bottomBar = bottomBar,
                    )
                    CollectionSection.MAP -> CollectionMapScreen(
                        accountLinked = exploreViewModel.uiState.accountLinked,
                        map = exploreViewModel.uiState.personalMap,
                        regionalProgress = exploreViewModel.uiState.regionalMapProgress,
                        onOpenObservation = { uuid ->
                            openExternal("https://www.inaturalist.org/observations/$uuid")
                        },
                        onMapVisibilityChanged = exploreViewModel::setObservationMapVisible,
                        selectedSection = collectionSection,
                        onSectionChange = { collectionSection = it },
                        bottomBar = bottomBar,
                    )
                }
            }
            composable(WildlifeDestination.EXPLORE.route) {
                ExploreScreen(
                    state = exploreViewModel.uiState,
                    onBack = null,
                    onRefresh = exploreViewModel::load,
                    onOpenTaxon = { taxonId ->
                        val species = (
                            exploreViewModel.uiState.entries +
                                exploreViewModel.uiState.extraDiscoveries
                            ).firstOrNull {
                            it.taxonId == taxonId
                        }
                        startActivity(
                            SpeciesDetailActivity.intent(
                                this@MainActivity,
                                taxonId,
                                species?.commonName ?: species?.scientificName,
                                exploreViewModel.uiState.browsedCatalogue?.regionKey,
                            ),
                        )
                    },
                    onDiscoverNearby = ::beginNearbyDiscovery,
                    onSelectRegion = exploreViewModel::selectRegion,
                    bottomBar = bottomBar,
                    selectedSection = exploreSection,
                    onSectionChange = { exploreSection = it },
                )
            }
            composable(OBSERVATIONS_ROUTE) {
                ObservationsScreen(
                    state = observationsViewModel.uiState,
                    onBack = { navController.popBackStack() },
                    onSync = observationsViewModel::sync,
                    onOpenObservation = { uuid ->
                        openExternal("https://www.inaturalist.org/observations/$uuid")
                    },
                    bottomBar = bottomBar,
                )
            }
            composable(WildlifeDestination.PROFILE.route) {
                ProfileScreen(
                    state = shellViewModel.uiState,
                    onManageAccount = ::openAccountManagement,
                    onOpenPublicProfile = { login ->
                        openExternal("https://www.inaturalist.org/people/$login")
                    },
                    onSelectProgressionTitle = shellViewModel::selectProgressionTitle,
                    onOpenObservations = { openObservations(navController) },
                    onCopyTestReport = ::copyTestReport,
                    onDeleteLocalData = ::deleteLocalData,
                    bottomBar = bottomBar,
                )
            }
        }
    }

    private fun NavHostController.openDestination(destination: WildlifeDestination) {
        navigate(destination.route) {
            popUpTo(WildlifeDestination.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    /** General observation management is one of Collection's personal-history views. */
    private fun openObservations(navController: NavHostController) {
        observationsViewModel.setTaxonFilter(null)
        collectionSection = CollectionSection.OBSERVATIONS
        navController.openDestination(WildlifeDestination.COLLECTION)
    }

    private fun openAccountManagement() {
        startActivity(Intent(this, AccountLinkActivity::class.java))
    }

    /** Syncs on opening the app, and keeps looking for a while after photos were shared. */
    private suspend fun syncWhileVisible() {
        startSync().join()
        while (ShareStore(this).isWaiting(ShareStore.WATCH_MS)) {
            delay(SHARED_CHECK_INTERVAL_MS)
            startSync().join()
        }
    }

    /** Leaving the screen does not interrupt a sync, and only one runs at a time. */
    private fun startSync(): Job = syncJob?.takeIf(Job::isActive)
        ?: lifecycleScope.launch { syncObservations() }.also { syncJob = it }

    private suspend fun syncObservations() {
        shellViewModel.observationSyncStarted()
        try {
            ObservationSync.run(this)
            shellViewModel.observationSyncSucceeded()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            shellViewModel.observationSyncFailed(
                error.message ?: "Could not update public iNaturalist observations.",
            )
        }
    }

    private fun openINaturalist() {
        INaturalistApp.launchIntent(this)?.let(::startActivity)
            ?: openExternal(INaturalistApp.WEB_URL)
    }

    private fun openExternal(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun copyTestReport(report: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Wildlife test report", report))
        Toast.makeText(this, "Privacy-safe test report copied.", Toast.LENGTH_SHORT).show()
    }

    private fun deleteLocalData() {
        if (syncJob?.isActive == true) {
            Toast.makeText(this, "Wait for the current update to finish, then try again.", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            val result = runCatching { LocalDataManager(this@MainActivity).clearAllLocalData() }
            exploreViewModel.forgetNearby()
            val message = if (result.isSuccess) {
                "Wildlife local data deleted. iNaturalist was not changed."
            } else {
                "Some local data could not be deleted. Try again before continuing the test."
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun beginNearbyDiscovery() {
        exploreViewModel.nearbyLocationStarted()
        if (hasLocationPermission()) {
            requestCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ),
            )
        }
    }

    @Suppress("MissingPermission")
    private fun requestCurrentLocation() {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (provider == null) {
            exploreViewModel.nearbyLocationFailed(
                "Turn on device location, then try Check near me again.",
            )
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.getCurrentLocation(provider, null, mainExecutor) { location ->
                if (location == null) {
                    exploreViewModel.nearbyLocationFailed(
                        "A current location was not available. Try again outdoors or with location enabled.",
                    )
                } else {
                    updateCurrentRegion(
                        location.latitude,
                        location.longitude,
                        location.time,
                        isCurrentFix = true,
                    )
                    exploreViewModel.discoverNearby(location.latitude, location.longitude)
                }
            }
        } else {
            val location = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            if (location == null) {
                exploreViewModel.nearbyLocationFailed(
                    "A recent location was not available. Open Maps once or try again outdoors.",
                )
            } else {
                updateCurrentRegion(
                    location.latitude,
                    location.longitude,
                    location.time,
                    isCurrentFix = false,
                )
                exploreViewModel.discoverNearby(location.latitude, location.longitude)
            }
        }
    }

    private fun updateCurrentRegion(
        latitude: Double,
        longitude: Double,
        locatedAtMs: Long,
        isCurrentFix: Boolean,
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            RegionContextStore(this@MainActivity).recordLocation(
                latitude = latitude,
                longitude = longitude,
                locatedAtMs = locatedAtMs,
                isCurrentFix = isCurrentFix,
                installedRegionKeys = Catalogue.get(this@MainActivity).guides
                    .mapTo(mutableSetOf()) { it.regionKey },
            )
        }
    }

    private fun observationsRequestFrom(intent: Intent): ObservationsRequest? {
        if (intent.getStringExtra(EXTRA_DESTINATION) != OBSERVATIONS_ROUTE) return null
        val taxonId = intent.getLongExtra(EXTRA_TAXON_ID, NO_TAXON).takeIf { it != NO_TAXON }
        return ObservationsRequest(taxonId)
    }

    private fun destinationFrom(intent: Intent): WildlifeDestination =
        intent.getStringExtra(EXTRA_DESTINATION)
            ?.let { route -> WildlifeDestination.entries.firstOrNull { it.route == route } }
            ?.takeUnless { it == WildlifeDestination.CAPTURE }
            ?: WildlifeDestination.HOME

    /** A pending request to open the observations route, optionally filtered to one species. */
    private data class ObservationsRequest(val taxonId: Long?)

    companion object {
        private const val EXTRA_DESTINATION = "wildlife_destination"
        private const val EXTRA_TAXON_ID = "wildlife_observations_taxon_id"
        private const val NO_TAXON = Long.MIN_VALUE
        private const val SHARED_CHECK_INTERVAL_MS = 20_000L
        const val OBSERVATIONS_ROUTE = "observations"

        fun intent(context: Context, destination: WildlifeDestination) =
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_DESTINATION, destination.route)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }

        /** Species Detail opens the shell's observations route filtered to one species. */
        fun observationsIntent(context: Context, taxonId: Long?) =
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_DESTINATION, OBSERVATIONS_ROUTE)
                taxonId?.let { putExtra(EXTRA_TAXON_ID, it) }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
    }
}
