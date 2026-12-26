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
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.navigation.WildlifeBottomBar
import com.wildlife.feasibility.ui.navigation.WildlifeDestination
import com.wildlife.feasibility.ui.rememberOffline
import com.wildlife.feasibility.ui.screens.celebration.CelebrationDialog
import com.wildlife.feasibility.ui.screens.collection.AlbumIndexScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionActions
import com.wildlife.feasibility.ui.screens.collection.CollectionScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionViewModel
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.collection.RegionScreen
import com.wildlife.feasibility.ui.screens.collection.RegionsScreen
import com.wildlife.feasibility.ui.screens.collection.SearchScreen
import com.wildlife.feasibility.ui.screens.explore.ExploreScreen
import com.wildlife.feasibility.ui.screens.explore.ExploreViewModel
import com.wildlife.feasibility.ui.screens.map.MapScreen
import com.wildlife.feasibility.ui.screens.observations.ObservationsScreen
import com.wildlife.feasibility.ui.screens.observations.ObservationsViewModel
import com.wildlife.feasibility.ui.screens.records.OutingScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsScreen
import com.wildlife.feasibility.ui.screens.records.RecordsViewModel
import com.wildlife.feasibility.ui.screens.records.SightingScreen
import com.wildlife.feasibility.ui.screens.shell.ProfileScreen
import com.wildlife.feasibility.ui.screens.shell.ShellViewModel
import com.wildlife.feasibility.ui.screens.species.SpeciesActions
import com.wildlife.feasibility.ui.screens.species.SpeciesScreen
import com.wildlife.feasibility.ui.screens.species.SpeciesViewModel
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val shellViewModel by viewModels<ShellViewModel>()
    private val recordsViewModel by viewModels<RecordsViewModel>()
    private val collectionViewModel by viewModels<CollectionViewModel>()
    private val exploreViewModel by viewModels<ExploreViewModel>()
    private val observationsViewModel by viewModels<ObservationsViewModel>()
    private var requestedDestination by mutableStateOf(WildlifeDestination.HOME)
    private var activeRoute = WildlifeDestination.HOME.route
    private var syncJob: Job? = null
    private val repository by lazy { WildlifeRepository.get(this) }
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants.values.any { it }
        if (collectionViewModel.locating == Locating.SEARCHING) {
            if (granted) findRegion() else collectionViewModel.locating = Locating.DENIED
        } else if (granted) {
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
            // Another album stays open only until the app starts again.
            RegionContextStore(this).followCurrentRegion()
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.rgb(8, 11, 9)),
        )
        requestedDestination = destinationFrom(intent)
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
    }

    override fun onResume() {
        super.onResume()
        recordsViewModel.refreshDay()
        lifecycleScope.launch(Dispatchers.IO) {
            ObservationSyncScheduler.schedule(this@MainActivity)
            LocalDataManager(this@MainActivity).deleteOlderVersionsStorage()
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
            ?: WildlifeDestination.HOME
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
                    navController.openDestination(WildlifeDestination.COLLECTION)
                },
            )
        }

        LaunchedEffect(requestedDestination) {
            if (requestedDestination != WildlifeDestination.HOME) {
                navController.openDestination(requestedDestination)
            }
        }

        val lightPage = currentRoute in ALBUM_ROUTES && !isSystemInDarkTheme()
        LaunchedEffect(currentRoute, lightPage) {
            activeRoute = currentRoute ?: WildlifeDestination.HOME.route
            WindowCompat.getInsetsController(window, window.decorView).run {
                isAppearanceLightStatusBars = lightPage
                // Under Records and Collection there is still the dark bar of the previous look.
                isAppearanceLightNavigationBars = lightPage && WildlifeDestination.entries.none { it.route == currentRoute }
            }
        }

        val collectionActions = remember(navController) { collectionActions(navController) }
        val recordsActions = remember(navController) { recordsActions(navController, collectionActions) }

        NavHost(
            navController = navController,
            startDestination = WildlifeDestination.HOME.route,
        ) {
            composable(WildlifeDestination.HOME.route) {
                val shell = shellViewModel.uiState
                RecordsScreen(
                    recordsViewModel.uiState,
                    recordsActions,
                    RecordsActivity(
                        syncing = shell.observationSyncing,
                        syncFailed = shell.observationSyncError != null,
                        offline = rememberOffline().value,
                        awaitingShared = shell.awaitingShared,
                    ),
                    bottomBar,
                )
            }
            composable("$OUTING_ROUTE/{id}") { entry ->
                OutingScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            composable("$SIGHTING_ROUTE/{id}") { entry ->
                SightingScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            composable(WildlifeDestination.COLLECTION.route) {
                CollectionScreen(
                    state = collectionViewModel.uiState,
                    actions = collectionActions,
                    offline = rememberOffline().value,
                    locating = collectionViewModel.locating,
                    jump = collectionViewModel.jump,
                    onJumped = collectionViewModel::jumped,
                    bottomBar = bottomBar,
                )
            }
            composable(REGIONS_ROUTE) { RegionsScreen(collectionViewModel.uiState, collectionActions) }
            composable("$REGION_ROUTE/{region}") { entry ->
                collectionViewModel.uiState.album(entry.arguments?.getString("region"))
                    ?.let { RegionScreen(it, collectionActions) }
            }
            composable(ALBUM_INDEX_ROUTE) {
                collectionViewModel.uiState.album?.let { AlbumIndexScreen(it, collectionActions) }
            }
            composable(SEARCH_ROUTE) {
                val state = collectionViewModel.uiState
                state.album?.let { SearchScreen(it, state.albums, collectionActions) }
            }
            composable(
                SPECIES_ROUTE,
                listOf(
                    navArgument(SpeciesViewModel.TAXON) { type = NavType.LongType },
                    navArgument(SpeciesViewModel.LABEL) { nullable = true },
                    navArgument(SpeciesViewModel.REGION) { nullable = true },
                    navArgument(SHOW_REFERENCE) { type = NavType.BoolType },
                ),
            ) { entry ->
                val species = viewModel<SpeciesViewModel>()
                SpeciesScreen(
                    species.uiState,
                    SpeciesActions(
                        onSeries = collectionActions.onOpenAlbum,
                        onSighting = { navController.navigate("$SIGHTING_ROUTE/$it") },
                        onUrl = ::openExternal,
                        onRetry = species::retry,
                        onBack = { navController.popBackStack() },
                    ),
                    showReference = entry.arguments?.getBoolean(SHOW_REFERENCE) == true,
                )
            }
            composable(MAP_ROUTE) {
                MapScreen(
                    accountLinked = exploreViewModel.uiState.accountLinked,
                    map = exploreViewModel.uiState.personalMap,
                    regionalProgress = exploreViewModel.uiState.regionalMapProgress,
                    onOpenObservation = { uuid ->
                        openExternal("https://www.inaturalist.org/observations/$uuid")
                    },
                    onMapVisibilityChanged = exploreViewModel::setObservationMapVisible,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(WildlifeDestination.EXPLORE.route) {
                ExploreScreen(
                    state = exploreViewModel.uiState,
                    onOpenTaxon = { taxonId ->
                        val species = exploreViewModel.uiState.nearby.species.firstOrNull { it.taxonId == taxonId }
                        navController.openSpecies(
                            taxonId, species?.commonName ?: species?.scientificName,
                            shellViewModel.uiState.currentRegionKey, showReference = true,
                        )
                    },
                    onDiscoverNearby = ::beginNearbyDiscovery,
                    bottomBar = bottomBar,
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

    private fun collectionActions(navController: NavHostController) = CollectionActions(
        onSpecies = { species, regionKey ->
            navController.openSpecies(species.taxonId, species.card.name, regionKey)
        },
        onRegion = { navController.navigate("$REGION_ROUTE/$it") },
        onRegions = { navController.navigate(REGIONS_ROUTE) },
        onSearch = { navController.navigate(SEARCH_ROUTE) },
        onIndex = { navController.navigate(ALBUM_INDEX_ROUTE) },
        onOpenAlbum = { regionKey, seriesKey ->
            collectionViewModel.openAlbum(regionKey, seriesKey)
            val collection = WildlifeDestination.COLLECTION
            if (!navController.popBackStack(collection.route, inclusive = false)) {
                // A species opened from Home or Explore. Collection may come back with a page on top.
                navController.openDestination(collection)
                navController.popBackStack(collection.route, inclusive = false)
            }
        },
        onLocate = ::beginFindingRegion,
        onLink = ::openAccountManagement,
        onRetry = collectionViewModel::load,
        onBack = { navController.popBackStack() },
    )

    private fun recordsActions(navController: NavHostController, collection: CollectionActions) = RecordsActions(
        onSpecies = { taxonId, name, regionKey -> navController.openSpecies(taxonId, name, regionKey) },
        onSighting = { navController.navigate("$SIGHTING_ROUTE/$it") { launchSingleTop = true } },
        onOtherSighting = {
            navController.popBackStack()
            navController.navigate("$SIGHTING_ROUTE/$it")
        },
        onOuting = { navController.navigate("$OUTING_ROUTE/$it") { launchSingleTop = true } },
        // Their own pages come with part (b) of step 6.
        onPhotos = { openObservations(navController) },
        onPlaces = { navController.navigate(MAP_ROUTE) },
        onOutings = { openObservations(navController) },
        onCollection = { navController.openDestination(WildlifeDestination.COLLECTION) },
        onNearby = { navController.openDestination(WildlifeDestination.EXPLORE) },
        onGoal = { goal ->
            if (goal.seriesKey == null) collection.onRegion(goal.regionKey)
            else collection.onOpenAlbum(goal.regionKey, goal.seriesKey)
        },
        onProfile = { navController.openDestination(WildlifeDestination.PROFILE) },
        onCapture = { startActivity(Intent(this, CaptureActivity::class.java)) },
        onLink = ::openAccountManagement,
        onCreateAccount = { openExternal(INaturalistApp.WEB_SIGNUP_URL) },
        onSync = { startSync() },
        onINaturalist = ::openINaturalist,
        onHideShared = shellViewModel::dismissSharedReminder,
        onHiddenFromMap = recordsViewModel::setHiddenFromMap,
        onOpenObservation = { openExternal("https://www.inaturalist.org/observations/$it") },
        onRetry = recordsViewModel::load,
        onBack = { navController.popBackStack() },
    )

    private fun NavHostController.openDestination(destination: WildlifeDestination) {
        navigate(destination.route) {
            popUpTo(WildlifeDestination.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    private fun openObservations(navController: NavHostController) {
        navController.navigate(OBSERVATIONS_ROUTE) { launchSingleTop = true }
    }

    /** @param showReference true from a list whose aim is to recognise the animal. */
    private fun NavHostController.openSpecies(
        taxonId: Long,
        label: String?,
        regionKey: String?,
        showReference: Boolean = false,
    ) = navigate(
        buildString {
            append("$SPECIES/$taxonId?$SHOW_REFERENCE=$showReference")
            label?.let { append("&${SpeciesViewModel.LABEL}=${Uri.encode(it)}") }
            regionKey?.let { append("&${SpeciesViewModel.REGION}=$it") }
        },
    ) { launchSingleTop = true }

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
            locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    /** The user asked Collection to open the album of the region where the phone is. */
    private fun beginFindingRegion() {
        collectionViewModel.locating = Locating.SEARCHING
        if (hasLocationPermission()) findRegion() else locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    /** Reads the location once. When it is in a region with an album, that album opens by itself. */
    @Suppress("MissingPermission")
    private fun findRegion() {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (provider == null) {
            collectionViewModel.locating = Locating.FAILED
            return
        }
        LocationManagerCompat.getCurrentLocation(
            manager, provider, null as CancellationSignal?, ContextCompat.getMainExecutor(this),
        ) { location ->
            if (location == null) {
                collectionViewModel.locating = Locating.FAILED
            } else {
                lifecycleScope.launch {
                    val region = updateCurrentRegion(
                        location.latitude, location.longitude, location.time, isCurrentFix = true,
                    ).await()
                    collectionViewModel.locating =
                        if (region.regionKey == null) Locating.NO_ALBUM else Locating.IDLE
                }
            }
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
    ): Deferred<CurrentRegionContext> = lifecycleScope.async(Dispatchers.IO) {
        RegionContextStore(this@MainActivity).recordLocation(
            latitude = latitude,
            longitude = longitude,
            locatedAtMs = locatedAtMs,
            isCurrentFix = isCurrentFix,
            installedRegionKeys = Catalogue.get(this@MainActivity).guides
                .mapTo(mutableSetOf()) { it.regionKey },
        )
    }

    private fun destinationFrom(intent: Intent): WildlifeDestination =
        intent.getStringExtra(EXTRA_DESTINATION)
            ?.let { route -> WildlifeDestination.entries.firstOrNull { it.route == route } }
            ?.takeUnless { it == WildlifeDestination.CAPTURE }
            ?: WildlifeDestination.HOME

    companion object {
        private const val EXTRA_DESTINATION = "wildlife_destination"
        private const val SHARED_CHECK_INTERVAL_MS = 20_000L
        const val OBSERVATIONS_ROUTE = "observations"
        private const val MAP_ROUTE = "map"
        /** With any of its sightings, because outings are not stored. */
        private const val OUTING_ROUTE = "outing"
        private const val SIGHTING_ROUTE = "sighting"
        private const val REGIONS_ROUTE = "regions"
        private const val REGION_ROUTE = "region"
        private const val ALBUM_INDEX_ROUTE = "album-index"
        private const val SEARCH_ROUTE = "search"
        private const val SPECIES = "species"
        private const val SHOW_REFERENCE = "reference"
        private const val SPECIES_ROUTE = "$SPECIES/{${SpeciesViewModel.TAXON}}?$SHOW_REFERENCE={$SHOW_REFERENCE}" +
            "&${SpeciesViewModel.LABEL}={${SpeciesViewModel.LABEL}}&${SpeciesViewModel.REGION}={${SpeciesViewModel.REGION}}"

        /** The pages in the new look, which can be light. */
        private val ALBUM_ROUTES = setOf(
            WildlifeDestination.HOME.route, "$OUTING_ROUTE/{id}", WildlifeDestination.COLLECTION.route, REGIONS_ROUTE, "$REGION_ROUTE/{region}", ALBUM_INDEX_ROUTE, SEARCH_ROUTE,
            SPECIES_ROUTE,
        )

        private val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )

        fun intent(context: Context, destination: WildlifeDestination) =
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_DESTINATION, destination.route)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
    }
}
