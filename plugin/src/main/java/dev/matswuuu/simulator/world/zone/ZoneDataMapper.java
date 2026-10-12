package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.simulator.world.payload.ZoneData;
import dev.matswuuu.world.zone.Cube;
import dev.matswuuu.world.zone.Cylinder;
import dev.matswuuu.world.zone.Polygon;
import dev.matswuuu.world.zone.Sphere;
import dev.matswuuu.world.zone.WorldZone;
import ru.cristalix.core.math.V3;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps server-side {@link WorldZone}s into client-readable {@link ZoneData}.
 */
public final class ZoneDataMapper {

    private ZoneDataMapper() {
    }

    public static ZoneData from(String name, WorldZone zone) {
        ZoneData data = new ZoneData();
        data.setName(name);
        data.setTag(zone.getTag());

        switch (zone) {
            case Cube _ -> {
                V3 min = zone.getMinVector();
                V3 max = zone.getMaxVector();
                data.setType(ZoneData.CUBE);
                data.setMinX(min.getX());
                data.setMinY(min.getY());
                data.setMinZ(min.getZ());
                data.setMaxX(max.getX());
                data.setMaxY(max.getY());
                data.setMaxZ(max.getZ());
                return data;
            }
            case Sphere sphere -> {
                V3 center = sphere.getCenterVector();
                data.setType(ZoneData.SPHERE);
                data.setCenterX(center.getX());
                data.setCenterY(center.getY());
                data.setCenterZ(center.getZ());
                data.setRadius(sphere.getRadius());
                return data;
            }
            case Cylinder cylinder -> {
                V3 baseCenter = cylinder.getBaseCenterVector();
                data.setType(ZoneData.CYLINDER);
                data.setCenterX(baseCenter.getX());
                data.setCenterZ(baseCenter.getZ());
                data.setMinY(cylinder.getMinY());
                data.setMaxY(cylinder.getMaxY());
                data.setRadius(cylinder.getRadius());
                return data;
            }
            case Polygon polygon -> {
                data.setType(ZoneData.POLYGON);
                data.setMinY(polygon.getMinY());
                data.setMaxY(polygon.getMaxY());
                List<Double> verticesX = new ArrayList<>();
                List<Double> verticesZ = new ArrayList<>();
                for (V3 vertex : polygon.getVertexVectors()) {
                    verticesX.add(vertex.getX());
                    verticesZ.add(vertex.getZ());
                }
                data.setVerticesX(verticesX);
                data.setVerticesZ(verticesZ);
                return data;
            }
            default -> {
            }
        }

        V3 min = zone.getMinVector();
        V3 max = zone.getMaxVector();
        data.setType(ZoneData.CUBE);
        data.setMinX(min.getX());
        data.setMinY(min.getY());
        data.setMinZ(min.getZ());
        data.setMaxX(max.getX());
        data.setMaxY(max.getY());
        data.setMaxZ(max.getZ());
        return data;
    }

}
