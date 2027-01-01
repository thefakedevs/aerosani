package ru.svocraft.aerosani;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.junit.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static org.junit.Assert.*;

public class AtvSeatsTest {
    private static JsonObject vehicle() {
        var stream = AtvSeatsTest.class.getResourceAsStream("/data/aerosani/sbw/vehicles/atv_4x4.json");
        try (var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    private static Vec3 vector(JsonArray v) {
        return new Vec3(v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble());
    }

    private static final JsonObject DATA = vehicle();
    private static final JsonArray SEATS = DATA.getAsJsonArray("Seats");
    private static final Vec3 FRONT = vector(SEATS.get(0).getAsJsonObject().getAsJsonArray("Position"));
    private static final Vec3 REAR = vector(SEATS.get(1).getAsJsonObject().getAsJsonArray("Position"));

    private static AABB bounds(Matrix4d frame, Vec3 seat) {
        return AtvSeats.bounds(frame, seat, FRONT, REAR, 0.6, 1.8);
    }

    @Test public void hitVolumesEndBelowBothRiders() {
        assertEquals(2, SEATS.size());
        for (var entry : SEATS) {
            var seat = entry.getAsJsonObject();
            assertFalse(seat.get("IsEnclosed").getAsBoolean());
            assertEquals(0, seat.get("DamageAbsorbRate").getAsDouble(), 0);
        }
        for (var entry : DATA.getAsJsonArray("OBB")) {
            var box = entry.getAsJsonObject();
            assertTrue(vector(box.getAsJsonArray("Position")).y +
                vector(box.getAsJsonArray("Size")).y < AtvSeats.DECK);
        }
        var front = bounds(new Matrix4d(), FRONT);
        var rear = bounds(new Matrix4d(), REAR);
        assertEquals(0.6, front.getXsize(), 1e-6);
        assertEquals(0.6, rear.getZsize(), 1e-6);
        assertTrue(front.getYsize() > 1 && rear.getYsize() > 1.25);
        for (var seat : new Vec3[]{FRONT, REAR}) {
            Vec3 from = new Vec3(3, 1.43, seat.z), to = new Vec3(-3, 1.43, seat.z);
            assertEquals(seat == FRONT, front.clip(from, to).isPresent());
            assertEquals(seat == REAR, rear.clip(from, to).isPresent());
        }
    }

    @Test public void projectedCornersClearTheHullOnSlopesAndDiagonals() {
        for (int yaw = 0; yaw < 360; yaw += 5) {
            for (int pitch = -30; pitch <= 30; pitch += 5) {
                for (int roll = -18; roll <= 18; roll += 3) {
                    var frame = new Matrix4d().translate(42.4, -59.46, 8.5)
                        .rotateY(Math.toRadians(yaw)).rotateX(Math.toRadians(pitch))
                        .rotateZ(Math.toRadians(roll)).translate(0, -0.54, 0);
                    var a = bounds(frame, FRONT);
                    var b = bounds(frame, REAR);
                    assertFalse(a.intersects(b));
                    var inverse = frame.invert();
                    for (var box : new AABB[]{a, b}) {
                        assertTrue(box.getYsize() > 0.55);
                        for (double x : new double[]{box.minX, box.maxX}) {
                            for (double z : new double[]{box.minZ, box.maxZ}) {
                                double y = inverse.transformPosition(x, box.minY, z, new Vector3d()).y;
                                assertTrue(y >= AtvSeats.DECK - 1e-6);
                            }
                        }
                    }
                }
            }
        }
    }
}
