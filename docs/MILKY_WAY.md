# Fundamento del cielo nocturno

La fase 2B implementa en Java puro un catálogo de estrellas, una franja galáctica y una envolvente de visibilidad. El cielo conserva una orientación celeste coherente. La [luna cúbica](CUBIC_MOON.md) mantiene su geometría, fases y órbita independientes.

## Datos del cliente 26.3

En el JAR oficial de Minecraft 26.3, `data/minecraft/timeline/day.json` define una timeline de 24 000 ticks del reloj `minecraft:overworld`. Modula `visual/sun_angle`, `visual/star_angle` y `visual/star_brightness`; el brillo base de la pista alcanza 0,5 de noche y baja a cero durante el día. El bytecode de `SkyRenderer.extractRenderState(ClientLevel, float, Camera, SkyRenderState)` lee los atributos resueltos mediante el probe de la cámara. Convierte los ángulos de grados a radianes y guarda `sunAngle`, `starAngle` y `starBrightness`. También calcula `rainBrightness = 1 - level.getRainLevel(partialTick)`. `renderSunMoonAndStars` aplica una rotación fija de −90° alrededor de Y y usa `starAngle` alrededor de X al dibujar las estrellas. [Campos de SkyRenderState en 26.3](https://mappings.relativitymc.org/26.3/net/minecraft/client/render/state/SkyRenderState.html) · [Atributos de entorno](https://minecraft.wiki/w/Environment_attribute)

El adaptador futuro leerá este estado resuelto una vez por fotograma y habilitará el efecto para el skybox `OVERWORLD`. Así seguirá el tiempo que usa Minecraft, incluidos los cambios de hora y las capas de entorno, sin leer un contador propio ni cambiar el tiempo del mundo. Estrellas y franja usarán juntas la transformación estelar vanilla, sin deriva, parpadeos o rotaciones adicionales. El oscurecimiento bajo el horizonte dependerá de la composición del cielo en el backend. El polvo y las nubes del mundo podrán ocultarlo en esa etapa.

## Catálogo fijo

[StarCatalog](../src/main/java/io/github/romaler444/grenade/sky/StarCatalog.java) crea una lista inmutable la primera vez que se solicita. Usa `java.util.Random` con semilla fija `0x4752454E414445` y `StrictMath` para la proyección, sin emplear semillas del mundo. Las 8 192 estrellas se dividen en:

- **6 144 de campo.** Longitud uniforme en `[0, 2π)` y altura Y uniforme en `[-1, 1]`. La altura uniforme produce bandas de igual área y evita amontonar estrellas en los polos.
- **2 048 de la franja.** Longitud uniforme en el plano galáctico y desplazamiento triangular alrededor de la línea central. La diferencia de dos uniformes sitúa más puntos cerca del eje. Las dos poblaciones comparten el mismo catálogo y sistema de coordenadas.

Cada registro lleva una dirección unitaria, radio aparente entre 0,00022 y 0,00110 rad, brillo relativo entre 0,06 y 1 y tinte RGB lineal. La cuarta potencia de una muestra uniforme hace abundantes las estrellas pequeñas y tenues y correlaciona el brillo con su tamaño. La paleta favorece azul y blanco frío, con violeta y un 5 % esperado de rosa tenue. La etapa visual podrá darles una huella cuadrada con control de aliasing en pantalla. El catálogo queda fijo al cambiar la cámara, la dimensión, la fase lunar o la hora.

## Franja galáctica

[NightSky](../src/main/java/io/github/romaler444/grenade/sky/NightSky.java) define un círculo máximo en la esfera conceptual con normal `(0, 0.6, 0.8)` y tangentes `(1, 0, 0)` y `(0, 0.8, -0.6)`. Dada una dirección unitaria, su proyección sobre la normal equivale al seno de la latitud galáctica. El perfil se desvanece con `smoothstep` en torno a una semianchura de 0,18 en esa coordenada. La línea central se ondula suavemente con el producto de las dos coordenadas tangenciales. Una variación longitudinal de orden bajo concentra brillo en un sector y un carril de polvo desplazado reduce el brillo local. El resultado está acotado entre cero y uno. El perfil usa productos escalares y polinomios. El receptor del dato debe normalizar la dirección.

Este perfil da estructura a gran escala y no modela brazos astronómicos ni ruido fino. Reservar el detalle fino para la dirección artística en GPU, mediante textura celestial estática o muestreo de baja resolución si el perfilado lo favorece. Las direcciones coloreadas del catálogo aportan el detalle puntual. No se generan ni se evalúan catálogos por píxel.

## Intensidad nocturna

La altura solar es `cos(sunAngle)`, con el Sol directamente arriba para cero. La oscuridad pasa suavemente de cero cuando la altura es 0,02 (Sol unos 1,1° sobre el horizonte) a uno con altura −0,24 (unos 13,9° por debajo). Se usa el polinomio cúbico `t²(3−2t)` sobre el intervalo normalizado. El resultado se multiplica por `clamp(2 · starBrightness)` y por `clamp(rainBrightness)`, ambos en `[0,1]`. La ganancia dos normaliza el máximo nocturno de la timeline vanilla. Un valor resuelto de cero suprime el efecto y la lluvia lo atenúa. El ángulo produce un crepúsculo simétrico a ambos lados de la noche; la pista de brillo resuelta puede matizar esa simetría. Entradas no finitas producen cero.

## Datos propuestos para MSL

- **Catálogo estático.** Dos `float4` por estrella, `directionRadius = (x,y,z,radio)` y `colorIntensity = (r,g,b,brillo)`. La carga completa sería 256 KiB con stride de 32 bytes. Subir una vez por dispositivo y reutilizar en un dibujo agrupado. El radio es angular; la proyección decide el tamaño en píxeles. La elección de huella, rasterizado y límite de brillo se valida en el M2 Pro.
- **Estado de fotograma.** Enviar la transformación celeste derivada de `starAngle` y un `float4` con intensidad nocturna, ganancias de estrellas y franja y un reservado. Calcular el coseno solar una vez en CPU. Si el cielo está oculto, omitir el pase. Evitar asignar catálogos, buffers nuevos o muestras aleatorias en cada fotograma.
- **Franja y color.** Usar la densidad como escala de radiancia lineal y un color entre azul frío y violeta, con rosado reservado para las zonas longitudinales más brillantes. Valores iniciales para comparación visual en RGB lineal: azul `(0.20, 0.32, 0.63)`, violeta `(0.40, 0.27, 0.61)`, rosa `(0.58, 0.37, 0.59)`. Son parámetros propuestos, sujetos a validación de exposición y contraste. La franja y las estrellas pueden ajustar su intensidad por separado. La luna se compone con su propio pase y halo.

## Pruebas y estado

`./gradlew checkMilkyWay` verifica la huella de los 8 192 registros, la reutilización del catálogo, el histograma de zonas de igual área, la concentración en la franja, los límites del brillo y el radio, el carril de polvo y el perfil longitudinal. También comprueba entradas no finitas, lluvia, brillo cero, transiciones de amanecer y atardecer y repetición al completar una vuelta. Estas pruebas pueden ejecutarse con JDK 25 sin resolver Minecraft:

```sh
grenade_sky_classes=$(mktemp -d)
javac --release 25 -d "$grenade_sky_classes" src/main/java/io/github/romaler444/grenade/sky/*.java src/checks/java/io/github/romaler444/grenade/sky/*.java
java -cp "$grenade_sky_classes" io.github.romaler444.grenade.sky.MilkyWayChecks
```

En NixOS x86_64 compiló el código Java con JDK 25 contra las bibliotecas locales de Minecraft y Fabric. Pasaron las cuatro suites Java, incluida la huella del catálogo en dos procesos distintos, y las cinco pruebas Python. Gradle se detuvo al inicializar su servicio de bloqueo de archivos porque el sandbox no disponía de una dirección IP utilizable.

La integración con el estado del juego, la composición del horizonte, las capturas visuales y el rendimiento en Metal quedan pendientes.
