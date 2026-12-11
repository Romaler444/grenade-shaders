// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.compat;

import java.util.Optional;

/** Loader metadata boundary. Discovery does not imply a usable Metal backend. */
public final class McoptIntegration {
    public static final String MOD_ID = "mcopt-metal";
    private static final String TARGET_VERSION = "0.3.0-alpha.2";

    private McoptIntegration() {
    }

    public enum Status {
        ABSENT,
        TARGET_VERSION_PRESENT,
        OTHER_VERSION_PRESENT
    }

    public static Status inspect(Optional<String> version) {
        if (version.isEmpty()) {
            return Status.ABSENT;
        }
        return TARGET_VERSION.equals(version.get())
                ? Status.TARGET_VERSION_PRESENT
                : Status.OTHER_VERSION_PRESENT;
    }
}
