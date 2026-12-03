package com.virtus.remens.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class WearDose(val medId: String, val slot: String, val name: String, val taken: Boolean)

@Serializable
data class WearSummary(
    val title: String, val subtitle: String, val doses: List<WearDose>,
    val water: Int, val waterGoal: Int, val waterStep: Int, val waterOn: Boolean, val updated: Long
)

private val json = Json { ignoreUnknownKeys = true }
private val en get() = Locale.getDefault().language != "tr"
private fun tx(tr: String, enText: String) = if (en) enText else tr

class WearActivity : ComponentActivity(), DataClient.OnDataChangedListener {
    private val state = mutableStateOf<WearSummary?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { WearApp(state.value, ::send) } }
    }

    override fun onResume() {
        super.onResume()
        Wearable.getDataClient(this).addListener(this)
        Wearable.getDataClient(this).dataItems.addOnSuccessListener { items ->
            items.forEach { if (it.uri.path == "/remens/summary") read(DataMapItem.fromDataItem(it).dataMap.getString("json")) }
            items.release()
        }
        send("/remens/refresh", "")
    }

    override fun onPause() {
        super.onPause()
        Wearable.getDataClient(this).removeListener(this)
    }

    override fun onDataChanged(events: DataEventBuffer) {
        events.forEach { e ->
            if (e.type == DataEvent.TYPE_CHANGED && e.dataItem.uri.path == "/remens/summary")
                read(DataMapItem.fromDataItem(e.dataItem).dataMap.getString("json"))
        }
    }

    private fun read(s: String?) {
        if (s == null) return
        runCatching { state.value = json.decodeFromString(WearSummary.serializer(), s) }
    }

    fun send(path: String, body: String) {
        val ctx = this
        Thread {
            runCatching {
                val nodes = com.google.android.gms.tasks.Tasks.await(Wearable.getNodeClient(ctx).connectedNodes)
                nodes.forEach { n -> com.google.android.gms.tasks.Tasks.await(Wearable.getMessageClient(ctx).sendMessage(n.id, path, body.toByteArray())) }
            }
        }.start()
    }
}

@Composable
fun WearApp(s: WearSummary?, send: (String, String) -> Unit) {
    Scaffold(timeText = { TimeText() }) {
        ScalingLazyColumn(Modifier.fillMaxWidth()) {
            if (s == null) {
                item { Text(tx("Telefondaki ReMeNS açılınca veriler gelir.", "Open ReMeNS on your phone to sync."), textAlign = TextAlign.Center) }
                return@ScalingLazyColumn
            }
            item { Text(s.title, style = MaterialTheme.typography.title2, textAlign = TextAlign.Center) }
            if (s.subtitle.isNotEmpty()) item { Text(s.subtitle, style = MaterialTheme.typography.caption2, textAlign = TextAlign.Center) }
            if (s.waterOn) item {
                Chip(
                    onClick = { send("/remens/water", "") },
                    label = { Text("💧 +${s.waterStep} ml") },
                    secondaryLabel = { Text("${s.water} / ${s.waterGoal} ml") },
                    colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF1C7ED6)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (s.doses.isEmpty()) item { Text(tx("Bugün planlı ilaç yok", "No doses today"), style = MaterialTheme.typography.caption1) }
            s.doses.forEach { d ->
                item {
                    Chip(
                        onClick = { if (!d.taken) send("/remens/take", "${d.medId}|${d.slot}") },
                        label = { Text((if (d.taken) "✓ " else "💊 ") + d.name, maxLines = 2) },
                        secondaryLabel = { Text(if (d.taken) tx("Alındı", "Taken") else tx("Aldım için dokun", "Tap when taken")) },
                        colors = if (d.taken) ChipDefaults.secondaryChipColors() else ChipDefaults.primaryChipColors(backgroundColor = Color(0xFFD6336C)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

