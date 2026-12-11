// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.firstpixel;

/** State for one renderer lifetime, kept independent of Minecraft and Metal. */
final class FirstPixelSession {
    private enum State {
        WAITING, RECORDED, STOPPED
    }

    private State state = State.WAITING;

    boolean canDraw() {
        return state != State.STOPPED;
    }

    boolean recordDraw() {
        if (state != State.WAITING) {
            return false;
        }
        state = State.RECORDED;
        return true;
    }

    void stop() {
        state = State.STOPPED;
    }
}
