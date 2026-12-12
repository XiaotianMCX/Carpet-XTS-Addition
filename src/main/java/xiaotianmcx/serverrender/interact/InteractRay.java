package xiaotianmcx.serverrender.interact;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record InteractRay(Vec3 origin, Vec3 direction) {

    public static @NotNull InteractRay fromPlayer(@NotNull ServerPlayer player) {
        Vec3 eyePos = player.getEyePosition();
        float pitch = player.getXRot();
        float yaw = player.getYRot();

        return from(eyePos, pitch, yaw);
    }

    public static @NotNull InteractRay from(Vec3 eye, float xRot, float yRot) {
        float pitch = (float) Math.toRadians(xRot);
        float yaw = (float) Math.toRadians(yRot);

        double cosPitch = Math.cos(pitch);

        Vec3 dir = new Vec3(
                -cosPitch * Math.sin(yaw),
                -Math.sin(pitch),
                cosPitch * Math.cos(yaw)
        ).normalize();

        return new InteractRay(eye, dir);
    }

    public @NotNull Vec3 at(double distance) {
        return origin.add(direction.scale(distance));
    }
}