# Fundamento de la luna cúbica

La fase 2A define una malla y un modelo de fase en Java puro. La Vía Láctea tendrá su propio componente de cielo. El halo luminoso queda para la composición GPU.

## Fuente de fase en Minecraft 26.3

El cliente oficial 26.3 confirma dos piezas distintas. Los datos del juego, en `data/minecraft/timeline/moon.json`, definen un período de 192 000 ticks para el reloj `minecraft:overworld`. La pista `minecraft:visual/moon_phase` cambia discretamente cada 24 000 ticks. `data/minecraft/tags/timeline/in_overworld.json` incluye esa timeline. El bytecode de `SkyRenderer.extractRenderState(ClientLevel, float, Camera, SkyRenderState)` obtiene el valor resuelto de `EnvironmentAttributes.MOON_PHASE` mediante el atributo de entorno de la cámara, lo guarda en `SkyRenderState.moonPhase` y obtiene `moonAngle` por separado. `net.minecraft.world.level.MoonPhase.index()` devuelve el índice explícito de cada fase y `startTick()` lo multiplica por 24 000. [Campo en SkyRenderState 26.3](https://mappings.relativitymc.org/26.3/net/minecraft/client/render/state/SkyRenderState.html) · [Atributo visual de fase](https://minecraft.wiki/w/Environment_attribute)

| Índice | Fase | Inicio vanilla |
| --- | --- | ---: |
| 0 | Luna llena | 0 |
| 1 | Gibosa menguante | 24 000 |
| 2 | Cuarto menguante | 48 000 |
| 3 | Menguante fina | 72 000 |
| 4 | Luna nueva | 96 000 |
| 5 | Creciente fina | 120 000 |
| 6 | Cuarto creciente | 144 000 |
| 7 | Gibosa creciente | 168 000 |

El futuro adaptador usará `LunarPhase.fromMinecraftIndex(sky.moonPhase.index())` cuando el estado de cielo resuelto dibuje una luna. Así respeta los cambios de hora y las modificaciones de atributos o timelines que Minecraft haya aplicado para ese mundo y cámara. Su posición orbital se obtendrá del camino vanilla con `sky.moonAngle`. La referencia `atVanillaTick` existe para pruebas y comparaciones fuera del juego. Normaliza el tick con `floorMod(tick, 192_000)` y divide por 24 000, con comportamiento definido para negativos y los extremos de `long`. Un índice resuelto fuera de rango es inválido y el futuro adaptador deberá omitir el efecto con un diagnóstico. Grenade conserva el reloj del juego y evita las interpolaciones de fase entre días.

## Geometría y orientación

`MoonCube` define seis caras, 24 vértices en total (cuatro por cara), 36 índices una vez replicado el patrón de dos triángulos, y ocho posiciones únicas en coordenadas locales ±1. Cada cara tiene normal de eje y UV propios de 0 a 1. Los triángulos se ordenan en sentido antihorario vistos desde fuera. Las UV son independientes en cada cara, lo que permite texturas ligeramente pixeladas con muestreo nearest a la resolución que se elija para la dirección artística.

La orientación del cubo coincide con los ejes del mundo y permanece fija. Trasladar solo el centro mediante la órbita vanilla y aplicar una escala uniforme. Las caras visibles pueden cambiar con la dirección de observación aunque el cubo no rote. La fase se evalúa en una proyección independiente del cubo, con derecha y arriba definidos en el cielo. Para Vanilla, usar una base ortonormal de la órbita, estable frente al roll de la cámara: proyectar la normal del plano orbital en el plano perpendicular a la dirección de observación y derivar la otra tangente por producto vectorial. Si una órbita modificada deja esa proyección casi nula, elegir un eje fijo alternativo. La base define la máscara, el mundo define la orientación de la malla.

## Modelo de iluminación elegido

| Técnica | Apariencia y límites |
| --- | --- |
| Geométrica 3D | Un Lambertiano `max(dot(normal, light), 0)` sobre el cubo da volumen. Cada cara plana recibe un nivel constante y cambia de brillo al variar la dirección de la luz. El terminador pasa por aristas y puede mostrar franjas rectangulares difíciles de identificar como crecientes. La combinación de rotación de cámara y caras visibles cambia la cobertura aparente. |
| Máscara de fase | Proyectar el fragmento sobre un disco de referencia y evaluar un terminador curvo continuo. Llena ilumina todo el interior del disco y nueva lo oscurece por completo. Menguante ilumina desde la izquierda y creciente desde la derecha. Las caras que se tocan comparten la misma proyección para evitar cortes en sus aristas. La silueta y perspectiva son las del cubo. |
| Combinada | Usar la máscara como cobertura de fase y, en una etapa visual posterior, una modulación moderada por cara para mantener la lectura de volumen. La fase queda reconocible aunque el contraste entre caras sea sutil. |

El oráculo CPU implementa la máscara binaria. Para `x² + y² ≤ 1` calcula `z = sqrt(1 - x² - y²)` y clasifica como iluminado cuando `x · lightRight + z · lightTowardViewer > 0`. La luna llena incluye el borde y la nueva queda oscura incluso en el terminador. Los cuartos cortan en el centro y las gibosas y crecientes desplazan el terminador mediante pasos direccionales de 45°. La intensidad física y el ancho visual de transición se ajustarán en GPU. La fracción `(1 + lightTowardViewer) / 2` es la de una esfera de referencia, de modo que no se usa como porcentaje de píxeles iluminados del cubo.

## Contrato propuesto para MSL

- Enviar la malla estática una vez. Convertir los componentes CPU a una representación con layout explícito, por ejemplo tres grupos `float4` para posición local, normal y UV con padding. Mantener el patrón repetido de índices de triángulos.
- Por fotograma, enviar `float4 centerAndHalfEdge` (centro relativo a cámara y semiarista), `float4 phaseRight` y `float4 phaseUp` (ejes de la proyección), y `float4 phaseLight` (derecha, hacia el observador, inverso del radio y reservado). Usar grupos de 16 bytes. El shader aplica la vista y proyección del juego al centro trasladado y a los vértices orientados en ejes mundiales. No son firmas implementadas de Metal.
- La máscara usa las proyecciones del offset mundial de la superficie sobre ambos ejes, escaladas por el inverso de un radio de referencia común. Con proyección ortográfica local, el radio `sqrt(3) · semiarista` cubre todas las esquinas desde cualquier ángulo. Ajustar la curvatura aparente al evaluar el diseño en pantalla. El mismo modelo puede suavizar el terminador con un ancho dependiente del tamaño proyectado, conservando llena y nueva como extremos exactos.
- Mantener la textura de superficie, los parámetros futuros del halo y la Vía Láctea separados de las fases. Comprobar la orientación de menguantes y crecientes, la discretización temporal y la lectura del cubo con capturas en las ocho fases antes de cerrar el contrato de GPU.

## Pruebas

`./gradlew checkCubicMoon` ejecuta las comprobaciones Java independientes. Cubren el orden de índices, ambos lados de los límites de fase, el reinicio del ciclo, ticks negativos, extremos de `long`, simetría y contornos del terminador, y geometría (ocho esquinas, seis normales, UV y winding exterior de ambos triángulos por cara). Para ejecutarlas con JDK 25 y sin resolver dependencias de Minecraft:

```sh
grenade_moon_classes=$(mktemp -d)
javac --release 25 -d "$grenade_moon_classes" src/main/java/io/github/romaler444/grenade/moon/*.java src/checks/java/io/github/romaler444/grenade/moon/*.java
java -cp "$grenade_moon_classes" io.github.romaler444.grenade.moon.CubicMoonChecks
```
