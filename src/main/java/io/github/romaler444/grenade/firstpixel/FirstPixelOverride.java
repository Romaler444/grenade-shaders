// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.firstpixel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

final class FirstPixelOverride {
    static final String FILE = "grenade_shaders_pipeline_first_pixel.fs.metal";

    private FirstPixelOverride() {
    }

    static void verify(String directory, byte[] expected) throws IOException {
        if (directory == null || directory.isBlank()) {
            throw new IOException("Set mcopt.metal.overrideMsl at JVM startup to the dedicated First Pixel directory.");
        }
        Path root = Path.of(directory);
        if (!root.isAbsolute() || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("The First Pixel override path must be an absolute, non-symlink directory.");
        }
        Path override = root.resolve(FILE);
        try (var entries = Files.list(root)) {
            if (!entries.limit(2).toList().equals(List.of(override))
                    || !Files.isRegularFile(override, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("The override directory must contain only the regular file " + FILE);
            }
        }
        try (var input = Files.newInputStream(override, LinkOption.NOFOLLOW_LINKS)) {
            if (!Arrays.equals(input.readNBytes(expected.length + 1), expected)) {
                throw new IOException("The override differs from the MSL bundled in Grenade.");
            }
        }
    }
}
