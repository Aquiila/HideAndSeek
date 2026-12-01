package com.aquiila.hideandseek.match

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * Firebase Realtime Database is the shared match. Anonymous auth is the phone's id.
 * There is no account. The same Firebase user stays on the phone until storage is cleared.
 *
 * hidingStart is written with the server clock, so both phones share one timestamp.
 */
class FirebaseMatchRemote(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance(),
) : MatchRemote {
    private val matches = database.reference.child("matches")

    override suspend fun playerId(): String {
        auth.currentUser?.uid?.let { return it }
        val result = auth.signInAnonymously().await()
        return result.user?.uid ?: error("Firebase did not return an anonymous id")
    }

    override suspend fun serverOffsetMillis(): Long {
        val raw = database.reference.child(".info/serverTimeOffset").get().await().value
        return (raw as? Number)?.toLong() ?: 0L
    }

    override suspend fun read(code: String): MatchRecord? =
        parseSnapshot(matches.child(code).get().await())

    override suspend fun create(record: MatchRecord): Boolean = suspendCoroutine { cont ->
        val fields = MatchWrites.create(record)
        val resumed = AtomicBoolean(false)
        matches.child(record.code).runTransaction(object : Transaction.Handler {
            override fun doTransaction(current: MutableData): Transaction.Result {
                if (current.value != null) return Transaction.abort()
                current.value = fields
                return Transaction.success(current)
            }

            override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                currentData: DataSnapshot?,
            ) {
                if (resumed.compareAndSet(false, true)) {
                    cont.resume(error == null && committed)
                }
            }
        })
    }

    override suspend fun claimJoiner(code: String, joinerId: String): Boolean {
        val current = read(code) ?: return false
        if (current.joinerId != null && current.joinerId != joinerId) return false
        if (current.joinerId == joinerId) return true
        return try {
            matches.child(code).updateChildren(MatchWrites.claimJoiner(joinerId)).await()
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun update(code: String, fields: Map<String, Any>) {
        val stored = fields.mapValues { (key, value) ->
            if (key == MatchFields.HIDING_START) ServerValue.TIMESTAMP else value
        }
        matches.child(code).updateChildren(MatchFields.checked(stored)).await()
    }

    override fun listen(code: String, onChange: (MatchRecord?) -> Unit): () -> Unit {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onChange(parseSnapshot(snapshot))
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        val ref = matches.child(code)
        ref.addValueEventListener(listener)
        return { ref.removeEventListener(listener) }
    }

    private fun parseSnapshot(snapshot: DataSnapshot): MatchRecord? {
        if (!snapshot.exists()) return null
        val values = mutableMapOf<String, Any?>()
        for (child in snapshot.children) {
            values[child.key ?: continue] = child.value
        }
        return parseMatch(snapshot.key ?: return null, values)
    }
}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T =
    suspendCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
    }
