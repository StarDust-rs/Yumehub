package moe.yumeyuka.yumehub

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import java.io.File

/**
 * Keeps the stack trace of the last crash on the device and offers it for copying at the next
 * launch, so a crash can be reported without adb. Nothing is uploaded.
 */
object CrashReport {
    private const val FileName = "last-crash.txt"

    fun install(context: Context) {
        val file = File(context.filesDir, FileName)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                file.writeText(
                    "Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                        "Thread ${thread.name}\n" +
                        error.stackTraceToString().take(20_000),
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun showIfPresent(activity: Activity) {
        val file = File(activity.filesDir, FileName)
        val report = runCatching { file.takeIf(File::exists)?.readText() }.getOrNull() ?: return
        file.delete()
        AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Yumehub crashed last time")
            .setMessage(report)
            .setPositiveButton("Copy") { _, _ ->
                activity
                    .getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("Yumehub crash", report))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
