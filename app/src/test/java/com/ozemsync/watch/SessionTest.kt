package com.ozemsync.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

private const val SNAPSHOT = """{"v":1,"session":{"key":100,"title":"Sesión 1","subtitle":"Semana 1",
"exercises":[{"name":"Remo","machine":"Purestrength","weight":40},{"name":"Curl","machine":"Polea","weight":null}],
"steps":[{"exercise":0,"set":0,"restSec":15,"label":"Bloque 1 · serie 1","repsMin":3,"repsMax":3},
{"exercise":0,"set":1,"restSec":150,"label":"Bloque 1 · serie 2","repsMin":4,"repsMax":4},
{"exercise":1,"set":0,"restSec":0,"label":"Serie 1 de 1","repsMin":8,"repsMax":10}],
"sets":[],"rest":null}}"""

class SessionTest {
    private val session = parseSnapshot(SNAPSHOT)!!

    @Test
    fun `marca las series en orden y avisa de lo que toca`() {
        val first = session.mark(session.current!!, 42.5, 3, now = 1000)
        assertEquals(Rest(16_000, "Toca: 4 repeticiones"), first.rest)
        val second = session.with(listOf(first)).let { it.mark(it.current!!, 42.5, 4, now = 2000) }
        assertEquals(Rest(152_000, "Siguiente: Curl"), second.rest)
        val after = session.with(listOf(second, first))
        assertEquals(1, after.current!!.exercise)
        assertEquals(42.5, after.exercises[0].weight!!, 0.0)
        val last = after.mark(after.current!!, 10.0, 8, now = 3000)
        assertNull(last.rest)
        assertNull(after.with(listOf(last)).current)
    }

    @Test
    fun `una serie que ya tiene el móvil no se duplica ni se pisa`() {
        val event = session.mark(session.current!!, 50.0, 3, now = 1000)
        val confirmed = session.copy(sets = listOf(DoneSet(0, 0, 45.0, 3))).with(listOf(event))
        assertEquals(listOf(DoneSet(0, 0, 45.0, 3)), confirmed.sets)
        assertEquals(40.0, confirmed.exercises[0].weight!!, 0.0)
    }

    @Test
    fun `ignora lo marcado en otra sesión`() {
        val event = session.copy(key = 99).mark(session.current!!, 50.0, 3, now = 1000)
        assertEquals(session, session.with(listOf(event)))
    }

    @Test
    fun `los eventos sobreviven a guardarse y leerse`() {
        val event = session.mark(session.current!!, 42.5, 3, now = 1000)
        assertEquals(event, parseEvent(event.toJson()))
        val skip = Event(100, 5, null, "", null)
        assertEquals(skip, parseEvent(skip.toJson()))
    }

    @Test
    fun `sin sesión devuelve null y rechaza otra versión`() {
        assertNull(parseSnapshot("""{"v":1,"session":null}"""))
        assertThrows(OutdatedException::class.java) { parseSnapshot("""{"v":2,"session":null}""") }
    }
}
