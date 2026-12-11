// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.firstpixel;

import io.github.romaler444.grenade.compat.McoptIntegration;

public enum FirstPixelActivation {
    OFF("off (set -Dgrenade.firstPixel=true to opt in)"),
    MOD_MISSING("skipped: mcopt is absent"),
    VERSION_MISMATCH("skipped: requires mcopt 0.3.0-alpha.2"),
    UNSUPPORTED_PLATFORM("skipped: requires an Apple Silicon JVM on macOS"),
    READY("armed: waiting for the Metal scene and validated override");

    private final String message;

    FirstPixelActivation(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }

    public static FirstPixelActivation evaluate(boolean enabled, McoptIntegration.Status mcopt, String os, String arch) {
        if (!enabled) {
            return OFF;
        }
        return switch (mcopt) {
            case ABSENT -> MOD_MISSING;
            case OTHER_VERSION_PRESENT -> VERSION_MISMATCH;
            case TARGET_VERSION_PRESENT -> "Mac OS X".equals(os) && "aarch64".equals(arch)
                    ? READY : UNSUPPORTED_PLATFORM;
        };
    }
}
