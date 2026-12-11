# Grenade Shaders

**Beautifully Simple. Exceptionally Fast.**

Proyecto Vanilla+ de shaders nativos en Metal Shading Language (MSL) para Minecraft Java Edition en Apple Silicon.

La fase 0 contiene investigación, un plan de integración y comprobaciones estáticas. Grenade todavía carece de una versión instalable y de validación en Metal. El desarrollo inicial se hace en un MacBook Pro Mid 2012 con NixOS x86_64, 16 GB de RAM y SSD.

La auditoría de la fase 1A documenta las operaciones disponibles en mcopt y el puente que podría necesitar Grenade. El material original se publica bajo [Apache-2.0](LICENSE).

El objetivo inicial es mantener 60 FPS a 2560 × 1440 de resolución interna con 12 chunks de distancia de renderizado en un MacBook Pro de 14 pulgadas con M2 Pro, GPU de 16 núcleos y 16 GB de memoria unificada. La medición queda pendiente del equipo objetivo.

- [Arquitectura, evaluación de renderizadores y licencia](ARCHITECTURE.md)
- [Auditoría del flujo de renderizado de mcopt](docs/RENDERER_AUDIT.md)
- [Hoja de ruta, primer prototipo y pruebas en el M2 Pro](ROADMAP.md)
- [Entorno Linux y guía de contribución](CONTRIBUTING.md)

Desde la raíz del proyecto, ejecuta las comprobaciones con `nix-shell --run 'python3 tests/check_docs.py'` o con Python 3 ya instalado mediante `python3 tests/check_docs.py`.
