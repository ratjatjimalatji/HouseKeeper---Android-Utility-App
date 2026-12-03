package de.yanneckreiss.mlkittutorial.notifications.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertTarget
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertType
import de.yanneckreiss.mlkittutorial.notifications.domain.HkAlert
import de.yanneckreiss.mlkittutorial.notifications.domain.NotificationSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The notification log and settings, kept on this phone as JSON in SharedPreferences (like the
 * gas cylinders). Interim: the spec moves reminders to the server, which will own both later.
 * Unknown enum names in stored JSON are dropped, so renames never crash a load.
 */
@Singleton
class AlertStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _alerts = MutableStateFlow(loadAlerts())
    /** Newest first. */
    val alerts: StateFlow<List<HkAlert>> = _alerts.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<NotificationSettings> = _settings.asStateFlow()

    /** Logs alerts whose id isn't in the log yet; returns the ones that were new. */
    @Synchronized
    fun add(new: List<HkAlert>): List<HkAlert> {
        val known = _alerts.value.map { it.id }.toSet()
        val fresh = new.filter { it.id !in known }.distinctBy { it.id }
        if (fresh.isNotEmpty()) save((fresh + _alerts.value).sortedByDescending { it.createdAtMillis }.take(MAX_ALERTS))
        return fresh
    }

    @Synchronized
    fun markAllRead() {
        if (_alerts.value.any { !it.read }) save(_alerts.value.map { it.copy(read = true) })
    }

    @Synchronized
    fun markPosted(ids: Collection<String>) {
        if (ids.isNotEmpty()) save(_alerts.value.map { if (it.id in ids) it.copy(posted = true) else it })
    }

    fun setEnabled(type: AlertType, on: Boolean) =
        saveSettings(_settings.value.copy(enabled = _settings.value.enabled + (type to on)))

    fun setQuietHours(start: Int, end: Int) = saveSettings(_settings.value.copy(quietStart = start, quietEnd = end))

    private fun save(list: List<HkAlert>) {
        _alerts.value = list
        prefs.edit().putString(KEY_ALERTS, gson.toJson(list.map(AlertDto::from))).apply()
    }

    private fun saveSettings(s: NotificationSettings) {
        _settings.value = s
        prefs.edit().putString(KEY_SETTINGS, gson.toJson(SettingsDto.from(s))).apply()
    }

    private fun loadAlerts(): List<HkAlert> = runCatching {
        val json = prefs.getString(KEY_ALERTS, null) ?: return emptyList()
        gson.fromJson<List<AlertDto>>(json, object : TypeToken<List<AlertDto>>() {}.type).mapNotNull { it.toAlert() }
    }.getOrDefault(emptyList())

    private fun loadSettings(): NotificationSettings = runCatching {
        prefs.getString(KEY_SETTINGS, null)?.let { gson.fromJson(it, SettingsDto::class.java).toSettings() }
    }.getOrNull() ?: NotificationSettings()

    private data class AlertDto(
        val id: String?, val type: String?, val title: String?, val body: String?, val target: String?,
        val createdAtMillis: Long?, val read: Boolean?, val posted: Boolean?,
    ) {
        fun toAlert(): HkAlert? {
            val t = AlertType.entries.firstOrNull { it.name == type } ?: return null
            val dest = AlertTarget.entries.firstOrNull { it.name == target } ?: return null
            return HkAlert(id ?: return null, t, title.orEmpty(), body.orEmpty(), dest, createdAtMillis ?: 0L, read == true, posted == true)
        }

        companion object {
            fun from(a: HkAlert) = AlertDto(a.id, a.type.name, a.title, a.body, a.target.name, a.createdAtMillis, a.read, a.posted)
        }
    }

    private data class SettingsDto(val enabled: Map<String, Boolean>?, val quietStart: Int?, val quietEnd: Int?) {
        fun toSettings(): NotificationSettings {
            val d = NotificationSettings()
            val on = AlertType.entries.associateWith { enabled?.get(it.name) ?: it.defaultOn }
            return NotificationSettings(on, quietStart ?: d.quietStart, quietEnd ?: d.quietEnd)
        }

        companion object {
            fun from(s: NotificationSettings) = SettingsDto(s.enabled.mapKeys { it.key.name }, s.quietStart, s.quietEnd)
        }
    }

    private companion object {
        const val KEY_ALERTS = "alerts_v1"
        const val KEY_SETTINGS = "settings_v1"
        const val MAX_ALERTS = 100
    }
}
