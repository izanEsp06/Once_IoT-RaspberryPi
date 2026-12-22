; Instalador personalizado para Once IoT (UPV-IoT)
#define MyAppName "Once IoT"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "UPV-IoT"
#define MyAppDescription "Plataforma Integral de Domótica, Seguridad, Telemetría y Multimedia con Raspberry Pi"
#define MyAppExeName "OnceIoT.exe"

[Setup]
AppId={{8F3B9A2C-4D1E-4A7B-9C5E-ONCEIOT2026}}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppVerName={#MyAppName} v{#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppComments={#MyAppDescription}
DefaultDirName={autopf}\{#MyAppName}
DefaultGroupName={#MyAppName}
AllowNoIcons=yes
OutputDir=output
OutputBaseFilename=OnceIoT-Setup-{#MyAppVersion}
SetupIconFile=..\desktopApp\src\main\resources\icono.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
DisableWelcomePage=no
DisableProgramGroupPage=yes
; Color lateral de reserva (Rojo ONCE en formato BGR: #D90416 -> $1604D9)
WizardImageBackColor=$1604D9
; Pon estas 2 imágenes en la carpeta installer/ y descomenta las líneas:
WizardImageFile=banner_lateral.bmp
WizardSmallImageFile=logo_pequeno.bmp

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"

[Messages]
SetupWindowTitle=Instalador oficial de {#MyAppName} · {#MyAppPublisher}
WelcomeLabel1=Bienvenido a {#MyAppName}
WelcomeLabel2=Este asistente instalará {#MyAppName} v{#MyAppVersion}, desarrollado por {#MyAppPublisher}, en tu equipo.%n%nPlataforma Integral de Domótica, Seguridad, Telemetría y Multimedia con Raspberry Pi:%n• Control de LEDs (verde, amarillo, rojo y blanco)%n• Alarma PIR con aviso en tiempo real%n• Sensores de temperatura, humedad y distancia%n• Telemetría de sistema (CPU, RAM y disco)%n• Control por voz nativo y reproducción multimedia%n%nHaz clic en Siguiente para continuar con la instalación segura.
FinishedHeadingLabel=¡{#MyAppName} está listo para usarse!
FinishedLabelNoIcons=El asistente ha finalizado la instalación de {#MyAppName} en tu equipo.
FinishedLabel=El asistente ha finalizado la instalación de {#MyAppName}. Puedes abrir la aplicación desde el menú Inicio o el acceso directo del escritorio.

[Tasks]
Name: "desktopicon"; Description: "Crear un acceso directo en el escritorio"; GroupDescription: "Accesos directos:"; Flags: checkedonce

[Files]
Source: "..\desktopApp\build\compose\binaries\main\app\OnceIoT\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\{#MyAppExeName}"; Comment: "{#MyAppDescription}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon; IconFilename: "{app}\{#MyAppExeName}"; Comment: "{#MyAppDescription}"

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "Ejecutar {#MyAppName} ahora"; Flags: nowait postinstall skipifsilent