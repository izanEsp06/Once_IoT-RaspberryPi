package com.example.once_iot

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

// Paleta oficial Talento Digital · Fundación ONCE
val OnceRed = Color(0xFFD90416)
val TalentoAnthracite = Color(0xFF4A4A4A)
val TalentoYellow = Color(0xFFFFD600)
val TalentoGreen = Color(0xFF00A651)
val TalentoBlue = Color(0xFF0088CE)

// Superficies Modo Claro
val CardLightBg = Color(0xFFF7F8FA)
val CardBorderLight = Color(0xFFE2E5EC)

// Superficies Modo Oscuro
val DarkBg = Color(0xFF121316)
val CardDarkBg = Color(0xFF1E2026)
val CardBorderDark = Color(0xFF2E323C)
val TextDarkPrimary = Color(0xFFF2F4F7)

private val TalentoLightColorScheme = lightColorScheme(
    primary = OnceRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEBEE),
    onPrimaryContainer = OnceRed,
    secondary = TalentoBlue,
    onSecondary = Color.White,
    tertiary = TalentoGreen,
    background = Color.White,
    onBackground = TalentoAnthracite,
    surface = CardLightBg,
    onSurface = TalentoAnthracite,
    surfaceVariant = Color(0xFFECEFF4),
    onSurfaceVariant = Color(0xFF666666),
    outline = CardBorderLight
)

private val TalentoDarkColorScheme = darkColorScheme(
    primary = OnceRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A1016),
    onPrimaryContainer = Color(0xFFFFB3B8),
    secondary = TalentoBlue,
    onSecondary = Color.White,
    tertiary = TalentoGreen,
    background = DarkBg,
    onBackground = TextDarkPrimary,
    surface = CardDarkBg,
    onSurface = TextDarkPrimary,
    surfaceVariant = Color(0xFF282B33),
    onSurfaceVariant = Color(0xFFA0A6B1),
    outline = CardBorderDark
)

