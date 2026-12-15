package com.ahil.apphub.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object CatalogCache {

    private const val PREFS_NAME = "astra_catalog_cache"
    private const val KEY_CATALOG_JSON = "catalog.json"

    fun save(context: Context, apps: List<CatalogApp>) {
        val array = JSONArray()
        for (app in apps) {
            val obj = JSONObject().apply {
                put("packageName", app.packageName)
                put("name", app.name)
                put("tagline", app.tagline)
                put("versionCode", app.versionCode)
                put("versionName", app.versionName)
                put("apkUrl", app.apkUrl)
                if (app.iconUrl != null) put("iconUrl", app.iconUrl)
                put("repo", app.repo)
            }
            array.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CATALOG_JSON, array.toString())
            .apply()
    }

    fun load(context: Context): List<CatalogApp> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CATALOG_JSON, null)
            ?.takeIf { it.isNotBlank() }
            ?: return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val packageName = obj.optString("packageName")
                    val apkUrl = obj.optString("apkUrl")
                    if (packageName.isBlank() || apkUrl.isBlank()) continue
                    add(
                        CatalogApp(
                            packageName = packageName,
                            name = obj.optString("name").ifBlank { packageName },
                            tagline = obj.optString("tagline"),
                            versionCode = obj.optLong("versionCode", 1L),
                            versionName = obj.optString("versionName", "1.0"),
                            apkUrl = apkUrl,
                            iconUrl = obj.optString("iconUrl").takeIf { it.isNotBlank() },
                            repo = obj.optString("repo"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
