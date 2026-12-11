# Grenade Shaders

**Beautifully Simple. Exceptionally Fast.**

Proyecto Vanilla+ de shaders nativos en Metal Shading Language (MSL) para Minecraft Java Edition en Apple Silicon. El objetivo es 1440p a 60 FPS con 12 chunks en un M2 Pro, pendiente de medir. El material original usa [Apache-2.0](LICENSE).

La fase 1B entrega un mod Fabric de cliente. Su inicializador registra `[Grenade Shaders] Fabric client initialized` y consulta si Fabric reconoce el ID `mcopt-metal`. La comprobación informa de la presencia y versión de mcopt según Fabric. La activación del backend Metal y la ejecución de pases MSL tienen pruebas independientes pendientes.

## Compilar en NixOS x86_64

```sh
nix-shell --run './gradlew --no-daemon build'
```

El build produce `build/libs/grenade-shaders-0.1.0-alpha.2.jar`. Usa Minecraft **26.3**, la versión del tag objetivo de mcopt, Fabric Loader **0.20.1**, Loom **1.18.1**, Gradle **9.8.2** y JDK **25**. El inicializador y el acceso a metadatos vienen de Fabric Loader. El primer build necesita acceso a GitHub, Gradle y los repositorios de dependencias de Fabric, Mojang y Maven. [Release de mcopt](https://github.com/noahdunnagan/mcopt/releases/tag/v0.3.0-alpha.2) · [Loom 1.18.1](https://maven.fabricmc.net/net/fabricmc/fabric-loom/net.fabricmc.fabric-loom.gradle.plugin/1.18.1/) · [Plantilla Fabric para 26.3](https://github.com/FabricMC/fabric-example-mod/tree/26.3)

## Validación de la fase 1B

La compilación con Gradle y Fabric Loom terminó con `BUILD SUCCESSFUL`. Prism Launcher detectó `grenade_shaders 0.1.0-alpha.1` en Minecraft 26.3 con Fabric Loader 0.20.1 y Java 25. El cliente arrancó y se cerró con código 0 en un MacBook Pro Mid 2012 con NixOS x86_64 e Intel HD 4000, usando OpenGL 4.2 mediante Mesa. La prueba terminó en el menú principal y dejó la carga de mundos fuera de su alcance.

```text
[Grenade Shaders] Fabric client initialized. mcopt: ABSENT. Metal passes inactive.
```

Ese mensaje confirma que Fabric ejecutó el inicializador de Grenade con mcopt ausente. La [guía de contribución](CONTRIBUTING.md) detalla las comprobaciones y el arranque del Wrapper.

El prototipo First Pixel 0.1.0-alpha.2 está desactivado por defecto. La [guía de First Pixel](docs/FIRST_PIXEL.md) describe la preparación del override aislado y la prueba pendiente en Metal.

## Próxima prueba en Prism Launcher

En Apple Silicon con macOS 26 o posterior y Java 25 ARM64, crear una instancia limpia de Minecraft 26.3 con Fabric Loader 0.20.1. Instalar Grenade y el JAR oficial de mcopt 0.3.0-alpha.2 desde **Editar instancia → Mods → Añadir archivo**. Este tag de mcopt excluye Sodium e Iris. Buscar `TARGET_VERSION_PRESENT` en la consola para confirmar que Fabric detecta mcopt y `Metal 3 (mcopt)` en F3 para confirmar el backend activo. El futuro pase de Grenade requerirá una captura GPU propia. [Instalación de mcopt](https://github.com/noahdunnagan/mcopt#install) · [Java en Prism](https://prismlauncher.org/wiki/getting-started/installing-java/)

- [Arquitectura y licencia](ARCHITECTURE.md)
- [Auditoría del flujo de renderizado de mcopt](docs/RENDERER_AUDIT.md)
- [Hoja de ruta y pruebas en el M2 Pro](ROADMAP.md)
