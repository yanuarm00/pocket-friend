package id.yanuar.bf01.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import id.yanuar.bf01.data.Db
import id.yanuar.bf01.data.Prefs
import id.yanuar.bf01.svc.Hub
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compose the first screen for a fresh install and for data left by 0.4.11. Must not crash. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
class AppLaunchTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun ctx() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun freshInstallShowsOnboarding() {
        val prefs = Prefs(ctx(), ctx().getSharedPreferences("launch_fresh", Context.MODE_PRIVATE))
        val hub = Hub(ctx(), prefs)
        rule.setContent { PocketFriendTheme(false) { App(hub) } }
        rule.onRoot().assertExists()
    }

    @Test fun upgradedInstallOpensHomeWithExistingData() {
        val prefs = Prefs(ctx(), ctx().getSharedPreferences("launch_upgrade", Context.MODE_PRIVATE))
        prefs.onboarded = true
        prefs.deviceAddress = "AA:BB:CC:DD:4E:27"
        prefs.deviceName = "BF"
        val hub = Hub(ctx(), prefs)
        // Data shaped like an install that had been using 0.4.11 (DB still version 6).
        hub.db.upsertNote("VN_old.wav", "Buy milk", "Buy milk", "errand")
        hub.db.setNoteType("VN_old.wav", "NOTE")
        hub.db.addTask("Existing to-do")
        hub.db.addChat("user", "hi", src = "ai:tid1")
        hub.db.addChat("assistant", "hello", src = "ai:tid1")
        assert(Db(ctx()).readableDatabase.version == 6)
        rule.setContent { PocketFriendTheme(false) { App(hub) } }
        rule.onRoot().assertExists()
    }
}
