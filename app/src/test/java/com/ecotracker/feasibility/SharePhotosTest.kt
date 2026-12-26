package com.wildlife.feasibility

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ComponentName
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class SharePhotosTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `reads the date and location inside a photo`() {
        val file = photo("full.jpg") {
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:05:12 09:30:15")
            setLatLong(41.5, 2.25)
        }

        val details = PhotoDetails.read(context.contentResolver, Uri.fromFile(file))

        assertEquals(PhotoDetails(LocalDateTime.of(2026, 5, 12, 9, 30, 15), hasLocation = true), details)
    }

    @Test
    fun `says when a photo has no date or location, or cannot be opened`() {
        val resolver = context.contentResolver

        assertEquals(PhotoDetails(null, false), PhotoDetails.read(resolver, Uri.fromFile(photo("bare.jpg"))))
        assertNull(PhotoDetails.read(resolver, Uri.fromFile(File(context.cacheDir, "missing.jpg"))))
    }

    @Test
    fun `shares the original photos with whichever official app is installed`() {
        val photos = listOf(Uri.parse("content://photos/1"), Uri.parse("content://photos/2"))
        assertNull(INaturalistApp.shareIntent(context, photos))

        install("org.inaturalist.iNaturalistMobile")
        val several = INaturalistApp.shareIntent(context, photos)!!
        assertEquals("org.inaturalist.iNaturalistMobile", several.`package`)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, several.action)
        @Suppress("DEPRECATION")
        assertEquals(photos, several.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(photos, List(several.clipData!!.itemCount) { several.clipData!!.getItemAt(it).uri })
        assertTrue(several.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)

        assertEquals(Intent.ACTION_SEND, INaturalistApp.shareIntent(context, photos.take(1))!!.action)
    }

    @Test
    fun `waits for the new observation only for a while`() {
        val store = ShareStore(context)
        assertFalse(store.isWaiting(100, nowMs = 1_000))
        store.save(nowMs = 1_000)
        assertTrue(store.isWaiting(100, nowMs = 1_050))
        assertFalse(store.isWaiting(100, nowMs = 1_100))
        store.clear()
        assertFalse(store.isWaiting(100, nowMs = 1_050))
    }

    @Test
    fun `can read only the photo that is on its way`() {
        val store = ShareStore(context)
        val readable = { context.contentResolver.persistedUriPermissions.map { it.uri } }
        val (first, second) = List(2) { Uri.parse("content://photos/$it") }

        store.save(first)
        store.save(first)
        assertEquals(first, store.photo)
        assertEquals(listOf(first), readable())
        store.save(second)
        assertEquals(second, store.photo)
        assertEquals(listOf(second), readable())
        store.clear()
        assertNull(store.photo)
        assertEquals(emptyList<Uri>(), readable())
    }

    @Test
    fun `picks, shares and closes when the user comes back`() {
        install("org.inaturalist.android")
        val uri = Uri.fromFile(photo("robin.jpg"))
        val controller = Robolectric.buildActivity(CaptureActivity::class.java).setup()
        val activity = controller.get()
        assertNull("the page explains first", shadowOf(activity).nextStartedActivityForResult)
        activity.press("choosePhotos")
        val picker = shadowOf(activity).nextStartedActivityForResult
        assertEquals(
            "the photo picker would remove the location",
            Intent.ACTION_OPEN_DOCUMENT, picker.intent.action,
        )
        assertEquals("image/*", picker.intent.type)

        shadowOf(activity).receiveResult(picker.intent, Activity.RESULT_OK, Intent().setData(uri))
        waitUntil { activity.photoCount() == 1 }
        activity.press("share")

        val shared = shadowOf(activity).nextStartedActivity
        assertNotNull(shared)
        assertEquals("org.inaturalist.android", shared.`package`)
        assertTrue(ShareStore(context).isWaiting(ShareStore.WATCH_MS))
        assertEquals(uri, ShareStore(context).photo)
        assertFalse(activity.isFinishing)
        controller.pause().resume()
        assertTrue(activity.isFinishing)
    }

    /** The state and actions are private to the activity; the screen itself is tested as an image. */
    private fun CaptureActivity.photoCount(): Int {
        val state = CaptureActivity::class.java.getDeclaredMethod("getState").apply { isAccessible = true }
        return (state.invoke(this) as com.wildlife.feasibility.ui.screens.capture.CaptureUiState).photos.size
    }

    private fun CaptureActivity.press(action: String) {
        CaptureActivity::class.java.getDeclaredMethod(action).apply { isAccessible = true }.invoke(this)
    }

    private fun waitUntil(condition: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("Timed out")
    }

    private fun install(packageName: String) {
        val launcher = ComponentName(packageName, "$packageName.Main")
        with(shadowOf(context.packageManager)) {
            addActivityIfNotPresent(launcher)
            addIntentFilterForActivity(
                launcher,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
            )
        }
    }

    private fun photo(name: String, edit: ExifInterface.() -> Unit = {}): File {
        val file = File(context.cacheDir, name)
        file.outputStream().use {
            Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        ExifInterface(file).apply(edit).saveAttributes()
        return file
    }
}
