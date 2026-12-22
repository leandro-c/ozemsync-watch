package com.ozemsync.watch

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface WatchState {
    data object Loading : WatchState
    data object NoSession : WatchState
    /** El móvil y el reloj tienen versiones que no se entienden. */
    data object Outdated : WatchState
    data object Failed : WatchState
    data class Training(val session: Session) : WatchState
}

/**
 * No guarda nada por su cuenta: la sesión y lo marcado viven en la capa de datos de Wear OS, que
 * los conserva sin conexión y los envía al volver. El móvil borra cada evento cuando lo ha guardado.
 */
object PhoneLink {
    private const val TAG = "OzemSync"
    private const val ROOT = "/ozemsync/"
    private const val SESSION = "/ozemsync/session"
    private const val EVENT = "/ozemsync/event/"

    private val mutex = Mutex()
    private val current = MutableStateFlow<WatchState>(WatchState.Loading)
    val state: StateFlow<WatchState> = current

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            current.value = try {
                read(context)
            } catch (_: OutdatedException) {
                WatchState.Outdated
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo leer la sesión", e)
                WatchState.Failed
            }
            RestAlarm.update(context, (current.value as? WatchState.Training)?.session?.rest)
        }
    }

    private fun read(context: Context): WatchState {
        val filter = Uri.parse("wear://*$ROOT")
        val items = Tasks.await(Wearable.getDataClient(context).getDataItems(filter, DataClient.FILTER_PREFIX))
            .use { buffer -> buffer.map { it.uri.path.orEmpty() to String(it.data ?: ByteArray(0)) } }
        val snapshot = items.firstOrNull { it.first == SESSION } ?: return WatchState.NoSession
        val session = parseSnapshot(snapshot.second) ?: return WatchState.NoSession
        val events = items.filter { it.first.startsWith(EVENT) }.map { parseEvent(it.second) }
        return WatchState.Training(session.with(events))
    }

    suspend fun mark(context: Context, session: Session, step: Step, weight: Double, reps: Int) {
        val event = session.mark(step, weight, reps, System.currentTimeMillis())
        send(context, "set-${session.key}-${step.exercise}-${step.set}", event)
    }

    suspend fun skipRest(context: Context, session: Session, rest: Rest) {
        send(context, "skip-${session.key}-${rest.endsAt}", Event(session.key, System.currentTimeMillis(), null, "", null))
    }

    /** El nombre es fijo para cada serie: tocar dos veces no la envía dos veces. */
    private suspend fun send(context: Context, name: String, event: Event) {
        withContext(Dispatchers.IO) {
            val request = PutDataRequest.create(EVENT + name).setData(event.toJson().toByteArray()).setUrgent()
            Tasks.await(Wearable.getDataClient(context).putDataItem(request))
        }
        refresh(context)
    }
}
