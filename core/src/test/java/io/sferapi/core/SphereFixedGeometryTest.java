package io.sferapi.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SphereFixedGeometryTest {
    @Test
    void identityRotationKeepsEveryVertex() {
        int[] identity = {32_767, 0, 0, 0};
        for (int mapId = 0; mapId < SphereRouteTransform.MAP_COUNT; mapId++) {
            int[][] coordinates = SphereFixedGeometry.geometry(mapId).coordinates();
            for (int[] vertex : coordinates) {
                assertArrayEquals(vertex, SphereFixedGeometry.rotate(identity, vertex));
            }
        }
    }

    @Test
    void knownRotationMatchesIndependentQuaternionCalculation() {
        int[] quaternion = {28_756, 1775, 5827, 14_480};
        int[] vertex = SphereFixedGeometry.geometry(0).coordinates()[0];

        assertArrayEquals(new int[] {-23_551, -22_435, -3968}, vertex);
        assertArrayEquals(new int[] {2675, -32_507, -3129},
                SphereFixedGeometry.rotate(quaternion, vertex));
        assertEquals(229, SphereFixedGeometry.nearest(quaternion, 0,
                SphereFixedGeometry.geometry(0).coordinates()));
    }
}
