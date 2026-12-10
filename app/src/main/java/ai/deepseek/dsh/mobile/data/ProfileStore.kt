package ai.deepseek.dsh.mobile.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists the list of provider profiles plus which one is currently active.
 *
 * Keys live in the app's private SharedPreferences, so no other app can read them.
 */
class ProfileStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("dsh.api", Context.MODE_PRIVATE)

    fun load(): List<ApiProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val provider = runCatching {
                        ApiProvider.valueOf(o.optString("provider"))
                    }.getOrDefault(ApiProvider.GEMINI)
                    add(
                        ApiProfile(
                            id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            provider = provider,
                            baseUrl = o.optString("baseUrl", provider.defaultBaseUrl),
                            apiKey = o.optString("apiKey"),
                            model = o.optString("model", provider.defaultModel),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(profiles: List<ApiProfile>) {
        val array = JSONArray()
        profiles.forEach { p ->
            array.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("provider", p.provider.name)
                    put("baseUrl", p.baseUrl)
                    put("apiKey", p.apiKey)
                    put("model", p.model)
                },
            )
        }
        prefs.edit().putString(KEY_PROFILES, array.toString()).apply()
    }

    fun selectedId(): String? = prefs.getString(KEY_SELECTED, null)

    fun setSelected(id: String?) {
        prefs.edit().apply {
            if (id == null) remove(KEY_SELECTED) else putString(KEY_SELECTED, id)
        }.apply()
    }

    private companion object {
        const val KEY_PROFILES = "dsh.api.profiles"
        const val KEY_SELECTED = "dsh.api.selected"
    }
}
