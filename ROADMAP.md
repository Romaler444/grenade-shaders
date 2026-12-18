# Hoja de ruta

## Fase 0 · Fundación

Fase aprobada. Se documentaron los candidatos y límites de integración y se fijó un entorno Linux mínimo. Las decisiones pendientes están en [Arquitectura](ARCHITECTURE.md).

## Fase 1A · Auditoría de integración

La [auditoría de mcopt](docs/RENDERER_AUDIT.md) identifica la compilación MSL, la redirección de pases y la copia en el fotograma. La propuesta mantiene Grenade como JAR Fabric con un puente acotado en mcopt si la interfaz del tag resulta insuficiente. Antes de implementar el ensayo integrado, verificar el punto previo a la mano, los formatos y el acceso desde un JAR separado en el código y artefacto fijados. La licencia del material original ya es [Apache-2.0](LICENSE).

## Fase 1B · Prototipo Fabric

**Verificada en NixOS x86_64.** El JAR 0.1.0-alpha.1 se compiló con Gradle y Loom y se cargó desde Prism en Minecraft 26.3 con Fabric Loader 0.20.1 y Java 25. El inicializador informó `mcopt: ABSENT` y el cliente se cerró con código 0. El ensayo usó OpenGL 4.2 con Mesa y terminó en el menú, sin crear ni cargar mundos. La detección conjunta con mcopt y la activación del backend Metal en el M2 Pro siguen pendientes.

## Fase 1C · Auditoría binaria de mcopt

La [auditoría](docs/RENDERER_AUDIT.md) verificó el SHA-256 del JAR oficial y comprobó con `javap`, `llvm-nm` y una compilación Java desde un paquete externo que el binario ofrece un puente de bajo nivel y un override de MSL. El primer ensayo usará Grenade como JAR Fabric independiente con mcopt intacto, un pipeline RenderPearl dedicado y una inyección antes de la mano y el HUD. La captura GPU en Apple Silicon decidirá si esta vía basta o hace falta un puente pequeño.

## Fase 1D · Primer pase Metal

El prototipo First Pixel ya contiene un fragmento MSL, un pipeline RenderPearl y el enganche experimental previo al HUD. Sigue apagado por defecto. La [guía de First Pixel](docs/FIRST_PIXEL.md) describe la comprobación de slots, texturas y orden real de ejecución que falta hacer en el M2 Pro.

**Ensayo autónomo en el Mac.** Un triángulo de pantalla completa generado con `vertex_id` y un fragment shader MSL que muestrea una textura SDR y aplica una ganancia por canal. Usar entrada y destino independientes `RGBA8Unorm_sRGB`, un muestreo por píxel con filtro nearest y alfa intacto. Metal decodifica al leer la textura y codifica al escribir el destino. Con una textura de prueba 4 × 4 asimétrica definida por `PROBE_PIXELS` en [el oráculo CPU](tests/test_probe_color.py), comparar el resultado con una referencia CPU que aplique sRGB → lineal → ganancia → sRGB, con tolerancia de un nivel por canal de 8 bits.

