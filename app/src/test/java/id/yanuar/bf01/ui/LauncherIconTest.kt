package id.yanuar.bf01.ui

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.test.core.app.ApplicationProvider
import id.yanuar.bf01.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Android 12+ draws the launcher adaptive icon as the splash screen the moment the app is opened.
 * A missing foreground or monochrome at the phone's density closes the app immediately.
 */
@RunWith(RobolectricTestRunner::class)
class LauncherIconTest {

    private fun ctx(): Context = ApplicationProvider.getApplicationContext()

    private fun assertAdaptive(d: Drawable?) {
        assertNotNull("launcher icon missing", d)
        assertTrue("expected AdaptiveIconDrawable, got ${d!!.javaClass.name}", d is AdaptiveIconDrawable)
        val a = d as AdaptiveIconDrawable
        assertNotNull("adaptive icon background is null", a.background)
        assertNotNull("adaptive icon foreground is null", a.foreground)
        assertNotNull("adaptive icon monochrome is null", a.monochrome)
    }

    private fun assertLayers() {
        assertNotNull(ctx().getDrawable(R.drawable.ic_launcher_foreground))
        assertNotNull(ctx().getDrawable(R.drawable.ic_launcher_monochrome))
        assertAdaptive(ctx().getDrawable(R.mipmap.ic_launcher))
        assertAdaptive(ctx().getDrawable(R.mipmap.ic_launcher_round))
    }

    @Test @Config(sdk = [35], qualifiers = "mdpi")
    fun loadsAtMdpi() = assertLayers()

    @Test @Config(sdk = [35], qualifiers = "hdpi")
    fun loadsAtHdpi() = assertLayers()

    @Test @Config(sdk = [35], qualifiers = "xhdpi")
    fun loadsAtXhdpi() = assertLayers()

    @Test @Config(sdk = [35], qualifiers = "xxhdpi")
    fun loadsAtXxhdpi() = assertLayers()

    @Test @Config(sdk = [35], qualifiers = "xxxhdpi")
    fun loadsAtXxxhdpi() = assertLayers()

    /** Samsung Galaxy A36 is about 385–420 dpi (xxhdpi bucket). */
    @Test @Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
    fun loadsAtA36Density() = assertLayers()

    /** Release optimization turned the 0.4.13 monochrome PNG into an indexed+tRNS bitmap. That must not come back. */
    @Test @Config(sdk = [35], qualifiers = "xxhdpi")
    fun monochromeIsVector() {
        val d = ctx().getDrawable(R.drawable.ic_launcher_monochrome)
        assertNotNull(d)
        val name = d!!.javaClass.name
        assertTrue("monochrome must be a vector, was $name", name.contains("VectorDrawable"))
    }
}
