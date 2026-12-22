package com.ozemsync.watch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlin.concurrent.thread

/** Hace de móvil en un emulador sin emparejar. Ver tools/fake-phone.sh. */
class FakePhoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val client = Wearable.getDataClient(context)
        thread {
            try {
                val snapshot = intent.getStringExtra("session")
                if (snapshot != null) {
                    val data = Base64.decode(snapshot, Base64.DEFAULT)
                    Tasks.await(client.putDataItem(PutDataRequest.create("/ozemsync/session").setData(data).setUrgent()))
                }
                val events = Uri.parse("wear://*/ozemsync/event/")
                Tasks.await(client.getDataItems(events, DataClient.FILTER_PREFIX)).use { items ->
                    items.forEach { Log.i("FakePhone", String(it.data ?: ByteArray(0))) }
                }
                if (intent.getBooleanExtra("confirm", false)) {
                    Tasks.await(client.deleteDataItems(events, DataClient.FILTER_PREFIX))
                }
                Log.i("FakePhone", "listo")
            } catch (e: Exception) {
                Log.e("FakePhone", "falló", e)
            } finally {
                pending.finish()
            }
        }
    }
}
