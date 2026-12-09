package ai.deepseek.dsh.mobile.data

import android.content.Context

/** Native replacement for `localStorage['dsh.mobile.host']`. */
class HostStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("dsh.mobile", Context.MODE_PRIVATE)

    fun read(): String? = runCatching { prefs.getString(KEY, null) }.getOrNull()

    fun write(value: String) {
        runCatching { prefs.edit().putString(KEY, value).apply() }
    }

    fun clear() {
        runCatching { prefs.edit().remove(KEY).apply() }
    }

    private companion object {
        const val KEY = "dsh.mobile.host"
    }
}
