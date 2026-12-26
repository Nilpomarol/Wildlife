package com.wildlife.feasibility

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.screens.capture.CaptureActions
import com.wildlife.feasibility.ui.screens.capture.CaptureProblem
import com.wildlife.feasibility.ui.screens.capture.CaptureScreen
import com.wildlife.feasibility.ui.screens.capture.CaptureUiState
import com.wildlife.feasibility.ui.screens.capture.SharedPhotoUi
import kotlinx.coroutines.Dispatchers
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

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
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
            },
            onShare = ::share,
            onLink = { startActivity(Intent(this, AccountLinkActivity::class.java)) },
            onInstall = { openWeb(INaturalistApp.STORE_URL) },
            onWebsite = { if (openWeb(INaturalistApp.WEB_UPLOAD_URL)) markShared() },
            onCloseNotInstalled = { state = state.copy(notInstalled = false) },
        )
        setContent { CaptureScreen(state, actions) }
    }

    override fun onResume() {
        super.onResume()
        // Back from iNaturalist: the main screen takes over and looks for the observation.
        if (shared) finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_PHOTOS, ArrayList(state.photos.map(SharedPhotoUi::uri)))
        outState.putBoolean(KEY_SHARED, shared)
    }

    private fun choosePhotos() = try {
        picker.launch(arrayOf("image/*"))
    } catch (_: ActivityNotFoundException) {
        state = state.copy(problem = CaptureProblem.NO_PICKER)
    }

    private fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        state = state.copy(opening = true, problem = null)
        lifecycleScope.launch {
            val details = withContext(Dispatchers.IO) {
                uris.map { it to PhotoDetails.read(contentResolver, it) }
            }
            val readable = details.mapNotNull { (uri, photo) ->
                photo?.let { SharedPhotoUi(uri.toString(), it.takenAt, it.hasLocation) }
            }
            state = state.copy(
                photos = (state.photos + readable).distinctBy(SharedPhotoUi::uri),
                opening = false,
                problem = CaptureProblem.NOT_OPENED.takeIf { readable.size < uris.size },
            )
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
    }
}
