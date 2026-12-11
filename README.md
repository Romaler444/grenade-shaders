# Grenade Shaders

**Beautifully Simple. Exceptionally Fast.**

Proyecto Vanilla+ de shaders nativos en Metal Shading Language (MSL) para Minecraft Java Edition en Apple Silicon. El objetivo es 1440p a 60 FPS con 12 chunks en un M2 Pro, pendiente de medir. El material original usa [Apache-2.0](LICENSE).

La fase 1B entrega un mod Fabric de cliente. Su inicializador registra `[Grenade Shaders] Fabric client initialized` y consulta si Fabric reconoce el ID `mcopt-metal`. La detección es informativa. Los pases Metal, la carga dentro de Minecraft y la ejecución conjunta con mcopt siguen pendientes de validación.

## Compilar en NixOS x86_64

```sh
nix-shell --run './gradlew --no-daemon build'
```

El build produce `build/libs/grenade-shaders-0.1.0-alpha.1.jar`. Usa Minecraft **26.3**, la versión del tag objetivo de mcopt, Fabric Loader **0.20.1**, Loom **1.18.1**, Gradle **9.8.2** y JDK **25**. El inicializador y el acceso a metadatos vienen de Fabric Loader. El primer build necesita acceso a GitHub, Gradle y los repositorios de dependencias de Fabric, Mojang y Maven. [Release de mcopt](https://github.com/noahdunnagan/mcopt/releases/tag/v0.3.0-alpha.2) · [Loom 1.18.1](https://maven.fabricmc.net/net/fabricmc/fabric-loom/net.fabricmc.fabric-loom.gradle.plugin/1.18.1/) · [Plantilla Fabric para 26.3](https://github.com/FabricMC/fabric-example-mod/tree/26.3)

En NixOS se verificaron la compilación con `javac --release 25` contra Fabric Loader 0.20.1, el empaquetado con `jar` y las pruebas sin Minecraft. El sandbox impidió descargar el Wrapper, por lo que queda pendiente repetir el build con Loom. El [procedimiento de contribución](CONTRIBUTING.md) detalla las comprobaciones y el arranque del Wrapper.

## Próxima prueba en Prism Launcher

1. Crear una instancia limpia de Minecraft 26.3 con Fabric Loader 0.20.1 y Java 25. Instalar el JAR de Grenade desde **Editar instancia → Mods → Añadir archivo**. Abrir la consola de Prism y buscar el mensaje de inicialización con `mcopt: ABSENT`. Esta primera prueba también se puede intentar en Linux si el cliente arranca.
2. En Apple Silicon con macOS 26 o posterior y Java 25 ARM64, añadir el JAR oficial de mcopt 0.3.0-alpha.2 a la misma instancia limpia. La configuración de mcopt en este tag excluye Sodium e Iris. Buscar `TARGET_VERSION_PRESENT` en la consola y `Metal 3 (mcopt)` en F3. La primera señal corresponde a los metadatos Fabric y la segunda al backend activo. El pase MSL requerirá además una captura GPU. [Instalación de mcopt](https://github.com/noahdunnagan/mcopt#install) · [Java en Prism](https://prismlauncher.org/wiki/getting-started/installing-java/)

- [Arquitectura y licencia](ARCHITECTURE.md)
- [Auditoría del flujo de renderizado de mcopt](docs/RENDERER_AUDIT.md)
- [Hoja de ruta y pruebas en el M2 Pro](ROADMAP.md)
