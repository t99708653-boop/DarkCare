package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.Projection;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Траектория: показывает путь броска эндер-жемчуга, снежка, зелья и выстрела из лука, арбалета, трезубца. */
public final class Trajectory extends DcModule {
    public final BoolSetting bow = add(new BoolSetting("bow", "Лук и арбалет", true));
    public final BoolSetting throwables = add(new BoolSetting("throwables", "Жемчуг, снежки, зелья, яйца", true));
    public final BoolSetting trident = add(new BoolSetting("trident", "Трезубец", true));

    private final List<Vec3> path = new ArrayList<>();
    private boolean landed;
    private Vec3 landing;

    public Trajectory() {
        super("trajectory", "Траектория", "Показывает, куда полетит эндер-жемчуг, стрела из лука или арбалета и другие броски",
                Category.CAMERA, false);
    }

    /** speed, gravity, pitchOffset или null, если предмет не метательный. */
    private double[] params(Player p, ItemStack st) {
        if (st.isEmpty()) {
            return null;
        }
        if (throwables.get()) {
            if (st.is(Items.ENDER_PEARL) || st.is(Items.SNOWBALL) || st.is(Items.EGG)) {
                return new double[]{1.5, 0.03, 0};
            }
            if (st.is(Items.SPLASH_POTION) || st.is(Items.LINGERING_POTION)) {
                return new double[]{0.5, 0.05, -20};
            }
            if (st.is(Items.EXPERIENCE_BOTTLE)) {
                return new double[]{0.7, 0.07, -20};
            }
        }
        if (bow.get() && st.is(Items.BOW) && p.isUsingItem() && p.getUseItem() == st) {
            float f = p.getTicksUsingItem() / 20f;
            f = (f * f + f * 2f) / 3f;
            if (f < 0.1f) {
                return null;
            }
            return new double[]{Math.min(1f, f) * 3.0, 0.05, 0};
        }
        if (bow.get() && st.is(Items.CROSSBOW) && CrossbowItem.isCharged(st)) {
            return new double[]{3.15, 0.05, 0};
        }
        if (trident.get() && st.is(Items.TRIDENT) && p.isUsingItem() && p.getUseItem() == st && p.getTicksUsingItem() >= 10) {
            return new double[]{2.5, 0.05, 0};
        }
        return null;
    }

    @Override
    public void onTick(Minecraft mc) {
        path.clear();
        landing = null;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.screen != null) {
            return;
        }
        double[] pr = params(p, p.getMainHandItem());
        if (pr == null) {
            pr = params(p, p.getOffhandItem());
        }
        if (pr == null) {
            return;
        }
        double yaw = Math.toRadians(p.getYRot());
        double pitch = Math.toRadians(p.getXRot() + pr[2]);
        Vec3 vel = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)).scale(pr[0]);
        Vec3 pos = p.getEyePosition().add(0, -0.1, 0);
        vel = vel.add(p.getDeltaMovement().x, p.onGround() ? 0 : p.getDeltaMovement().y, p.getDeltaMovement().z);
        path.add(pos);
        for (int i = 0; i < 120; i++) {
            Vec3 next = pos.add(vel);
            var hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) {
                landing = hit.getLocation();
                path.add(landing);
                return;
            }
            pos = next;
            path.add(pos);
            vel = vel.scale(0.99).add(0, -pr[1], 0);
            if (pos.y < mc.level.getMinY() - 10) {
                break;
            }
        }
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || path.size() < 2) {
            return;
        }
        float pt = Compat.partialTick(dt);
        Vec3 eye = p.getEyePosition(pt);
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        float yaw = p.getViewYRot(pt);
        float pitch = p.getViewXRot(pt);
        int fov = mc.options.fov().get();
        int accent = GuiTheme.accent();
        for (int i = 1; i < path.size(); i++) {
            Vec3 v = path.get(i);
            double[] s = Projection.project(eye.x, eye.y, eye.z, yaw, pitch, fov, w, h, v.x, v.y, v.z);
            if (s == null) {
                continue;
            }
            int x = (int) s[0];
            int y = (int) s[1];
            g.fill(x - 1, y - 1, x + 1, y + 1, accent);
        }
        if (landing != null) {
            double[] s = Projection.project(eye.x, eye.y, eye.z, yaw, pitch, fov, w, h, landing.x, landing.y, landing.z);
            if (s != null) {
                int x = (int) s[0];
                int y = (int) s[1];
                g.fill(x - 4, y - 4, x + 4, y + 4, 0xFF000000);
                g.fill(x - 3, y - 3, x + 3, y + 3, 0xFFFF5555);
                String t = (int) Math.round(Math.sqrt(landing.distanceToSqr(eye))) + "м";
                g.drawString(mc.font, dev.darkcare.util.UiFont.c(t), x + 7, y - 4, 0xFFFFFFFF);
            }
        }
    }
}
