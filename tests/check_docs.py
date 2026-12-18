"""Check the required documentation and its relative inline links."""

import re
from pathlib import Path
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
DOCUMENTS = ("README.md", "ARCHITECTURE.md", "ROADMAP.md", "CONTRIBUTING.md", "docs/RENDERER_AUDIT.md", "docs/FIRST_PIXEL.md", "docs/CUBIC_MOON.md", "docs/MILKY_WAY.md", "docs/DISTANT_HORIZONS.md")
INLINE_LINK = re.compile(r"\[[^\]\n]+\]\(([^\s)]+)\)")


def main():
    errors = []
    for name in DOCUMENTS:
        document = ROOT / name
        try:
            content = document.read_text(encoding="utf-8")
        except (OSError, UnicodeError) as error:
            errors.append(f"{name}: {error}")
            continue

        if not content.startswith("# "):
            errors.append(f"{name}: falta el título principal")

        for line_number, line in enumerate(content.splitlines(), start=1):
            for target in INLINE_LINK.findall(line):
                link = urlsplit(target)
                if link.scheme or link.netloc or not link.path:
                    continue

                destination = document.parent / unquote(link.path)
                if not destination.exists():
                    errors.append(f"{name}:{line_number}: destino inexistente: {target}")

    for error in errors:
        print(error)
    if errors:
        return 1

    print(f"Documentación verificada ({len(DOCUMENTS)} archivos).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
