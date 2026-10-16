package dev.matswuuu.simulator.world.payload;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZoneDataTest {

    private static final Gson GSON = new GsonBuilder().create();

    private static ZoneData cube() {
        ZoneData zone = new ZoneData();
        zone.setName("shop");
        zone.setType(ZoneData.CUBE);
        zone.setMinX(0);
        zone.setMinY(0);
        zone.setMinZ(0);
        zone.setMaxX(10);
        zone.setMaxY(10);
        zone.setMaxZ(10);
        return zone;
    }

    @Test
    void cube_containsInsideAndBorders() {
        ZoneData zone = cube();

        assertTrue(zone.contains(5, 5, 5), "the center must be inside");
        assertTrue(zone.contains(0, 0, 0), "the min border is inclusive");
        assertTrue(zone.contains(10, 10, 10), "the max border is inclusive");
        assertFalse(zone.contains(10.5, 5, 5), "outside x must not be inside");
        assertFalse(zone.contains(5, -0.5, 5), "outside y must not be inside");
    }

    @Test
    void sphere_matchesRadius() {
        ZoneData zone = new ZoneData();
        zone.setName("arena");
        zone.setType(ZoneData.SPHERE);
        zone.setCenterX(0);
        zone.setCenterY(0);
        zone.setCenterZ(0);
        zone.setRadius(5);

        assertTrue(zone.contains(3, 4, 0), "a point on the sphere reads as inside");
        assertFalse(zone.contains(3, 4, 1), "a point beyond the radius reads as outside");
    }

    @Test
    void cylinder_ignoresHeightOutsideRadius() {
        ZoneData zone = new ZoneData();
        zone.setName("tower");
        zone.setType(ZoneData.CYLINDER);
        zone.setCenterX(0);
        zone.setCenterZ(0);
        zone.setMinY(0);
        zone.setMaxY(10);
        zone.setRadius(5);

        assertTrue(zone.contains(3, 5, 4), "inside radius and height reads as inside");
        assertFalse(zone.contains(3, 11, 4), "above maxY reads as outside");
        assertFalse(zone.contains(5, 5, 5), "outside radius reads as outside");
    }

    @Test
    void polygon_matchesSquare() {
        ZoneData zone = new ZoneData();
        zone.setName("plot");
        zone.setType(ZoneData.POLYGON);
        zone.setMinY(0);
        zone.setMaxY(10);
        zone.setVerticesX(Arrays.asList(0.0, 10.0, 10.0, 0.0));
        zone.setVerticesZ(Arrays.asList(0.0, 0.0, 10.0, 10.0));

        assertTrue(zone.contains(5, 5, 5), "the square center must be inside");
        assertTrue(zone.contains(0, 5, 5), "a point on the edge reads as inside");
        assertFalse(zone.contains(15, 5, 5), "outside the square reads as outside");
        assertFalse(zone.contains(5, 15, 5), "above maxY reads as outside");
    }

    @Test
    void roundTrip_preservesShape() {
        ZoneData decoded = GSON.fromJson(GSON.toJson(cube()), ZoneData.class);

        assertTrue(decoded.contains(5, 5, 5), "the decoded cube must still contain its center");
        assertFalse(decoded.contains(15, 5, 5), "the decoded cube must still reject outside points");
    }

    @Test
    void unknownType_containsNothing() {
        ZoneData zone = cube();
        zone.setType("portal");

        assertFalse(zone.contains(5, 5, 5), "an unknown type must never read as inside");
    }

}
