#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu

if [ "$#" -ne 1 ]; then
    printf 'Usage: %s <grenade-shaders.jar>\n' "$0" >&2
    exit 2
fi
if [ "$(uname -s)" != Darwin ] || [ "$(uname -m)" != arm64 ]; then
    printf '%s\n' 'Run this script on Apple Silicon macOS with the official Metal toolchain.' >&2
    exit 1
fi

umask 077
work=$(mktemp -d)
printf 'First Pixel work directory: %s\n' "$work"
source="$work/probe.metal"
unzip -p "$1" 'assets/grenade_shaders/first_pixel/probe.metal' > "$source"

xcrun --find metal
xcrun --sdk macosx --show-sdk-version
xcrun -sdk macosx metal -std=metal3.0 -c "$source" -o "$work/probe.ir"
xcrun -sdk macosx metal "$work/probe.ir" -o "$work/probe.metallib"

mkdir "$work/override"
override="$work/override/grenade_shaders_pipeline_first_pixel.fs.metal"
cp "$source" "$override"
chmod a-w "$override" "$work/override"
shasum -a 256 "$1" "$override" "$work/probe.metallib"
printf 'JVM arguments:\n-Dgrenade.firstPixel=true\n-Dmcopt.metal.overrideMsl="%s"\n' "$work/override"
