package com.wildlife.feasibility

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.location.Location
import android.net.Uri
import android.os.Bundle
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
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
import com.wildlife.feasibility.ui.navigation.openFromLink
import com.wildlife.feasibility.ui.navigation.openRegion
import com.wildlife.feasibility.ui.navigation.openTab
import com.wildlife.feasibility.ui.navigation.regionBefore
import com.wildlife.feasibility.ui.rememberOffline
import com.wildlife.feasibility.ui.screens.celebration.Celebrate
import com.wildlife.feasibility.ui.screens.celebration.CelebrationActions
import com.wildlife.feasibility.ui.screens.celebration.CelebrationUi
import com.wildlife.feasibility.ui.screens.celebration.celebrationUi
import com.wildlife.feasibility.ui.screens.collection.CollectionActions
import com.wildlife.feasibility.ui.screens.collection.CollectionScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionUiState
import com.wildlife.feasibility.ui.screens.collection.CollectionViewModel
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.collection.RegionsScreen
import com.wildlife.feasibility.ui.screens.collection.SearchScreen
import com.wildlife.feasibility.ui.screens.collection.regionsOnMap
import com.wildlife.feasibility.ui.screens.collection.withCompleteRegions
import com.wildlife.feasibility.ui.screens.nearby.NEARBY_KM
import com.wildlife.feasibility.ui.screens.nearby.NearbyActions
import com.wildlife.feasibility.ui.screens.nearby.NearbyProblem
import com.wildlife.feasibility.ui.screens.nearby.NearbyScreen
import com.wildlife.feasibility.ui.screens.nearby.NearbyViewModel
import com.wildlife.feasibility.ui.screens.profile.AwardsScreen
import com.wildlife.feasibility.ui.screens.profile.CreditsScreen
import com.wildlife.feasibility.ui.screens.profile.DataScreen
import com.wildlife.feasibility.ui.screens.profile.GoalsScreen
import com.wildlife.feasibility.ui.screens.profile.ProfileScreen
import com.wildlife.feasibility.ui.screens.profile.SeenOnceScreen
import com.wildlife.feasibility.ui.screens.profile.SettingsActions
import com.wildlife.feasibility.ui.screens.profile.SettingsScreen
import com.wildlife.feasibility.ui.screens.profile.StatisticsScreen
import com.wildlife.feasibility.ui.screens.records.AnimalsScreen
import com.wildlife.feasibility.ui.screens.records.AnimalsView
import com.wildlife.feasibility.ui.screens.records.NotInAlbumScreen
import com.wildlife.feasibility.ui.screens.records.NotOnMapScreen
import com.wildlife.feasibility.ui.screens.records.OutingScreen
import com.wildlife.feasibility.ui.screens.records.PlaceScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsScreen
import com.wildlife.feasibility.ui.screens.records.RecordsViewModel
import com.wildlife.feasibility.ui.screens.records.SightingScreen
import com.wildlife.feasibility.ui.screens.records.WaitingScreen
import com.wildlife.feasibility.ui.screens.records.notice
import com.wildlife.feasibility.ui.screens.shell.ShellViewModel
import com.wildlife.feasibility.ui.screens.species.SpeciesActions
import com.wildlife.feasibility.ui.screens.species.SpeciesScreen
import com.wildlife.feasibility.ui.screens.species.SpeciesViewModel
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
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
    private var activeRoute = WildlifeDestination.HOME.route
    private var nearbyKm: Int? = null
    /** Null when the phone gives no location or is in a region without an album. */
    /** Asked again each time the app comes back, because the phone's settings can change it. */
    private var locationAllowed by mutableStateOf(false)
    private var regionHere by mutableStateOf<String?>(null)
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
        val lastRegion = RegionContextStore(this).appRegion
        setContent {
            val records = recordsViewModel.uiState.records
            val region = appRegion(regionHere, records == null, records?.latestRegion, lastRegion)
            LaunchedEffect(region) {
                if (region != lastRegion || records != null) RegionContextStore(this@MainActivity).appRegion = region
            }
            CompositionLocalProvider(LocalAppRegion provides region) { WildlifeShell() }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { syncWhileVisible() }
        }
    }

    override fun onResume() {
        super.onResume()
        recordsViewModel.refreshDay()
        lifecycleScope.launch(Dispatchers.IO) {
            ObservationSyncScheduler.schedule(this@MainActivity)
            LocalDataManager(this@MainActivity).deleteOlderVersionsStorage()
            MapSaver.schedule(this@MainActivity)
        }
        refreshLocationContext()
    }

    /** Reads one last-known fix when permission already exists; never prompts or tracks. */
    private fun refreshLocationContext() {
        locationAllowed = PhoneLocation.isAllowed(this)
        if (!locationAllowed) {
            RegionContextStore(this).markCurrentAsLastKnown()
            regionHere = null
            return
        }
        val location = PhoneLocation.last(this)
        if (location == null) {
            RegionContextStore(this).markCurrentAsLastKnown()
            regionHere = RegionContextStore(this).currentRegion().regionKey
            return
        }
        lifecycleScope.launch {
            val region = updateCurrentRegion(location, isCurrentFix = false)
            if (activeRoute == WildlifeDestination.NEARBY.route) {
                nearbyViewModel.refresh(location.latitude, location.longitude, region.regionKey)
            }
        }
    }

    @Composable
    private fun WildlifeShell() {
        val navController = rememberNavController()
        val page = navController.currentBackStackEntryAsState().value
        val currentRoute = page?.destination?.route
        // Null on a page without the bar.
        val tab = if (currentRoute == null) WildlifeDestination.HOME
        else WildlifeDestination.entries.firstOrNull { it.route == currentRoute }

        // Back at a page whose link had opened another region.
        LaunchedEffect(page) { page?.savedStateHandle?.regionBefore?.let(collectionViewModel::returnTo) }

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
        val trial = recordsViewModel.trial
        val covered = (trial ?: news).orEmpty().any { it is CelebrationUi.Page }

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
                val selected = remember { mutableStateOf(tab ?: WildlifeDestination.HOME) }
                if (tab != null) selected.value = tab
                AlbumTheme(null) {
                    WildlifeBar(selected.value, { navController.openTab(it) }, ::openCapture)
                }
            }
        }
        if (trial != null) {
            Celebrate(trial, celebrationActions(collectionActions, recordsActions, recordsViewModel::closeTrial))
        } else if (news != null) {
            val close = {
                closed = celebration
                celebration?.let { lifecycleScope.launch { repository.celebrationSeen(it) } }
                Unit
            }
            Celebrate(news, celebrationActions(collectionActions, recordsActions, close))
        }
    }

    private fun celebrationActions(
        collection: CollectionActions, records: RecordsActions, close: () -> Unit,
    ) = CelebrationActions(
        onDone = close,
        onRegion = {
            close()
            collection.onOpenAlbum(it, null)
        },
        onSpecies = {
            close()
            records.onSpecies(it.taxonId, it.name, null)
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
        val searchActions = remember(collectionActions) { collectionActions.fromSearch() }
        NavHost(
            navController = navController,
            startDestination = WildlifeDestination.HOME.route,
        ) {
            mainPage(WildlifeDestination.HOME) {
                RecordsScreen(
                    recordsViewModel.uiState, recordsActions, recordsActivity(), nearbyViewModel.uiState.results,
                    collectionViewModel.uiState.regionsOnMap(), recordsViewModel.homeMap,
                )
            }
            mainPage(WildlifeDestination.ANIMALS) { entry ->
                val view by entry.savedStateHandle.getStateFlow(ANIMALS_VIEW, AnimalsView.SPECIES).collectAsState()
                AnimalsScreen(
                    recordsViewModel.uiState, recordsActions, view, { entry.savedStateHandle[ANIMALS_VIEW] = it },
                    recordsViewModel.columns, recordsViewModel::chooseColumns, recordsActivity(),
                )
            }
            composable("$OUTING_ROUTE/{id}") { entry ->
                OutingScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            composable("$PLACE_ROUTE/{id}") { entry ->
                PlaceScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            composable(NOT_ON_MAP_ROUTE) { NotOnMapScreen(recordsViewModel.uiState, recordsActions) }
            composable(NOT_IN_ALBUM_ROUTE) { NotInAlbumScreen(recordsViewModel.uiState, recordsActions) }
            composable("$SIGHTING_ROUTE/{id}") { entry ->
                SightingScreen(entry.arguments?.getString("id").orEmpty(), recordsViewModel.uiState, recordsActions)
            }
            mainPage(WildlifeDestination.REGIONS) { entry ->
                CollectionScreen(
                    state = regions(entry),
                    actions = collectionActions,
                    locating = collectionViewModel.locating,
                    jump = collectionViewModel.jump,
                    onJumped = collectionViewModel::jumped,
                    rank = rank.rank,
                    rankProgress = rank.rankProgress,
                    notice = recordsViewModel.uiState.notice(recordsActivity()),
                    chosenColumns = recordsViewModel.columns,
                    onColumns = recordsViewModel::chooseColumns,
                )
            }
            composable(REGIONS_ROUTE) { RegionsScreen(regions(it), collectionActions) }
            if (BuildConfig.DEBUG) composable(REGIONS_TRIAL_ROUTE) {
                RegionsScreen(remember(collectionViewModel.uiState) { collectionViewModel.uiState.withCompleteRegions() }, collectionActions)
            }
            composable(SEARCH_ROUTE) { entry ->
                val state = regions(entry)
                state.album?.let { SearchScreen(it, state.albums, searchActions, recent = state.recentTaxa) }
            }
            composable(SEARCH_ALL_ROUTE) { entry ->
                val state = regions(entry)
                SearchScreen(state.album, state.albums, searchActions, everywhere = true, recent = state.recentTaxa)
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
                        onSighting = { navController.openSighting(it) },
                        onUrl = ::openExternal,
                        onPastYear = species::showPastYear,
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
            composable(PROFILE_ROUTE) { ProfileScreen(recordsViewModel.uiState, recordsActions, recordsActivity()) }
            composable(AWARDS_ROUTE) { AwardsScreen(recordsViewModel.uiState, recordsActions) }
            composable(STATISTICS_ROUTE) { StatisticsScreen(recordsViewModel.uiState, recordsActions) }
            composable(SEEN_ONCE_ROUTE) { SeenOnceScreen(recordsViewModel.uiState, recordsActions) }
            composable(GOALS_ROUTE) { GoalsScreen(recordsViewModel.uiState, nearbyViewModel.uiState.results, recordsActions) }
            composable(SETTINGS_ROUTE) {
                LaunchedEffect(Unit) { shellViewModel.readLocalData() }
                SettingsScreen(
                    recordsViewModel.uiState, settings.theme, settings.language, recordsViewModel.homeMap,
                    shellViewModel.uiState.localData, locationAllowed, recordsActions, settingsActions,
                )
            }
            composable(CREDITS_ROUTE) { CreditsScreen(recordsActions.onBack, ::openExternal) }
            composable(DATA_ROUTE) { DataScreen(recordsViewModel.uiState, recordsActivity(), recordsActions, settingsActions) }
            composable(WAITING_ROUTE) { WaitingScreen(recordsViewModel.uiState, recordsActions) }
        }
    }

    @Composable
    private fun recordsActivity(): RecordsActivity {
        val shell = shellViewModel.uiState
        val download by repository.downloading.collectAsState()
        return RecordsActivity(
            shell.syncing, shell.syncFailed, rememberOffline().value, shell.awaitingShared, shell.sharedPhoto, download,
            collectionViewModel.locating,
        )
    }

    private fun collectionActions(navController: NavHostController) = CollectionActions(
        onSpecies = { species, regionKey ->
            navController.openSpecies(species.taxonId, species.card.name, regionKey)
        },
        onRegions = { navController.navigate(REGIONS_ROUTE) },
        onSearch = { navController.navigate(SEARCH_ROUTE) },
        onSearchAll = { navController.navigate(SEARCH_ALL_ROUTE) { launchSingleTop = true } },
        onOpenAlbum = { regionKey, seriesKey ->
            val open = collectionViewModel.openRegion
            collectionViewModel.openAlbum(regionKey, seriesKey)
            navController.openRegion(regionKey, open)
        },
        onLocate = ::beginFindingRegion,
        onLink = ::openAccountManagement,
        onRetry = collectionViewModel::load,
        onProfile = { navController.openProfile() },
        onBack = { navController.popBackStack() },
    )

    /** The search remembers what was opened from it. */
    private fun CollectionActions.fromSearch() = copy(
        onSpecies = { species, regionKey ->
            collectionViewModel.openedFromSearch(species.taxonId)
            onSpecies(species, regionKey)
        },
    )

    private fun recordsActions(navController: NavHostController, collection: CollectionActions) = RecordsActions(
        onSpecies = { taxonId, name, regionKey -> navController.openSpecies(taxonId, name, regionKey) },
        onSighting = { navController.openSighting(it) },
        onOuting = { navController.navigate("$OUTING_ROUTE/$it") { launchSingleTop = true } },
        onPlaces = { navController.openAnimals(AnimalsView.MAP) },
        onPlace = { navController.navigate("$PLACE_ROUTE/$it") { launchSingleTop = true } },
        onNotOnMap = { navController.navigate(NOT_ON_MAP_ROUTE) },
        onWaiting = { navController.navigate(WAITING_ROUTE) { launchSingleTop = true } },
        onNotInAlbum = { navController.navigate(NOT_IN_ALBUM_ROUTE) },
        onAnimals = { navController.openAnimals(AnimalsView.SPECIES) },
        onRegions = collection.onRegions,
        onNearby = { navController.openFromLink(WildlifeDestination.NEARBY) },
        onGoal = { collection.onOpenAlbum(it.regionKey, it.seriesKey) },
        onGoals = { navController.navigate(GOALS_ROUTE) { launchSingleTop = true } },
        onChooseGoal = { goal ->
            recordsViewModel.chooseGoal(goal)
            navController.popBackStack(GOALS_ROUTE, inclusive = true)
        },
        onProfile = { navController.openProfile() },
        onName = recordsViewModel::chooseName,
        onAwards = { navController.navigate(AWARDS_ROUTE) },
        onStatistics = { navController.navigate(STATISTICS_ROUTE) { launchSingleTop = true } },
        onSeenOnce = { navController.navigate(SEEN_ONCE_ROUTE) { launchSingleTop = true } },
        onSettings = { navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true } },
        onData = { navController.navigate(DATA_ROUTE) { launchSingleTop = true } },
        onRegion = { collection.onOpenAlbum(it, null) },
        onCapture = ::openCapture,
        onLink = ::openAccountManagement,
        onCreateAccount = { openExternal(INaturalistApp.WEB_SIGNUP_URL) },
        onLocate = ::beginFindingRegion,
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
        onHomeMap = recordsViewModel::chooseHomeMap,
        onPermissions = ::openPermissions,
        onFreeImages = shellViewModel::freeImages,
        onCredits = { navController.navigate(CREDITS_ROUTE) { launchSingleTop = true } },
        onCopyReport = ::copyTestReport,
        onTryCelebration = if (BuildConfig.DEBUG) recordsViewModel::tryCelebration else null,
        onTryRegions = { navController.navigate(REGIONS_TRIAL_ROUTE) { launchSingleTop = true } },
        onDelete = {
            navController.popBackStack(WildlifeDestination.HOME.route, inclusive = false)
            deleteLocalData()
        },
        onPublicProfile = { recordsViewModel.uiState.login?.let { openExternal("https://www.inaturalist.org/people/$it") } },
        onUnlink = {
            navController.popBackStack(WildlifeDestination.HOME.route, inclusive = false)
            unlinkAccount()
        },
    )

    /** The regions as a page shows them: one that Back returns to has at once the region that it had. */
    private fun regions(entry: NavBackStackEntry): CollectionUiState = collectionViewModel.uiState.let { state ->
        val before = entry.savedStateHandle.regionBefore
        if (before == null || before == state.open?.regionKey) state
        else state.copy(open = OpenAlbum(before, OpenAlbumReason.CHOSEN))
    }

    private fun NavHostController.openAnimals(view: AnimalsView) {
        openFromLink(WildlifeDestination.ANIMALS)
        currentBackStackEntry?.savedStateHandle?.set(ANIMALS_VIEW, view)
    }

    /** Touching it twice opens it once. Another one of the same species goes over this one. */
    private fun NavHostController.openSighting(id: String) = navigate("$SIGHTING_ROUTE/$id") {
        launchSingleTop = currentBackStackEntry?.arguments?.getString("id") == id
    }

    private fun NavHostController.openProfile() = navigate(PROFILE_ROUTE) { launchSingleTop = true }

    /** A page with the bar, which takes its room from the page. */
    private fun NavGraphBuilder.mainPage(tab: WildlifeDestination, content: @Composable (NavBackStackEntry) -> Unit) =
        composable(tab.route) { Box(Modifier.padding(barRoom())) { content(it) } }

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
        if (PhoneLocation.isAllowed(this)) searchNearby(null)
        else openPermissions()
    }

    private fun openPermissions() =
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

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
            withContext(Dispatchers.IO) { LocalDataManager(this@MainActivity).forgetMaps() }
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

    /** @param radiusKm null for the same as the last time. */
    private fun searchNearby(radiusKm: Int?) {
        nearbyKm = radiusKm ?: nearbyKm ?: nearbyViewModel.uiState.results?.radiusKm
        nearbyViewModel.locating()
        if (PhoneLocation.isAllowed(this)) findNearby() else locationPermissionLauncher.launch(PhoneLocation.PERMISSIONS)
    }

    /** What is seen around here, for the region where the phone is and not for the album that is open. */
    private fun findNearby() = PhoneLocation.read(this) { location ->
        if (location == null) nearbyViewModel.failed(NearbyProblem.NO_LOCATION)
        else lifecycleScope.launch {
            val region = updateCurrentRegion(location, isCurrentFix = true)
            nearbyViewModel.search(location.latitude, location.longitude, region.regionKey, nearbyKm ?: NEARBY_KM)
        }
    }

    /** To open the album of the region where the phone is, when nothing else says which one. */
    private fun beginFindingRegion() {
        collectionViewModel.locating = Locating.SEARCHING
        if (PhoneLocation.isAllowed(this)) findRegion() else locationPermissionLauncher.launch(PhoneLocation.PERMISSIONS)
    }

    /** When the phone is in a region with an album, that album opens by itself. */
    private fun findRegion() = PhoneLocation.read(this) { location ->
        if (location == null) collectionViewModel.locating = Locating.FAILED
        else lifecycleScope.launch {
            val region = updateCurrentRegion(location, isCurrentFix = true)
            collectionViewModel.locating = if (region.regionKey == null) Locating.NO_ALBUM else Locating.IDLE
        }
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
        }.also { regionHere = it.regionKey }

    companion object {
        private const val ANIMALS_VIEW = "view"
        private const val SHARED_CHECK_INTERVAL_MS = 20_000L
        private const val PROFILE_ROUTE = "profile"
        private const val AWARDS_ROUTE = "awards"
        private const val STATISTICS_ROUTE = "stats"
        private const val SEEN_ONCE_ROUTE = "seen-once"
        private const val GOALS_ROUTE = "goals"
        private const val SETTINGS_ROUTE = "settings"
        private const val CREDITS_ROUTE = "credits"
        private const val DATA_ROUTE = "data"
        private const val WAITING_ROUTE = "waiting"
        /** With any of its sightings, because places are not stored. */
        private const val PLACE_ROUTE = "place"
        private const val NOT_ON_MAP_ROUTE = "not-on-map"
        private const val NOT_IN_ALBUM_ROUTE = "not-in-album"
        /** With any of its sightings, because outings are not stored. */
        private const val OUTING_ROUTE = "outing"
        private const val SIGHTING_ROUTE = "sighting"
        private const val REGIONS_ROUTE = "regions"
        private const val REGIONS_TRIAL_ROUTE = "regions_trial"
        private const val SEARCH_ROUTE = "search"
        private const val SEARCH_ALL_ROUTE = "search_all"
        private const val SPECIES = "species"
        private const val SHOW_REFERENCE = "reference"
        private const val SPECIES_ROUTE = "$SPECIES/{${SpeciesViewModel.TAXON}}?$SHOW_REFERENCE={$SHOW_REFERENCE}" +
            "&${SpeciesViewModel.LABEL}={${SpeciesViewModel.LABEL}}&${SpeciesViewModel.REGION}={${SpeciesViewModel.REGION}}"
    }
}
