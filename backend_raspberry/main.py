import hashlib
import os
import secrets
import sqlite3
import subprocess
import time
from datetime import datetime
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from gpiozero import LED, DistanceSensor, MotionSensor
import psutil
import board
import adafruit_dht

app = FastAPI(title="Once IoT API", version="1.0.0")

# ==============================================================================
# 1. CONFIGURACIÓN DE PINES GPIO (Numeración BCM)
# ==============================================================================
GPIO_LED_VERDE = 17
GPIO_LED_AMARILLO = 27
GPIO_LED_ROJO = 23
GPIO_LED_BLANCO = 22

GPIO_DHT11 = 18
GPIO_ULTRA_TRIG = 5
GPIO_ULTRA_ECHO = 6
GPIO_PIR = 25
# ==============================================================================

leds = {
    "verde": LED(GPIO_LED_VERDE),
    "amarillo": LED(GPIO_LED_AMARILLO),
    "rojo": LED(GPIO_LED_ROJO),
    "blanco": LED(GPIO_LED_BLANCO)
}

dht_device = adafruit_dht.DHT11(getattr(board, f"D{GPIO_DHT11}"))
ultima_temp = None
ultima_hum = None
ultima_lectura_dht = 0

try:
    sensor_distancia = DistanceSensor(echo=GPIO_ULTRA_ECHO, trigger=GPIO_ULTRA_TRIG, max_distance=4.0)
except Exception:
    sensor_distancia = None

# --- 1.1 Alarma PIR ---
alarma_armada = False
alarma_sonando = False
proceso_alarma = None

def hacer_sonar_alarma():
    global alarma_sonando, proceso_alarma
    if not alarma_armada or alarma_sonando:
        return
    alarma_sonando = True
    try:
        proceso_alarma = subprocess.Popen(
            ["mpv", "--no-video", "av://lavfi:sine=frequency=1000"],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL
        )
    except Exception as e:
        print("Error al lanzar alarma:", e)

def detener_sonido_alarma():
    global alarma_sonando, proceso_alarma
    alarma_sonando = False
    if proceso_alarma is not None:
        try:
            proceso_alarma.kill()
        except Exception:
            pass
        proceso_alarma = None

try:
    pir_sensor = MotionSensor(GPIO_PIR)
    pir_sensor.when_motion = hacer_sonar_alarma
except Exception:
    pir_sensor = None

# --- 2. Estado Multimedia y Modelos ---
proceso_musica = None
cancion_actual = None
RUTA_YTDLP = os.path.expanduser("~/rpi_domotica/venv/bin/yt-dlp")

class CancionRequest(BaseModel):
    consulta: str

class Credenciales(BaseModel):
    usuario: str
    password: str

# --- 3. Base de Datos SQLite ---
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
    c.execute("""
        CREATE TABLE IF NOT EXISTS usuarios (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            usuario TEXT UNIQUE NOT NULL,
            salt TEXT NOT NULL,
            password_hash TEXT NOT NULL,
            fecha_registro TEXT DEFAULT CURRENT_TIMESTAMP
        )
    """)
    conn.commit()
    conn.close()

init_db()

def hash_password(password: str, salt: str) -> str:
    return hashlib.sha256((salt + password).encode("utf-8")).hexdigest()

def registrar_evento(led_nombre: str, accion: str):
    conn = sqlite3.connect("historial.db")
    c = conn.cursor()
    ahora = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    c.execute("INSERT INTO logs_leds (led_nombre, accion, fecha_hora) VALUES (?, ?, ?)",
              (led_nombre, accion, ahora))
    conn.commit()
    conn.close()

