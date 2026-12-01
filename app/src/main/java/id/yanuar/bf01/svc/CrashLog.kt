package id.yanuar.bf01.svc

import android.content.Context
import android.util.Log
import id.yanuar.bf01.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Writes the last uncaught crash to filesDir/last_crash.txt so it can be shown on the next launch. */
object CrashLog {
    const val FILE = "last_crash.txt"
    const val SHOWN = "last_crash_shown.txt"
    private const val TAG = "CrashLog"
    @Volatile private var installed = false

    fun file(ctx: Context): File = File(ctx.applicationContext.filesDir, FILE)

    fun install(ctx: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val app = ctx.applicationContext
            val prev = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { t, e ->
                write(app, e, t)
                prev?.uncaughtException(t, e)
            }
            installed = true
        }
    }

    fun write(ctx: Context, e: Throwable, thread: Thread? = null) {
        runCatching {
            val sw = StringWriter()
            PrintWriter(sw).use { out ->
                val when_ = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
                out.println("Pocket Friend ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})  $when_")
                out.println("Thread: ${thread?.name ?: Thread.currentThread().name}")
                e.printStackTrace(out)
            }
            file(ctx).writeText(sw.toString())
        }.onFailure { Log.e(TAG, "could not write crash log", it) }
    }

    fun read(ctx: Context): String? = runCatching {
        val f = file(ctx)
        if (f.isFile) f.readText().trim().ifEmpty { null } else null
    }.getOrNull()

    fun shownFile(ctx: Context): File = File(ctx.applicationContext.filesDir, SHOWN)

    fun clear(ctx: Context) { runCatching { file(ctx).delete(); shownFile(ctx).delete() } }

    /** After the next-launch dialog is dismissed, keep the text so Error report can still include it. */
    fun archive(ctx: Context) {
        runCatching {
            val src = file(ctx)
            if (!src.isFile) return
            val text = src.readText()
            shownFile(ctx).writeText(text)
            src.delete()
        }
    }

    /** Fresh last_crash.txt, or the copy kept after the launch dialog. */
    fun reportText(ctx: Context): String? = read(ctx) ?: runCatching {
        val f = shownFile(ctx)
        if (f.isFile) f.readText().trim().ifEmpty { null } else null
    }.getOrNull()
}
