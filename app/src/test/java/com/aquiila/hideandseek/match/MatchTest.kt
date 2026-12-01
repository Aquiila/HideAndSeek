package com.aquiila.hideandseek.match

import com.aquiila.hideandseek.place.mediumSize
import com.aquiila.hideandseek.place.playableArea
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTest {
    @Test
    fun codeSkipsLookalikesAndIsFiveCharacters() {
        assertFalse('0' in JoinCode.ALPHABET)
        assertFalse('O' in JoinCode.ALPHABET)
        assertFalse('1' in JoinCode.ALPHABET)
        assertFalse('I' in JoinCode.ALPHABET)
        assertTrue('A' in JoinCode.ALPHABET)
        assertTrue('2' in JoinCode.ALPHABET)
        val code = JoinCode.random(Random(4))
        assertEquals(5, code.length)
        assertTrue(JoinCode.isValid(code))
        assertFalse(JoinCode.isValid("0OOOO"))
        assertFalse(JoinCode.isValid("ABC"))
    }

    @Test
    fun hostHideMeansTheJoinerSeeks() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val host = session(store.asPlayer("host"))
        host.host(Side.Hide)
        val code = (host.state.value as JoinUi.InMatch).code

        val joiner = session(store.asPlayer("joiner"))
        joiner.join(code)

        val joined = joiner.state.value as JoinUi.InMatch
        assertEquals(Side.Seek, joined.side)
        assertEquals(Phase.Ready, joined.phase)
        assertEquals(Side.Hide, (host.state.value as JoinUi.InMatch).side)
    }

    @Test
    fun hostSeekMeansTheJoinerHides() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val host = session(store)
        host.host(Side.Seek)
        val code = (host.state.value as JoinUi.InMatch).code
        val joiner = session(store.asPlayer("joiner"))
        joiner.join(code.lowercase())
        assertEquals(Side.Hide, (joiner.state.value as JoinUi.InMatch).side)
    }

    @Test
    fun unknownCodeAsksToLookAgain() = runBlocking {
        val session = session(InMemoryMatchRemote("joiner"))
        session.join("ABCDE")
        assertEquals(JoinUi.EnterCode("Look again."), session.state.value)
    }

    @Test
    fun aThirdPhoneIsToldTheMatchIsFull() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val host = session(store)
        host.host(Side.Hide)
        val code = (host.state.value as JoinUi.InMatch).code
        session(store.asPlayer("joiner")).join(code)
        val third = session(store.asPlayer("third"))
        third.join(code)
        assertEquals(JoinUi.EnterCode("This match is full."), third.state.value)
    }

    @Test
    fun takenCodeIsSkipped() = runBlocking {
        val store = InMemoryMatchRemote("host")
        store.create(MatchRecord(code = "AAAAA", hostId = "someone", hostSide = Side.Hide))
        val scripted = ScriptedRandom(listOf(0, 0, 0, 0, 0, 1, 1, 1, 1, 1))
        val host = session(store, scripted)
        host.host(Side.Seek)
        assertEquals("BBBBB", (host.state.value as JoinUi.InMatch).code)
    }

    @Test
    fun theSamePhoneReturnsToItsSide() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val saved = MemorySaved()
        val host = JoinSession(store, saved, Random(1), clock = { 0L })
        host.host(Side.Hide)
        val code = (host.state.value as JoinUi.InMatch).code
        val again = JoinSession(store.asPlayer("host"), saved, Random(1), clock = { 0L })
        again.restore()
        val back = again.state.value as JoinUi.InMatch
        assertEquals(code, back.code)
        assertEquals(Side.Hide, back.side)
        assertEquals(Phase.Waiting, back.phase)
    }

    @Test
    fun theHostCannotTakeTheJoinerSlot() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val host = session(store)
        host.host(Side.Seek)
        val code = (host.state.value as JoinUi.InMatch).code
        host.join(code)
        val record = store.read(code)!!
        assertEquals(null, record.joinerId)
        assertEquals(Side.Seek, (host.state.value as JoinUi.InMatch).side)
    }

    @Test
    fun startHidingCopiesAreaDurationAndRadiusAndNotTheCityOrBorder() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val host = session(store, clock = { 1_000L })
        host.host(Side.Hide)
        val code = (host.state.value as JoinUi.InMatch).code
        assertFalse(host.state.value.let { (it as JoinUi.InMatch).canStart })
        session(store.asPlayer("joiner")).join(code)
        assertTrue((host.state.value as JoinUi.InMatch).canStart)
        host.startHiding()

        val record = store.read(code)!!
        assertEquals("host", record.hiderId)
        assertEquals(playableArea.id, record.areaId)
        assertEquals(mediumSize.hidingMinutes, record.durationMinutes)
        assertEquals(mediumSize.zoneRadiusMeters, record.zoneRadiusMeters)
        assertEquals(1_000L, record.hidingStartMillis)
        val created = MatchWrites.create(record)
        assertEquals(setOf("code", "hostId", "hostSide"), created.keys)
        assertEquals("hide", created["hostSide"])
        val started = MatchWrites.startHiding(
            record = record.copy(hidingStartMillis = null, hiderId = null, areaId = null),
            playerId = "host",
            serverNowMillis = 1_000L,
            areaId = playableArea.id,
            durationMinutes = mediumSize.hidingMinutes,
            zoneRadiusMeters = mediumSize.zoneRadiusMeters,
        )!!
        assertTrue(started.keys.none { it in MatchFields.hiderPhoneOnly })
        assertTrue(started.keys.none { it in MatchFields.placeFileOnly })
        assertFalse(started.containsKey("hiderLocation"))
        assertFalse(started.containsKey("chosenStation"))
        assertFalse(started.containsKey("cityId"))
        assertFalse(started.containsKey("border"))
        assertFalse(started.containsKey("stationId"))
        assertFalse(started.containsKey(MatchFields.CURRENT_SEEKER_POSITION))
        assertFalse(MatchFields.CURRENT_SEEKER_POSITION in MatchFields.allowed)
        assertEquals(Phase.Hiding, phaseOf(record, 1_000L))
        assertEquals(Phase.Seeking, phaseOf(record, 1_000L + 60 * 60_000L))
    }

    @Test
    fun currentSeekerPositionIsAPointAndStaysOffTheMatch() {
        val here = Point(latitude = 49.28, longitude = -123.12)
        assertEquals(49.28, here.latitude, 0.0)
        assertEquals(-123.12, here.longitude, 0.0)
        assertFalse(MatchFields.CURRENT_SEEKER_POSITION in MatchFields.allowed)
        assertFalse(MatchFields.CURRENT_SEEKER_POSITION in MatchFields.hiderPhoneOnly)
        assertFalse(MatchFields.CURRENT_SEEKER_POSITION in MatchFields.placeFileOnly)
        val error = assertThrows(IllegalArgumentException::class.java) {
            MatchFields.checked(mapOf(MatchFields.CURRENT_SEEKER_POSITION to here))
        }
        assertTrue(error.message!!.contains("currentSeekerPosition"))
        assertThrows(IllegalArgumentException::class.java) {
            MatchFields.checked(mapOf("latitude" to here.latitude, "longitude" to here.longitude))
        }
    }

    @Test
    fun whenTheHostSeeksTheJoinerIsTheHider() = runBlocking {
        val store = InMemoryMatchRemote("host")
        val host = session(store)
        host.host(Side.Seek)
        val code = (host.state.value as JoinUi.InMatch).code
        session(store.asPlayer("joiner")).join(code)
        host.startHiding()
        assertEquals("joiner", store.read(code)!!.hiderId)
        assertNull(
            MatchWrites.startHiding(
                record = store.read(code)!!,
                playerId = "joiner",
                serverNowMillis = 50L,
                areaId = "x",
                durationMinutes = 60,
                zoneRadiusMeters = 500,
            ),
        )
    }

    private fun session(
        remote: MatchRemote,
        random: Random = Random(1),
        clock: () -> Long = { 0L },
    ) = JoinSession(
        remote = remote,
        saved = MemorySaved(),
        random = random,
        clock = clock,
    )
}

private class MemorySaved : SavedMatch {
    private var saved: String? = null
    override fun code(): String? = saved
    override fun save(code: String) {
        saved = code
    }
    override fun clear() {
        saved = null
    }
}

private class ScriptedRandom(values: List<Int>) : Random() {
    private val next = values.iterator()
    override fun nextBits(bitCount: Int): Int = next.next()
    override fun nextInt(until: Int): Int = next.next()
}
