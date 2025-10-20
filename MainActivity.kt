package com.example.laserstarwars

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
// Imports para Vibración
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    @SuppressLint("UnusedBoxWithConstraintsScope")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LaserStarwarsApp() }
    }
}

@Composable
fun LaserStarwarsApp() {
    var started by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf(Color.Red) }

    if (!started) {
        ColorSelectionScreen(onStart = { color ->
            selectedColor = color
            started = true
        })
    } else {
        LightsaberScreen(selectedColor)
    }
}

@Composable
fun ColorSelectionScreen(onStart: (Color) -> Unit) {
    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color(0xFF9C27B0))
    var selected by remember { mutableStateOf(Color.Red) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.fondo),
            contentDescription = "Fondo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Batalla de Sables",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(40.dp))
            Text("Elige el color de tu sable", color = Color.White, fontSize = 18.sp)
            Spacer(Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                colors.forEachIndexed { index, color ->
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected == color) 5.dp else 2.dp,
                                color = if (selected == color) Color.White else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { selected = color }
                    )
                }
            }

            Spacer(Modifier.height(40.dp))
            Button(
                onClick = { onStart(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                modifier = Modifier
                    .shadow(10.dp, shape = RoundedCornerShape(12.dp))
                    .border(2.dp, selected, RoundedCornerShape(12.dp))
            ) {
                Text("Empezar", fontSize = 20.sp, color = Color.White)
            }
        }
    }
}

@SuppressLint("MissingPermission") // Para el vibrador
@Composable
fun LightsaberScreen(saberColor: Color) {
    val context = LocalContext.current
    var saberOn by remember { mutableStateOf(false) }

    val animatedHeight by animateDpAsState(
        targetValue = if (saberOn) 400.dp else 0.dp,
        animationSpec = tween(700)
    )

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    val accelerationSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    }

    // --- INICIO CAMBIO: VIBRACIÓN ---
    // Obtener el servicio de vibración
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
    // --- FIN CAMBIO: VIBRACIÓN ---

    var moveSound by remember { mutableStateOf<MediaPlayer?>(null) }
    var onSound by remember { mutableStateOf<MediaPlayer?>(null) }
    var offSound by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onSound = MediaPlayer.create(context, R.raw.on)
        offSound = MediaPlayer.create(context, R.raw.off)
        moveSound = MediaPlayer.create(context, R.raw.move)

        val listener = object : SensorEventListener {
            var lastPlayTime = 0L
            override fun onSensorChanged(event: SensorEvent?) {
                if (saberOn && event != null) {
                    val ax = event.values[0]
                    val ay = event.values[1]
                    val az = event.values[2]
                    val magnitude = sqrt(ax * ax + ay * ay + az * az)
                    val now = System.currentTimeMillis()

                    // --- INICIO CAMBIO: VIBRACIÓN "CLASH" ---
                    // Umbral ALTO para un "choque" (vibración fuerte)
                    if (magnitude > 10.0) {
                        if (now - lastPlayTime > 600) { // Cooldown
                            // Vibración corta y seca para el golpe
                            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                            lastPlayTime = now
                        }
                    }
                    // --- FIN CAMBIO: VIBRACIÓN "CLASH" ---

                    // Umbral BAJO para un "swing" (sonido de movimiento)
                    else if (magnitude > 3.0) {
                        if (now - lastPlayTime > 600) { // Cooldown
                            moveSound?.start()
                            lastPlayTime = now
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, accelerationSensor, SensorManager.SENSOR_DELAY_GAME)

        onDispose {
            sensorManager.unregisterListener(listener)
            moveSound?.release()
            onSound?.release()
            offSound?.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Image(
            painter = painterResource(id = R.drawable.fondo),
            contentDescription = "Fondo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // --- INICIO CAMBIO: BRILLO DE SABLE ---

            // 1. El "brillo" exterior (más ancho, con sombra de color)
            Box(
                modifier = Modifier
                    .width(45.dp) // Más ancho para el brillo
                    .height(animatedHeight)
                    .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                    .background(saberColor.copy(alpha = 0.85f)) // Color con transparencia
                    // Sombra del mismo color para el efecto "Glow"
                    .shadow(
                        elevation = 25.dp,
                        shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp),
                        spotColor = saberColor // ¡Importante!
                    )
            ) {
                // 2. El "núcleo" blanco interior (más delgado)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center) // Centrado dentro del brillo
                        .width(20.dp) // Más delgado
                        .height(animatedHeight)
                        .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                        .background(Color.White) // Núcleo siempre blanco
                )
            }

            // --- FIN CAMBIO: BRILLO DE SABLE ---

            Spacer(Modifier.height(8.dp))
            Image(
                painter = painterResource(id = R.drawable.empuniadura),
                contentDescription = "Empuñadura",
                modifier = Modifier
                    .size(130.dp)
                    .clickable {
                        saberOn = !saberOn
                        if (saberOn) {
                            onSound?.start()
                            // --- INICIO CAMBIO: VIBRACIÓN "ON" ---
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(
                                    200,
                                    VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                            // --- FIN CAMBIO: VIBRACIÓN "ON" ---
                        } else {
                            offSound?.start()
                            // --- INICIO CAMBIO: VIBRACIÓN "OFF" ---
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(
                                    100,
                                    VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                            // --- FIN CAMBIO: VIBRACIÓN "OFF" ---
                        }
                    }
            )
            Spacer(Modifier.height(50.dp))
        }
    }
}