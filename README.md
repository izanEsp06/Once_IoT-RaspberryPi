# 🏠 Once IoT · Plataforma Integral de Domótica, Telemetría y Multimedia con Raspberry Pi

Sistema completo de Internet de las Cosas (IoT) estructurado bajo una arquitectura cliente-servidor en red local, compuesto por una **aplicación móvil nativa para Android** y un **nodo de control embebido en Raspberry Pi**. Diseñado siguiendo la identidad visual corporativa de **Talento Digital · Fundación ONCE** (con soporte dinámico para **Modo Claro y Modo Oscuro**) y desarrollado como proyecto práctico en el marco del **Máster en Internet of Things (IoT) de la Universitat Politècnica de València (UPV)**.

---

## 📋 Índice

1. [Visión General y Arquitectura](#-visión-general-y-arquitectura)
2. [Funcionalidades del Sistema](#-funcionalidades-del-sistema)
3. [Stack Tecnológico](#-stack-tecnológico)
4. [Esquema de Conexión Hardware (GPIO)](#-esquema-de-conexión-hardware-gpio)
5. [Estructura del Proyecto](#-estructura-del-proyecto)
6. [Despliegue Paso a Paso desde Cero](#-despliegue-paso-a-paso-desde-cero)
  - [Parte 1: Instalación y Configuración en Raspberry Pi](#parte-1-instalación-y-configuración-en-raspberry-pi)
  - [Parte 2: Compilación y Ejecución de la App Android](#parte-2-compilación-y-ejecución-de-la-app-android)
7. [Especificación de la API REST](#-especificación-de-la-api-rest)
8. [Autoría y Contexto Académico](#-autoría-y-contexto-académico)

---

## 🎯 Visión General y Arquitectura

**Once IoT** establece un canal de comunicación bidireccional de baja latencia entre un dispositivo Android y una **Raspberry Pi** conectados a la misma red Wi-Fi mediante peticiones HTTP/JSON sobre el puerto `8000`:

```text
┌─────────────────────────────┐         HTTP / JSON (Puerto 8000)         ┌─────────────────────────────┐
│      Cliente Android        │ ◄───────────────────────────────────────► │     Nodo Raspberry Pi       │
│  (Kotlin + Jetpack Compose) │     GET /estado-completo (cada 3s)        │     (FastAPI + Uvicorn)     │
│                             │     POST /led/{nombre}/{estado}           │                             │
│  • Interfaz Material 3      │     POST /reproducir                      │  • Control GPIO (4 LEDs)    │
│  • Voz (RecognizerIntent)   │     POST /parar-musica                    │  • Sensores DHT y HC-SR04   │
│  • Tema Claro/Oscuro Auto   │                                           │  • Audio HDMI (mpv+yt-dlp)  │
└─────────────────────────────┘                                           │  • Persistencia SQLite3     │
                                                                          └─────────────────────────────┘
```

1. **Capa de Presentación (Cliente Android):** Desarrollada en Kotlin con Jetpack Compose. Gestiona la conexión dinámica por dirección IP, captura comandos de voz mediante el micrófono del smartphone y realiza sondeo periódico (*polling* cada 3 segundos mediante corrutinas) para actualizar en tiempo real la telemetría y el estado de los actuadores.
2. **Capa de Control y Servicio (Servidor Raspberry Pi):** Implementada en Python mediante `FastAPI` y ejecutada sobre `Uvicorn` como servicio del sistema (`systemd`). Traduce las peticiones REST en señales eléctricas sobre los pines **GPIO**, consulta sensores ambientales y ultrasónicos, audita los recursos del hardware e interfaces conectadas, gestiona la reproducción de audio por HDMI y persiste los eventos en una base de datos relacional **SQLite**.

---

## ✨ Funcionalidades del Sistema

### 📱 Aplicación Móvil (Frontend Android)
* **Gestión de Conexión Dinámica:** Campo de configuración de IP local con persistencia en `SharedPreferences` y retroalimentación visual de estado en tiempo real (*Conectando...*, *Conectado* o *Sin conexión*), evitando bloqueos en la interfaz.
* **Control Individual de Actuadores LED:** Interruptores independientes y sincronizados para el encendido y apagado de 4 diodos LED físicos (**Verde, Amarillo, Rojo y Blanco**), acompañados de indicadores luminosos de estado.
* **Control Multimedia por Voz (Hands-Free):** Integración con el motor nativo de reconocimiento de voz de Android (`RecognizerIntent`) en español (`es-ES`) y gestión dinámica de permisos (`RECORD_AUDIO`) para solicitar canciones (*"Ponme la canción..."*) o detener la reproducción activa.
* **Monitorización Ambiental y de Proximidad:** Visualización inmediata de **Temperatura (`°C`)**, **Humedad relativa (`%`)** y **Distancia (`cm`)**.
* **Inventario de Dispositivos y Telemetría de Sistema:**
  * Descubrimiento automático y listado en tiempo real de sensores ambientales, actuadores GPIO, periféricos conectados por **USB** (`lsusb`), dispositivos **Bluetooth** emparejados (`bluetoothctl`) y disponibilidad de salida de audio **HDMI** (`aplay`).
  * Indicadores de carga del servidor Raspberry Pi (**porcentaje de uso de CPU**, **porcentaje de memoria RAM** y **almacenamiento libre/total en GB**).
* **Auditoría e Historial Persistente:** Visualización cronológica de los últimos 15 eventos de conmutación de los LEDs con marca de tiempo exacta.
* **Identidad Visual Corporativa Adaptativa:** Diseño bajo Material Design 3 basado en la paleta oficial de *Talento Digital · Fundación ONCE* (`#D90416`, `#4A4A4A`, `#FFD600`, `#00A651`, `#0088CE`), con logotipo vectorial dibujado mediante `Canvas` y adaptación automática al modo claro u oscuro del sistema operativo (`isSystemInDarkTheme()`).

### 🍓 Nodo Embebido y Backend (Raspberry Pi)
* **API REST Asíncrona:** Endpoints estructurados con validación de datos mediante `Pydantic`.
* **Abstracción de Hardware GPIO:** Control de salidas digitales y lectura de sensores compatible tanto con Raspberry Pi 3/4 como con Raspberry Pi 5 mediante `gpiozero` y el backend `lgpio`.
* **Motor Multimedia HDMI:** Búsqueda automatizada de pistas de audio en YouTube (`yt-dlp`) y reproducción directa sin vídeo (`mpv --no-video`) hacia la salida de sonido HDMI.
* **Persistencia Ligera:** Registro transaccional de acciones en base de datos **SQLite** (`historial.db`) sin requerir motores externos.
* **Alta Disponibilidad:** Despliegue como demonio de sistema mediante `systemd` con reinicio automático ante fallos y arranque desatendido al encender la placa.

---

## 🛠️ Stack Tecnológico

| Capa | Tecnologías y Librerías |
| :--- | :--- |
| **Aplicación Móvil (Android)** | Kotlin, Jetpack Compose, Material Design 3, Retrofit 2, Gson Converter, Kotlin Coroutines, Android Speech API |
| **Backend y API (Raspberry Pi)** | Python 3, FastAPI, Uvicorn, Pydantic, SQLite3, `psutil`, `systemd` |
| **Hardware y Multimedia** | `gpiozero`, `lgpio`, `adafruit-circuitpython-dht`, `mpv`, `yt-dlp` |

---

## 🔌 Esquema de Conexión Hardware (GPIO)

> ⚠️ **Advertencia de Seguridad Eléctrica:** Desconecta siempre la alimentación USB-C de la Raspberry Pi antes de manipular el cableado sobre los pines GPIO. Asimismo, el pin `ECHO` del sensor ultrasónico **HC-SR04** opera a lógica de `5V`, mientras que los pines GPIO de la Raspberry Pi toleran un máximo de `3.3V`. Es imprescindible intercalar un **divisor de tensión** ($1\,\text{k}\Omega$ + $2\,\text{k}\Omega$) para proteger el `GPIO 25`.

Tomando como referencia la regleta de 40 pines con los puertos USB orientados hacia abajo, el **Pin 1** corresponde al extremo superior izquierdo:

| Componente | Pin en el Componente | Pin Físico Pi | Función GPIO | Especificaciones de Montaje |
| :--- | :--- | :--- | :--- | :--- |
| **LED Verde** | Ánodo (`+`) / Cátodo (`-`) | Pin 11 / Pin 9 | `GPIO 17` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Amarillo** | Ánodo (`+`) / Cátodo (`-`) | Pin 13 / Pin 14 | `GPIO 27` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Rojo** | Ánodo (`+`) / Cátodo (`-`) | Pin 15 / Pin 20 | `GPIO 22` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Blanco** | Ánodo (`+`) / Cátodo (`-`) | Pin 16 / Pin 25 | `GPIO 23` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **Sensor DHT11 / DHT22** | `VCC` / `DATA` / `GND` | Pin 1 / Pin 7 / Pin 6 | `3.3V` / `GPIO 4` / `GND` | Si es sensor de 4 pines suelto, incluir resistencia *pull-up* de $10\,\text{k}\Omega$ entre `VCC` y `DATA` |
| **Sensor HC-SR04** | `VCC` / `TRIG` / `GND` | Pin 2 / Pin 18 / Pin 30 | `5V` / `GPIO 24` / `GND` | Alimentación y señal de disparo directo |
| **Sensor HC-SR04** | `ECHO` | Pin 22 | `GPIO 25` | `ECHO` $\rightarrow$ $1\,\text{k}\Omega$ $\rightarrow$ **Pin 22** + $2\,\text{k}\Omega$ a `GND` |

---

## 📂 Estructura del Proyecto

```text
Once_IoT/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml                  # Permisos INTERNET, RECORD_AUDIO y tráfico HTTP local
│       └── java/com/example/once_iot/
│           ├── MainActivity.kt                  # UI Jetpack Compose, temas claro/oscuro, isotipo y lógica
│           └── RpiNetwork.kt                    # Modelos de datos (DTOs), cliente Retrofit y endpoints
├── build.gradle.kts                             # Configuración de compilación y dependencias Android
└── README.md                                    # Documentación técnica del sistema
```

---

## 🚀 Despliegue Paso a Paso desde Cero

### Parte 1: Instalación y Configuración en Raspberry Pi

#### 1. Configuración de la salida de audio por HDMI
1. Accede a una terminal en la Raspberry Pi (localmente o por SSH) y abre la herramienta de configuración:
   ```bash
   sudo raspi-config
   ```
2. Navega hasta **1 System Options > S2 Audio**, selecciona **HDMI** (o `vc4-hdmi`) y confirma con **Finish**.
3. Verifica la salida de sonido ejecutando:
   ```bash
   speaker-test -t wav -c 2 -l 1
   ```

#### 2. Instalación de dependencias del sistema y entorno virtual Python
```bash
sudo apt update
sudo apt install -y python3-pip python3-venv libgpiod2 mpv
mkdir -p ~/rpi_domotica && cd ~/rpi_domotica
python3 -m venv venv
source venv/bin/activate
pip install fastapi uvicorn gpiozero lgpio psutil adafruit-circuitpython-dht yt-dlp
```

#### 3. Creación del servidor API (`~/rpi_domotica/main.py`)
Crea el archivo `main.py` dentro de `~/rpi_domotica` con la implementación del servidor FastAPI:

```python
import os
import sqlite3
import subprocess
from datetime import datetime
from fastapi import FastAPI
from pydantic import BaseModel
from gpiozero import LED, DistanceSensor
import psutil
import board
import adafruit_dht

app = FastAPI(title="Once IoT API", version="1.0.0")

# --- 1. Inicialización de Hardware GPIO ---
leds = {
    "verde": LED(17),
    "amarillo": LED(27),
    "rojo": LED(22),
    "blanco": LED(23)
}

# Sustituir DHT22 por DHT11 si se emplea el sensor azul
dht_device = adafruit_dht.DHT22(board.D4, use_pulseio=False)

try:
    sensor_distancia = DistanceSensor(echo=25, trigger=24, max_distance=4.0)
except Exception:
    sensor_distancia = None

# --- 2. Estado Multimedia ---
proceso_musica = None
cancion_actual = None
RUTA_YTDLP = os.path.expanduser("~/rpi_domotica/venv/bin/yt-dlp")

class CancionRequest(BaseModel):
    consulta: str

# --- 3. Persistencia SQLite ---
def init_db():
    conn = sqlite3.connect("historial.db")
    c = conn.cursor()
    c.execute("""
        CREATE TABLE IF NOT EXISTS logs_leds (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            led_nombre TEXT,
            accion TEXT,
            fecha_hora TEXT
        )
    """)
    conn.commit()
    conn.close()

init_db()

def registrar_evento(led_nombre: str, accion: str):
    conn = sqlite3.connect("historial.db")
    c = conn.cursor()
    ahora = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    c.execute("INSERT INTO logs_leds (led_nombre, accion, fecha_hora) VALUES (?, ?, ?)",
              (led_nombre, accion, ahora))
    conn.commit()
    conn.close()

# --- 4. Inventario y Telemetría de Dispositivos ---
def obtener_dispositivos_con_estadisticas(temp, hum, dist_cm):
    dispositivos = [
        {
            "nombre": "Sensor Temperatura (GPIO 4)",
            "tipo": "Sensor Ambiental",
            "valor": f"{temp} °C" if temp is not None else "Sin lectura",
            "activo": temp is not None
        },
        {
            "nombre": "Sensor Humedad (GPIO 4)",
            "tipo": "Sensor Ambiental",
            "valor": f"{hum} %" if hum is not None else "Sin lectura",
            "activo": hum is not None
        },
        {
            "nombre": "Sensor Distancia HC-SR04 (GPIO 24/25)",
            "tipo": "Sensor Ultrasonidos",
            "valor": f"{dist_cm} cm" if dist_cm is not None else "Sin lectura",
            "activo": dist_cm is not None
        }
    ]

    for nombre, dispositivo_led in leds.items():
        pin = dispositivo_led.pin.number
        encendido = dispositivo_led.is_lit
        dispositivos.append({
            "nombre": f"LED {nombre.capitalize()} (GPIO {pin})",
            "tipo": "Actuador GPIO",
            "valor": "Encendido" if encendido else "Apagado",
            "activo": encendido
        })

    try:
        salida_usb = subprocess.check_output(["lsusb"], text=True, timeout=2)
        for linea in salida_usb.strip().splitlines():
            if "ID " in linea:
                desc = linea.split("ID ")[1][10:].strip()
                if desc and "root hub" not in desc.lower():
                    dispositivos.append({
                        "nombre": desc,
                        "tipo": "Puerto USB",
                        "valor": "Conectado",
                        "activo": True
                    })
    except Exception:
        pass

    try:
        salida_bt = subprocess.check_output(
            ["bluetoothctl", "devices", "Connected"], text=True, timeout=2
        )
        for linea in salida_bt.strip().splitlines():
            partes = linea.split(" ", 2)
            if len(partes) == 3:
                dispositivos.append({
                    "nombre": partes[2],
                    "tipo": "Bluetooth",
                    "valor": "Emparejado",
                    "activo": True
                })
    except Exception:
        pass

    try:
        salida_audio = subprocess.check_output(["aplay", "-l"], text=True, timeout=2)
        if "hdmi" in salida_audio.lower():
            dispositivos.append({
                "nombre": "Monitor / Altavoces HDMI",
                "tipo": "Salida Audio/Vídeo",
                "valor": "Disponible",
                "activo": True
            })
    except Exception:
        pass

    return dispositivos

# --- 5. Endpoints de la API REST ---
@app.post("/led/{nombre}/{estado}")
def controlar_led(nombre: str, estado: str):
    if nombre not in leds:
        return {"error": "LED no encontrado"}
    if estado == "on":
        leds[nombre].on()
        registrar_evento(nombre, "ENCENDIDO")
    elif estado == "off":
        leds[nombre].off()
        registrar_evento(nombre, "APAGADO")
    return {"led": nombre, "estado": estado}

@app.post("/reproducir")
def reproducir_musica(datos: CancionRequest):
    global proceso_musica, cancion_actual
    texto = datos.consulta.lower().strip()

    for prefijo in ["ponme la canción", "ponme la cancion", "ponme", "reproduce", "pon"]:
        if texto.startswith(prefijo):
            texto = texto[len(prefijo):].strip()

    if proceso_musica and proceso_musica.poll() is None:
        proceso_musica.terminate()

    cancion_actual = texto
    comando = [
        "mpv",
        "--no-video",
        f"--script-opts=ytdl_hook-ytdl_path={RUTA_YTDLP}",
        f"ytdl://ytsearch1:{texto}"
    ]
    proceso_musica = subprocess.Popen(comando)
    return {"reproduciendo": cancion_actual}

@app.post("/parar-musica")
def parar_musica():
    global proceso_musica, cancion_actual
    if proceso_musica and proceso_musica.poll() is None:
        proceso_musica.terminate()
    cancion_actual = None
    return {"estado": "detenido"}

@app.get("/estado-completo")
def obtener_estado():
    global proceso_musica, cancion_actual
    if proceso_musica and proceso_musica.poll() is not None:
        cancion_actual = None

    temp, hum = None, None
    try:
        temp = dht_device.temperature
        hum = dht_device.humidity
    except RuntimeError:
        pass

    dist_cm = None
    if sensor_distancia is not None:
        try:
            dist_cm = round(sensor_distancia.distance * 100, 1)
        except Exception:
            pass

    disco = psutil.disk_usage('/')
    sistema = {
        "cpu_porcentaje": psutil.cpu_percent(interval=0.2),
        "ram_porcentaje": psutil.virtual_memory().percent,
        "disco_libre_gb": round(disco.free / (1024**3), 2),
        "disco_total_gb": round(disco.total / (1024**3), 2)
    }

    estado_leds = {k: v.is_lit for k, v in leds.items()}
    dispositivos = obtener_dispositivos_con_estadisticas(temp, hum, dist_cm)

    conn = sqlite3.connect("historial.db")
    c = conn.cursor()
    c.execute("SELECT led_nombre, accion, fecha_hora FROM logs_leds ORDER BY id DESC LIMIT 15")
    historial = [{"led": r[0], "accion": r[1], "fecha": r[2]} for r in c.fetchall()]
    conn.close()

    return {
        "leds": estado_leds,
        "sensor": {"temperatura": temp, "humedad": hum, "distancia_cm": dist_cm},
        "sistema": sistema,
        "dispositivos": dispositivos,
        "historial": historial,
        "cancion_actual": cancion_actual
    }
```

#### 4. Despliegue como servicio automático (`systemd`)
Para garantizar que el servidor arranque automáticamente al encender la Raspberry Pi:

```bash
sudo tee /etc/systemd/system/rpi-iot.service > /dev/null <<EOF
[Unit]
Description=Servidor Domotica y Musica Raspberry Pi
After=network-online.target
Wants=network-online.target

[Service]
User=$USER
WorkingDirectory=$HOME/rpi_domotica
ExecStart=$HOME/rpi_domotica/venv/bin/uvicorn main:app --host 0.0.0.0 --port 8000
Restart=always

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable --now rpi-iot.service
```

Comprueba el estado del servicio y obtén la dirección IP local de la placa ejecutando:
```bash
sudo systemctl status rpi-iot.service
hostname -I
```

---

### Parte 2: Compilación y Ejecución de la App Android

1. Abre el proyecto **(Once IoT)** en **Android Studio** y espera a que Gradle sincronice todas las dependencias (`Retrofit` y `Gson`).
2. Asegura que `AndroidManifest.xml` declara los permisos de red y micrófono, así como `android:usesCleartextTraffic="true"` dentro de `<application>` para permitir peticiones HTTP en red local.
3. Ejecuta la aplicación en un emulador o dispositivo físico con **Run (`Shift + F10`)**, o genera el paquete de instalación desde **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Conecta el smartphone a la **misma red Wi-Fi** que la Raspberry Pi, introduce la IP obtenida en el paso anterior y pulsa **Conectar**.

---

## 📡 Especificación de la API REST

El servidor expone una documentación interactiva autogenerada en `http://<IP_RASPBERRY>:8000/docs` con los siguientes endpoints:

| Método | Endpoint | Parámetros / Cuerpo | Respuesta / Función |
| :--- | :--- | :--- | :--- |
| `GET` | `/estado-completo` | — | JSON con el estado booleano de los 4 LEDs, lecturas de sensores, telemetría (CPU/RAM/Disco), inventario de dispositivos e historial de eventos. |
| `POST` | `/led/{nombre}/{estado}` | `nombre`: `verde`, `amarillo`, `rojo`, `blanco`<br>`estado`: `on`, `off` | Activa o desactiva el pin GPIO correspondiente y registra la operación en SQLite. |
| `POST` | `/reproducir` | JSON: `{"consulta": "título de canción"}` | Busca el término en YouTube y lanza la reproducción de audio por HDMI mediante `mpv`. |
| `POST` | `/parar-musica` | — | Finaliza el proceso de reproducción activo en la Raspberry Pi. |

---

## 🎓 Autoría y Contexto Académico

* **Autor:** Izan Espinosa Servin, Yerai y Marcos
* **Contexto:** Proyecto desarrollado en el marco del **Máster en Internet of Things (IoT)** de la **Universitat Politècnica de València (UPV)**, aplicando la línea gráfica de **Talento Digital · Fundación ONCE**.