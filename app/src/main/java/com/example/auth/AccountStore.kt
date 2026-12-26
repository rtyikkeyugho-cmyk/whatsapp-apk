package com.example.auth

import android.content.Context
import com.google.firebase.auth.FirebaseUser
import org.json.JSONArray
import org.json.JSONObject

data class SavedAccount(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String,
    val lastUsedMillis: Long
)

/**
 * Lightweight local store for previously signed-in Google account metadata
 * (display name, email, photo URL — never tokens or passwords) and local
 * Settings preferences.
 */
object AccountStore {
    private const val PREFS_NAME = "whatsapp_local_prefs"
    private const val KEY_ACCOUNTS = "saved_google_accounts"
    private const val KEY_NOTIFICATIONS = "pref_notifications_enabled"
    private const val KEY_AUTO_DOWNLOAD = "pref_media_auto_download"

    fun rememberAccount(context: Context, user: FirebaseUser) {
        val current = getSavedAccounts(context).filterNot { it.uid == user.uid }
        val updated = listOf(
            SavedAccount(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: "WhatsApp User",
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString().orEmpty(),
                lastUsedMillis = System.currentTimeMillis()
            )
        ) + current
        saveAccountsList(context, updated.take(10))
    }

    fun getSavedAccounts(context: Context): List<SavedAccount> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uid = obj.optString("uid")
                    if (uid.isBlank()) continue
                    add(
                        SavedAccount(
                            uid = uid,
                            displayName = obj.optString("displayName", "WhatsApp User"),
                            email = obj.optString("email", ""),
                            photoUrl = obj.optString("photoUrl", ""),
                            lastUsedMillis = obj.optLong("lastUsedMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.lastUsedMillis }
        }.getOrDefault(emptyList())
    }

    fun removeAccount(context: Context, uid: String) {
        val filtered = getSavedAccounts(context).filterNot { it.uid == uid }
        saveAccountsList(context, filtered)
    }

    private fun saveAccountsList(context: Context, accounts: List<SavedAccount>) {
        val array = JSONArray()
        accounts.forEach { acc ->
            array.put(
                JSONObject().apply {
                    put("uid", acc.uid)
                    put("displayName", acc.displayName)
                    put("email", acc.email)
                    put("photoUrl", acc.photoUrl)
                    put("lastUsedMillis", acc.lastUsedMillis)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCOUNTS, array.toString())
            .apply()
    }

    fun getNotificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIFICATIONS, true)

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIFICATIONS, enabled)
            .apply()
    }

    fun getAutoDownloadEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_DOWNLOAD, true)

    fun setAutoDownloadEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_DOWNLOAD, enabled)
            .apply()
    }
}
