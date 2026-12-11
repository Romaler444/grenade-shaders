# First Pixel en Apple Silicon

El prototipo `0.1.0-alpha.2` aplica una ganancia RGB (1,20 · 0,65 · 0,85) en espacio lineal para obtener un tinte rosado fácil de reconocer. Conserva el alfa. El MSL lee y devuelve valores sRGB codificados sobre texturas RGBA8_UNORM. La convención de color concreta del target se contrastará con la captura. El [oráculo CPU](../tests/test_probe_color.py) conserva casos de referencia y comprueba la ganancia del shader.

## Ruta de ejecución

El inicializador decide una sola vez por lanzamiento si el pase queda armado. El registro distingue apagado, mcopt ausente, versión incompatible y plataforma no admitida. Solo con `-Dgrenade.firstPixel=true`, mcopt 0.3.0-alpha.2 y Java ARM64 en macOS, el Mixin intenta usar el puente antes de `GameRenderer.render3dHud`. Si el backend Metal está inactivo o sigue abierto un pase lógico, se omite ese fotograma. Cada motivo transitorio se registra una vez por renderer. Un fallo de preparación o grabación indica la etapa, libera los recursos propios y desactiva el pase durante el resto de la vida del renderer.

### Sincronización, formato y bindings

- El blit y el triángulo se graban en el encoder del juego en el hilo de render. El blit de mcopt cierra el encoder de render nativo anterior antes de copiar, incluso si RenderPearl ya cerró su pase lógico. El dibujo lee la copia y carga el color principal como destino. La profundidad, el envío del command buffer y la presentación siguen a cargo del backend.
- El target debe ser RGBA8_UNORM, con vista del mip 0 sobre la misma textura, una capa, permisos de copia y render, y dimensiones coincidentes. En esta versión, RenderPearl no expone un contador de muestras en `GpuTexture`. El ensayo parte del target principal normal y requiere verificar en la captura el formato, una muestra, el store del color opaco/translúcido y la orientación. El fragmento descarta coordenadas fuera de la copia.
- El pipeline declara un solo recurso `Scene`. RenderPearl proporciona su textura y sampler en el slot 0. El fragmento MSL usa lectura entera en `texture(0)`, sin filtrado; el GLSL de respaldo copia por texel, para que un tinte visible pueda distinguirse de un fallback. Confirmar `main0` y `texture(0)` con el dump de mcopt. El alfa del texel se devuelve intacto.
- En resize se cierra la vista antes que su textura y se crea otra copia. En cambio de dispositivo, fallo o cierre también se cierra el pipeline. En el JAR auditado, el cierre de recursos Metal usa el retiro diferido de mcopt. La captura con resize y Metal API Validation sigue siendo necesaria para comprobar la vida efectiva en vuelo. [Auditoría del backend](RENDERER_AUDIT.md)

### Alcance del override global

mcopt lee `mcopt.metal.overrideMsl` al inicializar su compilador y aplica los archivos coincidentes a cualquier pipeline. Grenade revisa su directorio antes de preparar el pase, posiblemente después de que mcopt haya compilado otros pipelines. Esa revisión no puede proteger retroactivamente al resto de mcopt ni congelar el contenido del directorio. Usar solo la carpeta nueva generada por el script, con un único archivo cuyo nombre coincide con el pipeline exclusivo `grenade_shaders:pipeline/first_pixel`. No usar una carpeta compartida, añadir otros overrides ni modificar archivos mientras el cliente está abierto. Guardar el dump en otro directorio. La comprobación de Grenade exige ruta absoluta, directorio y archivo final sin symlink y coincidencia exacta de bytes con el shader de su JAR. El script quita permisos de escritura al archivo y a su directorio para evitar ediciones accidentales.

## Preparar el shader con Xcode

En un Mac Apple Silicon con las herramientas oficiales de Metal instaladas y Xcode seleccionado, compilar y empaquetar el JAR de Grenade. Desde la raíz del proyecto:

```sh
./tools/prepare-first-pixel-metal.sh build/libs/grenade-shaders-0.1.0-alpha.2.jar
```

[El script](../tools/prepare-first-pixel-metal.sh) extrae el MSL del JAR, registra la ruta de `metal` y la versión del SDK, compila con `xcrun -sdk macosx metal -std=metal3.0 -c` y enlaza la biblioteca con `metal`. Luego imprime las huellas SHA-256 y los argumentos de Prism. Conservar la salida, el SDK y `xcodebuild -version` con los resultados de la prueba. El `.metallib` es un artefacto de verificación del compilador. mcopt seguirá compilando el texto MSL del directorio `override` al preparar el pipeline. [Compilación de bibliotecas Metal](https://developer.apple.com/documentation/metal/building-a-shader-library-by-precompiling-source-files)

## Aceptación visual en Prism

1. Crear una instancia limpia de Minecraft 26.3 en macOS 26 o posterior con Java 25 ARM64, Fabric Loader 0.20.1, mcopt oficial 0.3.0-alpha.2 y Grenade. Usar una copia de un mundo de prueba, HDR apagado, resolución nativa y la misma escala de GUI en cada captura.
2. **Control A.** Arrancar sin argumentos de diagnóstico del pase. Confirmar en la consola que First Pixel está apagado y en F3 que mcopt está en Metal. Fijar posición, vista, hora, clima y objeto en mano. Incluir superficies grises, blancas y oscuras y un HUD visible. Capturar un frame y marcar regiones interiores del mundo, HUD opaco y mano opaca. Los píxeles transparentes del HUD mezclados con el mundo pueden cambiar al cambiar su fondo.
3. **Prueba B.** Reiniciar con los argumentos impresos por el script. Repetir exactamente la posición y ajustes. Buscar `First Pixel armed`, el mensaje de mcopt `mcopt-metal: using` con el fragmento exclusivo y `First Pixel draw recorded before the HUD`. La última línea confirma grabación de comandos. Exigir un tinte rosado visible en el mundo y comparar muestras estáticas de este con el oráculo CPU. Comparar los interiores opacos del HUD y la mano píxel a píxel.
4. Capturar el fotograma con Metal API Validation y confirmar blit → pase First Pixel → mano/HUD → presentación, bindings y formato de la copia. Repetir B con resize, recarga, pantalla completa y OIT en ambos modos. Registrar errores o skips y comprobar que el diagnóstico no se repite por fotograma. Después de cerrar, retirar los argumentos y repetir A para confirmar la desactivación.

## Estado

El build de la PR #3 de alpha.2 con Loom y el arranque en Minecraft 26.3 en NixOS sin mcopt están verificados. En la fase 1E se ejecutan comprobaciones de activación, ciclo del renderer y validación del override sin GPU. El intento de repetir Gradle en el sandbox se detuvo al inicializar su servicio de bloqueo de archivos. Quedan pendientes el compilador Apple sobre el MSL, la activación del pase con mcopt y la comparación visual en Apple Silicon.
