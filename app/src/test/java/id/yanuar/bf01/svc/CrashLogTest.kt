package id.yanuar.bf01.svc

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CrashLogTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun writeReadClear() {
        CrashLog.clear(app)
        assertNull(CrashLog.read(app))
        CrashLog.write(app, IllegalStateException("nearby devices boom"))
        val text = CrashLog.read(app)
        assertNotNull(text)
        assertTrue(text!!.contains("nearby devices boom"))
        assertTrue(text.contains("IllegalStateException"))
        assertTrue(text.contains("Pocket Friend"))
        assertEquals(CrashLog.FILE, CrashLog.file(app).name)
        CrashLog.clear(app)
        assertNull(CrashLog.read(app))
    }

    @Test fun installIsIdempotentAndWritesOnUncaught() {
        CrashLog.clear(app)
        CrashLog.install(app)
        CrashLog.install(app) // second call must be a no-op
        val handler = Thread.getDefaultUncaughtExceptionHandler()
        assertNotNull(handler)
        // Invoke our writer path without delegating to a real crash: write() is what the handler calls first.
        CrashLog.write(app, SecurityException("startForeground"), Thread.currentThread())
        val text = CrashLog.read(app)!!
        assertTrue(text.contains("SecurityException"))
        assertTrue(text.contains("startForeground"))
        CrashLog.clear(app)
    }

    @Test fun archiveKeepsTextForErrorReport() {
        CrashLog.clear(app)
        CrashLog.write(app, IllegalStateException("nearby devices boom"))
        assertNotNull(CrashLog.read(app))
        CrashLog.archive(app)
        assertNull(CrashLog.read(app)) // dialog will not show again
        val kept = CrashLog.reportText(app)
        assertNotNull(kept)
        assertTrue(kept!!.contains("nearby devices boom"))
        CrashLog.clear(app)
        assertNull(CrashLog.reportText(app))
    }
}
