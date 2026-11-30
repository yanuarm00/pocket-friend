package id.yanuar.bf01

import android.app.Application
import id.yanuar.bf01.svc.CrashLog

class PfApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}