# --- 4. Inventario y Estadísticas ---
def obtener_dispositivos_con_estadisticas(temp, hum, dist_cm):
    dispositivos = [
        {
            "nombre": f"Sensor Temperatura DHT11 (GPIO {GPIO_DHT11})",
            "tipo": "Sensor Ambiental",
            "valor": f"{temp} °C" if temp is not None else "Sin lectura",
            "activo": temp is not None
        },
        {
            "nombre": f"Sensor Humedad DHT11 (GPIO {GPIO_DHT11})",
            "tipo": "Sensor Ambiental",
            "valor": f"{hum} %" if hum is not None else "Sin lectura",
            "activo": hum is not None
        },
        {
            "nombre": f"Sensor Distancia HC-SR04 (GPIO {GPIO_ULTRA_TRIG}/{GPIO_ULTRA_ECHO})",
            "tipo": "Sensor Ultrasonidos",
            "valor": f"{dist_cm} cm" if dist_cm is not None else "Sin lectura",
            "activo": dist_cm is not None
        },
        {
            "nombre": f"Sensor Movimiento PIR (GPIO {GPIO_PIR})",
            "tipo": "Alarma Seguridad",
            "valor": "ALERTA" if alarma_sonando else ("Armada" if alarma_armada else "Desarmada"),
            "activo": alarma_armada or alarma_sonando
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

# --- 5. Endpoints de Autenticación ---
@app.post("/registro")
def registrar_usuario(creds: Credenciales):
    usuario = creds.usuario.strip().lower()
    password = creds.password.strip()

    if len(usuario) < 3 or len(password) < 4:
        raise HTTPException(
            status_code=400,
            detail="El usuario debe tener al menos 3 caracteres y la contraseña 4."
        )

    salt = secrets.token_hex(16)
    pwd_hash = hash_password(password, salt)

    try:
        conn = sqlite3.connect("historial.db")
        c = conn.cursor()
        c.execute(
            "INSERT INTO usuarios (usuario, salt, password_hash) VALUES (?, ?, ?)",
            (usuario, salt, pwd_hash)
        )
        conn.commit()
        conn.close()
        return {"ok": True, "mensaje": "Usuario registrado correctamente", "usuario": usuario}
    except sqlite3.IntegrityError:
        raise HTTPException(status_code=409, detail="Ese nombre de usuario ya existe.")

@app.post("/login")
def iniciar_sesion(creds: Credenciales):
    usuario = creds.usuario.strip().lower()
    password = creds.password.strip()

    conn = sqlite3.connect("historial.db")
    c = conn.cursor()
    c.execute("SELECT salt, password_hash FROM usuarios WHERE usuario = ?", (usuario,))
    row = c.fetchone()
    conn.close()

    if not row:
        raise HTTPException(status_code=401, detail="Usuario o contraseña incorrectos.")

    salt, stored_hash = row
    if hash_password(password, salt) != stored_hash:
        raise HTTPException(status_code=401, detail="Usuario o contraseña incorrectos.")

    return {"ok": True, "mensaje": "Sesión iniciada", "usuario": usuario}

# --- 6. Endpoints API ---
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

@app.post("/alarma/{accion}")
def controlar_alarma(accion: str):
    global alarma_armada
    if accion == "armar":
        alarma_armada = True
    elif accion == "desarmar":
        alarma_armada = False
        detener_sonido_alarma()
    elif accion == "silenciar":
        detener_sonido_alarma()
    return {"alarma_armada": alarma_armada, "alarma_sonando": alarma_sonando}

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
    global proceso_musica, cancion_actual, ultima_temp, ultima_hum, ultima_lectura_dht
    if proceso_musica and proceso_musica.poll() is not None:
        cancion_actual = None

    ahora_ts = time.time()
    if ahora_ts - ultima_lectura_dht >= 2.5:
        try:
            t = dht_device.temperature
            h = dht_device.humidity
            if t is not None and h is not None:
                ultima_temp = t
                ultima_hum = h
        except RuntimeError:
            pass
        ultima_lectura_dht = ahora_ts

    temp, hum = ultima_temp, ultima_hum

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
        "cancion_actual": cancion_actual,
        "alarma_armada": alarma_armada,
        "alarma_sonando": alarma_sonando
    }