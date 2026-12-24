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
import com.wildlife.feasibility.ui.screens.capture.CaptureScreen
import com.wildlife.feasibility.ui.screens.capture.CaptureUiState
import com.wildlife.feasibility.ui.screens.capture.SharedPhotoUi
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Choose photos of one sighting and hand them to iNaturalist. Nothing is stored here. */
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.rgb(8, 11, 9)),
        )
        if (savedInstanceState == null) {
            choosePhotos()
        } else {
            shared = savedInstanceState.getBoolean(KEY_SHARED)
            addPhotos(savedInstanceState.getStringArrayList(KEY_PHOTOS).orEmpty().map(Uri::parse))
        }
        lifecycleScope.launch {
            WildlifeRepository.get(this@CaptureActivity).account.collect {
                state = state.copy(accountLinked = it != null)
            }
        }
        setContent {
            WildlifeTheme {
                CaptureScreen(
                    state = state,
                    onBack = ::finish,
                    onChoosePhotos = ::choosePhotos,
                    onRemovePhoto = { uri ->
                        state = state.copy(photos = state.photos.filterNot { it.uri == uri })
                    },
                    onShare = ::share,
                    onLinkAccount = { startActivity(Intent(this, AccountLinkActivity::class.java)) },
                    onInstallINaturalist = { openWeb(INaturalistApp.STORE_URL) },
                    onUseWebsite = {
                        if (openWeb(INaturalistApp.WEB_UPLOAD_URL)) markShared()
                    },
                    onDismissNotInstalled = { state = state.copy(notInstalled = false) },
                )
            }
        }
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
        state = state.copy(message = "This phone has no app for choosing photos.")
    }

    private fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        lifecycleScope.launch {
            val details = withContext(Dispatchers.IO) {
                uris.map { it to PhotoDetails.read(contentResolver, it) }
            }
            val readable = details.mapNotNull { (uri, photo) ->
                photo?.let { SharedPhotoUi(uri.toString(), it.takenAt, it.hasLocation) }
            }
            state = state.copy(
                photos = (state.photos + readable).distinctBy(SharedPhotoUi::uri),
                message = "Some photos could not be opened.".takeIf { readable.size < uris.size },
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
            state = state.copy(
                photos = emptyList(),
                message = "Android no longer lets Wildlife read these photos. Choose them again.",
            )
        }
    }

    private fun markShared() {
        shared = true
        ShareStore(this).save()
    }

    private fun openWeb(url: String): Boolean {
        state = state.copy(notInstalled = false)
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            true
        } catch (_: ActivityNotFoundException) {
            state = state.copy(message = "This phone has no web browser.")
            false
        }
    }

    private companion object {
        const val KEY_PHOTOS = "photos"
        const val KEY_SHARED = "shared"
    }
}