enum class AppTab(val titulo: String) {
    INICIO("Inicio"),
    CONTROL("Control"),
    SISTEMA("Sistema"),
    HISTORIAL("Historial")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val esModoOscuro = isSystemInDarkTheme()
            val esquemaColores = if (esModoOscuro) TalentoDarkColorScheme else TalentoLightColorScheme
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("rpi_prefs", Context.MODE_PRIVATE) }

            var usuarioLogueado by remember { mutableStateOf(prefs.getString("usuario_sesion", null)) }
            var ipGuardada by remember { mutableStateOf(prefs.getString("rpi_ip", "") ?: "") }

            MaterialTheme(colorScheme = esquemaColores) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (usuarioLogueado == null) {
                        AuthScreen(
                            esModoOscuro = esModoOscuro,
                            ipInicial = ipGuardada,
                            onAuthSuccess = { ipUsada, user ->
                                prefs.edit {
                                    putString("rpi_ip", ipUsada)
                                    putString("usuario_sesion", user)
                                }
                                ipGuardada = ipUsada
                                usuarioLogueado = user
                            }
                        )
                    } else {
                        DashboardScreen(
                            esModoOscuro = esModoOscuro,
                            usuarioActual = usuarioLogueado!!,
                            onLogout = {
                                prefs.edit { remove("usuario_sesion") }
                                usuarioLogueado = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    esModoOscuro: Boolean,
    ipInicial: String,
    onAuthSuccess: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val textoPrincipal = MaterialTheme.colorScheme.onBackground
    val textoSecundario = MaterialTheme.colorScheme.onSurfaceVariant

    var modoRegistro by remember { mutableStateOf(false) }
    var ip by remember { mutableStateOf(ipInicial) }
    var usuario by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(5.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoYellow))
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoGreen))
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoBlue))
            Box(Modifier.weight(1f).fillMaxHeight().background(OnceRed))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            BrandCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrebolLogoBadge(arcColor = if (esModoOscuro) Color(0xFFB0B5C0) else TalentoAnthracite)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = textoPrincipal, fontWeight = FontWeight.Bold)) {
                                append("talento ")
                            }
                            withStyle(SpanStyle(color = OnceRed, fontWeight = FontWeight.Bold)) {
                                append("digital")
                            }
                        },
                        fontSize = 24.sp
                    )
                    Text(
                        text = if (modoRegistro) "Crear cuenta · Once IoT" else "Iniciar sesión · Once IoT",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textoSecundario
                    )

                    OutlinedTextField(
                        value = ip,
                        onValueChange = { ip = it; errorMsg = null },
                        label = { Text("IP Raspberry Pi") },
                        placeholder = { Text("Ej: 192.168.1.50") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OnceRed,
                            focusedLabelColor = OnceRed,
                            cursorColor = OnceRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = usuario,
                        onValueChange = { usuario = it; errorMsg = null },
                        label = { Text("Usuario") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OnceRed,
                            focusedLabelColor = OnceRed,
                            cursorColor = OnceRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OnceRed,
                            focusedLabelColor = OnceRed,
                            cursorColor = OnceRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = OnceRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        enabled = !cargando,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OnceRed),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        onClick = {
                            val ipLimpia = ip.trim()
                            val userLimpio = usuario.trim()
                            val passLimpia = password.trim()
                            if (ipLimpia.isEmpty() || userLimpio.isEmpty() || passLimpia.isEmpty()) {
                                errorMsg = "Rellena IP, usuario y contraseña."
                                return@Button
                            }
                            cargando = true
                            errorMsg = null
                            scope.launch {
                                try {
                                    val api = RetrofitClient.getApi(ipLimpia)
                                    val req = AuthRequest(userLimpio, passLimpia)
                                    val resp = if (modoRegistro) api.registrar(req) else api.login(req)
                                    if (resp.isSuccessful && resp.body()?.ok == true) {
                                        onAuthSuccess(ipLimpia, resp.body()?.usuario ?: userLimpio)
                                    } else {
                                        errorMsg = when (resp.code()) {
                                            400 -> "Mín. 3 caracteres de usuario y 4 de contraseña."
                                            401 -> "Usuario o contraseña incorrectos."
                                            409 -> "Ese usuario ya existe."
                                            else -> "Error (${resp.code()}) al autenticar."
                                        }
                                    }
                                } catch (_: Exception) {
                                    errorMsg = "Sin conexión con $ipLimpia:8000"
                                } finally {
                                    cargando = false
                                }
                            }
                        }
                    ) {
                        Text(
                            text = when {
                                cargando -> "Conectando..."
                                modoRegistro -> "Registrarse"
                                else -> "Entrar"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(onClick = { modoRegistro = !modoRegistro; errorMsg = null }) {
                        Text(
                            text = if (modoRegistro) "¿Ya tienes cuenta? Inicia sesión"
                            else "¿No tienes cuenta? Regístrate aquí",
                            color = TalentoBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Suppress("SpellCheckingInspection")
@Composable
fun DashboardScreen(
    esModoOscuro: Boolean,
    usuarioActual: String,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rpi_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    val textoPrincipal = MaterialTheme.colorScheme.onBackground
    val textoSecundario = MaterialTheme.colorScheme.onSurfaceVariant
    val fondoApp = MaterialTheme.colorScheme.background
    val bordeTarjeta = MaterialTheme.colorScheme.outline

    var tabActual by remember { mutableStateOf(AppTab.INICIO) }

    var ipInput by remember { mutableStateOf(prefs.getString("rpi_ip", "") ?: "") }
    var ipActiva by remember { mutableStateOf(prefs.getString("rpi_ip", "") ?: "") }
    var intentoTrigger by remember { mutableIntStateOf(0) }

    var estado by remember { mutableStateOf<EstadoResponse?>(null) }
    var conectando by remember { mutableStateOf(false) }
    var conectado by remember { mutableStateOf(false) }
    var errorConexion by remember { mutableStateOf<String?>(null) }
    var ultimoComandoVoz by remember { mutableStateOf<String?>(null) }
    var respuestaVoz by remember { mutableStateOf<String?>(null) }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag("es-ES")
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    fun hablar(mensaje: String) {
        tts?.speak(mensaje, TextToSpeech.QUEUE_FLUSH, null, "once_iot_tts")
    }

    fun procesarComandoVoz(textoOriginal: String) {
        ultimoComandoVoz = textoOriginal
        val texto = textoOriginal.lowercase(Locale.forLanguageTag("es-ES"))
            .replace("á", "a").replace("é", "e").replace("í", "i")
            .replace("ó", "o").replace("ú", "u").trim()

        val pideTemp = texto.contains("temperatura") || texto.contains("grados") || texto.contains("calor") || texto.contains("frio")
        val pideHum = texto.contains("humedad")
        val pideDist = texto.contains("distancia")

        if (pideTemp && pideHum) {
            val t = estado?.sensor?.temperatura?.let { "$it °C" } ?: "sin lectura"
            val h = estado?.sensor?.humedad?.let { "$it %" } ?: "sin lectura"
            respuestaVoz = "Temperatura: $t · Humedad: $h"
            hablar("La temperatura es de $t y la humedad del $h")
            return
        }
        if (pideTemp) {
            val t = estado?.sensor?.temperatura?.let { "$it °C" } ?: "sin lectura"
            respuestaVoz = "Temperatura actual: $t"
            hablar("La temperatura actual es de $t")
            return
        }
        if (pideHum) {
            val h = estado?.sensor?.humedad?.let { "$it %" } ?: "sin lectura"
            respuestaVoz = "Humedad actual: $h"
            hablar("La humedad actual es del $h")
            return
        }
        if (pideDist) {
            val d = estado?.sensor?.distancia_cm?.let { "$it cm" } ?: "sin lectura"
            respuestaVoz = "Distancia actual: $d"
            hablar("La distancia actual es de $d")
            return
        }

        when {
            texto.contains("silencia") && texto.contains("alarma") -> {
                scope.launch {
                    try {
                        RetrofitClient.getApi(ipActiva).controlarAlarma("silenciar")
                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                    } catch (_: Exception) { }
                }
                respuestaVoz = "Alarma silenciada"
                hablar("Alarma silenciada")
                return
            }
            texto.contains("desarma") && texto.contains("alarma") -> {
                scope.launch {
                    try {
                        RetrofitClient.getApi(ipActiva).controlarAlarma("desarmar")
                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                    } catch (_: Exception) { }
                }
                respuestaVoz = "Alarma desarmada"
                hablar("Alarma desarmada")
                return
            }
            texto.contains("arma") && texto.contains("alarma") -> {
                scope.launch {
                    try {
                        RetrofitClient.getApi(ipActiva).controlarAlarma("armar")
                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                    } catch (_: Exception) { }
                }
                respuestaVoz = "Alarma armada"
                hablar("Alarma armada")
                return
            }
        }

        val accionLed = when {
            listOf("enciende", "encender", "prende", "activa", "on").any { texto.contains(it) } -> "on"
            listOf("apaga", "apagar", "desactiva", "off").any { texto.contains(it) } -> "off"
            else -> null
        }

        val coloresDetectados = mutableListOf<String>()
        if (listOf("todo", "todas", "todos", "luces").any { texto.contains(it) } &&
            listOf("verde", "amarill", "roj", "blanc").none { texto.contains(it) }
        ) {
            coloresDetectados.addAll(listOf("verde", "amarillo", "rojo", "blanco"))
        } else {
            if (texto.contains("verde")) coloresDetectados.add("verde")
            if (texto.contains("amarill")) coloresDetectados.add("amarillo")
            if (texto.contains("roj")) coloresDetectados.add("rojo")
            if (texto.contains("blanc")) coloresDetectados.add("blanco")
        }

        if (accionLed != null && coloresDetectados.isNotEmpty()) {
            val textoAccion = if (accionLed == "on") "Encendiendo" else "Apagando"
            respuestaVoz = "$textoAccion LED: ${coloresDetectados.joinToString(", ")}"
            scope.launch {
                try {
                    coloresDetectados.forEach { color ->
                        RetrofitClient.getApi(ipActiva).cambiarLed(color, accionLed)
                    }
                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                } catch (_: Exception) {
                    Toast.makeText(context, "Error enviando orden LED a la Pi", Toast.LENGTH_SHORT).show()
                }
            }
            return
        }

        if (texto.contains("para la musica") || texto.contains("deten la musica") || texto.contains("quita la musica") || texto == "para" || texto == "stop") {
            respuestaVoz = "Música detenida"
            scope.launch {
                try {
                    RetrofitClient.getApi(ipActiva).pararMusica()
                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                } catch (_: Exception) { }
            }
            return
        }

        val esMusica = listOf("pon", "reproduc", "cancion", "musica").any { texto.contains(it) }
        if (esMusica) {
            respuestaVoz = "Reproduciendo: $textoOriginal"
            scope.launch {
                try {
                    RetrofitClient.getApi(ipActiva).reproducirMusica(CancionRequest(textoOriginal))
                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                } catch (_: Exception) {
                    Toast.makeText(context, "Error enviando canción a la Pi", Toast.LENGTH_SHORT).show()
                }
            }
            return
        }

        respuestaVoz = "Prueba: \"Enciende verde\", \"¿Qué temperatura hace?\" o \"Ponme...\""
        Toast.makeText(
            context,
            "No entendí el comando. Prueba con LEDs, música, temperatura o humedad.",
            Toast.LENGTH_SHORT
        ).show()
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val textoReconocido = matches?.firstOrNull()
            if (!textoReconocido.isNullOrBlank() && ipActiva.isNotBlank()) {
                procesarComandoVoz(textoReconocido)
            }
        }
    }

    fun abrirMicrofonoUnificado() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag("es-ES"))
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Di: Enciende verde, Ponme una canción, ¿Qué temperatura hace?..."
            )
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Reconocimiento de voz no disponible", Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirMicrofonoUnificado()
        } else {
            Toast.makeText(context, "Permiso de micrófono denegado", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(ipActiva, intentoTrigger) {
        if (ipActiva.isBlank()) {
            conectando = false
            conectado = false
            errorConexion = null
            return@LaunchedEffect
        }

        conectando = true
        errorConexion = null
        var fallosConsecutivos = 0

        while (isActive) {
            try {
                val res = RetrofitClient.getApi(ipActiva).getEstado()
                estado = res
                conectando = false
                conectado = true
                errorConexion = null
                fallosConsecutivos = 0
            } catch (_: Exception) {
                fallosConsecutivos++
                if (fallosConsecutivos >= 3) {
                    conectando = false
                    conectado = false
                    errorConexion = "Sin conexión con $ipActiva:8000"
                }
            }
            delay(800.milliseconds)
        }
    }

    val alarmaSonando = estado?.alarma_sonando == true

    Scaffold(
        containerColor = fondoApp,
        bottomBar = {
            Surface(
                color = if (esModoOscuro) CardDarkBg else Color.White,
                shadowElevation = 8.dp
            ) {
                Column {
                    HorizontalDivider(color = bordeTarjeta, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppTab.entries.forEach { tab ->
                            val seleccionado = tab == tabActual
                            val colorTab = if (seleccionado) OnceRed else textoSecundario.copy(alpha = 0.7f)
                            val mostrarAlerta = tab == AppTab.CONTROL && alarmaSonando

                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { tabActual = tab }
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    TabVectorIcon(tab = tab, color = colorTab, modifier = Modifier.size(24.dp))
                                    if (mostrarAlerta) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(OnceRed)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.titulo,
                                    fontSize = 12.sp,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
                                    color = colorTab
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(fondoApp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(TalentoYellow))
                Box(Modifier.weight(1f).fillMaxHeight().background(TalentoGreen))
                Box(Modifier.weight(1f).fillMaxHeight().background(TalentoBlue))
                Box(Modifier.weight(1f).fillMaxHeight().background(OnceRed))
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = textoPrincipal, fontWeight = FontWeight.Bold)) {
                                    append("talento ")
                                }
                                withStyle(SpanStyle(color = OnceRed, fontWeight = FontWeight.Bold)) {
                                    append("digital")
                                }
                            },
                            fontSize = 26.sp
                        )
                        Text(
                            text = "Fundación ONCE · ${tabActual.titulo} · @$usuarioActual",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textoSecundario
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = onLogout) {
                            Text("Salir", color = OnceRed, fontWeight = FontWeight.Bold)
                        }
                        TrebolLogoBadge(arcColor = if (esModoOscuro) Color(0xFFB0B5C0) else TalentoAnthracite)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 2.dp, color = OnceRed)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tabActual) {
                    AppTab.INICIO -> {
                        item {
                            BrandCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = ipInput,
                                        onValueChange = { ipInput = it },
                                        label = { Text("IP Raspberry Pi") },
                                        placeholder = { Text("Ej: 192.168.1.50", color = textoSecundario) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = OnceRed,
                                            focusedLabelColor = OnceRed,
                                            unfocusedBorderColor = textoSecundario.copy(alpha = 0.5f),
                                            focusedTextColor = textoPrincipal,
                                            unfocusedTextColor = textoPrincipal,
                                            cursorColor = OnceRed
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        enabled = !conectando,
                                        onClick = {
                                            val limpia = ipInput.trim()
                                            if (limpia.isEmpty()) {
                                                Toast.makeText(context, "Introduce la IP de la Raspberry Pi", Toast.LENGTH_SHORT).show()
                                            } else {
                                                prefs.edit { putString("rpi_ip", limpia) }
                                                ipActiva = limpia
                                                intentoTrigger++
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = OnceRed,
                                            disabledContainerColor = OnceRed.copy(alpha = 0.6f),
                                            disabledContentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
                                    ) {
                                        Text(
                                            text = if (conectando) "Conectando..." else "Conectar",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (conectando || conectado || errorConexion != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    when {
                                        conectando -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = TalentoBlue
                                                )
                                                Text(
                                                    text = "Conectando con $ipActiva...",
                                                    color = TalentoBlue,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        conectado -> {
                                            Text(
                                                text = "● Conectado a $ipActiva:8000",
                                                color = TalentoGreen,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        errorConexion != null -> {
                                            Text(
                                                text = errorConexion!!,
                                                color = OnceRed,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            BrandCard {
                                Text("Control por Voz", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("LEDs, Música, Temperatura, Humedad y Alarma", fontSize = 12.sp, color = textoSecundario)
                                Spacer(modifier = Modifier.height(8.dp))

                                val cancion = estado?.cancion_actual
                                if (!cancion.isNullOrBlank()) {
                                    Text("Sonando: $cancion", color = TalentoGreen, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                if (ultimoComandoVoz != null) {
                                    Text("Escuchado: \"$ultimoComandoVoz\"", fontSize = 12.sp, color = textoSecundario)
                                }
                                if (respuestaVoz != null) {
                                    Text(respuestaVoz!!, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TalentoBlue)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = OnceRed),
                                        onClick = {
                                            if (ipActiva.isBlank()) {
                                                Toast.makeText(context, "Conecta primero a la Raspberry Pi", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            val permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                                            if (permiso == PackageManager.PERMISSION_GRANTED) {
                                                abrirMicrofonoUnificado()
                                            } else {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    ) {
                                        Text("\uD83C\uDFA4 Controlar por voz", fontWeight = FontWeight.Bold)
                                    }

                                    if (!cancion.isNullOrBlank()) {
                                        OutlinedButton(
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.5.dp, textoPrincipal.copy(alpha = 0.7f)),
                                            onClick = {
                                                if (ipActiva.isBlank()) return@OutlinedButton
                                                scope.launch {
                                                    try {
                                                        RetrofitClient.getApi(ipActiva).pararMusica()
                                                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                                                    } catch (_: Exception) { }
                                                }
                                            }
                                        ) {
                                            Text("Parar", color = textoPrincipal, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            BrandCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    val temp = estado?.sensor?.temperatura?.let { "$it °C" } ?: "-- °C"
                                    val hum = estado?.sensor?.humedad?.let { "$it %" } ?: "-- %"
                                    val dist = estado?.sensor?.distancia_cm?.let { "$it cm" } ?: "-- cm"

                                    SensorMetricCol("Temperatura", temp, OnceRed)
                                    SensorMetricCol("Humedad", hum, TalentoBlue)
                                    SensorMetricCol("Distancia", dist, TalentoGreen)
                                }
                            }
                        }
                    }

                    AppTab.CONTROL -> {
                        item {
                            BrandCard {
                                Text("Control de LED", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                Spacer(modifier = Modifier.height(8.dp))

                                val ledsMap = estado?.leds ?: linkedMapOf(
                                    "verde" to false, "amarillo" to false, "rojo" to false, "blanco" to false
                                )
                                ledsMap.forEach { (nombre, encendido) ->
                                    val colorLed = when (nombre.lowercase()) {
                                        "verde" -> TalentoGreen
                                        "amarillo" -> TalentoYellow
                                        "rojo" -> OnceRed
                                        "blanco" -> Color.White
                                        else -> TalentoBlue
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(if (encendido) colorLed else colorLed.copy(alpha = 0.25f))
                                                    .border(1.5.dp, if (nombre.lowercase() == "blanco") textoSecundario else colorLed, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text("LED ${nombre.replaceFirstChar { it.uppercase() }}", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = textoPrincipal)
                                        }
                                        Switch(
                                            checked = encendido,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = if (nombre.lowercase() == "blanco" && esModoOscuro) DarkBg else Color.White,
                                                checkedTrackColor = if (nombre.lowercase() == "blanco") (if (esModoOscuro) Color(0xFFE0E0E0) else TalentoAnthracite) else colorLed,
                                                uncheckedThumbColor = Color.White,
                                                uncheckedTrackColor = if (esModoOscuro) Color(0xFF3A3F4B) else Color(0xFFD0D5DD)
                                            ),
                                            onCheckedChange = { nuevoEstado ->
                                                if (ipActiva.isBlank()) {
                                                    Toast.makeText(context, "Conecta primero a la Raspberry Pi", Toast.LENGTH_SHORT).show()
                                                    return@Switch
                                                }
                                                val accion = if (nuevoEstado) "on" else "off"
                                                scope.launch {
                                                    try {
                                                        RetrofitClient.getApi(ipActiva).cambiarLed(nombre, accion)
                                                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                                                    } catch (_: Exception) { }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val armada = estado?.alarma_armada == true
                            val sonando = estado?.alarma_sonando == true

                            BrandCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Alarma PIR", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = when {
                                                sonando -> "⚠ ¡INTRUSO DETECTADO! Alarma sonando"
                                                armada -> "Armada · Vigilando movimiento"
                                                else -> "Desarmada"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = when {
                                                sonando -> OnceRed
                                                armada -> TalentoGreen
                                                else -> textoSecundario
                                            }
                                        )
                                    }

                                    Switch(
                                        checked = armada,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = if (sonando) OnceRed else TalentoGreen,
                                            uncheckedThumbColor = Color.White,
                                            uncheckedTrackColor = if (esModoOscuro) Color(0xFF3A3F4B) else Color(0xFFD0D5DD)
                                        ),
                                        onCheckedChange = { activar ->
                                            if (ipActiva.isBlank()) {
                                                Toast.makeText(context, "Conecta primero a la Raspberry Pi", Toast.LENGTH_SHORT).show()
                                                return@Switch
                                            }
                                            val accion = if (activar) "armar" else "desarmar"
                                            scope.launch {
                                                try {
                                                    RetrofitClient.getApi(ipActiva).controlarAlarma(accion)
                                                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, "Error controlando alarma", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    )
                                }

                                if (sonando) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = OnceRed),
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    RetrofitClient.getApi(ipActiva).controlarAlarma("silenciar")
                                                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                                                } catch (_: Exception) { }
                                            }
                                        }
                                    ) {
                                        Text("Silenciar Alarma", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    AppTab.SISTEMA -> {
                        item {
                            BrandCard {
                                Text("Sistema Raspberry Pi", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                Spacer(modifier = Modifier.height(8.dp))

                                val sys = estado?.sistema
                                if (sys != null) {
                                    RecursoBarra("CPU", sys.cpu_porcentaje, "${sys.cpu_porcentaje}%", OnceRed)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    RecursoBarra("RAM", sys.ram_porcentaje, "${sys.ram_porcentaje}%", TalentoBlue)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val pctDisco = ((sys.disco_total_gb - sys.disco_libre_gb) / sys.disco_total_gb) * 100f
                                    RecursoBarra("Disco Libre", pctDisco, "${sys.disco_libre_gb} GB libres / ${sys.disco_total_gb} GB", TalentoYellow)
                                } else {
                                    Text("Esperando datos del sistema...", color = textoSecundario)
                                }
                            }
                        }

                        item {
                            BrandCard {
                                Text("Dispositivos y Estadísticas", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                Spacer(modifier = Modifier.height(8.dp))

                                val listaDisp = estado?.dispositivos ?: emptyList()
                                if (listaDisp.isEmpty()) {
                                    Text(
                                        text = when {
                                            ipActiva.isBlank() -> "Introduce una IP en Inicio para ver los dispositivos."
                                            conectando -> "Buscando dispositivos en la Raspberry Pi..."
                                            else -> "Esperando conexión con la Raspberry Pi..."
                                        },
                                        color = textoSecundario,
                                        fontSize = 14.sp
                                    )
                                } else {
                                    listaDisp.forEach { disp ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(disp.nombre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textoPrincipal)
                                                Text(disp.tipo, fontSize = 12.sp, color = textoSecundario)
                                            }
                                            Text(disp.valor, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (disp.activo) TalentoGreen else textoSecundario)
                                        }
                                        HorizontalDivider(color = bordeTarjeta)
                                    }
                                }
                            }
                        }
                    }

                    AppTab.HISTORIAL -> {
                        item {
                            Text("Historial de LED", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                        }

                        val listaHistorial = estado?.historial ?: emptyList()
                        if (listaHistorial.isEmpty()) {
                            item {
                                Text("Sin registros todavía.", color = textoSecundario, fontSize = 14.sp)
                            }
                        } else {
                            items(listaHistorial) { log ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, bordeTarjeta)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("LED ${log.led.uppercase()}", fontWeight = FontWeight.Bold, color = textoPrincipal)
                                            Text(log.fecha, fontSize = 12.sp, color = textoSecundario)
                                        }
                                        val colorEstado = if (log.accion == "ENCENDIDO") TalentoGreen else OnceRed
                                        Text(log.accion, color = colorEstado, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabVectorIcon(tab: AppTab, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)

        when (tab) {
            AppTab.INICIO -> {
                val roof = Path().apply {
                    moveTo(w * 0.14f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.48f)
                }
                drawPath(roof, color = color, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.24f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.44f)
                }
                drawPath(body, color = color, style = stroke)
                drawLine(color = color, start = Offset(w * 0.50f, h * 0.84f), end = Offset(w * 0.50f, h * 0.62f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            }
            AppTab.CONTROL -> {
                val ys = listOf(h * 0.26f, h * 0.50f, h * 0.74f)
                val knobs = listOf(w * 0.34f, w * 0.68f, w * 0.44f)
                ys.forEachIndexed { i, y ->
                    drawLine(color = color, start = Offset(w * 0.16f, y), end = Offset(w * 0.84f, y), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
                    drawCircle(color = color, radius = w * 0.10f, center = Offset(knobs[i], y))
                }
            }
            AppTab.SISTEMA -> {
                val barWidth = w * 0.16f
                val corner = CornerRadius(w * 0.04f, w * 0.04f)
                drawRoundRect(color = color, topLeft = Offset(w * 0.16f, h * 0.52f), size = Size(barWidth, h * 0.32f), cornerRadius = corner)
                drawRoundRect(color = color, topLeft = Offset(w * 0.42f, h * 0.22f), size = Size(barWidth, h * 0.62f), cornerRadius = corner)
                drawRoundRect(color = color, topLeft = Offset(w * 0.68f, h * 0.38f), size = Size(barWidth, h * 0.46f), cornerRadius = corner)
            }
            AppTab.HISTORIAL -> {
                val ys = listOf(h * 0.28f, h * 0.50f, h * 0.72f)
                ys.forEach { y ->
                    drawCircle(color = color, radius = w * 0.055f, center = Offset(w * 0.20f, y))
                    drawLine(color = color, start = Offset(w * 0.36f, y), end = Offset(w * 0.84f, y), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun BrandCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun TrebolLogoBadge(arcColor: Color) {
    Canvas(modifier = Modifier.size(50.dp)) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val strokeAncho = w * 0.085f

        rotate(degrees = 45f, pivot = center) {
            val armLength = w * 0.27f
            val armThickness = w * 0.145f
            val gap = w * 0.015f
            val corner = CornerRadius(armThickness / 2f, armThickness / 2f)
            drawRoundRect(TalentoYellow, Offset(center.x - armLength - gap, center.y - armThickness / 2f), Size(armLength, armThickness), corner)
            drawRoundRect(TalentoGreen, Offset(center.x - armThickness / 2f, center.y - armLength - gap), Size(armThickness, armLength), corner)
            drawRoundRect(TalentoBlue, Offset(center.x - armThickness / 2f, center.y + gap), Size(armThickness, armLength), corner)
            drawRoundRect(OnceRed, Offset(center.x + gap, center.y - armThickness / 2f), Size(armLength, armThickness), corner)
        }

        val radius = w * 0.44f
        drawArc(arcColor, 48f, 312f, false, Offset(center.x - radius, center.y - radius), Size(radius * 2f, radius * 2f), style = Stroke(strokeAncho * 0.65f, cap = StrokeCap.Round))
        drawCircle(arcColor, strokeAncho * 0.72f, Offset(center.x + radius * 0.84f, center.y + radius * 0.46f))
    }
}

@Composable
fun SensorMetricCol(titulo: String, valor: String, acento: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(titulo, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(valor, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = acento)
    }
}

@Composable
fun RecursoBarra(titulo: String, porcentaje: Float, textoDetalle: String, colorBarra: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(titulo, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground)
            Text(textoDetalle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (porcentaje / 100f).coerceIn(0f, 1f) },
            color = colorBarra,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
        )
    }
}