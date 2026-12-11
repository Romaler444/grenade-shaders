// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.compat;

import java.util.Optional;

public final class McoptStatusChecks {
    public static void main(String[] args) {
        check(Optional.empty(), McoptIntegration.Status.ABSENT);
        check(Optional.of("0.3.0-alpha.2"), McoptIntegration.Status.TARGET_VERSION_PRESENT);
        check(Optional.of("0.3.0-alpha.1"), McoptIntegration.Status.OTHER_VERSION_PRESENT);
        System.out.println("mcopt metadata checks passed (3 cases).");
    }

    private static void check(Optional<String> version, McoptIntegration.Status expected) {
        var actual = McoptIntegration.inspect(version);
        if (actual != expected) {
            throw new AssertionError(version + ": expected " + expected + ", got " + actual);
        }
    }
}
