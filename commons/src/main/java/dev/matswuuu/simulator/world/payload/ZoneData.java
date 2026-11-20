package dev.matswuuu.simulator.world.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * A single map zone, as the client checks it.
 *
 * <p>Plain doubles and strings only: {@code commons} must stay free of Bukkit, Core API and the
 * world library, so this mirrors {@code WorldZone} instead of reusing it. The server maps every
 * zone of the player's current world into this shape and pushes it on world change; the client
 * runs {@link #contains(double, double, double)} every tick and reports transitions back. The
 * formulas below deliberately duplicate the server-side {@code Cube}/{@code Sphere}/
 * {@code Cylinder}/{@code Polygon} implementations, so a position the client reads as inside is
 * one the server guard reads as inside too.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoneData {

    public static final String CUBE = "cube";
    public static final String SPHERE = "sphere";
    public static final String CYLINDER = "cylinder";
    public static final String POLYGON = "polygon";

    private static final double EPSILON = 1.0E-9;

    @SerializedName("name")
    private String name;
    @SerializedName("tag")
    private String tag;
    @SerializedName("type")
    private String type;

    @SerializedName("minX")
    private double minX;
    @SerializedName("minY")
    private double minY;
    @SerializedName("minZ")
    private double minZ;
    @SerializedName("maxX")
    private double maxX;
    @SerializedName("maxY")
    private double maxY;
    @SerializedName("maxZ")
    private double maxZ;

    @SerializedName("centerX")
    private double centerX;
    @SerializedName("centerY")
    private double centerY;
    @SerializedName("centerZ")
    private double centerZ;
    @SerializedName("radius")
    private double radius;

    @SerializedName("verticesX")
    private List<Double> verticesX = new ArrayList<>();
    @SerializedName("verticesZ")
    private List<Double> verticesZ = new ArrayList<>();

    public boolean contains(double x, double y, double z) {
        if (CUBE.equals(type)) {
            return x >= minX && x <= maxX
                    && y >= minY && y <= maxY
                    && z >= minZ && z <= maxZ;
        }
        if (SPHERE.equals(type)) {
            double dx = x - centerX;
            double dy = y - centerY;
            double dz = z - centerZ;
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }
        if (CYLINDER.equals(type)) {
            if (y < minY || y > maxY) {
                return false;
            }
            double dx = x - centerX;
            double dz = z - centerZ;
            return dx * dx + dz * dz <= radius * radius;
        }
        if (POLYGON.equals(type)) {
            return y >= minY && y <= maxY && contains2D(x, z);
        }
        return false;
    }

    private boolean contains2D(double x, double z) {
        boolean inside = false;

        for (int i = 0, j = verticesX.size() - 1; i < verticesX.size(); j = i++) {
            double currentX = verticesX.get(i);
            double currentZ = verticesZ.get(i);
            double previousX = verticesX.get(j);
            double previousZ = verticesZ.get(j);

            if (isPointOnSegment(x, z, previousX, previousZ, currentX, currentZ)) {
                return true;
            }

            boolean intersects = (currentZ > z) != (previousZ > z)
                    && x < (previousX - currentX) * (z - currentZ)
                    / (previousZ - currentZ) + currentX;

            if (intersects) {
                inside = !inside;
            }
        }

        return inside;
    }

    private static boolean isPointOnSegment(double x, double z,
                                            double firstX, double firstZ,
                                            double secondX, double secondZ) {
        double cross = (x - firstX) * (secondZ - firstZ)
                - (z - firstZ) * (secondX - firstX);
        if (Math.abs(cross) > EPSILON) {
            return false;
        }

        double dot = (x - firstX) * (secondX - firstX)
                + (z - firstZ) * (secondZ - firstZ);
        if (dot < -EPSILON) {
            return false;
        }

        double dx = secondX - firstX;
        double dz = secondZ - firstZ;
        return dot <= dx * dx + dz * dz + EPSILON;
    }

}
