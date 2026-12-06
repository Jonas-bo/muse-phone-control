package com.younes.muselink

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/** Executes one Muse command: ring / message / alarm / vibrate. */
object CommandExecutor {
    private const val TAG = "MuseLink"
    private var currentRingtone: Ringtone? = null

    fun execute(context: Context, action: String, text: String, time: String) {
        when (action) {
            "ring" -> ring(context)
            "message" -> showMessage(context, text)
            "alarm" -> scheduleAlarm(context, time, text)
            "vibrate" -> vibrate(context)
            "stop" -> stopRing()
            else -> Log.w(TAG, "unknown action: $action")
        }
    }

    fun ring(context: Context) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            // Raise the ring stream to max even if the phone is silent.
            audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_RING)
            audio.setStreamVolume(AudioManager.STREAM_RING, max, 0)
            stopRing()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            currentRingtone = ringtone
            ringtone.play()
            vibrate(context, longArrayOf(0, 800, 400, 800, 400, 800))
            NotificationHelper.showRingNotification(context)
            Log.i(TAG, "ringing")
        } catch (e: Exception) {
            Log.e(TAG, "ring failed: ${e.message}")
        }
    }

    fun stopRing() {
        try {
            currentRingtone?.stop()
        } catch (_: Exception) {
        }
        currentRingtone = null
    }

    fun showMessage(context: Context, text: String) {
        val display = text.ifEmpty { "رسالة من Muse" }
        NotificationHelper.showMessageNotification(context, display)
        val intent = Intent(context, MessageActivity::class.java).apply {
            putExtra("muse_message", display)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "cannot launch MessageActivity: ${e.message}")
        }
    }

    fun scheduleAlarm(context: Context, time: String, text: String) {
        // time format: "HH:mm" (today, or tomorrow if already past)
        try {
            val parts = time.split(":")
            if (parts.size != 2) {
                Log.w(TAG, "bad alarm time: $time")
                return
            }
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, parts[0].toInt())
                set(java.util.Calendar.MINUTE, parts[1].toInt())
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(java.util.Calendar.DAY_OF_YEAR, 1)
                }
            }
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("text", text.ifEmpty { "منبه من Muse" })
            }
            val pi = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
            NotificationHelper.showMessageNotification(
                context, "تم ضبط المنبه على $time"
            )
            Log.i(TAG, "alarm scheduled for $time")
        } catch (e: Exception) {
            Log.e(TAG, "alarm failed: ${e.message}")
        }
    }

    fun vibrate(context: Context) {
        vibrate(context, longArrayOf(0, 500, 200, 500, 200, 1000))
    }

    private fun vibrate(context: Context, pattern: LongArray) {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                v.vibrate(pattern, -1)
            }
        } catch (e: Exception) {
            Log.e(TAG, "vibrate failed: ${e.message}")
        }
    }
}
