# MiniRPC

Discord Rich Presence ligero para **Android 5.0+**, sin librerías.
Inspirada en Kizzy y Kizzey; código escrito desde cero.

## Funciones
- Media RPC: canción, artista, carátula y barra de progreso
- App RPC: app abierta con su icono
- Selector de apps para cada modo
- Notificación fija con el estado
- custom RPC: un RPC customizado con lo que tú quieras, imágenes no disponibles por el momento

## Uso
1. Instala el APK (pestaña Releases).
2. Pega tu token y pulsa **Guardar datos**.
3. Da acceso a notificaciones y a datos de uso.
4. Para imágenes (opcional): URL de un webhook privado y un Application ID.

## ¿La web de Discord no carga al iniciar sesión? (Android 5.x)
Usa [PROJECT:Legacy (PLE)](https://github.com/Basket5125/ProjectLegacy), un proyecto de terceros que añade HTTPS moderno a Android antiguo. **TLSFix necesita root.**

1. Descarga PLE desde sus Releases, instálalo y sigue su configuración.
2. En **Browse**, instala **TLSFix** (Modern HTTPS for selected apps) y actívalo.
3. Selecciona **WebView del sistema** y **Chrome**.
4. Vuelve a MiniRPC y prueba a iniciar sesión.

> ⚠️ PLE instala su propio certificado en el móvil, y TLSFix intermedia las conexiones de las apps que elijas (incluida la del inicio de sesión). Instálalo solo si confías en el proyecto, y desactívalo cuando no lo necesites. Si prefieres no usarlo, puedes pegar el token a mano.

## Compilar (Ubuntu)
Paquetes: `android-sdk-platform-23 aapt dalvik-exchange apksigner zipalign default-jdk-headless`. Luego: `bash build.sh`

## Aviso
Usar el token de tu cuenta en apps de terceros va contra las normas de Discord y puede acabar en sanción, aunque suelen ser mas permisivos que otras apps como whatsapp o instagram. Pero úsala con cuidado y bajo tu responsabilidad. Nunca compartas tu token ni tu webhook.

## Otro aviso
**El código del repo es el de la 0.9. El de la 0.10 está en MiniRPC-0.10-codigo.zip.**

## Pruebas de AppRPC (capturas echas desde un móvil moderno)

<img width="1080" height="2400" alt="17861" src="https://github.com/user-attachments/assets/bab647e8-4ca4-4e9e-be19-2a0fbf973a26" />
<img width="1080" height="2400" alt="17860" src="https://github.com/user-attachments/assets/ed4df534-799c-4fa7-b509-6cd72ecf77e1" />
<img width="1080" height="2400" alt="17859" src="https://github.com/user-attachments/assets/da6f7c67-3398-47b7-94f4-2a6c85c68e7e" />

**media RPC**

<img width="466" height="204" alt="Captura de pantalla 2026-12-23 a las 11 08 34" src="https://github.com/user-attachments/assets/aabada97-4229-4c28-854d-badac04266e8" />
<img width="447" height="197" alt="Captura de pantalla 2026-12-23 a las 11 07 34" src="https://github.com/user-attachments/assets/f1209ca3-af5d-4315-acb9-8414aedbd3c1" />
<img width="452" height="190" alt="Captura de pantalla 2026-12-23 a las 11 05 50" src="https://github.com/user-attachments/assets/45f63a8b-d891-4661-8d4a-e95729f03a9e" />


Custom RPC:

<img width="1080" height="2400" alt="17952" src="https://github.com/user-attachments/assets/1f29a395-6b48-492e-9ce1-0c55aa46f926" />
<img width="1080" height="2400" alt="17951" src="https://github.com/user-attachments/assets/99453113-2a36-4ddf-8250-fe04ae991815" />
<img width="1080" height="2400" alt="17950" src="https://github.com/user-attachments/assets/38a436a4-047a-4617-ae62-3044f7d05c54" />


> nota: si discord os inhabilita la cuenta y os pide reestablecer la contraseña, restablezcan, saquen su token, pero antes de usar mi app, pongan vuestro estado en conectado (es decir el verde, el que se llama en línea), si al hacer esto ya no os ocurre, es porque mi app por defecto pone el estado en línea y al tener yo no molestar me obligaron a cambiar de contraseña, cuando terminen de usar la app, pueden volver a usar el estado que usan habitualmente (sea no molestar, ausente o invisible)
