package ru.svocraft.aerosani;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;

/** Keep SBW's seat and eye anchors. Trim only the standing box below the seated torso. */
final class AtvSeats {
    // All hittable ATV boxes end at or below 1.028 in vehicle space.
    static final double DECK = 1.033;
    private static final double CENTRE = 1.21;

    static AABB bounds(Matrix4d frame, Vec3 seat, Vec3 front, Vec3 rear, double width, double height) {
        double ux = frame.m10(), uy = frame.m11(), uz = frame.m12();
        var anchor = frame.transformPosition(seat.x, seat.y, seat.z, new org.joml.Vector3d());
        var delta = frame.transformDirection(front.x - rear.x, front.y - rear.y, front.z - rear.z,
            new org.joml.Vector3d());
        // Axis-aligned riders are closest on a diagonal slope. Share only the available width.
        double separation = Math.max(Math.abs(delta.x), Math.abs(delta.z));
        double half = Math.min(width * 0.5, Math.max(0.10, (separation - 0.01) * 0.5));
        double x = anchor.x + CENTRE * ux;
        double z = anchor.z + CENTRE * uz;
        // Project the lowest of the four horizontal corners onto the vehicle's local up axis.
        double bottom = anchor.y + (DECK - seat.y - CENTRE * (ux * ux + uz * uz)
            + half * (Math.abs(ux) + Math.abs(uz))) / Math.max(0.2, uy);
        double top = anchor.y + height * uy + Math.min(0.18, 0.35 * (Math.abs(ux) + Math.abs(uz)));
        return new AABB(x - half, bottom, z - half, x + half, Math.max(bottom + 0.15, top), z + half);
    }
}
