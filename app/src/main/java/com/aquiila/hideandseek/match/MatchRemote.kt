package com.aquiila.hideandseek.match

/**
 * How a phone reaches the one shared match.
 * Tests use the memory version. The app uses Firebase when a project is configured.
 */
interface MatchRemote {
    suspend fun playerId(): String
    suspend fun serverOffsetMillis(): Long
    suspend fun read(code: String): MatchRecord?
    suspend fun create(record: MatchRecord): Boolean
    suspend fun claimJoiner(code: String, joinerId: String): Boolean
    suspend fun update(code: String, fields: Map<String, Any>)
    fun listen(code: String, onChange: (MatchRecord?) -> Unit): () -> Unit
}

class InMemoryMatchRemote(
    private val id: String,
    private val store: MutableMap<String, MatchRecord> = mutableMapOf(),
    private val listeners: MutableMap<String, MutableList<(MatchRecord?) -> Unit>> = mutableMapOf(),
) : MatchRemote {
    fun asPlayer(playerId: String): InMemoryMatchRemote =
        InMemoryMatchRemote(playerId, store, listeners)

    override suspend fun playerId(): String = id

    override suspend fun serverOffsetMillis(): Long = 0L

    override suspend fun read(code: String): MatchRecord? = store[code]

    override suspend fun create(record: MatchRecord): Boolean {
        if (store.containsKey(record.code)) return false
        store[record.code] = record
        notify(record.code)
        return true
    }

    override suspend fun claimJoiner(code: String, joinerId: String): Boolean {
        val current = store[code] ?: return false
        if (current.joinerId != null && current.joinerId != joinerId) return false
        store[code] = current.copy(joinerId = joinerId)
        notify(code)
        return true
    }

    override suspend fun update(code: String, fields: Map<String, Any>) {
        val current = store[code] ?: return
        store[code] = current.apply(MatchFields.checked(fields))
        notify(code)
    }

    override fun listen(code: String, onChange: (MatchRecord?) -> Unit): () -> Unit {
        val list = listeners.getOrPut(code) { mutableListOf() }
        list.add(onChange)
        onChange(store[code])
        return {
            list.remove(onChange)
        }
    }

    private fun notify(code: String) {
        listeners[code]?.toList()?.forEach { it(store[code]) }
    }
}
