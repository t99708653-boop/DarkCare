package dev.darkcare.module.impl;

import dev.darkcare.badge.DcUsers;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Красивое поле имени над игроком: значок DC (если установлен клиент), донат-статус и ник. */
public final class NameTag extends DcModule {
    public final BoolSetting announce = add(new BoolSetting("announce", "Показывать другим, что у меня DarkCare (метка в настройках скина)", true));
    public final BoolSetting badge = add(new BoolSetting("badge", "Значок DC у обладателей клиента", true));
    public final BoolSetting donor = add(new BoolSetting("donor", "Донат-статус", true));
    public final BoolSetting plate = add(new BoolSetting("plate", "Скруглённое поле ника (вместо ванильного)", true));
    public final BoolSetting through = add(new BoolSetting("through", "Показывать сквозь стены", false));
    public final BoolSetting health = add(new BoolSetting("health", "Здоровье рядом с ником", true));
    public final BoolSetting hpBar = add(new BoolSetting("hp_bar", "Полоска здоровья под ником", true));
    public final BoolSetting serverRank = add(new BoolSetting("server_rank", "Донат-ранг с сервера (префикс команды)", true));

    public NameTag() {
        super("name_tag", "NameTag", "Значок DC, донат и здоровье в поле имени над игроком", Category.EFFECTS, true);
    }

    private static int[] lastRankColor = new int[1];

    /** Ранг игрока из префикса его команды на сервере (например донат-группа). Цвет кладёт в rankColor. */
    public static String rankOf(AbstractClientPlayer p, int[] rankColor) {
        if (!(p.getTeam() instanceof net.minecraft.world.scores.PlayerTeam pt)) {
            return null;
        }
        Component prefix = pt.getPlayerPrefix();
        String raw = prefix.getString().replaceAll("\u00a7.", "").trim();
        if (raw.isEmpty() || raw.length() > 20) {
            return null;
        }
        rankColor[0] = 0xFFC857;
        for (Component c : prefix.toFlatList(prefix.getStyle())) {
            if (!c.getString().isBlank() && c.getStyle().getColor() != null) {
                rankColor[0] = c.getStyle().getColor().getValue();
                break;
            }
        }
        return raw;
    }

    /** Рисуется ли своё скруглённое поле (тогда ванильное скрыто). */
    public static boolean customPlate() {
        NameTag m = Modules.NAME_TAG;
        return m != null && m.isEnabled() && m.plate.get();
    }

