"""Inspect a checksum-matched upstream mcopt release without loading its classes."""

import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZipFile

RELEASE_SHA256 = "72e12a907c85371cce3045a798b0fbcac88c31b0f1fbc9bf8f6dfa99f2cacfe3"
CLASSES = {
    "Preload", "MetalBackend", "MetalDevice", "MetalEncoder", "MetalRenderPass",
    "MetalPipeline", "MetalTexture", "MetalSurface", "Native", "MetalBridge",
    "MetalHooks", "PassDelegate", "MetalShaderRegistry",
}


def run(*command):
    print(f"\n$ {' '.join(command)}", flush=True)
    subprocess.run(command, check=True)


def inspect(path, scratch):
    run("jar", "--list", "--file", str(path))
    with ZipFile(path) as archive:
        members = archive.namelist()
        metadata = {}
        if "fabric.mod.json" in members:
            metadata = json.loads(archive.read("fabric.mod.json"))
            print(f"\n{path.name} · fabric.mod.json\n{json.dumps(metadata, indent=2)}")
        for member in members:
            if not member.startswith("mcopt/") or not member.endswith(".class"):
                continue
            outer_class = Path(member).stem.split("$", 1)[0]
            if outer_class in CLASSES:
                class_name = member.removesuffix(".class").replace("/", ".")
                run("javap", "-p", "-s", "-c", "-classpath", str(path), class_name)
        for index, nested in enumerate(metadata.get("jars", [])):
            directory = scratch / str(index)
            directory.mkdir(parents=True)
            nested_path = directory / Path(nested["file"]).name
            nested_path.write_bytes(archive.read(nested["file"]))
            inspect(nested_path, directory)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path, help="JAR oficial de GitHub Releases")
    path = parser.parse_args().jar.resolve()
    data = path.read_bytes()
    actual_digest = hashlib.sha256(data).hexdigest()
    print(f"Archivo: {path.name}\nBytes: {len(data)}\nSHA-256 local: {actual_digest}", flush=True)
    if actual_digest != RELEASE_SHA256:
        parser.exit(1, "El SHA-256 local difiere del digest publicado por GitHub Releases.\n")
    print("El SHA-256 coincide con el digest de GitHub Releases.", flush=True)
    with tempfile.TemporaryDirectory(prefix="grenade-mcopt-") as directory:
        inspect(path, Path(directory))


if __name__ == "__main__":
    main()
