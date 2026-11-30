package id.yanuar.bf01.svc

import android.Manifest
import android.app.Application
import android.app.ForegroundServiceStartNotAllowedException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * After v0.4.15, the app opened if no permissions were granted and closed once they were.
 * Starting the connectedDevice FGS from the permission callback (or without both BLE
 * perms) can throw on Android 14+; start() must never crash the process.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BfServiceStartTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext<Application>()
    private val ctx: Context get() = app

    private fun grant(vararg perms: String) {
        Shadows.shadowOf(app).grantPermissions(*perms)
    }

    @Test fun noPermissionsMeansCannotStart() {
        assertFalse(BfService.hasBleRuntimePermission(ctx))
        BfService.start(ctx) // must not throw
    }

    @Test fun connectWithoutScanIsNotEnough() {
        grant(Manifest.permission.BLUETOOTH_CONNECT)
        assertFalse(BfService.hasBleRuntimePermission(ctx))
        BfService.start(ctx)
    }

    @Test fun scanWithoutConnectIsNotEnough() {
        grant(Manifest.permission.BLUETOOTH_SCAN)
        assertFalse(BfService.hasBleRuntimePermission(ctx))
        BfService.start(ctx)
    }

    @Test fun locationAndNotificationsAloneAreNotEnough() {
        grant(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.READ_CALENDAR)
        assertFalse(BfService.hasBleRuntimePermission(ctx))
        BfService.start(ctx)
    }

    @Test fun bothBlePermissionsAllowStartAndDoNotCrash() {
        grant(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        assertTrue(BfService.hasBleRuntimePermission(ctx))
        BfService.start(ctx) // must not throw
    }

    @Test fun allRuntimePermissionsTogetherDoNotCrash() {
        grant(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.NEARBY_WIFI_DEVICES,
        )
        assertTrue(BfService.hasBleRuntimePermission(ctx))
        BfService.start(ctx)
    }

    @Test fun startSwallowsSecurityException() {
        grant(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        BfService.start(ThrowingContext(ctx, SecurityException("connectedDevice not allowed")))
    }

    @Test fun startSwallowsForegroundServiceStartNotAllowed() {
        grant(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        BfService.start(ThrowingContext(ctx, ForegroundServiceStartNotAllowedException("started from background")))
    }


    @Test fun startIsNoOpWhenNotOnboardedEvenWithBlePerms() {
        grant(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        assertTrue(BfService.hasBleRuntimePermission(ctx))
        // Must not attempt FGS during onboarding (Nearby devices grant used to start it immediately).
        BfService.start(ThrowingContext(ctx, SecurityException("should never be called")), onboarded = false)
        BfService.start(ctx, onboarded = false)
    }


    private class ThrowingContext(base: Context, private val ex: RuntimeException) : ContextWrapper(base) {
        override fun startForegroundService(service: Intent): ComponentName? = throw ex
        override fun startService(service: Intent): ComponentName? = throw ex
        override fun checkPermission(permission: String, pid: Int, uid: Int) = baseContext.checkPermission(permission, pid, uid)
        override fun checkSelfPermission(permission: String) = baseContext.checkSelfPermission(permission)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class BfServiceStartPreSTest {
    @Test fun preAndroid12UsesLocationPermission() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertFalse(BfService.hasBleRuntimePermission(app))
        BfService.start(app)
        Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION)
        assertTrue(BfService.hasBleRuntimePermission(app))
        BfService.start(app)
    }
}
