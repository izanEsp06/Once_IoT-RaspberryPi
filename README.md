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
    - [Parte 1: Instalación Automática en Raspberry Pi](#parte-1-instalación-automática-en-raspberry-pi)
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
│  • Voz (RecognizerIntent)   │     POST /parar-musica                    │  • Sensores DHT11 y HC-SR04 │
│  • Tema Claro/Oscuro Auto   │                                           │  • Audio PipeWire (HDMI/BT) │
└─────────────────────────────┘                                           │  • Persistencia SQLite3     │
                                                                          └─────────────────────────────┘
```

1. **Capa de Presentación (Cliente Android):** Desarrollada en Kotlin con Jetpack Compose. Gestiona la conexión dinámica por dirección IP, captura comandos de voz mediante el micrófono del smartphone y realiza sondeo periódico (*polling* cada 3 segundos mediante corrutinas) para actualizar en tiempo real la telemetría y el estado de los actuadores.
2. **Capa de Control y Servicio (Servidor Raspberry Pi):** Implementada en Python mediante `FastAPI` y ejecutada sobre `Uvicorn` como servicio del sistema (`systemd`). Traduce las peticiones REST en señales eléctricas sobre los pines **GPIO**, consulta el sensor ambiental **DHT11** y el ultrasónico **HC-SR04**, audita los recursos del hardware e interfaces conectadas, gestiona la reproducción de audio por **PipeWire (HDMI / Bluetooth)** y persiste los eventos en una base de datos relacional **SQLite**.

---

## ✨ Funcionalidades del Sistema

### 📱 Aplicación Móvil (Frontend Android)
* **Gestión de Conexión Dinámica:** Campo de configuración de IP local con persistencia en `SharedPreferences` y retroalimentación visual de estado en tiempo real (*Conectando...*, *Conectado* o *Sin conexión*), evitando bloqueos en la interfaz.
* **Control Individual de Actuadores LED:** Interruptores independientes y sincronizados para el encendido y apagado de 4 diodos LED físicos (**Verde, Amarillo, Rojo y Blanco**), acompañados de indicadores luminosos de estado.
* **Control Multimedia por Voz (Hands-Free):** Integración con el motor nativo de reconocimiento de voz de Android (`RecognizerIntent`) en español (`es-ES`) y gestión dinámica de permisos (`RECORD_AUDIO`) para solicitar canciones (*"Ponme la canción..."*) o detener la reproducción activa.
* **Monitorización Ambiental y de Proximidad:** Visualización inmediata de **Temperatura (`°C`)**, **Humedad relativa (`%`)** mediante sensor **DHT11** y **Distancia (`cm`)** mediante sensor **HC-SR04**.
* **Inventario de Dispositivos y Telemetría de Sistema:**
    * Descubrimiento automático y listado en tiempo real de sensores ambientales, actuadores GPIO, periféricos conectados por **USB** (`lsusb`), dispositivos **Bluetooth** emparejados (`bluetoothctl`) y disponibilidad de salida de audio **HDMI** (`aplay`).
    * Indicadores de carga del servidor Raspberry Pi (**porcentaje de uso de CPU**, **porcentaje de memoria RAM** y **almacenamiento libre/total en GB**).
* **Auditoría e Historial Persistente:** Visualización cronológica de los últimos 15 eventos de conmutación de los LEDs con marca de tiempo exacta.
* **Identidad Visual Corporativa Adaptativa:** Diseño bajo Material Design 3 basado en la paleta oficial de *Talento Digital · Fundación ONCE* (`#D90416`, `#4A4A4A`, `#FFD600`, `#00A651`, `#0088CE`), con logotipo vectorial dibujado mediante `Canvas` y adaptación automática al modo claro u oscuro del sistema operativo (`isSystemInDarkTheme()`).

### 🍓 Nodo Embebido y Backend (Raspberry Pi)
* **API REST Asíncrona:** Endpoints estructurados con validación de datos mediante `Pydantic`.
* **Abstracción de Hardware GPIO:** Control de salidas digitales y lectura de sensores compatible con Raspberry Pi 3/4/5 mediante `gpiozero` y el backend `lgpio`, con configuración centralizada de pines BCM en `main.py`.
* **Motor Multimedia PipeWire (HDMI y Bluetooth):** Búsqueda automatizada de pistas de audio en YouTube (`yt-dlp`) y reproducción directa sin vídeo (`mpv --no-video`) integrada con la sesión gráfica de PipeWire (`XDG_RUNTIME_DIR`).
* **Persistencia Ligera:** Registro transaccional de acciones en base de datos **SQLite** (`historial.db`) sin requerir motores externos.
* **Alta Disponibilidad:** Despliegue automatizado mediante `instalar.sh` como demonio de sistema (`systemd`) con reinicio automático ante fallos y arranque desatendido al encender la placa.

---

## 🛠️ Stack Tecnológico

| Capa | Tecnologías y Librerías |
| :--- | :--- |
| **Aplicación Móvil (Android)** | Kotlin, Jetpack Compose, Material Design 3, Retrofit 2, Gson Converter, Kotlin Coroutines, Android Speech API |
| **Backend y API (Raspberry Pi)** | Python 3, FastAPI, Uvicorn, Pydantic, SQLite3, `psutil`, `systemd` |
| **Hardware y Multimedia** | `gpiozero`, `lgpio`, `adafruit-circuitpython-dht` (DHT11), `mpv`, `yt-dlp`, `PipeWire` |

---

## 🔌 Esquema de Conexión Hardware (GPIO)

> ⚠️ **Advertencia de Seguridad Eléctrica:** Desconecta siempre la alimentación USB-C de la Raspberry Pi antes de manipular el cableado sobre los pines GPIO. Asimismo, el pin `ECHO` del sensor ultrasónico **HC-SR04** opera a lógica de `5V`, mientras que los pines GPIO de la Raspberry Pi toleran un máximo de `3.3V`. Es imprescindible intercalar un **divisor de tensión** ($1\,\text{k}\Omega$ + $2\,\text{k}\Omega$) para proteger el pin `ECHO`.

Los números de GPIO (numeración BCM) son configurables directamente en la cabecera de `backend_raspberry/main.py`:

| Componente | Pin en el Componente | Función GPIO | Especificaciones de Montaje |
| :--- | :--- | :--- | :--- |
| **LED Verde** | Ánodo (`+`) / Cátodo (`-`) | `GPIO_LED_VERDE` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Amarillo** | Ánodo (`+`) / Cátodo (`-`) | `GPIO_LED_AMARILLO` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Rojo** | Ánodo (`+`) / Cátodo (`-`) | `GPIO_LED_ROJO` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **LED Blanco** | Ánodo (`+`) / Cátodo (`-`) | `GPIO_LED_BLANCO` / `GND` | Resistencia limitadora de $220\,\Omega$ en serie |
| **Sensor DHT11** | `VCC` / `DATA` / `GND` | `3.3V` / `GPIO_DHT11` / `GND` | Si es sensor suelto de 4 pines, incluir resistencia *pull-up* de $10\,\text{k}\Omega$ entre `VCC` y `DATA` |
| **Sensor HC-SR04** | `VCC` / `TRIG` / `GND` | `5V` / `GPIO_ULTRA_TRIG` / `GND` | Alimentación y señal de disparo directo |
| **Sensor HC-SR04** | `ECHO` | `GPIO_ULTRA_ECHO` | `ECHO` $\rightarrow$ $1\,\text{k}\Omega$ $\rightarrow$ `GPIO_ULTRA_ECHO` + $2\,\text{k}\Omega$ a `GND` |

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
├── backend_raspberry/
│   ├── main.py                                  # Servidor FastAPI, control GPIO (DHT11/HC-SR04/LEDs) y audio
│   ├── requirements.txt                         # Dependencias Python del backend
│   └── instalar.sh                              # Script de instalación automática y servicio systemd
├── build.gradle.kts                             # Configuración de compilación y dependencias Android
└── README.md                                    # Documentación técnica del sistema
```

---

## 🚀 Despliegue Paso a Paso desde Cero

### Parte 1: Instalación Automática en Raspberry Pi

1. **Clonar el repositorio y ejecutar el instalador:**
   ```bash
   sudo apt update && sudo apt install -y git
   git clone [https://github.com/izanEsp06/Once_IoT-RaspberryPi.git](https://github.com/izanEsp06/Once_IoT-RaspberryPi.git)
   cd Once_IoT-RaspberryPi/backend_raspberry
   sed -i 's/\r$//' instalar.sh
   chmod +x instalar.sh
   ./instalar.sh
   ```
   El script crea el entorno virtual en `~/rpi_domotica`, instala todas las dependencias, configura el servicio `rpi-iot.service` con soporte para **PipeWire** (`XDG_RUNTIME_DIR`) y ajusta el volumen de salida al 100%.

2. **Verificar el estado del servicio y obtener la IP local:**
   ```bash
   sudo systemctl status rpi-iot.service
   hostname -I
   ```

3. **Salida de audio:**
    * PipeWire enruta el audio automáticamente hacia el monitor **HDMI** conectado o hacia cualquier dispositivo **Bluetooth** emparejado desde el escritorio de Raspberry Pi OS.

---

### Parte 2: Compilación y Ejecución de la App Android

1. Abre el proyecto **(Once IoT)** en **Android Studio** y espera a que Gradle sincronice todas las dependencias (`Retrofit` y `Gson`).
2. Asegura que `AndroidManifest.xml` declara los permisos de red y micrófono, así como `android:usesCleartextTraffic="true"` dentro de `<application>` para permitir peticiones HTTP en red local.
3. Ejecuta la aplicación en un emulador o dispositivo físico con **Run (`Shift + F10`)**, o genera el paquete de instalación desde **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Conecta el smartphone a la **misma red Wi-Fi** que la Raspberry Pi, introduce la IP obtenida con `hostname -I` y pulsa **Conectar**.

---

## 📡 Especificación de la API REST

El servidor expone una documentación interactiva autogenerada en `http://<IP_RASPBERRY>:8000/docs` con los siguientes endpoints:

| Método | Endpoint | Parámetros / Cuerpo | Respuesta / Función |
| :--- | :--- | :--- | :--- |
| `GET` | `/estado-completo` | — | JSON con el estado booleano de los 4 LEDs, lecturas de sensores (DHT11 y HC-SR04), telemetría (CPU/RAM/Disco), inventario de dispositivos e historial de eventos. |
| `POST` | `/led/{nombre}/{estado}` | `nombre`: `verde`, `amarillo`, `rojo`, `blanco`<br>`estado`: `on`, `off` | Activa o desactiva el pin GPIO correspondiente y registra la operación en SQLite. |
| `POST` | `/reproducir` | JSON: `{"consulta": "título de canción"}` | Busca el término en YouTube y lanza la reproducción de audio mediante `mpv`. |
| `POST` | `/parar-musica` | — | Finaliza el proceso de reproducción activo en la Raspberry Pi. |

---

## 🎓 Autoría y Contexto Académico

* **Autores:** Izan Espinosa Servin, Yerai y Marcos
* **Contexto:** Proyecto desarrollado en el marco del **Máster en Internet of Things (IoT)** de la **Universitat Politècnica de València (UPV)**, aplicando la línea gráfica de **Talento Digital · Fundación ONCE**.