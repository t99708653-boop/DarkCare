package dev.darkcare.util;

/** Проекция точки мира на экран (в пикселях GUI-масштаба). Чистая математика без зависимостей от Minecraft. */
public final class Projection {
    private Projection() {
    }

    /**
     * @return {x, y} на экране или null, если точка позади камеры или далеко за границей экрана.
     */
    public static double[] project(double ex, double ey, double ez,
                                   double yawDeg, double pitchDeg, double fovDeg,
                                   int width, int height,
                                   double px, double py, double pz) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double cp = Math.cos(pitch);

        // вперёд / вправо / вверх (система координат Minecraft)
        double fx = -Math.sin(yaw) * cp;
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * cp;
        double rx = -Math.cos(yaw);
        double ry = 0;
        double rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy - ry * fx;

        double dx = px - ex;
        double dy = py - ey;
        double dz = pz - ez;

        double cz = dx * fx + dy * fy + dz * fz;
        if (cz < 0.05) {
            return null;
        }
        double cx = dx * rx + dy * ry + dz * rz;
        double cy = dx * ux + dy * uy + dz * uz;

        double tan = Math.tan(Math.toRadians(fovDeg) / 2.0);
        double aspect = (double) width / (double) height;
        double nx = cx / (cz * tan * aspect);
        double ny = cy / (cz * tan);

        double sx = width / 2.0 + nx * width / 2.0;
        double sy = height / 2.0 - ny * height / 2.0;
        if (sx < -60 || sx > width + 60 || sy < -60 || sy > height + 60) {
            return null;
        }
        return new double[]{sx, sy};
    }
}
