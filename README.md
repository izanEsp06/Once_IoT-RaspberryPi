# 🏠 Once IoT · Plataforma Integral de Domótica, Seguridad, Telemetría y Multimedia con Raspberry Pi

Sistema completo de Internet de las Cosas (IoT) estructurado bajo una arquitectura cliente-servidor en red local, compuesto por una **aplicación móvil nativa para Android**, una **aplicación de escritorio para Windows (Compose for Desktop)** y un **nodo de control embebido en Raspberry Pi**. Diseñado siguiendo la identidad visual corporativa de **Talento Digital · Fundación ONCE** (con soporte dinámico para **Modo Claro y Modo Oscuro**) y desarrollado como proyecto práctico en el marco del **Máster en Internet of Things (IoT) de la Universitat Politècnica de València (UPV)** bajo el editor **UPV-IoT**.

---

## 📋 Índice

1. [Visión General y Arquitectura](#-visión-general-y-arquitectura)
2. [Funcionalidades del Sistema](#-funcionalidades-del-sistema)
3. [Stack Tecnológico](#-stack-tecnológico)
4. [Esquema de Conexión Hardware (GPIO)](#-esquema-de-conexión-hardware-gpio)
5. [Estructura del Proyecto](#-estructura-del-proyecto)
6. [Despliegue Paso a Paso desde Cero](#-despliegue-paso-a-paso-desde-cero)
    - [Parte 1: Instalación Automática en Raspberry Pi](#parte-1-instalación-automática-en-raspberry-pi)
    - [Parte 2: Compilación y Ejecución de la App Android](#parte-2-compilación-y-ejecución-de-la-app-android)
    - [Parte 3: Compilación e Instalador Personalizado de Escritorio (Windows)](#parte-3-compilación-e-instalador-personalizado-de-escritorio-windows)
    - [Actualización Rápida desde GitHub](#actualización-rápida-desde-github)
    - [Solución de Problemas Frecuentes (DHT11 y Empaquetado Windows)](#-solución-de-problemas-frecuentes)
7. [Especificación de la API REST](#-especificación-de-la-api-rest)
8. [Autoría y Contexto Académico](#-autoría-y-contexto-académico)

---

## 🎯 Visión General y Arquitectura

**Once IoT** establece un canal de comunicación bidireccional de baja latencia entre los clientes (**Android** y **Windows Desktop**) y una **Raspberry Pi** conectados a la misma red Wi-Fi/LAN mediante peticiones HTTP/JSON sobre el puerto `8000`:

```text
┌──────────────────────────────┐         HTTP / JSON (Puerto 8000)         ┌─────────────────────────────┐
│  Clientes Android & Windows  │ ◄───────────────────────────────────────► │     Nodo Raspberry Pi       │
│  (Kotlin + Jetpack Compose / │     POST /registro · POST /login          │     (FastAPI + Uvicorn)     │
│    Compose for Desktop)      │     GET /estado-completo (cada 800 ms)    │                             │
│                              │     POST /led/{nombre}/{estado}           │  • Control GPIO (4 LEDs)    │
│  • Login / Registro Oblig.   │     POST /alarma/{accion}                 │  • Alarma PIR (GPIO 25)     │
│  • Interfaz Material 3       │     POST /reproducir                      │  • DHT11 (GPIO 18 + caché)  │
│  • Voz (Android / Windows)   │     POST /parar-musica                    │  • HC-SR04 (GPIO 5 / 6)     │
│  • Tema Claro/Oscuro Auto    │                                           │  • Audio mpv / PipeWire     │
└──────────────────────────────┘                                           │  • SQLite3 (logs + usuarios)│
                                                                           └─────────────────────────────┘
```

1. **Capa de Presentación (Cliente Android):** Desarrollada en Kotlin con Jetpack Compose. Incorpora una **pantalla obligatoria de inicio de sesión y registro** con sesión persistente en `SharedPreferences`, gestión dinámica de dirección IP, captura de comandos de voz para **LEDs**, **alarma**, **sensores** y **música** mediante el micrófono del smartphone y sondeo periódico (*polling* cada **800 ms** mediante corrutinas) para actualizar en tiempo real la telemetría, la alarma PIR y el estado de los actuadores.
2. **Capa de Presentación (Cliente de Escritorio Windows):** Desarrollada en Kotlin con **Compose for Desktop** (`desktopApp`). Incorpora la misma **autenticación obligatoria** con sesión persistente en `java.util.prefs.Preferences`, un panel panorámico horizontal con barra lateral de navegación, botón de cierre de sesión, icono personalizado (`icono.png` / `icono.ico`), síntesis y reconocimiento de voz nativos de Windows mediante `System.Speech` (PowerShell), y empaquetado profesional con **Inno Setup**.
3. **Capa de Control y Servicio (Servidor Raspberry Pi):** Implementada en Python mediante `FastAPI` y ejecutada sobre `Uvicorn` como servicio del sistema (`systemd`). Gestiona la **autenticación local de usuarios** (tabla `usuarios` en SQLite con contraseñas cifradas mediante **SHA-256 + salt**), traduce las peticiones REST en señales eléctricas sobre los pines **GPIO**, monitoriza el **sensor PIR de movimiento**, consulta el sensor ambiental **DHT11** (con **caché de lectura de 2.5 s** para evitar saturación) y el ultrasónico **HC-SR04**, audita los recursos del hardware e interfaces conectadas, gestiona la reproducción de audio de YouTube y la sirena de alarma mediante **`mpv`** sobre **PipeWire (HDMI / Bluetooth)** y persiste los eventos en la base de datos relacional **SQLite**.

---

## ✨ Funcionalidades del Sistema

### 📱 Aplicación Móvil (Frontend Android)
- **Autenticación Obligatoria (Login y Registro Local):** Pantalla de acceso `AuthScreen` previa al panel principal. El usuario introduce la **IP de su Raspberry Pi**, su usuario y su contraseña para iniciar sesión o registrarse directamente en la base de datos SQLite de la propia placa (sin depender de servidores externos). La sesión se conserva en `SharedPreferences` y puede cerrarse desde el botón **Salir** de la cabecera.
- **Gestión de Conexión Dinámica:** Campo de configuración de IP local con persistencia en `SharedPreferences` y retroalimentación visual de estado en tiempo real (*Conectando...*, *Conectado* o *Sin conexión*), evitando bloqueos en la interfaz.
- **Control Individual y por Voz de Actuadores LED:** Interruptores independientes y sincronizados para el encendido y apagado de 4 diodos LED físicos (**Verde, Amarillo, Rojo y Blanco**), acompañados de indicadores luminosos de estado y un **botón de micrófono** para controlarlos por voz (por ejemplo: *"Enciende verde"*, *"Apaga rojo"* o *"Apaga todo"*).
- **Sistema de Alarma PIR en Tiempo Real:** Tarjeta dedicada para **armar, desarmar y silenciar** la alarma de movimiento. Muestra el estado dinámico (*Desarmada*, *Armada · Vigilando movimiento* o *⚠ ¡INTRUSO DETECTADO! Alarma sonando*) e incluye el botón **Silenciar Alarma** cuando se dispara la alerta.
- **Control Multimedia por Voz (Hands-Free):** Integración con el motor nativo de reconocimiento de voz de Android (`RecognizerIntent`) en español (`es-ES`) y gestión dinámica de permisos (`RECORD_AUDIO`) para solicitar canciones (*"Ponme la canción..."*) o detener la reproducción activa, además de respuesta hablada (`TextToSpeech`) para consultas de sensores.
- **Monitorización Ambiental y de Proximidad:** Visualización inmediata y estable de **Temperatura (`°C`)**, **Humedad relativa (`%`)** mediante sensor **DHT11** (respaldado por caché en el backend para evitar parpadeos a `--`) y **Distancia (`cm`)** mediante sensor **HC-SR04**.
- **Inventario de Dispositivos y Telemetría de Sistema:**
    - Descubrimiento automático y listado en tiempo real de sensores ambientales, **sensor de movimiento PIR**, actuadores GPIO, periféricos conectados por **USB** (`lsusb`), dispositivos **Bluetooth** emparejados (`bluetoothctl`) y disponibilidad de salida de audio **HDMI** (`aplay`).
    - Indicadores de carga del servidor Raspberry Pi (**porcentaje de uso de CPU**, **porcentaje de memoria RAM** y **almacenamiento libre/total en GB**).
- **Auditoría e Historial Persistente:** Visualización cronológica de los últimos 15 eventos de conmutación de los LEDs con marca de tiempo exacta.
- **Identidad Visual Corporativa Adaptativa:** Diseño bajo Material Design 3 basado en la paleta oficial de *Talento Digital · Fundación ONCE* (`#D90416`, `#4A4A4A`, `#FFD600`, `#00A651`, `#0088CE`), con logotipo vectorial dibujado mediante `Canvas` y adaptación automática al modo claro u oscuro del sistema operativo (`isSystemInDarkTheme()`).

### 🖥️ Aplicación de Escritorio (Frontend Windows · `desktopApp`)
- **Autenticación Obligatoria (`DesktopAuthScreen`):** Pantalla de inicio de sesión y registro integrada con la Raspberry Pi local. Guarda la sesión activa en `java.util.prefs.Preferences` (junto con la IP) e incluye el botón **Cerrar sesión (`@usuario`)** en el pie de la barra lateral.
- **Interfaz Panorámica con Barra Lateral:** Navegación estructurada por pestañas (**Inicio**, **Control**, **Sistema** e **Historial**) con indicador de estado de la Raspberry Pi en el pie lateral y alerta visual cuando salta la alarma PIR.
- **Control por Voz y Síntesis Nativa en Windows:** Reconocimiento de voz en español (`es-ES`) y respuestas habladas mediante `System.Speech` invocado desde PowerShell, además de entrada manual de comandos/canciones por texto.
- **Identidad Visual e Icono Propio:** Icono personalizado de ventana y barra de tareas (`icono.png` cargado mediante `BitmapPainter`), e icono nativo de Windows (`icono.ico`) integrado en el ejecutable, accesos directos y desinstalador.
- **Instalador Personalizado (Inno Setup):** Asistente en español (`OnceIoT-Setup-1.0.0.exe`) con pantalla de bienvenida personalizada (`DisableWelcomePage=no`), resumen de funcionalidades de **Once IoT**, color corporativo (`WizardImageBackColor=$1604D9` en formato BGR), banner lateral (`banner_lateral.bmp`), logo superior (`logo_pequeno.bmp`), metadatos oficiales (`UPV-IoT`), creación de acceso directo en el escritorio y apertura automática al finalizar.

### 🍓 Nodo Embebido y Backend (Raspberry Pi)
- **Autenticación Local Segura en SQLite:** Tabla `usuarios` integrada en `historial.db`. Las contraseñas nunca se almacenan en texto plano; se protegen con **hash SHA-256 + `salt` aleatorio** (`secrets.token_hex(16)`). Cualquier usuario con su propia Raspberry Pi en red local dispone de su propia base de datos de cuentas independiente, compartida automáticamente entre Android y Windows Desktop.
- **API REST Asíncrona:** Endpoints estructurados con validación de datos mediante `Pydantic` y códigos HTTP estándar (`400`, `401`, `409`).
- **Lectura Estable del DHT11 con Caché (2.5 s):** Dado que la app consulta `/estado-completo` cada **800 ms** y el DHT11 físico solo admite una lectura cada ~2 segundos, `main.py` incorpora una caché temporal (`ultima_temp`, `ultima_hum`, `ultima_lectura_dht`) que mantiene siempre el último valor válido y evita saturar el sensor o devolver `null`. Además, se inicializa con `adafruit_dht.DHT11(getattr(board, f"D{GPIO_DHT11}"))` **sin `use_pulseio=False`** para evitar lecturas vacías (`None`).
- **Alarma Sonora con `mpv`:** Al detectar movimiento estando armada, el sensor **PIR (`MotionSensor`)** dispara una onda senoidal continua (`mpv --no-video av://lavfi:sine=frequency=1000`) totalmente compatible con **PipeWire / HDMI / Bluetooth**, evitando los errores de dispositivo ALSA (`-524`). Al desarmar o silenciar, el proceso se detiene al instante mediante `.kill()`.
- **Abstracción de Hardware GPIO:** Control de salidas digitales y lectura de sensores compatible con Raspberry Pi 3/4/5 mediante `gpiozero` y el backend `lgpio`, con configuración centralizada de pines BCM en `main.py`.
- **Motor Multimedia PipeWire (HDMI y Bluetooth):** Búsqueda automatizada de pistas de audio en YouTube (`yt-dlp`) y reproducción directa sin vídeo (`mpv --no-video`) integrada con la sesión gráfica de PipeWire (`XDG_RUNTIME_DIR`).
- **Persistencia Ligera:** Registro transaccional de acciones y usuarios en base de datos **SQLite** (`historial.db`) sin requerir motores externos.
- **Alta Disponibilidad:** Despliegue automatizado mediante `instalar.sh` como demonio de sistema (`systemd`) con reinicio automático ante fallos y arranque desatendido al encender la placa.

---

## 🛠️ Stack Tecnológico

| Capa | Tecnologías y Librerías |
| :--- | :--- |
| **Aplicación Móvil (Android)** | Kotlin, Jetpack Compose, Material Design 3, Retrofit 2, Gson Converter, Kotlin Coroutines, Android Speech API, `SharedPreferences` |
| **Aplicación de Escritorio (Windows)** | Kotlin, Compose for Desktop (`1.7.3`), Material 3, Retrofit 2, Gson, Coroutines Swing, JDK 17 (Eclipse Adoptium + `jpackage`), `System.Speech`, `java.util.prefs.Preferences`, Inno Setup |
| **Backend y API (Raspberry Pi)** | Python 3, FastAPI, Uvicorn, Pydantic, SQLite3 (`logs_leds` + `usuarios`), `hashlib` / `secrets` (SHA-256 + salt), `psutil`, `systemd` |
| **Hardware y Multimedia** | `gpiozero` (`LED`, `DistanceSensor`, `MotionSensor`), `lgpio`, `adafruit-blinka`, `adafruit-circuitpython-dht` (DHT11), `mpv`, `alsa-utils`, `yt-dlp`, `PipeWire` |

---

## 🔌 Esquema de Conexión Hardware (GPIO)

> ⚠️ **Advertencia de Seguridad Eléctrica:** Desconecta siempre la alimentación USB-C de la Raspberry Pi antes de manipular el cableado sobre los pines GPIO. Asimismo, el pin `ECHO` del sensor ultrasónico **HC-SR04** opera a lógica de `5V`, mientras que los pines GPIO de la Raspberry Pi toleran un máximo de `3.3V`. Es imprescindible intercalar un **divisor de tensión** ($1\,\text{k}\Omega$ + $2\,\text{k}\Omega$) para proteger el pin `ECHO`.

Los números de GPIO (numeración BCM) son configurables directamente en la cabecera de `backend_raspberry/main.py`:

| Componente | Pin en el Componente | GPIO (BCM) | Especificaciones de Montaje |
| :--- | :--- | :--- | :--- |
| **LED Verde** | Ánodo (`+`) / Cátodo (`-`) | `17` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Amarillo** | Ánodo (`+`) / Cátodo (`-`) | `27` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Rojo** | Ánodo (`+`) / Cátodo (`-`) | `23` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Blanco** | Ánodo (`+`) / Cátodo (`-`) | `22` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **Sensor DHT11** | `VCC` / `DATA` / `GND` | `3.3V` / `18` / `GND` | Configurado en **`GPIO 18`** (en lugar de GPIO 4 para evitar conflicto con el módulo `w1-gpio` / 1-Wire). Si es sensor suelto de 4 pines, incluir resistencia *pull-up* de $10\,\text{k}\Omega$ entre `VCC` y `DATA` (el módulo en placa PCB de 3 pines ya la incluye). |
| **Sensor HC-SR04** | `VCC` / `TRIG` / `GND` | `5V` / `5` / `GND` | Alimentación y señal de disparo directo |
| **Sensor HC-SR04** | `ECHO` | `6` | `ECHO` $\rightarrow$ $1\,\text{k}\Omega$ $\rightarrow$ `GPIO 6` + $2\,\text{k}\Omega$ a `GND` |
| **Sensor PIR** | `VCC` / `OUT` / `GND` | `5V` (o `3.3V`) / `25` / `GND` | Configurado como `GPIO_PIR = 25` en `main.py` |

---

## 📂 Estructura del Proyecto

```text
Once_IoT/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml                  # Permisos INTERNET, RECORD_AUDIO y tráfico HTTP local
│       └── java/com/example/once_iot/
│           ├── MainActivity.kt                  # AuthScreen, UI Jetpack Compose, Alarma PIR, voz, temas y logo
│           └── RpiNetwork.kt                    # Modelos de datos (DTOs Auth + Estado), cliente Retrofit y endpoints
├── desktopApp/
│   ├── build.gradle.kts                         # Compose Desktop, JDK 17 (javaHome) y metadatos UPV-IoT
│   └── src/main/
│       ├── kotlin/com/example/once_iot/
│       │   ├── Main.kt                          # DesktopAuthScreen, Dashboard horizontal, sidebar, voz Windows e icono
│       │   └── RpiNetwork.kt                    # Cliente Retrofit y DTOs compartidos (Auth + Estado)
│       └── resources/
│           ├── icono.png                        # Icono de ventana y barra de tareas (Compose)
│           └── icono.ico                        # Icono nativo Windows para .exe, accesos directos e instalador
├── installer/
│   ├── OnceIoT.iss                              # Script Inno Setup personalizado (UPV-IoT / Once IoT)
│   ├── banner_lateral.bmp                       # Banner lateral de bienvenida (164×314 px)
│   ├── logo_pequeno.bmp                         # Logotipo pequeño de cabecera (55×58 px)
│   └── output/                                  # Ignorado en Git (.gitignore)
│       └── OnceIoT-Setup-1.0.0.exe              # Instalador final generado por Inno Setup
├── backend_raspberry/
│   ├── main.py                                  # Servidor FastAPI, Auth SQLite (SHA-256 + salt), GPIO, caché DHT11 y mpv
│   ├── requirements.txt                         # Dependencias Python (incluye adafruit-blinka y adafruit-circuitpython-dht)
│   └── instalar.sh                              # Script de instalación automática (alsa-utils y systemd)
├── .gitignore                                   # Excluye desktopApp/build/ e installer/output/
├── build.gradle.kts                             # Configuración de compilación y dependencias Android
└── README.md                                    # Documentación técnica del sistema
```

---

## 🚀 Despliegue Paso a Paso desde Cero

### Parte 1: Instalación Automática en Raspberry Pi

1. **Clonar el repositorio y ejecutar el instalador:**
   ```bash
   sudo apt update && sudo apt install -y git
   git clone https://github.com/izanEsp06/Once_IoT-RaspberryPi.git
   cd Once_IoT-RaspberryPi
   sed -i 's/\r$//' backend_raspberry/instalar.sh
   chmod +x backend_raspberry/instalar.sh
   ./backend_raspberry/instalar.sh
   ```
   El script crea el entorno virtual en `~/rpi_domotica`, instala todas las dependencias (incluidos `adafruit-blinka`, `adafruit-circuitpython-dht`, `mpv` y `alsa-utils`), configura el servicio `rpi-iot.service` con soporte para **PipeWire** (`XDG_RUNTIME_DIR`) y ajusta el volumen de salida al 100%.

2. **Verificar el estado del servicio y obtener la IP local:**
   ```bash
   sudo systemctl status rpi-iot.service
   hostname -I
   ```

3. **Salida de audio:**
    - PipeWire enruta el audio (tanto la música de YouTube como la alarma PIR con `mpv`) automáticamente hacia el monitor **HDMI** conectado o hacia cualquier dispositivo **Bluetooth** emparejado desde el escritorio de Raspberry Pi OS.

---

### Parte 2: Compilación y Ejecución de la App Android

1. Abre el proyecto **(Once IoT)** en **Android Studio** y espera a que Gradle sincronice todas las dependencias (`Retrofit` y `Gson`).
2. Asegura que `AndroidManifest.xml` declara los permisos de red y micrófono, así como `android:usesCleartextTraffic="true"` dentro de `<application>` para permitir peticiones HTTP en red local.
3. Ejecuta la aplicación en un emulador o dispositivo físico con **Run (`Shift + F10`)**, o genera el paquete de instalación desde **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Conecta el smartphone a la **misma red Wi-Fi** que la Raspberry Pi, introduce la IP obtenida con `hostname -I`, **regístrate** (o inicia sesión si ya creaste tu cuenta) y accede al panel.

---

### Parte 3: Compilación e Instalador Personalizado de Escritorio (Windows)

El módulo `desktopApp` está configurado con `jvmToolchain(17)` y `javaHome` apuntando a un **JDK 17 completo** (Eclipse Adoptium, que incluye `jpackage.exe`), además de los metadatos oficiales de **`UPV-IoT`** e iconos en `desktopApp/src/main/resources/`.

1. **Generar instaladores básicos o la carpeta portable desde PowerShell:**
   ```powershell
   # Carpeta portable lista para empaquetar con Inno Setup
   .\gradlew.bat :desktopApp:createDistributable

   # O paquetes directos generados por Gradle / jpackage
   .\gradlew.bat :desktopApp:packageExe
   .\gradlew.bat :desktopApp:packageMsi
   ```
   *(El resultado portable se guarda en `desktopApp\build\compose\binaries\main\app\OnceIoT\`.)*

2. **Generar el instalador profesional personalizado con Inno Setup:**
    - Abre **`installer\OnceIoT.iss`** con **Inno Setup Compiler**.
    - Pulsa **Build → Compile** (`F9`).
    - El instalador final **`OnceIoT-Setup-1.0.0.exe`** se genera en **`installer\output\`** con el icono corporativo, pantalla de bienvenida personalizada en español, color lateral rojo (`#D90416` en BGR: `$1604D9`), `banner_lateral.bmp` (`164×314 px`), `logo_pequeno.bmp` (`55×58 px`), acceso directo en el escritorio y **`UPV-IoT`** como editor en *Aplicaciones instaladas* de Windows.

3. **Nota sobre la firma de código y "Editor desconocido" en Windows:**
    - Aunque `AppPublisher=UPV-IoT` muestra **`UPV-IoT`** en *Configuración → Aplicaciones instaladas* y en las propiedades del archivo, la ventana de permisos (UAC) de Windows exige una **firma digital** para ocultar *"Editor desconocido"*.
    - Para demostraciones locales se puede firmar el `.exe` con un certificado autofirmado desde PowerShell como Administrador (`New-SelfSignedCertificate` + `Set-AuthenticodeSignature`). Para distribución pública en cualquier PC del mundo se requiere un certificado de firma de código comercial (OV/EV o Azure Trusted Signing) aplicado con `signtool.exe`.

4. **Control de versiones (`.gitignore`):**
    - Los archivos temporales de Gradle/`jpackage` y los instaladores compilados no se suben al repositorio gracias a las reglas en `.gitignore`:
      ```gitignore
      desktopApp/build/
      installer/output/
      ```

---

### Actualización Rápida desde GitHub

Si has subido cambios nuevos a GitHub desde Android Studio (`git push`), puedes actualizar la Raspberry Pi en un solo comando:

- **Cambios en `main.py` y/o dependencias (`requirements.txt`):**
  ```bash
  cd ~/Once_IoT-RaspberryPi && git checkout -- backend_raspberry/main.py && git pull && ~/rpi_domotica/venv/bin/pip install -r backend_raspberry/requirements.txt && cp backend_raspberry/main.py ~/rpi_domotica/main.py && sudo systemctl restart rpi-iot.service
  ```
- **Cambios en `instalar.sh`:**
  ```bash
  cd ~/Once_IoT-RaspberryPi && git pull && chmod +x backend_raspberry/instalar.sh && ./backend_raspberry/instalar.sh
  ```

---

### 🔧 Solución de Problemas Frecuentes

#### Sensor DHT11 en Raspberry Pi
- **`[Errno 16] Device or resource busy` en GPIO 4:** Ocurre si el kernel tiene cargado el módulo **1-Wire (`w1_gpio`)**, que reserva en exclusiva el GPIO 4. En este proyecto se solucionó moviendo el sensor a **`GPIO 18`**.
- **Lecturas `OK: None C | None %` con `adafruit_dht`:** Si se inicializa con `use_pulseio=False`, algunas versiones de la librería/placa se quedan devolviendo `None` tras el primer fallo. Asegúrate de mantener la línea sin ese parámetro:
  ```python
  dht_device = adafruit_dht.DHT11(getattr(board, f"D{GPIO_DHT11}"))
  ```
- **`DHT sensor not found, check wiring`:** Comprueba que estás probando con el Python del entorno virtual (`~/rpi_domotica/venv/bin/python`), que el servicio `rpi-iot.service` esté detenido durante la prueba manual y que el cable `DATA` esté firmemente conectado a **`GPIO 18`**.

#### Empaquetado Desktop en Windows
- **`'jpackage.exe' is missing` (`C:\Program Files\Android\Android Studio\jbr`):** El JBR integrado de Android Studio no incluye `jpackage.exe`. El proyecto lo soluciona fijando `javaHome` a un JDK 17 completo (Eclipse Adoptium) y `jvmToolchain(17)` en `desktopApp/build.gradle.kts`.
- **Error en PowerShell `\gradlew.bat`:** En PowerShell es obligatorio anteponer punto y barra: **`.\gradlew.bat :desktopApp:packageExe`**.
- **El archivo `.msi` muestra icono genérico:** Es normal en Windows; `iconFile` se aplica al ejecutable instalado (`OnceIoT.exe`), al acceso directo del escritorio (`shortcut = true`) y al menú Inicio. Para que el propio instalador también lleve tu icono, utiliza el instalador `.exe` generado con Inno Setup.

---

## 📡 Especificación de la API REST

El servidor expone una documentación interactiva autogenerada en `http://<IP_RASPBERRY>:8000/docs` con los siguientes endpoints:

| Método | Endpoint | Parámetros / Cuerpo | Respuesta / Función |
| :--- | :--- | :--- | :--- |
| `POST` | `/registro` | `{"usuario": "...", "password": "..."}` | Registra un nuevo usuario en SQLite (`usuarios`) con hash **SHA-256 + salt**. Mínimo 3 caracteres de usuario y 4 de contraseña. Devuelve `{"ok": true, "mensaje": "...", "usuario": "..."}` o `409` si ya existe. |
| `POST` | `/login` | `{"usuario": "...", "password": "..."}` | Valida las credenciales contra SQLite. Devuelve `{"ok": true, "mensaje": "...", "usuario": "..."}` o `401` si son incorrectas. |
| `GET` | `/estado-completo` | — | JSON con el estado booleano de los 4 LEDs, lecturas de sensores (DHT11 con caché de 2.5 s y HC-SR04), estado de la alarma (`alarma_armada`, `alarma_sonando`), telemetría (CPU/RAM/Disco), inventario de dispositivos e historial de eventos. |
| `POST` | `/led/{nombre}/{estado}` | `nombre`: `verde`, `amarillo`, `rojo`, `blanco`<br>`estado`: `on`, `off` | Activa o desactiva el pin GPIO correspondiente y registra la operación en SQLite. |
| `POST` | `/alarma/{accion}` | `accion`: `armar`, `desarmar`, `silenciar` | Controla el estado de la alarma PIR y detiene al instante el proceso `mpv` si está sonando. Devuelve `{"alarma_armada": bool, "alarma_sonando": bool}`. |
| `POST` | `/reproducir` | `{"consulta": "nombre"}` | Busca el audio en YouTube (`yt-dlp`) y lo reproduce sin vídeo mediante `mpv` sobre PipeWire (HDMI / Bluetooth). |
| `POST` | `/parar-musica` | — | Detiene inmediatamente cualquier reproducción de música activa. |

---

## 🎓 Autoría y Contexto Académico

- **Autores:** Izan Espinosa Servin, Yerai y Marcos
- **Contexto:** Proyecto desarrollado en el marco del **Máster en Internet of Things (IoT)** de la **Universitat Politècnica de València (UPV)**, aplicando la línea gráfica de **Talento Digital · Fundación ONCE**.