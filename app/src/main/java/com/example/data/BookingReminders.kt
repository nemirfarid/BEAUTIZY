package com.example.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/**
 * Reminders of the customer's confirmed appointments: the evening before (19 h) and 2 hours before.
 *
 * Everything stays on the phone: the alarms are set by Android itself (AlarmManager), from the list
 * of bookings the app already reads on the BEAUTIZY server. No push service, nothing sent abroad.
 * The list is checked again each time the customer's bookings are read: a cancelled or declined
 * appointment loses its reminders, a newly confirmed one gets them. After a restart of the phone,
 * [BookingReminderReceiver] sets the saved reminders again.
 */
object BookingReminders {
    const val CHANNEL_ID = "rendez_vous"
    const val ACTION_REMIND = "com.example.data.ACTION_BOOKING_REMINDER"
    const val EVE_HOUR = 19
    const val SOON_HOURS = 2

    private const val PREFS = "beautizy_booking_reminders"
    private const val KEY = "reminders"
    private const val EXTRA = "reminder"

    /** Appointments are given in Algeria's time, whatever the phone's setting. */
    val ALGERIA: TimeZone = TimeZone.getTimeZone("Africa/Algiers")

    enum class Kind { EVE, SOON }

    data class Reminder(
        val bookingId: String,
        val kind: Kind,
        val atMillis: Long,
        val salonName: String,
        val serviceName: String,
        val day: String,
        val time: String,
        /** "fr", "ar" or "en": the language of the app when the reminder was set. */
        val langCode: String
    )

    private val DAY = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val TIME = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    /** Start of the appointment in milliseconds, or null when the day or the time cannot be read. */
    fun startMillis(day: String, time: String): Long? {
        val d = DAY.matchEntire(day) ?: return null
        val t = TIME.matchEntire(time) ?: return null
        return Calendar.getInstance(ALGERIA).apply {
            clear()
            set(d.groupValues[1].toInt(), d.groupValues[2].toInt() - 1, d.groupValues[3].toInt(),
                t.groupValues[1].toInt(), t.groupValues[2].toInt(), 0)
        }.timeInMillis
    }

