package com.aquiila.hideandseek.match

import com.aquiila.hideandseek.place.mediumSize
import com.aquiila.hideandseek.place.playableArea
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The join screen's steps. The phone saves the code.
 * Opening the app again reads that code and returns to the same match and the same side.
 */
interface SavedMatch {
    fun code(): String?
    fun save(code: String)
    fun clear()
}

sealed interface JoinUi {
    data object Loading : JoinUi
    data object Choosing : JoinUi
    data class EnterCode(val error: String?) : JoinUi
    data class InMatch(
        val code: String,
        val side: Side,
        val phase: Phase,
        val isHost: Boolean,
        val canStart: Boolean,
    ) : JoinUi
    data class Failed(val message: String) : JoinUi
}

class JoinSession(
    private val remote: MatchRemote,
    private val saved: SavedMatch,
    private val random: Random = Random.Default,
    private val clock: () -> Long = System::currentTimeMillis,
    private val areaId: String = playableArea.id,
    private val durationMinutes: Int = mediumSize.hidingMinutes,
    private val zoneRadiusMeters: Int = mediumSize.zoneRadiusMeters,
) {
    private val _state = MutableStateFlow<JoinUi>(JoinUi.Loading)
    val state: StateFlow<JoinUi> = _state
    private var playerId: String? = null
    private var serverOffsetMillis: Long = 0L
    private var stopListening: (() -> Unit)? = null

    suspend fun restore() {
        try {
            val id = id()
            val code = saved.code()
            if (code == null) {
                _state.value = JoinUi.Choosing
            } else {
                watch(id, code)
            }
        } catch (error: Exception) {
            _state.value = JoinUi.Failed(
                error.message ?: "This phone cannot open a shared match.",
            )
        }
    }

    fun showChoices() {
        stopListening?.invoke()
        saved.clear()
        _state.value = JoinUi.Choosing
    }

    fun showCodeEntry() {
        _state.value = JoinUi.EnterCode(error = null)
    }

    suspend fun host(side: Side) {
        val id = id()
        repeat(8) {
            val code = JoinCode.random(random)
            val created = remote.create(
                MatchRecord(code = code, hostId = id, hostSide = side),
            )
            if (created) {
                saved.save(code)
                watch(id, code)
                return
            }
        }
        _state.value = JoinUi.Failed("Could not make a code. Try again.")
    }

    suspend fun join(typed: String) {
        val id = id()
        val code = typed.trim().uppercase()
        if (!JoinCode.isValid(code)) {
            _state.value = JoinUi.EnterCode(error = "Look again.")
            return
        }
        when (val outcome = joinOutcome(remote.read(code), id)) {
            JoinOutcome.UnknownCode -> _state.value = JoinUi.EnterCode(error = "Look again.")
            JoinOutcome.Full -> _state.value = JoinUi.EnterCode(error = "This match is full.")
            is JoinOutcome.AlreadyIn -> {
                saved.save(code)
                watch(id, code)
            }
            is JoinOutcome.Claim -> {
                val claimed = remote.claimJoiner(code, id)
                if (!claimed) {
                    _state.value = JoinUi.EnterCode(error = "This match is full.")
                    return
                }
                saved.save(code)
                watch(id, code)
            }
        }
    }

    suspend fun startHiding() {
        val id = playerId ?: return
        val current = _state.value as? JoinUi.InMatch ?: return
        val record = remote.read(current.code) ?: return
        val fields = MatchWrites.startHiding(
            record = record,
            playerId = id,
            serverNowMillis = serverNow(),
            areaId = areaId,
            durationMinutes = durationMinutes,
            zoneRadiusMeters = zoneRadiusMeters,
        ) ?: return
        remote.update(current.code, fields)
    }

    private suspend fun id(): String {
        playerId?.let { return it }
        val id = remote.playerId()
        serverOffsetMillis = remote.serverOffsetMillis()
        playerId = id
        return id
    }

    private fun serverNow(): Long = clock() + serverOffsetMillis

    private fun watch(playerId: String, code: String) {
        stopListening?.invoke()
        stopListening = remote.listen(code) { record ->
            _state.value = render(playerId, record)
        }
    }

    private fun render(playerId: String, record: MatchRecord?): JoinUi {
        if (record == null) return JoinUi.EnterCode(error = "Look again.")
        val side = record.sideOf(playerId) ?: return JoinUi.EnterCode(error = "Look again.")
        val phase = phaseOf(record, serverNow())
        return JoinUi.InMatch(
            code = record.code,
            side = side,
            phase = phase,
            isHost = record.hostId == playerId,
            canStart = record.hostId == playerId && phase == Phase.Ready,
        )
    }
}
