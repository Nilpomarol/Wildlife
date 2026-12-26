package com.wildlife.feasibility

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.ui.navigation.WildlifeBar
import com.wildlife.feasibility.ui.navigation.WildlifeDestination
import com.wildlife.feasibility.ui.navigation.barRoom
import com.wildlife.feasibility.ui.rememberOffline
import com.wildlife.feasibility.ui.screens.celebration.Celebrate
import com.wildlife.feasibility.ui.screens.celebration.CelebrationActions
import com.wildlife.feasibility.ui.screens.celebration.CelebrationUi
import com.wildlife.feasibility.ui.screens.celebration.celebrationUi
import com.wildlife.feasibility.ui.screens.collection.AlbumIndexScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionActions
import com.wildlife.feasibility.ui.screens.collection.CollectionScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionViewModel
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.collection.RegionScreen
import com.wildlife.feasibility.ui.screens.collection.RegionsScreen
import com.wildlife.feasibility.ui.screens.collection.SearchScreen
import com.wildlife.feasibility.ui.screens.nearby.NEARBY_KM
import com.wildlife.feasibility.ui.screens.nearby.NearbyActions
import com.wildlife.feasibility.ui.screens.nearby.NearbyProblem
import com.wildlife.feasibility.ui.screens.nearby.NearbyScreen
import com.wildlife.feasibility.ui.screens.nearby.NearbyViewModel
import com.wildlife.feasibility.ui.screens.profile.AccountScreen
import com.wildlife.feasibility.ui.screens.profile.AwardsScreen
import com.wildlife.feasibility.ui.screens.profile.DataScreen
import com.wildlife.feasibility.ui.screens.profile.GoalsScreen
import com.wildlife.feasibility.ui.screens.profile.ProfileScreen
import com.wildlife.feasibility.ui.screens.profile.SettingsActions
import com.wildlife.feasibility.ui.screens.profile.SettingsScreen
import com.wildlife.feasibility.ui.screens.profile.StatisticsScreen
import com.wildlife.feasibility.ui.screens.records.NotInAlbumScreen
import com.wildlife.feasibility.ui.screens.records.NotOnMapScreen
import com.wildlife.feasibility.ui.screens.records.OutingScreen
import com.wildlife.feasibility.ui.screens.records.PhotosScreen
import com.wildlife.feasibility.ui.screens.records.PlaceScreen
import com.wildlife.feasibility.ui.screens.records.PlacesScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsScreen
import com.wildlife.feasibility.ui.screens.records.RecordsViewModel
import com.wildlife.feasibility.ui.screens.records.SightingScreen
import com.wildlife.feasibility.ui.screens.records.TimelineScreen
import com.wildlife.feasibility.ui.screens.shell.ShellViewModel
import com.wildlife.feasibility.ui.screens.species.SpeciesActions
import com.wildlife.feasibility.ui.screens.species.SpeciesScreen
import com.wildlife.feasibility.ui.screens.species.SpeciesViewModel
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val shellViewModel by viewModels<ShellViewModel>()
    private val recordsViewModel by viewModels<RecordsViewModel>()
    private val collectionViewModel by viewModels<CollectionViewModel>()
    private val nearbyViewModel by viewModels<NearbyViewModel>()
    private var requestedDestination by mutableStateOf(WildlifeDestination.RECORDS)
    private var activeRoute = WildlifeDestination.RECORDS.route
    private var nearbyKm = NEARBY_KM
    private var syncJob: Job? = null
    private val repository by lazy { WildlifeRepository.get(this) }
    private val settings by lazy { AppSettings(this) }
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants.values.any { it }
        if (collectionViewModel.locating == Locating.SEARCHING) {
            if (granted) findRegion() else collectionViewModel.locating = Locating.DENIED
        } else if (granted) {
            findNearby()
        } else {
            nearbyViewModel.failed(NearbyProblem.DENIED)
        }
    }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            // Another album stays open only until the app starts again.
            RegionContextStore(this).followCurrentRegion()
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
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
        if (location == null) {
            RegionContextStore(this).markCurrentAsLastKnown()
            return
        }
        lifecycleScope.launch {
            val region = updateCurrentRegion(location, isCurrentFix = false)
            if (activeRoute == WildlifeDestination.NEARBY.route) {
                nearbyViewModel.refresh(location.latitude, location.longitude, region.regionKey)
            }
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
        // Null on a page without the bar.
        val tab = if (currentRoute == null) WildlifeDestination.RECORDS
        else WildlifeDestination.entries.firstOrNull { it.route == currentRoute }

        LaunchedEffect(requestedDestination) {
            if (requestedDestination != WildlifeDestination.RECORDS) {
                navController.openDestination(requestedDestination)
            }
        }

        val collectionActions = remember(navController) { collectionActions(navController) }
        val recordsActions = remember(navController) { recordsActions(navController, collectionActions) }
        val settingsActions = remember(navController) { settingsActions(navController) }

        val celebration by repository.celebration.collectAsState(initial = null)
        // Hides it at once, before it is stored as seen.
        var closed by remember { mutableStateOf<Celebration?>(null) }
        val records = recordsViewModel.uiState.records
        val news = remember(celebration, records) {
            celebration?.let { shown -> records?.let { celebrationUi(shown, it) } }
        }?.takeIf { tab != null && celebration != closed }
        val covered = news is CelebrationUi.Page

        val lightPage = !isSystemInDarkTheme() && !covered
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        LaunchedEffect(currentRoute, lightPage, landscape) {
            WindowCompat.getInsetsController(window, window.decorView).run {
                // The bar is dark in both themes. In landscape it is also behind the clock.
                isAppearanceLightStatusBars = lightPage && (tab == null || !landscape)
                isAppearanceLightNavigationBars = lightPage && tab == null
            }
        }
        LaunchedEffect(currentRoute) {
            activeRoute = currentRoute ?: return@LaunchedEffect
            if (tab == WildlifeDestination.NEARBY) refreshLocationContext()
        }

        // Screen readers must not reach the page behind.
        Box(if (covered) Modifier.clearAndSetSemantics {} else Modifier) {
            Pages(navController, collectionActions, recordsActions, settingsActions)
            // It stays still while the main pages change, and it is out of their colours.
            AnimatedVisibility(tab != null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                val selected = remember { mutableStateOf(tab ?: WildlifeDestination.RECORDS) }
                if (tab != null) selected.value = tab
                AlbumTheme(null) {
                    WildlifeBar(selected.value, { navController.openDestination(it) }, ::openCapture)
                }
            }
        }
        if (news != null) {
            val close = {
                closed = celebration
                celebration?.let { lifecycleScope.launch { repository.celebrationSeen(it) } }
                Unit
            }
            Celebrate(news, celebrationActions(navController, collectionActions, recordsActions, close))
        }
    }

    private fun celebrationActions(
        navController: NavHostController, collection: CollectionActions, records: RecordsActions, close: () -> Unit,
    ) = CelebrationActions(
        onDone = close,
        onRecords = {
            close()
            navController.openDestination(WildlifeDestination.RECORDS)
        },
        onCollection = {
            close()
            records.onCollection()
        },
        onAlbum = { regionKey, seriesKey ->
            close()
            collection.onOpenAlbum(regionKey, seriesKey)
        },
        onSpecies = { taxonId, name, regionKey ->
            close()
            records.onSpecies(taxonId, name, regionKey)
        },
        onSighting = {
            close()
            records.onSighting(it)
        },
    )

    @Composable
    private fun Pages(
        navController: NavHostController,
        collectionActions: CollectionActions,
        recordsActions: RecordsActions,
        settingsActions: SettingsActions,
    ) {
        val rank = recordsViewModel.uiState
        NavHost(
            navController = navController,
            startDestination = WildlifeDestination.RECORDS.route,
        ) {
            mainPage(WildlifeDestination.RECORDS) {
                RecordsScreen(recordsViewModel.uiState, recordsActions, recordsActivity())
            }
            composable("$OUTING_ROUTE/{id}") { entry ->
                OutingScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            composable(PHOTOS_ROUTE) { PhotosScreen(recordsViewModel.uiState, recordsActions) }
            composable(TIMELINE_ROUTE) { TimelineScreen(recordsViewModel.uiState, recordsActions) }
            composable(MAP_ROUTE) { PlacesScreen(recordsViewModel.uiState, recordsActions) }
            composable("$PLACE_ROUTE/{id}") { entry ->
                PlaceScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            composable(NOT_ON_MAP_ROUTE) { NotOnMapScreen(recordsViewModel.uiState, recordsActions) }
            composable(NOT_IN_ALBUM_ROUTE) { NotInAlbumScreen(recordsViewModel.uiState, recordsActions) }
            composable("$SIGHTING_ROUTE/{id}") { entry ->
                SightingScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            mainPage(WildlifeDestination.COLLECTION) {
                CollectionScreen(
                    state = collectionViewModel.uiState,
                    actions = collectionActions,
                    offline = rememberOffline().value,
                    locating = collectionViewModel.locating,
                    jump = collectionViewModel.jump,
                    onJumped = collectionViewModel::jumped,
                    rank = rank.rank,
                    rankProgress = rank.rankProgress,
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
            mainPage(WildlifeDestination.NEARBY) {
                NearbyScreen(
                    nearbyViewModel.uiState,
                    NearbyActions(
                        onSpecies = { species, regionKey ->
                            navController.openSpecies(
                                species.taxonId, species.card.name, regionKey, showReference = !species.found,
                            )
                        },
                        onSearch = ::searchNearby,
                        onLocationSettings = ::openLocationSettings,
                        onRetry = nearbyViewModel::load,
                        onProfile = recordsActions.onProfile,
                    ),
                    rank.rank,
                    rank.rankProgress,
                )
            }
            composable(PROFILE_ROUTE) { ProfileScreen(recordsViewModel.uiState, recordsActions) }
            composable(AWARDS_ROUTE) { AwardsScreen(recordsViewModel.uiState, recordsActions) }
            composable(STATISTICS_ROUTE) { StatisticsScreen(recordsViewModel.uiState, recordsActions) }
            composable(GOALS_ROUTE) { GoalsScreen(recordsViewModel.uiState, nearbyViewModel.uiState.results, recordsActions) }
            composable(SETTINGS_ROUTE) {
                LaunchedEffect(Unit) { shellViewModel.readLocalData() }
                SettingsScreen(
                    recordsViewModel.uiState, settings.theme, settings.language, shellViewModel.uiState.localData,
                    recordsActions, settingsActions,
                )
            }
            composable(ACCOUNT_ROUTE) { AccountScreen(recordsViewModel.uiState, recordsActions, settingsActions) }
            composable(DATA_ROUTE) { DataScreen(recordsViewModel.uiState, recordsActivity(), recordsActions) }
        }
    }

    @Composable
    private fun recordsActivity(): RecordsActivity {
        val shell = shellViewModel.uiState
        val download by repository.downloading.collectAsState()
        return RecordsActivity(
            shell.syncing, shell.syncFailed, rememberOffline().value, shell.awaitingShared, shell.sharedPhoto, download,
        )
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
                // A species opened from Records or Nearby. Collection may come back with a page on top.
                navController.openDestination(collection)
                navController.popBackStack(collection.route, inclusive = false)
            }
        },
        onLocate = ::beginFindingRegion,
        onLink = ::openAccountManagement,
        onRetry = collectionViewModel::load,
        onProfile = { navController.openProfile() },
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
        onPhotos = { navController.navigate(PHOTOS_ROUTE) },
        onPlaces = { navController.navigate(MAP_ROUTE) },
        onTimeline = { navController.navigate(TIMELINE_ROUTE) },
        onPlace = { navController.navigate("$PLACE_ROUTE/$it") { launchSingleTop = true } },
        onNotOnMap = { navController.navigate(NOT_ON_MAP_ROUTE) },
        onNotInAlbum = { navController.navigate(NOT_IN_ALBUM_ROUTE) },
        onCollection = { navController.openDestination(WildlifeDestination.COLLECTION) },
        onNearby = { navController.openDestination(WildlifeDestination.NEARBY) },
        onGoal = { goal ->
            if (goal.seriesKey == null) collection.onRegion(goal.regionKey)
            else collection.onOpenAlbum(goal.regionKey, goal.seriesKey)
        },
        onGoals = { navController.navigate(GOALS_ROUTE) { launchSingleTop = true } },
        onChooseGoal = { goal ->
            recordsViewModel.chooseGoal(goal)
            navController.popBackStack(GOALS_ROUTE, inclusive = true)
        },
        onProfile = { navController.openProfile() },
        onAwards = { navController.navigate(AWARDS_ROUTE) },
        onStatistics = { navController.navigate(STATISTICS_ROUTE) { launchSingleTop = true } },
        onSettings = { navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true } },
        onAccount = { navController.navigate(ACCOUNT_ROUTE) { launchSingleTop = true } },
        onData = { navController.navigate(DATA_ROUTE) { launchSingleTop = true } },
        onRegion = collection.onRegion,
        onCapture = ::openCapture,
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

    private fun settingsActions(navController: NavHostController) = SettingsActions(
        onTheme = {
            settings.theme = it
            recreate()
        },
        onLanguage = {
            settings.language = it
            recreate()
        },
        onTitle = recordsViewModel::chooseTitle,
        onCopyReport = ::copyTestReport,
        onDelete = {
            navController.popBackStack(WildlifeDestination.RECORDS.route, inclusive = false)
            deleteLocalData()
        },
        onPublicProfile = { recordsViewModel.uiState.login?.let { openExternal("https://www.inaturalist.org/people/$it") } },
        onUnlink = {
            navController.popBackStack(WildlifeDestination.RECORDS.route, inclusive = false)
            unlinkAccount()
        },
    )

    private fun NavHostController.openDestination(destination: WildlifeDestination) {
        navigate(destination.route) {
            popUpTo(WildlifeDestination.RECORDS.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    private fun NavHostController.openProfile() = navigate(PROFILE_ROUTE) { launchSingleTop = true }

    /** A page with the bar, which takes its room from the page. */
    private fun NavGraphBuilder.mainPage(tab: WildlifeDestination, content: @Composable () -> Unit) =
        composable(tab.route) { Box(Modifier.padding(barRoom())) { content() } }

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

    private fun openCapture() = startActivity(Intent(this, CaptureActivity::class.java))

    /** Where the user can allow the location after having said no. */
    private fun openLocationSettings() {
        if (hasLocationPermission()) searchNearby(NEARBY_KM)
        else startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
        )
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
        shellViewModel.syncStarted()
        var failed = false
        try {
            ObservationSync.run(this)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        } finally {
            shellViewModel.syncEnded(failed)
        }
    }

    private fun openINaturalist() {
        INaturalistApp.launchIntent(this)?.let(::startActivity)
            ?: openExternal(INaturalistApp.WEB_URL)
    }

    private fun openExternal(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun copyTestReport() {
        val report = shellViewModel.uiState.localData?.privacySafeTestReport(shellViewModel.uiState.syncFailed) ?: return
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Wildlife test report", report))
        toast(R.string.settings_report_copied)
    }

    private fun unlinkAccount() {
        lifecycleScope.launch {
            syncJob?.cancelAndJoin()
            ObservationSyncScheduler.cancel(this@MainActivity)
            repository.unlinkAccount()
        }
    }

    private fun deleteLocalData() {
        lifecycleScope.launch {
            syncJob?.cancelAndJoin()
            val result = runCatching { LocalDataManager(this@MainActivity).clearAllLocalData() }
            nearbyViewModel.forget()
            toast(if (result.isSuccess) R.string.delete_done else R.string.delete_failed)
        }
    }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun searchNearby(radiusKm: Int) {
        nearbyKm = radiusKm
        nearbyViewModel.locating()
        if (hasLocationPermission()) findNearby() else locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    /** What is seen around here, for the region where the phone is and not for the album that is open. */
    private fun findNearby() = readLocation { location ->
        if (location == null) nearbyViewModel.failed(NearbyProblem.NO_LOCATION)
        else lifecycleScope.launch {
            val region = updateCurrentRegion(location, isCurrentFix = true)
            nearbyViewModel.search(location.latitude, location.longitude, region.regionKey, nearbyKm)
        }
    }

    /** The user asked Collection to open the album of the region where the phone is. */
    private fun beginFindingRegion() {
        collectionViewModel.locating = Locating.SEARCHING
        if (hasLocationPermission()) findRegion() else locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    /** When the phone is in a region with an album, that album opens by itself. */
    private fun findRegion() = readLocation { location ->
        if (location == null) collectionViewModel.locating = Locating.FAILED
        else lifecycleScope.launch {
            val region = updateCurrentRegion(location, isCurrentFix = true)
            collectionViewModel.locating = if (region.regionKey == null) Locating.NO_ALBUM else Locating.IDLE
        }
    }

    /** Reads the location once, after the user asked for it. It gives null when there is none. */
    @Suppress("MissingPermission")
    private fun readLocation(onLocation: (Location?) -> Unit) {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            ?: return onLocation(null)
        LocationManagerCompat.getCurrentLocation(
            manager, provider, null as CancellationSignal?, ContextCompat.getMainExecutor(this), onLocation,
        )
    }

    private suspend fun updateCurrentRegion(location: Location, isCurrentFix: Boolean): CurrentRegionContext =
        withContext(Dispatchers.IO) {
            RegionContextStore(this@MainActivity).recordLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                locatedAtMs = location.time,
                isCurrentFix = isCurrentFix,
                installedRegionKeys = Catalogue.get(this@MainActivity).guides
                    .mapTo(mutableSetOf()) { it.regionKey },
            )
        }

    private fun destinationFrom(intent: Intent): WildlifeDestination =
        intent.getStringExtra(EXTRA_DESTINATION)
            ?.let { route -> WildlifeDestination.entries.firstOrNull { it.route == route } }
            ?: WildlifeDestination.RECORDS

    companion object {
        private const val EXTRA_DESTINATION = "wildlife_destination"
        private const val SHARED_CHECK_INTERVAL_MS = 20_000L
        private const val PROFILE_ROUTE = "profile"
        private const val AWARDS_ROUTE = "awards"
        private const val STATISTICS_ROUTE = "stats"
        private const val GOALS_ROUTE = "goals"
        private const val SETTINGS_ROUTE = "settings"
        private const val ACCOUNT_ROUTE = "account"
        private const val DATA_ROUTE = "data"
        private const val PHOTOS_ROUTE = "photos"
        private const val TIMELINE_ROUTE = "timeline"
        private const val MAP_ROUTE = "map"
        /** With any of its sightings, because places are not stored. */
        private const val PLACE_ROUTE = "place"
        private const val NOT_ON_MAP_ROUTE = "not-on-map"
        private const val NOT_IN_ALBUM_ROUTE = "not-in-album"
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
