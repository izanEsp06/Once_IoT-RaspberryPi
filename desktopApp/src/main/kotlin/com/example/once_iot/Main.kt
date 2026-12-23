package com.example.once_iot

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
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.prefs.Preferences
import kotlin.time.Duration.Companion.milliseconds

val OnceRed = Color(0xFFD90416)
val TalentoAnthracite = Color(0xFF4A4A4A)
val TalentoYellow = Color(0xFFFFD600)
val TalentoGreen = Color(0xFF00A651)
val TalentoBlue = Color(0xFF0088CE)

val CardLightBg = Color(0xFFF7F8FA)
val SidebarLightBg = Color(0xFFF0F2F6)
val CardBorderLight = Color(0xFFE2E5EC)

val DarkBg = Color(0xFF121316)
val SidebarDarkBg = Color(0xFF181A1F)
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

suspend fun hablarEnWindows(mensaje: String) = withContext(Dispatchers.IO) {
    try {
        val textoSeguro = mensaje.replace("'", "''")
        val cmd = """
            Add-Type -AssemblyName System.Speech;
            ${'$'}synth = New-Object System.Speech.Synthesis.SpeechSynthesizer;
            ${'$'}synth.Speak('$textoSeguro');
        """.trimIndent()
        ProcessBuilder("powershell", "-NoProfile", "-Command", cmd).start().waitFor()
    } catch (_: Exception) { }
}

suspend fun escucharEnWindows(): String? = withContext(Dispatchers.IO) {
    try {
        val script = """
            Add-Type -AssemblyName System.Speech;
            ${'$'}rec = New-Object System.Speech.Recognition.SpeechRecognitionEngine([System.Globalization.CultureInfo]::new('es-ES'));
            ${'$'}rec.SetInputToDefaultAudioDevice();
            ${'$'}rec.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar));
            ${'$'}res = ${'$'}rec.Recognize([TimeSpan]::FromSeconds(8));
            if (${'$'}res -ne ${'$'}null) { Write-Output ${'$'}res.Text }
        """.trimIndent()
        val process = ProcessBuilder("powershell", "-NoProfile", "-Command", script)
            .redirectErrorStream(true)
            .start()
        val salida = process.inputStream.bufferedReader().readText().trim()
        process.waitFor()
        if (salida.isNotBlank()) salida else null
    } catch (_: Exception) {
        null
    }
}

