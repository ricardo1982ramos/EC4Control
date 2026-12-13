package com.example.ec4control

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EC4App()
        }
    }
}

data class CarState(
    val battery: Int = 72,
    val rangeKm: Int = 248,
    val charging: Boolean = false,
    val locked: Boolean = true,
    val climateOn: Boolean = false,
    val lightsOn: Boolean = false
)

@Composable
fun EC4App() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF0B0F14),
            surface = Color(0xFF151C24)
        )
    ) {
        var state by remember { mutableStateOf(CarState()) }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0B0F14)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
