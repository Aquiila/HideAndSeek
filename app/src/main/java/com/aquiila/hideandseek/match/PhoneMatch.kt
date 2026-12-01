package com.aquiila.hideandseek.match

import android.content.Context
import com.google.firebase.FirebaseApp

/** The code is kept on the phone. Firebase keeps the anonymous id. */
class PreferenceSavedMatch(context: Context) : SavedMatch {
    private val prefs = context.getSharedPreferences("hideandseek", Context.MODE_PRIVATE)

    override fun code(): String? = prefs.getString(KEY, null)

    override fun save(code: String) {
        prefs.edit().putString(KEY, code).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private companion object {
        const val KEY = "matchCode"
    }
}

/**
 * Uses Firebase when this build has a Firebase project.
 * Without that file the screen still opens, and says the shared match is unavailable.
 */
fun openMatchRemote(context: Context): MatchRemote =
    if (FirebaseApp.getApps(context).isNotEmpty()) {
        FirebaseMatchRemote()
    } else {
        UnavailableMatchRemote()
    }

private class UnavailableMatchRemote : MatchRemote {
    override suspend fun playerId(): String =
        throw IllegalStateException("This build has no Firebase project, so two phones cannot share a match.")

    override suspend fun serverOffsetMillis(): Long = error("unavailable")

    override suspend fun read(code: String): MatchRecord? = error("unavailable")

    override suspend fun create(record: MatchRecord): Boolean = error("unavailable")

    override suspend fun claimJoiner(code: String, joinerId: String): Boolean = error("unavailable")

    override suspend fun update(code: String, fields: Map<String, Any>) = error("unavailable")

    override fun listen(code: String, onChange: (MatchRecord?) -> Unit): () -> Unit = {}
}
