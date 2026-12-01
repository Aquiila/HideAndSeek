package com.aquiila.hideandseek.match

/**
 * One shared match, as plain numbers.
 *
 * The host taps We hide or We seek. The joining phone takes the other side.
 * That choice is hostSide, so the two phones cannot disagree.
 * seekerId is the joining phone's id. It means the second phone is in.
 * It does not mean that phone is the seeker.
 *
 * The record stores an area id, a duration, and a zone radius.
 * The city, the border, and the station ids stay in the place file.
 * The hider's location and the chosen station stay on the hider phone.
 * currentSeekerPosition is where the seekers are now. It is not stored yet.
 */

/**
 * A point is a latitude and a longitude.
 * currentSeekerPosition is the live one: where the seekers are now.
 * A later radar question stores its own copy of this point at ask time.
 * That copy is not named currentSeekerPosition. Neither value is on the match yet.
 */
data class Point(
    val latitude: Double,
    val longitude: Double,
)

enum class Side {
    Hide,
    Seek,
}

fun Side.other(): Side = if (this == Side.Hide) Side.Seek else Side.Hide

enum class Phase {
    Waiting,
    Ready,
    Hiding,
    Seeking,
}

data class MatchRecord(
    val code: String,
    val hostId: String,
    val hostSide: Side,
    val joinerId: String? = null,
    val hiderId: String? = null,
    val hidingStartMillis: Long? = null,
    val durationMinutes: Int? = null,
    val zoneRadiusMeters: Int? = null,
    val areaId: String? = null,
) {
    fun sideOf(playerId: String): Side? = when (playerId) {
        hostId -> hostSide
        joinerId -> hostSide.other()
        else -> null
    }
}

/**
 * Found time is not stored yet. There is no endgame, so a round does not reach Over.
 * Waiting means no second phone. Ready means hiding has not started.
 * Hiding means the server clock is still before the end. After that, the phase is Seeking.
 */
fun phaseOf(record: MatchRecord, serverNowMillis: Long): Phase {
    val start = record.hidingStartMillis
    val duration = record.durationMinutes
    if (record.joinerId == null) return Phase.Waiting
    if (start == null || duration == null) return Phase.Ready
    val end = start + duration * 60_000L
    return if (serverNowMillis < end) Phase.Hiding else Phase.Seeking
}

sealed interface JoinOutcome {
    data object UnknownCode : JoinOutcome
    data object Full : JoinOutcome
    data class AlreadyIn(val record: MatchRecord) : JoinOutcome
    data class Claim(val record: MatchRecord) : JoinOutcome
}

object MatchFields {
    const val CODE = "code"
    const val HOST_ID = "hostId"
    const val HOST_SIDE = "hostSide"
    const val SEEKER_ID = "seekerId"
    const val HIDER_ID = "hiderId"
    const val HIDING_START = "hidingStart"
    const val DURATION = "duration"
    const val ZONE_RADIUS = "zoneRadius"
    const val AREA_ID = "areaId"

    val allowed = setOf(
        CODE,
        HOST_ID,
        HOST_SIDE,
        SEEKER_ID,
        HIDER_ID,
        HIDING_START,
        DURATION,
        ZONE_RADIUS,
        AREA_ID,
    )

    /**
     * Where the seekers are now. Not in allowed, so this version does not write it.
     * A radar snapshot is a separate copy of the point and does not use this name.
     */
    const val CURRENT_SEEKER_POSITION = "currentSeekerPosition"

    /** The hider's location and chosen station stay on the hider phone. */
    val hiderPhoneOnly = setOf(
        "hiderLocation",
        "chosenStation",
    )

    /** The city, the border, and the station ids live in the place file. The match stores the area id. */
    val placeFileOnly = setOf(
        "cityId",
        "border",
        "stationId",
    )

