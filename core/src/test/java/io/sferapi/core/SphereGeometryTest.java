package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereGeometryTest {
    @Test
    void exposesDeterministicUnitSphereVertices() {
        for (int mapId = 0; mapId < SphereRouteTransform.MAP_COUNT; mapId++) {
            List<SphereRouteTransform.Vertex> vertices = SphereRouteTransform.vertices(mapId);
            assertEquals(256, vertices.size());
            assertEquals(vertices, SphereRouteTransform.vertices(mapId));
            Set<Integer> symbols = new HashSet<>();
            for (SphereRouteTransform.Vertex vertex : vertices) {
                symbols.add(vertex.symbol());
                double norm = Math.sqrt(vertex.x() * vertex.x() + vertex.y() * vertex.y() + vertex.z() * vertex.z());
                assertEquals(1.0, norm, 1.0e-12);
            }
            assertEquals(256, symbols.size());
        }
    }

    @Test
    void piMapsUseDifferentGeometry() {
        assertTrue(!SphereRouteTransform.vertices(0).equals(SphereRouteTransform.vertices(1)));
    }
}
