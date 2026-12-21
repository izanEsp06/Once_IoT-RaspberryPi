# 🏠 Once IoT · Plataforma Integral de Domótica, Seguridad, Telemetría y Multimedia con Raspberry Pi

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
    - [Actualización Rápida desde GitHub](#actualización-rápida-desde-github)
7. [Especificación de la API REST](#-especificación-de-la-api-rest)
8. [Autoría y Contexto Académico](#-autoría-y-contexto-académico)

---

## 🎯 Visión General y Arquitectura

**Once IoT** establece un canal de comunicación bidireccional de baja latencia entre un dispositivo Android y una **Raspberry Pi** conectados a la misma red Wi-Fi mediante peticiones HTTP/JSON sobre el puerto `8000`:

```text
┌─────────────────────────────┐         HTTP / JSON (Puerto 8000)         ┌─────────────────────────────┐
│      Cliente Android        │ ◄───────────────────────────────────────► │     Nodo Raspberry Pi       │
│  (Kotlin + Jetpack Compose) │     GET /estado-completo (cada 800 ms)    │     (FastAPI + Uvicorn)     │
│                             │     POST /led/{nombre}/{estado}           │                             │
│  • Interfaz Material 3      │     POST /alarma/{accion}                 │  • Control GPIO (4 LEDs)    │
│  • Voz (LEDs y Música)      │     POST /reproducir                      │  • Alarma PIR (GPIO 25)     │
│  • Tema Claro/Oscuro Auto   │     POST /parar-musica                    │  • Sensores DHT11 y HC-SR04 │
└─────────────────────────────┘                                           │  • Audio mpv / PipeWire     │
                                                                          │  • Persistencia SQLite3     │
                                                                          └─────────────────────────────┘