    fun checked(fields: Map<String, Any>): Map<String, Any> {
        require(fields.keys.none { it in hiderPhoneOnly }) {
            "Match refused a field that stays on the hider phone"
        }
        require(fields.keys.none { it in placeFileOnly }) {
            "Match refused a field that lives in the place file"
        }
        require(CURRENT_SEEKER_POSITION !in fields) {
            "currentSeekerPosition is not on the match yet"
        }
        require(fields.keys.none { it == "latitude" || it == "longitude" }) {
            "A latitude and a longitude belong on a point, not as their own match fields"
        }
        require(fields.keys.all { it in allowed }) { "Match refused an unknown field" }
        return fields
    }
}

object MatchWrites {
    fun create(record: MatchRecord): Map<String, Any> = MatchFields.checked(
        mapOf(
            MatchFields.CODE to record.code,
            MatchFields.HOST_ID to record.hostId,
            MatchFields.HOST_SIDE to record.hostSide.name.lowercase(),
        ),
    )

    fun claimJoiner(joinerId: String): Map<String, Any> = MatchFields.checked(
        mapOf(MatchFields.SEEKER_ID to joinerId),
    )

    /**
     * Written when the host taps Start hiding, not when the code is created.
     * The area id, duration, and zone radius are copied from the shipped place file.
     */
    fun startHiding(
        record: MatchRecord,
        playerId: String,
        serverNowMillis: Long,
        areaId: String,
        durationMinutes: Int,
        zoneRadiusMeters: Int,
    ): Map<String, Any>? {
        if (playerId != record.hostId) return null
        if (record.joinerId == null) return null
        if (record.hidingStartMillis != null) return null
        val hiderId = if (record.hostSide == Side.Hide) record.hostId else record.joinerId
        return MatchFields.checked(
            mapOf(
                MatchFields.HIDER_ID to hiderId,
                MatchFields.HIDING_START to serverNowMillis,
                MatchFields.DURATION to durationMinutes,
                MatchFields.ZONE_RADIUS to zoneRadiusMeters,
                MatchFields.AREA_ID to areaId,
            ),
        )
    }
}

fun joinOutcome(record: MatchRecord?, playerId: String): JoinOutcome {
    if (record == null) return JoinOutcome.UnknownCode
    if (playerId == record.hostId || playerId == record.joinerId) {
        return JoinOutcome.AlreadyIn(record)
    }
    if (record.joinerId != null) return JoinOutcome.Full
    return JoinOutcome.Claim(record)
}

fun MatchRecord.apply(fields: Map<String, Any>): MatchRecord {
    var next = this
    fields.forEach { (key, value) ->
        next = when (key) {
            MatchFields.SEEKER_ID -> next.copy(joinerId = value as String)
            MatchFields.HIDER_ID -> next.copy(hiderId = value as String)
            MatchFields.HIDING_START -> next.copy(hidingStartMillis = (value as Number).toLong())
            MatchFields.DURATION -> next.copy(durationMinutes = (value as Number).toInt())
            MatchFields.ZONE_RADIUS -> next.copy(zoneRadiusMeters = (value as Number).toInt())
            MatchFields.AREA_ID -> next.copy(areaId = value as String)
            else -> next
        }
    }
    return next
}

fun parseMatch(code: String, values: Map<String, Any?>): MatchRecord? {
    val hostId = values[MatchFields.HOST_ID] as? String ?: return null
    val sideName = values[MatchFields.HOST_SIDE] as? String ?: return null
    val side = when (sideName) {
        "hide" -> Side.Hide
        "seek" -> Side.Seek
        else -> return null
    }
    return MatchRecord(
        code = code,
        hostId = hostId,
        hostSide = side,
        joinerId = values[MatchFields.SEEKER_ID] as? String,
        hiderId = values[MatchFields.HIDER_ID] as? String,
        hidingStartMillis = (values[MatchFields.HIDING_START] as? Number)?.toLong(),
        durationMinutes = (values[MatchFields.DURATION] as? Number)?.toInt(),
        zoneRadiusMeters = (values[MatchFields.ZONE_RADIUS] as? Number)?.toInt(),
        areaId = values[MatchFields.AREA_ID] as? String,
    )
}
