# Contribuir

## Comprobaciones en Linux

Desde la raíz del repositorio:

```sh
nix-shell --run 'python3 tests/check_docs.py && python3 -B -m unittest discover -s tests'
```

`shell.nix` fija Nixpkgs por commit y prepara JDK 25, curl y Python 3 para x86_64-linux. La primera ejecución puede necesitar acceso a GitHub y a la caché de Nix. Si ya tienes Python 3, puedes ejecutar la comprobación directamente:

```sh
python3 tests/check_docs.py && python3 -B -m unittest discover -s tests
git diff --check
```

La comprobación lee en UTF-8 los documentos requeridos, incluida la auditoría, verifica sus títulos y busca destinos locales rotos en enlaces Markdown en línea. Funciona sin red. `git diff --check` comprueba el espacio en blanco de los cambios en el árbol de trabajo. Usa también `git diff --cached --check` si hay cambios preparados para commit.

El oráculo CPU requiere Python 3.10 o posterior. Comprueba la conversión sRGB en los 256 niveles de 8 bits, la ganancia en espacio lineal, la saturación, el alfa y que la textura de prueba permita detectar inversiones. Su salida será la referencia para comparar píxeles en macOS.

## Build y estructura del prototipo

Ejecuta `nix-shell --run './gradlew --no-daemon build'`. Fuera de Nix, usa JDK 25, curl y las utilidades GNU del sistema, incluido sha256sum. El lanzador POSIX descarga el JAR oficial del Wrapper de Gradle 9.8.2 cuando falta, verifica su SHA-256 y delega en él. El Wrapper verifica también el SHA-256 del ZIP de Gradle. El JAR descargado se guarda en `gradle/wrapper/` y Gradle guarda su distribución en la caché del usuario. [Sumas oficiales de Gradle](https://gradle.org/release-checksums/#v9.8.2)

- `src/main/java/io/github/romaler444/grenade/` contiene el inicializador Fabric. `compat/` aísla la consulta de metadatos de mcopt del resto del mod.
- `src/main/resources/` contiene los metadatos Fabric. Los futuros recursos MSL empaquetados tendrán su propio directorio en ese árbol. Las fuentes Metal autónomas tendrán su sitio en `shaders/` cuando exista el ensayo.
- La configuración y la gestión de pases tendrán sus paquetes propios cuando aparezcan sus primeras opciones y operaciones.
- `src/checks/java/` contiene pruebas Java sin Minecraft ni GPU. `./gradlew checkCompatibility` las ejecuta y `build` las incluye. `tests/` conserva las pruebas Python.

## Qué preparar en NixOS x86_64

| Trabajo | Comprobación en Linux |
| --- | --- |
| Documentación, configuración y datos | Revisar enlaces locales, rangos, valores por defecto y errores de parseo al introducir configuración. |
| Matemáticas portables | Crear referencias CPU deterministas para color sRGB, fases lunares y muestreo. Comprobar límites y vuelta de la fase 7 a la 0 cuando se introduzca esa lógica. |
| MSL | Escribir fuentes y revisar interfaces. Cuando exista el primer pase, comprobar que el archivo y los puntos de entrada que declara el host están presentes, y contrastar índices y layout declarados contra el contrato de CPU. Son comprobaciones estructurales. |
| Java y dependencias | Tras revisar la integración, compilar y probar lógica Java pura con un JDK abierto fijado. Auditar el árbol de Gradle y el contenido del JAR antes de distribuirlo. |
| Metal | La compilación MSL, la validación del ABI del shader, la creación de pipelines, el resultado visual y los tiempos GPU requieren las herramientas de Apple y las pruebas descritas en la hoja de ruta. |

## Proponer cambios

- Describe el cambio, su alcance y cómo se verificó. Si afecta a un pase, indica sus recursos de entrada y salida, el momento del frame y las condiciones para omitirlo.
- Antes de añadir una dependencia importante o modificar un renderizador externo, presenta una propuesta con versión o commit, punto de integración, licencias y coste de mantenimiento.
- Incluye procedencia y avisos para código o recursos de terceros. Usa datos de prueba propios o con permisos claros de redistribución.
- Al publicar resultados gráficos, registra equipo, sistema, versiones, resolución interna y ajustes. Distingue entre comprobación estática, compilación y ejecución sobre una GPU Metal.

El [plan de arquitectura](ARCHITECTURE.md) recoge las decisiones pendientes. La [hoja de ruta](ROADMAP.md) contiene el protocolo de pruebas en macOS.
