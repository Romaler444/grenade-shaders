// SPDX-License-Identifier: Apache-2.0
package io.github.romaler444.grenade.moon;

import java.util.HashSet;
import java.util.List;

public final class CubicMoonChecks {
    public static void main(String[] args) {
        checkCycle();
        checkMasks();
        checkGeometry();
        System.out.println("Cubic Moon phase, timeline, mask and geometry checks passed.");
    }

    private static void checkCycle() {
        var order = List.of(LunarPhase.FULL_MOON, LunarPhase.WANING_GIBBOUS, LunarPhase.THIRD_QUARTER,
                LunarPhase.WANING_CRESCENT, LunarPhase.NEW_MOON, LunarPhase.WAXING_CRESCENT,
                LunarPhase.FIRST_QUARTER, LunarPhase.WAXING_GIBBOUS);
        for (int i = 0; i < order.size(); i++) {
            var phase = order.get(i);
            long start = i * 24_000L;
            require(LunarPhase.fromMinecraftIndex(i) == phase && phase.minecraftIndex() == i, "Index " + i);
            require(LunarPhase.atVanillaTick(start) == phase, "Start " + i);
            require(LunarPhase.atVanillaTick(start + 23_999) == phase, "End " + i);
        }
        require(LunarPhase.atVanillaTick(192_000) == LunarPhase.FULL_MOON, "Cycle restart");
        require(LunarPhase.atVanillaTick(-192_000) == LunarPhase.FULL_MOON, "Negative restart");
        require(LunarPhase.atVanillaTick(-1) == LunarPhase.WAXING_GIBBOUS, "Tick before zero");
        require(LunarPhase.atVanillaTick(Long.MIN_VALUE) == LunarPhase.WAXING_CRESCENT, "Minimum long");
        require(LunarPhase.atVanillaTick(Long.MAX_VALUE) == LunarPhase.THIRD_QUARTER, "Maximum long");
        rejects(() -> LunarPhase.fromMinecraftIndex(-1));
        rejects(() -> LunarPhase.fromMinecraftIndex(8));
    }

    private static void checkMasks() {
        double[] fractions = {1, 0.8535533905932737, 0.5, 0.1464466094067262, 0,
                0.1464466094067262, 0.5, 0.8535533905932737};
        for (int index = 0; index < fractions.length; index++) {
            var phase = LunarPhase.fromMinecraftIndex(index);
            require(Math.abs(phase.referenceLitFraction() - fractions[index]) < 1e-12, "Phase fraction " + index);
            require(Math.abs(Math.hypot(phase.lightRight(), phase.lightTowardViewer()) - 1) < 1e-12,
                    "Unit light " + index);
        }
        for (int x = -10; x <= 10; x++) {
            for (int y = -10; y <= 10; y++) {
                double u = x / 10.0;
                double v = y / 10.0;
                for (int index = 1; index <= 3; index++) {
                    require(LunarPhase.fromMinecraftIndex(index).isLit(u, v)
                            == LunarPhase.fromMinecraftIndex(8 - index).isLit(-u, v), "Phase symmetry");
                }
            }
        }
        require(LunarPhase.FULL_MOON.isLit(1, 0) && !LunarPhase.FULL_MOON.isLit(1.01, 0), "Disc rim");
        require(!LunarPhase.NEW_MOON.isLit(0, 0) && !LunarPhase.NEW_MOON.isLit(1, 0), "New moon");
        require(LunarPhase.THIRD_QUARTER.isLit(-0.2, 0) && !LunarPhase.THIRD_QUARTER.isLit(0.2, 0),
                "Waning side");
        require(LunarPhase.FIRST_QUARTER.isLit(0.2, 0) && !LunarPhase.FIRST_QUARTER.isLit(0, 0),
                "Waxing side and terminator");
        require(LunarPhase.WAXING_CRESCENT.isLit(0.95, 0) && !LunarPhase.WAXING_CRESCENT.isLit(0.2, 0),
                "Crescent width");
        rejects(() -> LunarPhase.FULL_MOON.isLit(Double.NaN, 0));
        rejects(() -> LunarPhase.NEW_MOON.isLit(0, Double.POSITIVE_INFINITY));
    }

    private static void checkGeometry() {
        var corners = new HashSet<List<Integer>>();
        var normals = new HashSet<MoonCube.Axis>();
        require(MoonCube.FACES.size() == 6, "Six faces");
        require(MoonCube.FACE_TRIANGLES.size() == 6, "Two triangles per face");
        for (var face : MoonCube.FACES) {
            require(normals.add(face.normal()) && face.vertices().size() == 4, "Unique face");
            var n = face.normal();
            require(Math.abs(n.x()) + Math.abs(n.y()) + Math.abs(n.z()) == 1, "Axis normal");
            var uvs = new HashSet<List<Integer>>();
            for (var vertex : face.vertices()) {
                require(Math.abs(vertex.x()) == 1 && Math.abs(vertex.y()) == 1 && Math.abs(vertex.z()) == 1,
                        "Cube corner");
                require(n.x() * vertex.x() + n.y() * vertex.y() + n.z() * vertex.z() == 1, "Face plane");
                require((vertex.u() == 0 || vertex.u() == 1) && (vertex.v() == 0 || vertex.v() == 1)
                        && uvs.add(List.of(vertex.u(), vertex.v())), "UV corners");
                corners.add(List.of(vertex.x(), vertex.y(), vertex.z()));
            }
            for (int i = 0; i < 6; i += 3) {
                var a = face.vertices().get(MoonCube.FACE_TRIANGLES.get(i));
                var b = face.vertices().get(MoonCube.FACE_TRIANGLES.get(i + 1));
                var c = face.vertices().get(MoonCube.FACE_TRIANGLES.get(i + 2));
                int x = (b.y() - a.y()) * (c.z() - a.z()) - (b.z() - a.z()) * (c.y() - a.y());
                int y = (b.z() - a.z()) * (c.x() - a.x()) - (b.x() - a.x()) * (c.z() - a.z());
                int z = (b.x() - a.x()) * (c.y() - a.y()) - (b.y() - a.y()) * (c.x() - a.x());
                require(x == 4 * n.x() && y == 4 * n.y() && z == 4 * n.z(), "Outward triangle");
            }
        }
        require(corners.size() == 8, "Eight shared geometric positions");
    }

    private static void rejects(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // Expected for invalid external data.
        }
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new AssertionError(reason);
        }
    }
}
