package com.wildlife.feasibility

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.wildlife.feasibility.data.PhotoPlace
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.screens.capture.CaptureActions
import com.wildlife.feasibility.ui.screens.capture.CaptureProblem
import com.wildlife.feasibility.ui.screens.capture.CaptureScreen
import com.wildlife.feasibility.ui.screens.capture.CaptureUiState
import com.wildlife.feasibility.ui.screens.capture.SharedPhotoUi
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Choose photos of one sighting and hand them to iNaturalist. No photo is copied. */
class CaptureActivity : ComponentActivity() {
    private var state by mutableStateOf(CaptureUiState())
    private var shared = false

    /**
     * The system file picker keeps the location inside each photo. Android's newer photo picker
     * removes it, so it must not be used here.
     */
    private val picker = registerForActivityResult(
        object : ActivityResultContracts.OpenMultipleDocuments() {
            override fun createIntent(context: Context, input: Array<String>) =
                super.createIntent(context, input).setType("image/*")
        },
    ) { addPhotos(it) }

    /** Android removes the location from the photos without this permission. Whatever the answer is, photos can be chosen. */
    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        state = state.copy(locationAllowed = allowed)
        if (state.photos.isEmpty()) openPicker()
        else if (allowed) readAgain()
        else if (!shouldShowRequestPermissionRationale(LOCATION_OF_PHOTOS)) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }
    private var naming: Job? = null

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        state = state.copy(locationAllowed = locationAllowed())
        if (savedInstanceState != null) {
            shared = savedInstanceState.getBoolean(KEY_SHARED)
            addPhotos(savedInstanceState.getStringArrayList(KEY_PHOTOS).orEmpty().map(Uri::parse))
        }
        lifecycleScope.launch {
            WildlifeRepository.get(this@CaptureActivity).account.collect {
                state = state.copy(accountLinked = it != null)
            }
        }
        val actions = CaptureActions(
            onBack = ::finish,
            onChoose = ::choosePhotos,
            onRemove = { uri ->
                state = state.copy(photos = state.photos.filterNot { it.uri == uri }, problem = null)
                findPlace()
            },
            onFirst = { uri ->
                state = state.copy(photos = state.photos.sortedBy { it.uri != uri })
                findPlace()
            },
            onAllowLocation = { askLocation.launch(LOCATION_OF_PHOTOS) },
            onShare = ::share,
            onLink = { startActivity(Intent(this, AccountLinkActivity::class.java)) },
            onInstall = { openWeb(INaturalistApp.STORE_URL) },
            onWebsite = { if (openWeb(INaturalistApp.WEB_UPLOAD_URL)) markShared() },
            onCloseNotInstalled = { state = state.copy(notInstalled = false) },
        )
        val region = RegionContextStore(this).appRegion
        setContent {
            CompositionLocalProvider(LocalAppRegion provides region) { CaptureScreen(state, actions) }
        }
    }

    override fun onResume() {
        super.onResume()
        // Back from iNaturalist: the main screen takes over and looks for the observation.
        if (shared) finish()
        // Back from the settings of the phone.
        if (!state.locationAllowed && locationAllowed()) {
            state = state.copy(locationAllowed = true)
            readAgain()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_PHOTOS, ArrayList(state.photos.map(SharedPhotoUi::uri)))
        outState.putBoolean(KEY_SHARED, shared)
    }

    private fun locationAllowed() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        checkSelfPermission(LOCATION_OF_PHOTOS) == PackageManager.PERMISSION_GRANTED

    private fun choosePhotos() = if (state.locationAllowed) openPicker() else askLocation.launch(LOCATION_OF_PHOTOS)

    private fun openPicker() = try {
        picker.launch(arrayOf("image/*"))
    } catch (_: ActivityNotFoundException) {
        state = state.copy(problem = CaptureProblem.NO_PICKER)
    }

    private fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        state = state.copy(opening = state.opening + uris.size, problem = null)
        lifecycleScope.launch {
            val details = withContext(Dispatchers.IO) {
                uris.map { it to PhotoDetails.read(this@CaptureActivity, it) }
            }
            val readable = details.mapNotNull { (uri, photo) ->
                photo?.let { SharedPhotoUi(uri.toString(), it.takenAt, it.latitude, it.longitude) }
            }
            state = state.copy(
                photos = (state.photos + readable).distinctBy(SharedPhotoUi::uri),
                opening = state.opening - uris.size,
                problem = CaptureProblem.NOT_OPENED.takeIf { readable.size < uris.size },
            )
            findPlace()
        }
    }

    private fun readAgain() {
        val uris = state.photos.map { Uri.parse(it.uri) }
        state = state.copy(photos = emptyList())
        addPhotos(uris)
    }

    private fun findPlace() {
        naming?.cancel()
        val photo = state.photos.firstOrNull(SharedPhotoUi::hasLocation)
        naming = lifecycleScope.launch {
            val place = photo?.let { withContext(Dispatchers.IO) { PlaceLabeler(this@CaptureActivity).nameOf(it.latitude!!, it.longitude!!) } }
            state = state.copy(place = place)
        }
    }

    private fun share() {
        val photos = state.photos.map { Uri.parse(it.uri) }
        if (photos.isEmpty()) return
        val intent = INaturalistApp.shareIntent(this, photos)
        if (intent == null) {
            state = state.copy(notInstalled = true)
            return
        }
        try {
            startActivity(intent)
            markShared()
        } catch (_: ActivityNotFoundException) {
            state = state.copy(notInstalled = true)
        } catch (_: SecurityException) {
            state = state.copy(photos = emptyList(), problem = CaptureProblem.CHOOSE_AGAIN)
        }
    }

    private fun markShared() {
        shared = true
        ShareStore(this).save(state.photos.firstOrNull()?.let { Uri.parse(it.uri) })
        val places = state.photos.mapNotNull { photo ->
            if (photo.takenAt == null || !photo.hasLocation) null
            else PhotoPlace(photo.takenAt.format(toTheMinute), photo.latitude!!, photo.longitude!!)
        }
        // Closing this page must not stop it.
        val repository = WildlifeRepository.get(this)
        lifecycleScope.launch { withContext(NonCancellable) { repository.savePhotoPlaces(places) } }
    }

    private fun openWeb(url: String): Boolean {
        state = state.copy(notInstalled = false)
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            true
        } catch (_: ActivityNotFoundException) {
            state = state.copy(problem = CaptureProblem.NO_BROWSER)
            false
        }
    }

    private companion object {
        const val KEY_PHOTOS = "photos"
        const val KEY_SHARED = "shared"
        const val LOCATION_OF_PHOTOS = Manifest.permission.ACCESS_MEDIA_LOCATION
        val toTheMinute: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm", Locale.ROOT)
    }
}
