# First Pixel en Apple Silicon

El prototipo `0.1.0-alpha.2` aplica una ganancia RGB (1,20 · 0,65 · 0,85) en espacio lineal para obtener un tinte rosado fácil de reconocer. Conserva el alfa. El MSL lee y devuelve valores sRGB codificados sobre texturas RGBA8_UNORM. La convención de color concreta del target se contrastará con la captura. El [oráculo CPU](../tests/test_probe_color.py) conserva casos de referencia y comprueba la ganancia del shader.

## Ruta de ejecución

El Mixin se ejecuta en HEAD de `GameRenderer.render3dHud`. El interruptor `grenade.firstPixel` está apagado por defecto. La ruta experimental exige macOS ARM64 y los metadatos exactos de mcopt 0.3.0-alpha.2 antes de resolver `MetalBridge`. La resolución por nombre se limita a `encoder(CommandEncoderBackend)` e `inRenderPass(Object)`, métodos públicos comprobados en el JAR oficial. Esto evita una dependencia de compilación con mcopt y evita cargar su código cuando está ausente. El backend debe devolver el encoder Metal y estar fuera de un pase lógico. El target debe tener un color RGBA8_UNORM utilizable y una vista del mip 0 con dimensiones coincidentes. Cuando falta un requisito del fotograma, el pase se omite y deja un diagnóstico. [Auditoría del backend](RENDERER_AUDIT.md)

La ruta graba la copia de escena y el dibujo en el encoder del juego, sin enviar un command buffer adicional. El triángulo lee una copia privada y escribe en el color principal con carga de su contenido previo. La mano y la interfaz se componen después. Al cambiar las dimensiones se recrea la copia usando la liberación diferida de los recursos de mcopt a través de RenderPearl. El pipeline se compila al primer uso. Su GLSL de respaldo es identidad, de modo que un tinte visible aporta evidencia de que se usó el fragmento MSL. El nombre `main0` y la asignación `texture(0)` deben cotejarse además con el dump de mcopt antes de declarar válido el pase.

## Preparar Prism

1. Crear una instancia limpia de Minecraft 26.3 en macOS 26 o posterior con Java 25 ARM64, Fabric Loader 0.20.1, mcopt oficial 0.3.0-alpha.2 y Grenade 0.1.0-alpha.2. Usar una copia de un mundo de prueba. Empezar sin mods adicionales, con resolución nativa y HDR desactivado.
2. En la primera ejecución dejar apagado el pase. Confirmar `TARGET_VERSION_PRESENT` en la consola y `Metal 3 (mcopt)` en F3. Capturar una escena que contenga superficies grises, blancas y oscuras y un HUD visible.
3. Cerrar el juego. Crear un directorio dedicado y vacío, limitado al fragmento del pipeline `grenade_shaders:pipeline/first_pixel`. Desde la raíz del repositorio:

   ```sh
   grenade_override_dir=$(mktemp -d)
   cp src/main/resources/assets/grenade_shaders/first_pixel/probe.metal \
      "$grenade_override_dir/grenade_shaders_pipeline_first_pixel.fs.metal"
   printf '%s\n' "$grenade_override_dir"
   ```

   Añadir a la instancia los argumentos JVM `-Dgrenade.firstPixel=true` y `-Dmcopt.metal.overrideMsl=/ruta/absoluta/al/directorio`. El override es global para mcopt y se lee al inicializar su compilador. Por eso el directorio debe contener exclusivamente ese archivo original. Grenade valida el nombre y compara los bytes con el recurso empaquetado antes del primer pase. Usar una instancia dedicada y reiniciarla después de cambiar los argumentos. Opcionalmente usar `-Dmcopt.metal.dumpMsl=/otra/ruta/vacia` para examinar el vertex y el fragmento generado. Mantener el directorio de dump separado del override.
4. Volver a la misma escena. Buscar el mensaje de mcopt `mcopt-metal: using` con el nombre exclusivo del fragmento y después `First Pixel draw recorded before the HUD`. El segundo mensaje confirma el registro de comandos. Usar la captura GPU para confirmar que el fragmento real usa la entrada esperada y que se ejecuta copia → pase → mano/HUD → presentación. Si el ensamblaje del pipeline devuelve un error, cotejar la entrada y bindings del fragmento generado y revisar los formatos del attachment antes de continuar.
5. Con Metal API Validation, comparar el mundo con el control, verificar que HUD y mano mantienen su color, comprobar esquinas, alfa, resize, pantalla completa, recarga de recursos y OIT en ambos modos. Registrar si `render3dHud` mantiene el punto de inserción y mostrar coste del pase más copia. Quitar el argumento de activación y el override y volver a arrancar para comprobar el retorno al control.

## Estado

En NixOS se compilaron las clases contra las bibliotecas locales de Minecraft 26.3, Fabric Loader y Mixin y se generó un JAR experimental con las herramientas del JDK. Shaderc compiló las dos etapas GLSL a SPIR-V, y una prueba de RenderPearl con un backend de comprobación sin GPU verificó el nombre del pipeline y el único recurso en el slot 0. La compilación con Loom en el sandbox se detuvo al inicializar el servicio de bloqueo de archivos de Gradle. Falta ejecutar el JAR nuevo dentro de Minecraft, compilar el fragmento MSL en macOS y verificar el fotograma y el HUD en Metal.
