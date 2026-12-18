package com.redmibandpro.apple

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat

/** Phone-side alarm requested by the band's supported "Find phone" action. */
object FindPhoneAlert {
    private const val CHANNEL_ID = "find_phone"
    private const val NOTIFICATION_ID = 9102
    private const val MAX_RING_MS = 60_000L
    private val main = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var activeContext: Context? = null
    private var stopBandRequest: (() -> Unit)? = null
    private val timeout = Runnable {
        val context = activeContext
        stopInternal(sendStopToBand = true)
        context?.let { runCatching { (it.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID) } }
    }

    fun start(context: Context, onStopRequested: () -> Unit) {
        main.post {
            stopInternal(sendStopToBand = false)
            stopBandRequest = onStopRequested
            val appContext = context.applicationContext
            activeContext = appContext
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ringtone = uri?.let { RingtoneManager.getRingtone(appContext, it) }
                ringtone?.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) ringtone?.isLooping = true
                ringtone?.play()
            }
            runCatching {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 350), 0))
            }
            showNotification(appContext)
            main.removeCallbacks(timeout)
            main.postDelayed(timeout, MAX_RING_MS)
        }
    }

    fun stop(context: Context, sendStopToBand: Boolean = false) {
        main.post {
            stopInternal(sendStopToBand)
            runCatching {
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
            }
        }
    }

    private fun stopInternal(sendStopToBand: Boolean) {
        main.removeCallbacks(timeout)
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        val callback = stopBandRequest
        stopBandRequest = null
        activeContext = null
        if (sendStopToBand) callback?.invoke()
    }

    private fun showNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Find phone alert", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Shown while the band is ringing this phone"
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        }
        val stopIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            Intent(context, FindPhoneReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Find your phone")
            .setContentText("Your band is trying to locate this phone")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Found it", stopIntent)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }
}

class FindPhoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        FindPhoneAlert.stop(context, sendStopToBand = true)
    }
}
