package dev.darkcare.mixin;

import dev.darkcare.module.impl.FreeCam;
import dev.darkcare.module.impl.FreeLook;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FreeCam: подставляет положение и поворот камеры. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void move(float forward, float up, float right);

    @Shadow
    private float getMaxZoom(float distance) {
        throw new AssertionError();
    }

    @Inject(method = "setup", at = @At("RETURN"), require = 0)
    private void darkcare$freecam(Level level, Entity entity, boolean detached, boolean mirror, float partial, CallbackInfo ci) {
        double[] f = FreeCam.frame();
        if (f != null) {
            this.setPosition(f[0], f[1], f[2]);
            this.setRotation((float) f[3], (float) f[4]);
            this.detached = true;
            return;
        }
        float[] r = FreeLook.rotation();
        if (r != null) {
            this.setRotation(r[0], r[1]);
            if (FreeLook.thirdPerson() && entity != null) {
                var eye = entity.getEyePosition(partial);
                this.setPosition(eye.x, eye.y, eye.z);
                this.detached = true;
                this.move(-this.getMaxZoom(4.0f), 0.0f, 0.0f);
            }
        }
    }
}