- Ganancia `(1, 1, 1)` para el control y `(1.05, 1, 0.95)` para verificar el efecto. Incluir negro, gris medio, blanco, alfa parcial y esquinas distintas para detectar orientación, saturación y cambios de alfa.
- Compilar `probe.metal` a IR con `xcrun -sdk macosx metal -c probe.metal -o probe.ir` y enlazar con `xcrun -sdk macosx metal probe.ir -o probe.metallib`. El ejecutable de prueba creará el pipeline, dibujará fuera de pantalla y leerá el resultado tras completar el command buffer. Estos comandos describen el ensayo futuro. [Compilación de bibliotecas Metal](https://developer.apple.com/documentation/metal/building-a-shader-library-by-precompiling-source-files)

**Ensayo integrado tras la revisión del backend.** Ejecutar el mismo efecto sobre el color resuelto de la escena antes del HUD y de la presentación. Adaptar el pipeline al formato y al espacio de color reales de la escena. El interruptor apagado omite el pase. Criterios de aceptación: el tinte aparece solo en el mundo, el HUD conserva sus colores, apagar el pase recupera la imagen de referencia, no hay errores de Metal API Validation, y redimensionar, alternar pantalla completa, recargar recursos y cambiar de dimensión conservan el funcionamiento. Confirmar con una captura GPU que se ejecuta MSL y registrar el coste del pase.

## Fase 1E · Preparación de Metal

El pase cuenta con diagnósticos de arranque y de grabación, validación del directorio de override y pruebas Java independientes de Minecraft. El siguiente paso en Apple Silicon es compilar el fragmento extraído del JAR con Xcode y hacer la comparación A/B y la captura GPU descritas en la [guía de First Pixel](docs/FIRST_PIXEL.md).

## Fase 2 · Identidad Vanilla+

**Fase 2A.** La [base de la luna cúbica](docs/CUBIC_MOON.md) contiene la malla fija, el mapeo de las ocho fases de Minecraft 26.3 y el oráculo CPU del terminador. Quedan pendientes el adaptador al estado del cielo, las texturas y la validación del futuro pase MSL. El halo y la Vía Láctea permanecen como trabajos independientes.

**Fase 2B.** La [base del cielo nocturno](docs/MILKY_WAY.md) define un catálogo fijo de estrellas, un perfil galáctico sobre la esfera y la intensidad a partir de los atributos resueltos del cielo. El adaptador de Minecraft y la validación visual y de rendimiento quedan pendientes.

**Fase 2C.** La [auditoría de Distant Horizons](docs/DISTANT_HORIZONS.md) fija DH 3.3.4-26.3 con Blaze3D como primer candidato y define el protocolo Apple Silicon. El orden exacto de composición y los recursos de profundidad siguen pendientes de captura.

| Efecto | Dirección aprobada |
| --- | --- |
| Día, atardecer y sombras | Luz diurna luminosa, ligeramente cálida y equilibrada. Atardeceres dorados naturales. Sombras suaves con oclusión ambiental ligera. |
| Vegetación y nubes | Vegetación vanilla natural totalmente estática. Nubes planas y cuadradas, con iluminación sutil según la hora. |
| Agua | Superficie perfectamente plana, sin olas ni desplazamiento geométrico. Cristalina, con reflejos del cielo, árboles, montañas y construcciones. |
| Noche y luna | Vía Láctea destacada con estética parcialmente vanilla y estrellas abundantes. Luna cúbica tridimensional, sin rotación sobre sí misma, con brillo suave y ocho fases sincronizadas con el juego. |
| Cuevas y lluvia | Cuevas oscuras, misteriosas y con luz localizada. Lluvia grisácea y natural con niebla ligera. |
| Nether y End | Atmósfera por bioma en el Nether, con luz azul verdosa en el bosque distorsionado. End fantasmal con niebla violeta suave. |
| Posprocesado | Imagen natural y limpia con bloom muy sutil y saturación moderada. |

Introducir primero luz diurna, cielo y nubes planas. Medir sombras y oclusión por separado. Evaluar el agua junto con el orden de transparencias. Añadir después noche y luna, ambientes de dimensión, lluvia y bloom. Cada efecto entra con interruptor, escena reproducible y medición de coste. Ajustar después, según los datos, resolución de reflejos, distancia o resolución de sombras y calidad del bloom.

## Validación pendiente en el M2 Pro

- **Herramientas y GPU.** Registrar macOS, versión del SDK y Xcode. Compilar y cargar MSL, verificar formato y bindings mediante creación del pipeline y captura de GPU, y pasar el ensayo autónomo. Probar tamaños de destino, sincronización y duración de texturas en vuelo.
- **Prism Launcher.** Crear una instancia limpia de Minecraft 26.3 con Fabric Loader 0.20.1 y Java 25 ARM64, usando la detección y descarga automática de Java cuando estén disponibles. Instalar exclusivamente el JAR del backend elegido y luego el artefacto de prueba correspondiente al diseño aprobado. Para mcopt, verificar en F3 `Metal 3 (mcopt)`, en logs la arquitectura del proceso y en captura GPU el pase. Repetir con el lanzador oficial si hace falta aislar un problema de empaquetado. [Instalación de mcopt](https://github.com/noahdunnagan/mcopt#install) · [Java en Prism](https://prismlauncher.org/wiki/getting-started/installing-java/)
- **Integración y calidad.** Comprobar interfaz, mano, agua, vidrio, partículas y transparencias con los modos del juego, además de recarga y cambio de dimensión. Al incorporar cada efecto, capturar sus escenas representativas. Comprobar las ocho fases contra Minecraft y observar reflejos con la geometría dentro y fuera de cámara.
- **Rendimiento.** Medir el mismo mundo, semilla, ruta y ajustes con backend base, Grenade activo y un efecto cambiado por vez. Usar salida e imagen interna a 2560 × 1440, escala al 100 %, 12 chunks de renderizado, resolución dinámica desactivada y condiciones de energía comparables. Registrar distancia de simulación, versión de cada componente y dimensiones reales en píxeles. Precalentar 30 s y repetir la misma ruta de 60 s al menos tres veces. Separar carga en frío de chunks y compilación inicial de las pasadas con caché caliente.
- **Criterio inicial.** Medir sin VSync ni límite para comparar tiempos CPU/GPU, mediana, p95 y p99 de frame, y coste GPU por pase cuando la herramienta lo permita. El objetivo es p95 de frame ≤ 16,67 ms en las escenas acordadas a resolución interna nativa, y comprobación adicional a 60 FPS limitados para observar la regularidad de presentación. Informar memoria, ajustes y coste de cada opción junto al resultado.
