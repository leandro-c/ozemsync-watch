package com.ozemsync.watch

import org.json.JSONArray
import org.json.JSONObject

/** Los mensajes se definen en el móvil: src/core/watch.ts del repo ozemsync. */
const val PROTOCOL = 1

data class Rest(val endsAt: Long, val next: String)

data class Exercise(val name: String, val machine: String, val weight: Double?)

data class Step(
    val exercise: Int,
    val set: Int,
    val restSec: Int,
    val label: String,
    val repsMin: Int,
    val repsMax: Int,
)

data class DoneSet(val exercise: Int, val set: Int, val weight: Double, val reps: Int)

/** Una serie marcada en el reloj, o un descanso saltado si `set` es null. */
data class Event(val key: Long, val at: Long, val set: DoneSet?, val machine: String, val rest: Rest?)

data class Session(
    val key: Long,
    val title: String,
    val subtitle: String,
    val exercises: List<Exercise>,
    val steps: List<Step>,
    val sets: List<DoneSet>,
    val rest: Rest?,
) {
    val current: Step? get() = steps.firstOrNull { !isDone(it) }

    private fun isDone(step: Step) = sets.any { it.exercise == step.exercise && it.set == step.set }

    /** Lo que se ve: lo que dice el móvil más lo marcado aquí que aún no ha confirmado. */
    fun with(events: List<Event>): Session = events
        .filter { it.key == key }
        .sortedBy { it.at }
        .fold(this) { session, event -> session.with(event) }

    private fun with(event: Event): Session {
        val set = event.set ?: return copy(rest = event.rest)
        if (sets.any { it.exercise == set.exercise && it.set == set.set }) return copy(rest = event.rest)
        return copy(
            sets = sets + set,
            exercises = exercises.mapIndexed { i, e -> if (i == set.exercise) e.copy(weight = set.weight) else e },
            rest = event.rest,
        )
    }

    /** Marca el paso actual y empieza su descanso. */
    fun mark(step: Step, weight: Double, reps: Int, now: Long): Event {
        val set = DoneSet(step.exercise, step.set, weight, reps)
        val next = copy(sets = sets + set).current
        val rest = if (next == null || step.restSec == 0) {
            null
        } else {
            val text = if (next.exercise == step.exercise) {
                "Toca: ${next.repsMax} repeticiones"
            } else {
                "Siguiente: ${exercises[next.exercise].name}"
            }
            Rest(now + step.restSec * 1000L, text)
        }
        return Event(key, now, set, exercises[step.exercise].machine, rest)
    }
}

class OutdatedException : Exception()

/** Null si no hay ninguna sesión en marcha. */
fun parseSnapshot(json: String): Session? {
    val root = JSONObject(json)
    if (root.getInt("v") != PROTOCOL) throw OutdatedException()
    val session = root.optJSONObject("session") ?: return null
    return Session(
        key = session.getLong("key"),
        title = session.getString("title"),
        subtitle = session.getString("subtitle"),
        exercises = session.getJSONArray("exercises").objects {
            Exercise(
                name = it.getString("name"),
                machine = it.getString("machine"),
                weight = if (it.isNull("weight")) null else it.getDouble("weight"),
            )
        },
        steps = session.getJSONArray("steps").objects {
            Step(
                exercise = it.getInt("exercise"),
                set = it.getInt("set"),
                restSec = it.getInt("restSec"),
                label = it.getString("label"),
                repsMin = it.getInt("repsMin"),
                repsMax = it.getInt("repsMax"),
            )
        },
        sets = session.getJSONArray("sets").objects(::parseSet),
        rest = session.optJSONObject("rest")?.let(::parseRest),
    )
}

fun parseEvent(json: String): Event {
    val event = JSONObject(json)
    val set = event.optJSONObject("set")
    return Event(
        key = event.getLong("key"),
        at = event.getLong("at"),
        set = set?.let(::parseSet),
        machine = set?.getString("machine").orEmpty(),
        rest = event.optJSONObject("rest")?.let(::parseRest),
    )
}

fun Event.toJson(): String = JSONObject()
    .put("key", key)
    .put("at", at)
    .put(
        "set",
        set?.let {
            JSONObject()
                .put("exercise", it.exercise)
                .put("set", it.set)
                .put("machine", machine)
                .put("weight", it.weight)
                .put("reps", it.reps)
        } ?: JSONObject.NULL,
    )
    .put("rest", rest?.let { JSONObject().put("endsAt", it.endsAt).put("next", it.next) } ?: JSONObject.NULL)
    .toString()

private fun parseSet(json: JSONObject) =
    DoneSet(json.getInt("exercise"), json.getInt("set"), json.getDouble("weight"), json.getInt("reps"))

private fun parseRest(json: JSONObject) = Rest(json.getLong("endsAt"), json.getString("next"))

private fun <T> JSONArray.objects(read: (JSONObject) -> T): List<T> = List(length()) { read(getJSONObject(it)) }