fun main() = application {
    val windowState = rememberWindowState(
        placement = WindowPlacement.Maximized,
        width = 1280.dp,
        height = 720.dp
    )

    Window(
        onCloseRequest = ::exitApplication,
        title = "Once IoT · Panel de Escritorio",
        state = windowState,
        icon = BitmapPainter(useResource("icono.png", ::loadImageBitmap))
    ) {
        val esModoOscuro = isSystemInDarkTheme()
        val esquemaColores = if (esModoOscuro) TalentoDarkColorScheme else TalentoLightColorScheme
        val prefs = remember { Preferences.userRoot().node("once_iot_desktop") }

        var usuarioLogueado by remember { mutableStateOf(prefs.get("usuario_sesion", null)) }
        var ipGuardada by remember { mutableStateOf(prefs.get("rpi_ip", "")) }

        MaterialTheme(colorScheme = esquemaColores) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                if (usuarioLogueado == null) {
                    DesktopAuthScreen(
                        esModoOscuro = esModoOscuro,
                        ipInicial = ipGuardada,
                        onAuthSuccess = { ipUsada, user ->
                            prefs.put("rpi_ip", ipUsada)
                            prefs.put("usuario_sesion", user)
                            ipGuardada = ipUsada
                            usuarioLogueado = user
                        }
                    )
                } else {
                    DesktopDashboardScreen(
                        esModoOscuro = esModoOscuro,
                        usuarioActual = usuarioLogueado!!,
                        onLogout = {
                            prefs.remove("usuario_sesion")
                            usuarioLogueado = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DesktopAuthScreen(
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().height(5.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoYellow))
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoGreen))
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoBlue))
            Box(Modifier.weight(1f).fillMaxHeight().background(OnceRed))
        }

        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Card(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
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
                        text = if (modoRegistro) "Crear cuenta · Once IoT Desktop" else "Iniciar sesión · Once IoT Desktop",
                        fontSize = 14.sp,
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
                        Text(errorMsg!!, color = OnceRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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

@Composable
fun DesktopDashboardScreen(
    esModoOscuro: Boolean,
    usuarioActual: String,
    onLogout: () -> Unit
) {
    val prefs = remember { Preferences.userRoot().node("once_iot_desktop") }
    val scope = rememberCoroutineScope()

    val textoPrincipal = MaterialTheme.colorScheme.onBackground
    val textoSecundario = MaterialTheme.colorScheme.onSurfaceVariant
    val fondoApp = MaterialTheme.colorScheme.background
    val fondoSidebar = if (esModoOscuro) SidebarDarkBg else SidebarLightBg
    val bordeTarjeta = MaterialTheme.colorScheme.outline

    var tabActual by remember { mutableStateOf(AppTab.INICIO) }

    var ipInput by remember { mutableStateOf(prefs.get("rpi_ip", "")) }
    var ipActiva by remember { mutableStateOf(prefs.get("rpi_ip", "")) }
    var intentoTrigger by remember { mutableIntStateOf(0) }

    var estado by remember { mutableStateOf<EstadoResponse?>(null) }
    var conectando by remember { mutableStateOf(false) }
    var conectado by remember { mutableStateOf(false) }
    var errorConexion by remember { mutableStateOf<String?>(null) }

    var escuchando by remember { mutableStateOf(false) }
    var ultimoComandoVoz by remember { mutableStateOf<String?>(null) }
    var comandoInput by remember { mutableStateOf("") }
    var respuestaComando by remember { mutableStateOf<String?>(null) }

    fun procesarComando(textoOriginal: String) {
        ultimoComandoVoz = textoOriginal
        val texto = textoOriginal.lowercase(Locale.forLanguageTag("es-ES"))
            .replace("á", "a").replace("é", "e").replace("í", "i")
            .replace("ó", "o").replace("ú", "u").trim()

        if (ipActiva.isBlank()) {
            respuestaComando = "Conecta primero a la Raspberry Pi"
            return
        }

        val pideTemp = texto.contains("temperatura") || texto.contains("grados") || texto.contains("calor") || texto.contains("frio")
        val pideHum = texto.contains("humedad")
        val pideDist = texto.contains("distancia")

        if (pideTemp && pideHum) {
            val t = estado?.sensor?.temperatura?.let { "$it °C" } ?: "sin lectura"
            val h = estado?.sensor?.humedad?.let { "$it %" } ?: "sin lectura"
            respuestaComando = "Temperatura: $t · Humedad: $h"
            scope.launch { hablarEnWindows("La temperatura es de $t y la humedad del $h") }
            return
        }
        if (pideTemp) {
            val t = estado?.sensor?.temperatura?.let { "$it °C" } ?: "sin lectura"
            respuestaComando = "Temperatura actual: $t"
            scope.launch { hablarEnWindows("La temperatura actual es de $t") }
            return
        }
        if (pideHum) {
            val h = estado?.sensor?.humedad?.let { "$it %" } ?: "sin lectura"
            respuestaComando = "Humedad actual: $h"
            scope.launch { hablarEnWindows("La humedad actual es del $h") }
            return
        }
        if (pideDist) {
            val d = estado?.sensor?.distancia_cm?.let { "$it cm" } ?: "sin lectura"
            respuestaComando = "Distancia actual: $d"
            scope.launch { hablarEnWindows("La distancia actual es de $d") }
            return
        }

        when {
            texto.contains("silencia") && texto.contains("alarma") -> {
                scope.launch {
                    try {
                        RetrofitClient.getApi(ipActiva).controlarAlarma("silenciar")
                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                    } catch (_: Exception) { }
                    hablarEnWindows("Alarma silenciada")
                }
                respuestaComando = "Alarma silenciada"
                return
            }
            texto.contains("desarma") && texto.contains("alarma") -> {
                scope.launch {
                    try {
                        RetrofitClient.getApi(ipActiva).controlarAlarma("desarmar")
                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                    } catch (_: Exception) { }
                    hablarEnWindows("Alarma desarmada")
                }
                respuestaComando = "Alarma desarmada"
                return
            }
            texto.contains("arma") && texto.contains("alarma") -> {
                scope.launch {
                    try {
                        RetrofitClient.getApi(ipActiva).controlarAlarma("armar")
                        estado = RetrofitClient.getApi(ipActiva).getEstado()
                    } catch (_: Exception) { }
                    hablarEnWindows("Alarma armada")
                }
                respuestaComando = "Alarma armada"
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
            respuestaComando = "$textoAccion LED: ${coloresDetectados.joinToString(", ")}"
            scope.launch {
                try {
                    coloresDetectados.forEach { color ->
                        RetrofitClient.getApi(ipActiva).cambiarLed(color, accionLed)
                    }
                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                } catch (_: Exception) {
                    respuestaComando = "Error enviando orden LED a la Pi"
                }
            }
            return
        }

        if (texto.contains("para la musica") || texto.contains("deten la musica") || texto.contains("quita la musica") || texto == "para" || texto == "stop") {
            respuestaComando = "Música detenida"
            scope.launch {
                try {
                    RetrofitClient.getApi(ipActiva).pararMusica()
                    estado = RetrofitClient.getApi(ipActiva).getEstado()
                } catch (_: Exception) { }
            }
            return
        }

        respuestaComando = "Reproduciendo: $textoOriginal"
        scope.launch {
            try {
                RetrofitClient.getApi(ipActiva).reproducirMusica(CancionRequest(textoOriginal))
                estado = RetrofitClient.getApi(ipActiva).getEstado()
            } catch (_: Exception) {
                respuestaComando = "Error enviando canción a la Pi"
            }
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

    Column(modifier = Modifier.fillMaxSize().background(fondoApp)) {
        Row(modifier = Modifier.fillMaxWidth().height(5.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoYellow))
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoGreen))
            Box(Modifier.weight(1f).fillMaxHeight().background(TalentoBlue))
            Box(Modifier.weight(1f).fillMaxHeight().background(OnceRed))
        }

        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(245.dp)
                    .fillMaxHeight()
                    .background(fondoSidebar)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TrebolLogoBadge(arcColor = if (esModoOscuro) Color(0xFFB0B5C0) else TalentoAnthracite)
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
                                fontSize = 18.sp
                            )
                            Text("Once IoT Desktop", fontSize = 12.sp, color = textoSecundario)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = bordeTarjeta)
                    Spacer(modifier = Modifier.height(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppTab.entries.forEach { tab ->
                            val seleccionado = tab == tabActual
                            val colorTexto = if (seleccionado) Color.White else textoPrincipal
                            val colorIcono = if (seleccionado) Color.White else textoSecundario
                            val bgItem = if (seleccionado) OnceRed else Color.Transparent
                            val mostrarAlerta = tab == AppTab.CONTROL && alarmaSonando

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgItem)
                                    .clickable { tabActual = tab }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TabVectorIcon(tab = tab, color = colorIcono, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = tab.titulo,
                                        fontSize = 14.sp,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                                        color = colorTexto
                                    )
                                }
                                if (mostrarAlerta) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (seleccionado) Color.White else OnceRed)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, bordeTarjeta),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Estado Raspberry Pi", fontSize = 11.sp, color = textoSecundario)
                            Spacer(modifier = Modifier.height(4.dp))
                            val (labelEstado, colorEstado) = when {
                                conectado -> "● Conectado" to TalentoGreen
                                conectando -> "● Conectando..." to TalentoBlue
                                errorConexion != null -> "● Sin conexión" to OnceRed
                                else -> "● Desconectado" to textoSecundario
                            }
                            Text(labelEstado, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorEstado)
                            if (ipActiva.isNotBlank()) {
                                Text("$ipActiva:8000", fontSize = 11.sp, color = textoSecundario)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OnceRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cerrar sesión (@$usuarioActual)", color = OnceRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(bordeTarjeta))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 28.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(tabActual.titulo, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = textoPrincipal)
                        Text("Fundación ONCE · Panel de Control Raspberry Pi", fontSize = 13.sp, color = textoSecundario)
                    }
                    if (alarmaSonando) {
                        Surface(shape = RoundedCornerShape(10.dp), color = OnceRed) {
                            Text(
                                text = "⚠ ALARMA PIR ACTIVA",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 2.dp, color = OnceRed)
                Spacer(modifier = Modifier.height(20.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (tabActual) {
                        AppTab.INICIO -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        BrandCard {
                                            Text("Conexión con Raspberry Pi", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textoPrincipal)
                                            Spacer(modifier = Modifier.height(10.dp))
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
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Button(
                                                    enabled = !conectando,
                                                    onClick = {
                                                        val limpia = ipInput.trim()
                                                        if (limpia.isNotEmpty()) {
                                                            prefs.put("rpi_ip", limpia)
                                                            ipActiva = limpia
                                                            intentoTrigger++
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = OnceRed),
                                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
                                                ) {
                                                    Text(if (conectando) "Conectando..." else "Conectar", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            if (errorConexion != null) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(errorConexion!!, color = OnceRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }

                                        BrandCard {
                                            Text("Sensores Ambientales", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textoPrincipal)
                                            Spacer(modifier = Modifier.height(14.dp))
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

                                    Column(modifier = Modifier.weight(1f)) {
                                        BrandCard {
                                            Text("Control por Voz y Música", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textoPrincipal)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("LEDs, Música, Temperatura, Humedad y Alarma", fontSize = 12.sp, color = textoSecundario)
                                            Spacer(modifier = Modifier.height(10.dp))

                                            val cancion = estado?.cancion_actual
                                            if (!cancion.isNullOrBlank()) {
                                                Text("Sonando: $cancion", color = TalentoGreen, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }

                                            if (ultimoComandoVoz != null) {
                                                Text("Último comando: \"$ultimoComandoVoz\"", fontSize = 12.sp, color = textoSecundario)
                                            }

                                            if (respuestaComando != null) {
                                                Text(respuestaComando!!, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TalentoBlue)
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    modifier = Modifier.weight(1f),
                                                    enabled = !escuchando,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = OnceRed),
                                                    contentPadding = PaddingValues(vertical = 14.dp),
                                                    onClick = {
                                                        if (ipActiva.isBlank()) {
                                                            respuestaComando = "Conecta primero a la Raspberry Pi"
                                                            return@Button
                                                        }
                                                        scope.launch {
                                                            escuchando = true
                                                            respuestaComando = "Escuchando por el micrófono del PC..."
                                                            val texto = escucharEnWindows()
                                                            escuchando = false
                                                            if (!texto.isNullOrBlank()) {
                                                                procesarComando(texto)
                                                            } else {
                                                                respuestaComando = "No se detectó voz. Revisa tu micrófono en Windows."
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text(if (escuchando) "Escuchando..." else "Controlar por voz", fontWeight = FontWeight.Bold)
                                                }

                                                if (!cancion.isNullOrBlank()) {
                                                    OutlinedButton(
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.5.dp, textoPrincipal.copy(alpha = 0.7f)),
                                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                                        onClick = {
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

                                            Spacer(modifier = Modifier.height(12.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = comandoInput,
                                                    onValueChange = { comandoInput = it },
                                                    placeholder = { Text("O escribe un comando o canción...") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = TalentoAnthracite),
                                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                                                    onClick = {
                                                        if (comandoInput.isNotBlank()) {
                                                            procesarComando(comandoInput)
                                                            comandoInput = ""
                                                        }
                                                    }
                                                ) {
                                                    Text("Enviar", fontWeight = FontWeight.Bold, color = Color.White)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AppTab.CONTROL -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BrandCard {
                                            Text("Control de LED", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                            Spacer(modifier = Modifier.height(10.dp))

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
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(18.dp)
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
                                                            checkedTrackColor = if (nombre.lowercase() == "blanco") (if (esModoOscuro) Color(0xFFE0E0E0) else TalentoAnthracite) else colorLed
                                                        ),
                                                        onCheckedChange = { nuevoEstado ->
                                                            if (ipActiva.isBlank()) return@Switch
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

                                    Column(modifier = Modifier.weight(1f)) {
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
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = when {
                                                            sonando -> "⚠ ¡INTRUSO DETECTADO! Alarma sonando"
                                                            armada -> "Armada · Vigilando movimiento"
                                                            else -> "Desarmada"
                                                        },
                                                        fontSize = 14.sp,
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
                                                        checkedTrackColor = if (sonando) OnceRed else TalentoGreen
                                                    ),
                                                    onCheckedChange = { activar ->
                                                        if (ipActiva.isBlank()) return@Switch
                                                        val accion = if (activar) "armar" else "desarmar"
                                                        scope.launch {
                                                            try {
                                                                RetrofitClient.getApi(ipActiva).controlarAlarma(accion)
                                                                estado = RetrofitClient.getApi(ipActiva).getEstado()
                                                            } catch (_: Exception) { }
                                                        }
                                                    }
                                                )
                                            }

                                            if (sonando) {
                                                Spacer(modifier = Modifier.height(14.dp))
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
                            }
                        }

                        AppTab.SISTEMA -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BrandCard {
                                            Text("Sistema Raspberry Pi", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                            Spacer(modifier = Modifier.height(12.dp))

                                            val sys = estado?.sistema
                                            if (sys != null) {
                                                RecursoBarra("CPU", sys.cpu_porcentaje, "${sys.cpu_porcentaje}%", OnceRed)
                                                Spacer(modifier = Modifier.height(12.dp))
                                                RecursoBarra("RAM", sys.ram_porcentaje, "${sys.ram_porcentaje}%", TalentoBlue)
                                                Spacer(modifier = Modifier.height(12.dp))
                                                val pctDisco = ((sys.disco_total_gb - sys.disco_libre_gb) / sys.disco_total_gb) * 100f
                                                RecursoBarra("Disco Libre", pctDisco, "${sys.disco_libre_gb} GB libres / ${sys.disco_total_gb} GB", TalentoYellow)
                                            } else {
                                                Text("Esperando datos del sistema...", color = textoSecundario)
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        BrandCard {
                                            Text("Dispositivos y Estadísticas", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textoPrincipal)
                                            Spacer(modifier = Modifier.height(10.dp))

                                            val listaDisp = estado?.dispositivos ?: emptyList()
                                            if (listaDisp.isEmpty()) {
                                                Text("Conecta en Inicio para ver los dispositivos.", color = textoSecundario, fontSize = 14.sp)
                                            } else {
                                                listaDisp.forEach { disp ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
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
                            }
                        }

                        AppTab.HISTORIAL -> {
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
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("LED ${log.led.uppercase()}", fontWeight = FontWeight.Bold, color = textoPrincipal)
                                                Text(log.fecha, fontSize = 12.sp, color = textoSecundario)
                                            }
                                            Text(log.accion, color = if (log.accion == "ENCENDIDO") TalentoGreen else OnceRed, fontWeight = FontWeight.Bold)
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
        Column(modifier = Modifier.padding(20.dp), content = content)
    }
}

@Composable
fun TrebolLogoBadge(arcColor: Color) {
    Canvas(modifier = Modifier.size(44.dp)) {
        val w = size.width
        val center = Offset(w / 2f, size.height / 2f)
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
        Spacer(modifier = Modifier.height(4.dp))
        Text(valor, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = acento)
    }
}

@Composable
fun RecursoBarra(titulo: String, porcentaje: Float, textoDetalle: String, colorBarra: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(titulo, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground)
            Text(textoDetalle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (porcentaje / 100f).coerceIn(0f, 1f) },
            color = colorBarra,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape)
        )
    }
}