    @Override
    public void onHud(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.DeltaTracker dt, net.minecraft.client.Minecraft mc) {
        if (!plate.get() || mc.level == null || mc.player == null) {
            return;
        }
        net.minecraft.client.Camera cam = mc.gameRenderer.getMainCamera();
        net.minecraft.world.phys.Vec3 cp = cam.position();
        float pt = dt.getGameTimeDeltaPartialTick(false);
        boolean thirdPerson = cam.isDetached();
        double fov = mc.options.fov().get();
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        var font = mc.font;
        for (AbstractClientPlayer p : mc.level.players()) {
            if ((p == mc.player && !thirdPerson) || p.isInvisible() || p.isSpectator()) {
                continue;
            }
            double dist = p.distanceTo(mc.player);
            if (dist > 64) {
                continue;
            }
            if (!through.get() && p != mc.player && !mc.player.hasLineOfSight(p)) {
                continue;
            }
            net.minecraft.world.phys.Vec3 pos = p.getPosition(pt);
            double[] s = dev.darkcare.util.Projection.project(cp.x, cp.y, cp.z, cam.yRot(), cam.xRot(), fov, sw, sh,
                    pos.x, pos.y + p.getBbHeight() + 0.45, pos.z);
            if (s == null) {
                continue;
            }
            String name = p.getGameProfile().name();
            String alias = DcUsers.alias(name);
            String shown = alias != null ? alias : name;
            boolean friend = Friends.highlighted(name);
            boolean dc = badge.get() && DcUsers.isDcUser(name);
            String d = donor.get() ? DcUsers.donor(name) : null;
            int donorColor = 0xFFC857;
            if (d == null && donor.get() && serverRank.get()) {
                int[] rc = new int[1];
                d = rankOf(p, rc);
                donorColor = rc[0];
            }
            String hp = health.get() ? Math.round(p.getHealth() + p.getAbsorptionAmount()) + "\u2764" : null;

            int pad = 4;
            int gap = 3;
            int badgeW = dc ? font.width(dev.darkcare.util.UiFont.c("DC")) + 6 : 0;
            int donorW = d != null ? font.width(dev.darkcare.util.UiFont.c(d)) + 6 : 0;
            int nameW = font.width(dev.darkcare.util.UiFont.c(shown));
            int hpW = hp != null ? font.width(dev.darkcare.util.UiFont.c(hp)) : 0;
            int w = pad * 2 + nameW + (dc ? badgeW + gap : 0) + (d != null ? donorW + gap : 0) + (hp != null ? hpW + gap : 0);
            int h = 13;
            float scale = (float) Math.max(0.6, Math.min(1.1, 1.3 - dist / 40.0));
            g.pose().pushMatrix();
            g.pose().translate((float) s[0], (float) s[1]);
            g.pose().scale(scale, scale);
            int x = -w / 2;
            int y = -h - 2;
            int border = friend ? 0x8055FF55 : 0x70A855F7;
            dev.darkcare.util.Draw.rrect(g, x - 1, y - 1, w + 2, h + 2, 7, border);
            dev.darkcare.util.Draw.rrect(g, x, y, w, h, 6, 0xD0101018);
            int cx = x + pad;
            if (dc) {
                dev.darkcare.util.Draw.rrect(g, cx, y + 2, badgeW, h - 4, 4, 0x60A855F7);
                g.drawString(font, dev.darkcare.util.UiFont.c(DcUsers.badge()), cx + 3, y + 3, 0xFFFFFFFF, false);
                cx += badgeW + gap;
            }
            if (d != null) {
                dev.darkcare.util.Draw.rrect(g, cx, y + 2, donorW, h - 4, 4, 0x60000000 | donorColor);
                g.drawString(font, dev.darkcare.util.UiFont.c(d), cx + 3, y + 3, 0xFF000000 | donorColor, false);
                cx += donorW + gap;
            }
            g.drawString(font, dev.darkcare.util.UiFont.c(shown), cx, y + 3, friend ? 0xFF55FF55 : 0xFFFFFFFF, true);
            cx += nameW + gap;
            if (hp != null) {
                g.drawString(font, dev.darkcare.util.UiFont.c(hp), cx, y + 3, 0xFFFF5555, false);
            }
            if (hpBar.get()) {
                float max = Math.max(1f, p.getMaxHealth());
                float frac = Math.max(0f, Math.min(1f, p.getHealth() / max));
                int bw = w - 6;
                int by = y + h + 1;
                dev.darkcare.util.Draw.rrect(g, x + 3, by, bw, 3, 1, 0xA0000000);
                int fw = Math.max(1, Math.round(bw * frac));
                int col = frac > 0.6f ? 0xFF55FF55 : frac > 0.3f ? 0xFFFFD43B : 0xFFFF5555;
                dev.darkcare.util.Draw.rrect(g, x + 3, by, fw, 3, 1, col);
            }
            g.pose().popMatrix();
        }
    }

    /** Вызывается миксином: возвращает украшенное имя или null, если менять не нужно. */
    public static Component decorate(AbstractClientPlayer p, Component original) {
        NameTag m = Modules.NAME_TAG;
        if (m == null || !m.isEnabled()) {
            return null;
        }
        String name = p.getGameProfile().name();
        MutableComponent out = Component.empty();
        boolean any = false;
        String alias = DcUsers.alias(name);
        if (alias != null) {
            original = Component.literal(alias).withStyle(original.getStyle());
            any = true;
        }
        if (Friends.highlighted(name)) {
            original = Component.literal("").append(original).withColor(0x55FF55);
            any = true;
        }
        if (m.badge.get() && DcUsers.isDcUser(name)) {
            out.append(DcUsers.badge()).append(Component.literal(" ").withColor(0x777777));
            any = true;
        }
        String d = m.donor.get() ? DcUsers.donor(name) : null;
        if (d != null) {
            out.append(Component.literal("[").withColor(0x777777)).append(DcUsers.donorTag(d))
                    .append(Component.literal("] ").withColor(0x777777));
            any = true;
        }
        if (!any && !m.health.get()) {
            return null;
        }
        out.append(original);
        if (m.health.get()) {
            int hp = Math.round(p.getHealth() + p.getAbsorptionAmount());
            out.append(Component.literal(" " + hp + "\u2764").withColor(0xFF5555));
        }
        return out;
    }
}
