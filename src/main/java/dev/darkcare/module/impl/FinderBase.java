package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.Projection;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Общая часть поиска блоков-контейнеров/спавнеров в загруженных чанках с отрисовкой сквозь стены. */
public abstract class FinderBase extends DcModule {
    public final NumberSetting radius = add(new NumberSetting("radius", "Радиус поиска (блоки)", 150, 16, 400, 8));
    public final NumberSetting maxMarks = add(new NumberSetting("max_marks", "Сколько меток показывать", 40, 5, 150, 5));
    public final BoolSetting showDist = add(new BoolSetting("show_dist", "Показывать расстояние", true));

    protected record Hit(BlockPos pos, String label, int color) {
    }

    private volatile List<Hit> hits = List.of();
    private int tick;
    public int loadedChunks;

    protected FinderBase(String id, String name, String desc) {
        super(id, name, desc, Category.HIDDEN, false);
    }

    protected abstract Hit classify(BlockEntity be);

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null || ++tick % 20 != 1) {
            return;
        }
        ClientLevel level = mc.level;
        int pcx = mc.player.blockPosition().getX() >> 4;
        int pcz = mc.player.blockPosition().getZ() >> 4;
        int rc = (int) Math.ceil(radius.get() / 16.0) + 1;
        double r2 = radius.get() * radius.get();
        Vec3 pp = mc.player.position();
        List<Hit> out = new ArrayList<>();
        int loaded = 0;
        for (int dx = -rc; dx <= rc; dx++) {
            for (int dz = -rc; dz <= rc; dz++) {
                LevelChunk ch = level.getChunkSource().getChunk(pcx + dx, pcz + dz, ChunkStatus.FULL, false);
                if (ch == null) {
                    continue;
                }
                loaded++;
                for (BlockEntity be : ch.getBlockEntities().values()) {
                    BlockPos bp = be.getBlockPos();
                    if (bp.getCenter().distanceToSqr(pp) > r2) {
                        continue;
                    }
                    Hit h = classify(be);
                    if (h != null) {
                        out.add(h);
                    }
                }
            }
        }
        loadedChunks = loaded;
        out.sort(Comparator.comparingDouble(h -> h.pos().getCenter().distanceToSqr(pp)));
        hits = out;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        var p = mc.player;
        if (p == null || hits.isEmpty()) {
            return;
        }
        float pt = Compat.partialTick(dt);
        Vec3 eye = p.getEyePosition(pt);
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        float yaw = p.getViewYRot(pt);
        float pitch = p.getViewXRot(pt);
        int fov = mc.options.fov().get();
        int shown = 0;
        for (Hit hit : hits) {
            if (shown >= maxMarks.getInt()) {
                break;
            }
            Vec3 c = hit.pos().getCenter();
            double[] s = Projection.project(eye.x, eye.y, eye.z, yaw, pitch, fov, w, h, c.x, c.y, c.z);
            if (s == null) {
                continue;
            }
            int x = (int) s[0];
            int y = (int) s[1];
            g.fill(x - 4, y - 4, x + 4, y + 4, 0xFF000000);
            g.fill(x - 3, y - 3, x + 3, y + 3, hit.color());
            String t = showDist.get() ? hit.label() + " " + (int) Math.round(Math.sqrt(c.distanceToSqr(eye))) + "м" : hit.label();
            int tw = mc.font.width(dev.darkcare.util.UiFont.c(t));
            g.fill(x - tw / 2 - 2, y + 6, x + tw / 2 + 2, y + 16, 0x90000000);
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(t), x - tw / 2, y + 7, hit.color());
            shown++;
        }
    }

    protected static boolean is(BlockEntity be, BlockEntityType<?> t) {
        return be.getType() == t;
    }
}
