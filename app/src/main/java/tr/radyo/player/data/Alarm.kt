package tr.radyo.player.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import tr.radyo.core.RadioStation
import tr.radyo.core.StationCodec
import tr.radyo.player.MainActivity
import tr.radyo.player.PlaybackService
import java.util.Calendar

/** One daily alarm that wakes the listener with a radio. Kept on the phone; Android's alarm clock does the waking. */
object Alarm {
    private const val FILE = "alarm"

    data class Setting(val enabled: Boolean, val hour: Int, val minute: Int, val station: RadioStation?)

    fun get(ctx: Context): Setting {
        val p = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return Setting(p.getBoolean("on", false), p.getInt("hour", 7), p.getInt("minute", 0), p.getString("station", null)?.let { StationCodec.decode(it) })
    }

    fun set(ctx: Context, s: Setting) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("on", s.enabled).putInt("hour", s.hour).putInt("minute", s.minute)
            .putString("station", s.station?.let { StationCodec.encode(it) }).apply()
        schedule(ctx)
    }

    private fun fire(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 1, Intent(ctx, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Sets (or cancels) the next ring. */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val s = get(ctx)
        if (!s.enabled || s.station == null) { am.cancel(fire(ctx)); return }
        val t = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, s.hour); set(Calendar.MINUTE, s.minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 1000) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val show = PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        runCatching { am.setAlarmClock(AlarmManager.AlarmClockInfo(t, show), fire(ctx)) }
    }
}

/** Rings: starts the radio in the playback service, then sets tomorrow's alarm. Also sets the alarm again after a reboot. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION) {
            val s = Alarm.get(context)
            if (s.enabled && s.station != null) {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_ALARM)
                        .putExtra(PlaybackService.KEY_STATION, StationCodec.encode(s.station)),
                )
            }
        }
        Alarm.schedule(context)
    }

    companion object { const val ACTION = "tr.radyo.player.ALARM" }
}