    /** The reminders still to come for one booking: only a confirmed appointment has some. */
    fun remindersFor(booking: ServerBooking, langCode: String, nowMillis: Long): List<Reminder> {
        if (booking.status != RequestStatus.CONFIRMED) return emptyList()
        val start = startMillis(booking.day, booking.time) ?: return emptyList()
        if (start <= nowMillis) return emptyList()
        val soon = start - SOON_HOURS * 3_600_000L
        val eve = Calendar.getInstance(ALGERIA).apply {
            timeInMillis = start
            add(Calendar.DAY_OF_MONTH, -1)
            set(Calendar.HOUR_OF_DAY, EVE_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        fun reminder(kind: Kind, at: Long) = Reminder(
            booking.id, kind, at, booking.salonName, booking.serviceName, booking.day, booking.time, langCode
        )
        return buildList {
            // No evening reminder once that evening has passed (a booking made the same day):
            // the "2 hours before" one is then enough.
            if (eve > nowMillis && eve < soon) add(reminder(Kind.EVE, eve))
            if (soon > nowMillis) add(reminder(Kind.SOON, soon))
        }
    }

    /** Title and text of a reminder, in the language it was set in. */
    fun texts(r: Reminder): Pair<String, String> {
        val title = when (r.kind) {
            Kind.EVE -> when (r.langCode) {
                "ar" -> "موعدك غدًا على الساعة ${r.time}"
                "en" -> "Appointment tomorrow at ${r.time}"
                else -> "Rendez-vous demain à ${r.time}"
            }
            Kind.SOON -> when (r.langCode) {
                "ar" -> "موعدك بعد ساعتين، على الساعة ${r.time}"
                "en" -> "Appointment in 2 hours, at ${r.time}"
                else -> "Rendez-vous dans 2 h, à ${r.time}"
            }
        }
        val body = when (r.langCode) {
            "ar" -> "${r.serviceName} في ${r.salonName}. الدفع في الصالون نقدًا."
            "en" -> "${r.serviceName} at ${r.salonName}. Pay at the salon, in cash."
            else -> "${r.serviceName} chez ${r.salonName}. Paiement au salon, en espèces."
        }
        return title to body
    }

    // ---------- On the phone ----------

    /**
     * Sets the reminders of [bookings] that [customerId] sent, and removes those that no longer
     * apply (cancelled, declined, done or past).
     */
    fun sync(context: Context, bookings: List<ServerBooking>, customerId: String, langCode: String, nowMillis: Long = System.currentTimeMillis()) {
        val wanted = bookings
            .filter { it.customerId == customerId }
            .flatMap { remindersFor(it, langCode, nowMillis) }
        val wantedKeys = wanted.map { key(it) }.toSet()
        load(context).filter { key(it) !in wantedKeys }.forEach { cancel(context, it) }
        wanted.forEach { schedule(context, it) }
        save(context, wanted)
    }

    /** After a restart of the phone or an update of the app: sets the saved reminders again. */
    fun rescheduleSaved(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val still = load(context).filter { it.atMillis > nowMillis }
        still.forEach { schedule(context, it) }
        save(context, still)
    }

    /** Removes every reminder, for example when the customer signs out. */
    fun clear(context: Context) {
        load(context).forEach { cancel(context, it) }
        save(context, emptyList())
    }

    /** Shows the reminder carried by [intent], if the customer allowed notifications. */
    fun show(context: Context, intent: Intent) {
        val r = intent.getStringExtra(EXTRA)?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        createChannel(context, r.langCode)
        val (title, body) = texts(r)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val content = open?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply { content?.let { setContentIntent(it) } }
            .build()
        try {
            NotificationManagerCompat.from(context).notify(requestCode(r), notification)
        } catch (_: SecurityException) {
            // Notifications were turned off between the check and the call: nothing to show.
        }
    }

    private fun createChannel(context: Context, langCode: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val name = when (langCode) {
            "ar" -> "تذكير بالمواعيد"
            "en" -> "Appointment reminders"
            else -> "Rappels de rendez-vous"
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun key(r: Reminder) = r.bookingId + ":" + r.kind.name

    private fun requestCode(r: Reminder) = key(r).hashCode()

    private fun pending(context: Context, r: Reminder, flags: Int): PendingIntent? {
        val intent = Intent(context, BookingReminderReceiver::class.java)
            .setAction(ACTION_REMIND)
            .putExtra(EXTRA, toJson(r).toString())
        return PendingIntent.getBroadcast(context, requestCode(r), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun schedule(context: Context, r: Reminder) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, r, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        // Not to the second: Android may shift it a little to save the battery, which is fine here.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.atMillis, pi)
    }

    private fun cancel(context: Context, r: Reminder) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, r, PendingIntent.FLAG_NO_CREATE) ?: return
        alarms.cancel(pi)
        pi.cancel()
    }

    private fun toJson(r: Reminder): JSONObject = JSONObject()
        .put("bookingId", r.bookingId)
        .put("kind", r.kind.name)
        .put("atMillis", r.atMillis)
        .put("salonName", r.salonName)
        .put("serviceName", r.serviceName)
        .put("day", r.day)
        .put("time", r.time)
        .put("langCode", r.langCode)

    private fun fromJson(o: JSONObject): Reminder = Reminder(
        bookingId = o.getString("bookingId"),
        kind = Kind.valueOf(o.getString("kind")),
        atMillis = o.getLong("atMillis"),
        salonName = o.optString("salonName"),
        serviceName = o.optString("serviceName"),
        day = o.optString("day"),
        time = o.optString("time"),
        langCode = o.optString("langCode", "fr")
    )

    private fun load(context: Context): List<Reminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let { runCatching { fromJson(it) }.getOrNull() }
        }
    }

    private fun save(context: Context, reminders: List<Reminder>) {
        val array = JSONArray().apply { reminders.forEach { put(toJson(it)) } }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}

/** Shows a reminder when its alarm rings. Not exported: only this app's own alarms reach it. */
class BookingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == BookingReminders.ACTION_REMIND) BookingReminders.show(context, intent)
    }
}

/**
 * Sets the saved reminders again after a restart of the phone or an update of the app. Exported
 * for these two system broadcasts only, which other apps cannot send; it shows nothing itself.
 */
class BookingRebootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            BookingReminders.rescheduleSaved(context)
        }
    }
}
