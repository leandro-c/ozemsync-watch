package com.ozemsync.watch

import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

/** Funciona con la app cerrada: el reloj vibra aunque el descanso se empiece en el móvil. */
class PhoneListener : WearableListenerService() {
    // Android lo llama fuera del hilo principal y da el trabajo por hecho al volver.
    override fun onDataChanged(events: DataEventBuffer) = runBlocking { PhoneLink.refresh(applicationContext) }
}
