# WinampYT para Android

Es el mismo reproductor (mismo diseño, ecualizador, temas, listas y atajos), empaquetado como app de Android.

## Cómo obtener el APK

### Opción A: Android Studio (la más simple)
1. Instala Android Studio y abre esta carpeta (`File > Open`).
2. Espera a que termine "Gradle sync" (descarga todo solo la primera vez).
3. `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
4. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`. Pásalo al teléfono e instálalo
   (hay que permitir "instalar apps desconocidas").
   O conecta el teléfono con depuración USB y pulsa ▶ Run.

### Opción B: sin instalar nada (GitHub)
1. Sube esta carpeta a un repositorio nuevo de GitHub.
2. Pestaña **Actions > Build APK > Run workflow**.
3. Al terminar, descarga `WinampYT-debug-apk` en la sección *Artifacts*.

## Qué cambió respecto a Windows
| Windows | Android |
|---|---|
| `servidor.ps1` + `yt-dlp.exe` + `deno.exe` | Servidor interno en la app (NanoHTTPD) + NewPipeExtractor |
| Ventana con WebView2 (`host.cs`) | `WebView` en pantalla completa |
| Modo fantasma, siempre visible, icono de bandeja, barra de tareas | Notificación con ⏮ ⏯ ⏭, pantalla de bloqueo y botones de audífonos |
| Guardar MP3 (ffmpeg) | Guarda el audio original (M4A) en `Música/WinampYT` |
| Carpeta `cache` | Caché interna (máx. 400 MB, se limpia sola) |

- **Minimizar (▁):** abre un mini reproductor flotante (imagen en imagen, como YouTube) sobre otras apps, con
  título, tiempo y avance. Toca la ventanita para ver ⏮ ⏯ ⏭, agrandarla o cerrarla. Se mueve arrastrándola.
- **📁 Canciones del teléfono:** el botón de carpeta abre el explorador de archivos de Android. Elige una o varias
  canciones (MP3, M4A, FLAC, etc.) y se agregan a la lista con su título y artista. Se reproducen directo desde
  el archivo original (no se copian), así que si lo mueves o borras, esa pista dará error. Las listas guardadas
  las recuerdan.
- **📝 Agregar varias (pegar lista):** debajo del buscador. Abre un cuadro donde escribes o pegas un nombre por línea
  (acepta numeración como "1." o "-"). Para cada nombre busca primero la versión de álbum/estudio (YouTube Music) y,
  si no hay, en los videos normales. Una versión en vivo vale si es la que hay (queda detrás de la de estudio y se
  prefiere la completa y bien grabada); se descartan covers, remixes, karaokes, Shorts, fragmentos, grabaciones de
  público y versiones notoriamente más cortas. No limita canciones largas. Si la única opción es un cover, no la
  agrega y la deja en el cuadro. Solo si no está seguro, aparece "REVISAR n CON DUDAS" con 2-3 alternativas para
  cambiar con un toque. Después usa MP3 TODO para descargarlas.
- Atrás manda la app al fondo y la música sigue. Para cerrarla del todo usa **Cerrar** en la notificación.
- Las listas y el estado se guardan dentro de la app.
- **Widget:** mantén pulsada la pantalla de inicio > *Widgets* > *WinampYT*. Es una píldora compacta (34 dp de alto,
  centrada en la celda) con la canción y los botones ⏮ ⏯ ⏭. Se ensancha o se angosta arrastrando los bordes
  (en Android 12+, muy angosto muestra solo los botones). Funciona mientras la app esté abierta o en segundo plano;
  si la cerraste, avisa "Abre WinampYT primero". Tocar el título abre la app.

## Diseño
Mantiene el look Winamp (pantalla LCD verde, rayas doradas, temas) con un toque moderno: esquinas redondeadas,
botones tipo píldora, deslizadores con perilla redonda, botón play destacado y brillo suave en el LCD.
Los estilos están al final del bloque `<style>` de `app/src/main/assets/WinampYT.html`, bajo los comentarios
"Android" y "Toque moderno".

## Si deja de buscar o reproducir
YouTube cambia seguido. Sube la versión de NewPipeExtractor en `app/build.gradle.kts`
(última: https://github.com/TeamNewPipe/NewPipeExtractor/releases) y vuelve a compilar.

Uso personal: respeta los términos de YouTube y los derechos de autor de la música.
