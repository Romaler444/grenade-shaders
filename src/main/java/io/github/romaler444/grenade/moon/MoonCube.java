// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.moon;

import java.util.List;

/** Static unit-half-edge cube. World-space orientation is the identity. */
public final class MoonCube {
    public record Axis(int x, int y, int z) {
    }

    public record Vertex(int x, int y, int z, int u, int v) {
    }

    /** Vertices are counterclockwise viewed from outside, with local UVs in [0, 1]. */
    public record Face(Axis normal, List<Vertex> vertices) {
        public Face {
            vertices = List.copyOf(vertices);
        }
    }

    public static final List<Integer> FACE_TRIANGLES = List.of(0, 1, 2, 0, 2, 3);

    public static final List<Face> FACES = List.of(
            face(new Axis(1, 0, 0), new Axis(0, 0, -1), new Axis(0, 1, 0)),
            face(new Axis(-1, 0, 0), new Axis(0, 0, 1), new Axis(0, 1, 0)),
            face(new Axis(0, 1, 0), new Axis(1, 0, 0), new Axis(0, 0, -1)),
            face(new Axis(0, -1, 0), new Axis(1, 0, 0), new Axis(0, 0, 1)),
            face(new Axis(0, 0, 1), new Axis(1, 0, 0), new Axis(0, 1, 0)),
            face(new Axis(0, 0, -1), new Axis(-1, 0, 0), new Axis(0, 1, 0)));

    private MoonCube() {
    }

    private static Face face(Axis normal, Axis right, Axis up) {
        return new Face(normal, List.of(
                vertex(normal, right, up, 0, 0), vertex(normal, right, up, 1, 0),
                vertex(normal, right, up, 1, 1), vertex(normal, right, up, 0, 1)));
    }

    private static Vertex vertex(Axis normal, Axis right, Axis up, int u, int v) {
        int horizontal = 2 * u - 1;
        int vertical = 2 * v - 1;
        return new Vertex(
                normal.x() + horizontal * right.x() + vertical * up.x(),
                normal.y() + horizontal * right.y() + vertical * up.y(),
                normal.z() + horizontal * right.z() + vertical * up.z(), u, v);
    }
}
