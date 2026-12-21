#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "=== Instalando servidor Once IoT en Raspberry Pi ==="
sudo apt update
sudo apt install -y python3-pip python3-venv python3-dev swig liblgpio-dev libgpiod-dev mpv alsa-utils

mkdir -p ~/rpi_domotica
cp "$SCRIPT_DIR/main.py" "$SCRIPT_DIR/requirements.txt" ~/rpi_domotica/
cd ~/rpi_domotica

python3 -m venv venv
./venv/bin/pip install --upgrade pip
./venv/bin/pip install -r requirements.txt

sudo tee /etc/systemd/system/rpi-iot.service > /dev/null <<EOF
[Unit]
Description=Servidor Domotica y Musica Raspberry Pi
After=network-online.target sound.target bluetooth.target
Wants=network-online.target

[Service]
User=$USER
WorkingDirectory=$HOME/rpi_domotica
Environment=XDG_RUNTIME_DIR=/run/user/$(id -u)
ExecStart=$HOME/rpi_domotica/venv/bin/uvicorn main:app --host 0.0.0.0 --port 8000
Restart=always

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable --now rpi-iot.service
sudo systemctl restart rpi-iot.service
wpctl set-volume @DEFAULT_AUDIO_SINK@ 1.0 || true

echo ""
echo "=== Instalacion completada ==="
echo "IP de la Raspberry Pi: $(hostname -I | awk '{print $1}')"