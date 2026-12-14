package com.example.ec4control

import android.content.Context
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EC4App() }
    }
}

data class CarState(
    val battery: Int = 0,
    val rangeKm: Int = 0,
    val charging: Boolean = false,
    val locked: Boolean = true,
    val climateOn: Boolean = false,
    val lightsOn: Boolean = false,
    val updatedAt: String = ""
)

fun fetchCarState(base: String, vin: String, pass: String, prev: CarState): CarState {
    val url = URL(base.trim().trimEnd('/') + "/get_vehicleinfo/" + vin.trim())
    val c = url.openConnection() as HttpURLConnection
    try {
        c.connectTimeout = 15000
        c.readTimeout = 20000
        val auth = Base64.encodeToString("ec4:$pass".toByteArray(), Base64.NO_WRAP)
        c.setRequestProperty("Authorization", "Basic $auth")
        if (c.responseCode != 200) throw Exception("HTTP ${c.responseCode}")
        val json = JSONObject(c.inputStream.bufferedReader().readText())
        val energy = json.getJSONArray("energy")
        var next = prev
        for (i in 0 until energy.length()) {
            val e = energy.getJSONObject(i)
            if (e.optString("type") == "Electric") {
                next = prev.copy(
                    battery = e.optDouble("level", 0.0).toInt(),
                    rangeKm = e.optDouble("autonomy", 0.0).toInt(),
                    charging = e.optJSONObject("charging")?.optString("status") == "InProgress",
                    updatedAt = e.optString("updated_at")
                )
            }
        }
        return next
    } finally {
        c.disconnect()
    }
}

@Composable
fun EC4App() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ec4", Context.MODE_PRIVATE) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF0B0F14),
            surface = Color(0xFF151C24)
        )
    ) {
        var state by remember { mutableStateOf(CarState()) }
        var server by remember { mutableStateOf(prefs.getString("server", "") ?: "") }
        var vin by remember { mutableStateOf(prefs.getString("vin", "") ?: "") }
        var pass by remember { mutableStateOf(prefs.getString("pass", "") ?: "") }
        var status by remember { mutableStateOf("Sem dados") }

        fun refresh() {
            prefs.edit()
                .putString("server", server)
                .putString("vin", vin)
                .putString("pass", pass)
                .apply()
            status = "A atualizar..."
            val prev = state
            Thread {
                try {
                    state = fetchCarState(server, vin, pass, prev)
                    status = "Atualizado"
                } catch (e: Exception) {
                    status = "Erro: ${e.message}"
                }
            }.start()
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0B0F14)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "O meu ë-C4",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                CarCard(state)

                Text(
                    text = "$status · ${state.updatedAt}",
                    color = Color(0xFF9FB0C3),
                    fontSize = 12.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ControlButton("Trancar", Modifier.weight(1f)) {
                        state = state.copy(locked = true)
                    }
                    ControlButton("Destrancar", Modifier.weight(1f)) {
                        state = state.copy(locked = false)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ControlButton("Ligar AC", Modifier.weight(1f)) {
                        state = state.copy(climateOn = !state.climateOn)
                    }
                    ControlButton("Luzes", Modifier.weight(1f)) {
                        state = state.copy(lightsOn = !state.lightsOn)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ControlButton("Carregar", Modifier.weight(1f)) {
                        state = state.copy(charging = true)
                    }
                    ControlButton("Parar carga", Modifier.weight(1f)) {
                        state = state.copy(charging = false)
                    }
                }

                OutlinedTextField(
                    value = server,
                    onValueChange = { server = it },
                    label = { Text("Servidor (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vin,
                    onValueChange = { vin = it },
                    label = { Text("VIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Palavra-passe") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                ControlButton("Atualizar", Modifier.fillMaxWidth()) { refresh() }
            }
        }
    }
}

@Composable
fun CarCard(state: CarState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151C24))
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Text(
                text = "${state.battery}%",
                color = Color.White,
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${state.rangeKm} km",
                color = Color(0xFF9FB0C3),
                fontSize = 16.sp
            )
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { state.battery / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = Color(0xFF35D07F),
                trackColor = Color(0xFF24303D)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = buildString {
                    append(if (state.charging) "A carregar" else "Parado")
                    append(" · ")
                    append(if (state.locked) "Trancado" else "Aberto")
                    append(" · ")
                    append(if (state.climateOn) "AC ligado" else "AC desligado")
                    append(" · ")
                    append(if (state.lightsOn) "Luzes ligadas" else "Luzes apagadas")
                },
                color = Color(0xFF9FB0C3),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun ControlButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF151C24),
            contentColor = Color.White
        )
    ) {
        Text(label, fontSize = 15.sp)
    }
}
