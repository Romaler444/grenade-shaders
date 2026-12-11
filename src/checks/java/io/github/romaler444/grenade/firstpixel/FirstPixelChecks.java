// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.firstpixel;

import io.github.romaler444.grenade.compat.McoptIntegration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class FirstPixelChecks {
    public static void main(String[] args) throws IOException {
        var absent = McoptIntegration.inspect(Optional.empty());
        var wrong = McoptIntegration.inspect(Optional.of("0.3.0-alpha.1"));
        var target = McoptIntegration.inspect(Optional.of("0.3.0-alpha.2"));

        expect(FirstPixelActivation.evaluate(false, target, "Mac OS X", "aarch64") == FirstPixelActivation.OFF);
        expect(FirstPixelActivation.evaluate(true, absent, "Mac OS X", "aarch64") == FirstPixelActivation.MOD_MISSING);
        expect(FirstPixelActivation.evaluate(true, wrong, "Mac OS X", "aarch64") == FirstPixelActivation.VERSION_MISMATCH);
        expect(FirstPixelActivation.evaluate(true, target, "Linux", "aarch64") == FirstPixelActivation.UNSUPPORTED_PLATFORM);
        expect(FirstPixelActivation.evaluate(true, target, "Mac OS X", "x86_64") == FirstPixelActivation.UNSUPPORTED_PLATFORM);
        expect(FirstPixelActivation.evaluate(true, target, "Mac OS X", "aarch64") == FirstPixelActivation.READY);

        var failed = new FirstPixelSession();
        failed.stop();
        expect(!failed.canDraw() && !failed.recordDraw());
        var renderer = new FirstPixelSession();
        expect(renderer.canDraw() && renderer.recordDraw());
        expect(renderer.canDraw() && !renderer.recordDraw());
        renderer.stop();
        renderer.stop();
        expect(!renderer.canDraw() && !renderer.recordDraw());

        checkOverride();
        System.out.println("First Pixel activation, session and override checks passed.");
    }

    private static void checkOverride() throws IOException {
        byte[] source = {1, 2, 3};
        Path root = Files.createTempDirectory("grenade-override-check");
        Path shader = root.resolve(FirstPixelOverride.FILE);
        Path extra = root.resolve("unrelated.fs.metal");
        try {
            expectRejected(null, source);
            expectRejected("relative", source);
            expectRejected(root.toString(), source);
            Files.write(shader, source);
            FirstPixelOverride.verify(root.toString(), source);
            Files.write(extra, source);
            expectRejected(root.toString(), source);
            Files.delete(extra);
            Files.write(shader, new byte[] {1, 2, 3, 4});
            expectRejected(root.toString(), source);
            Files.delete(shader);
            Files.write(extra, source);
            Files.createSymbolicLink(shader, extra);
            // The lone file is a dangling symlink after removal of its target.
            Files.delete(extra);
            expectRejected(root.toString(), source);
        } finally {
            Files.deleteIfExists(shader);
            Files.deleteIfExists(extra);
            Files.delete(root);
        }
    }

    private static void expectRejected(String directory, byte[] source) throws IOException {
        try {
            FirstPixelOverride.verify(directory, source);
            throw new AssertionError("Unexpectedly accepted override directory: " + directory);
        } catch (IOException expected) {
            // Expected validation failure before touching the renderer.
        }
    }

    private static void expect(boolean condition) {
        if (!condition) {
            throw new AssertionError("Unexpected First Pixel activation or session state");
        }
    }
}
