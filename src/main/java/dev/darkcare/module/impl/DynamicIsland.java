package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.Draw;
import dev.darkcare.util.FpsMeter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Dynamic Island: плашка сверху по центру с реальным временем, игровым временем, погодой и FPS. */
public final class DynamicIsland extends DcModule {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");

    public final BoolSetting realTime = add(new BoolSetting("real_time", "Реальное время", true));
    public final BoolSetting gameTime = add(new BoolSetting("game_time", "Время суток в игре", true));
    public final BoolSetting weather = add(new BoolSetting("weather", "Погода", true));
    public final BoolSetting fps = add(new BoolSetting("fps", "FPS", true));
    public final BoolSetting notices = add(new BoolSetting("notices", "Уведомления о смене дня, ночи и погоды", true));

    private float curW;
    private int lastPeriod = -1;
    private int lastWeather = -1;
    private String notice = "";
    private int noticeColor = -1;
    private long noticeUntil;

    public DynamicIsland() {
        super("dynamic_island", "Dynamic Island", "Плашка сверху: время, время суток, погода и FPS", Category.HUD, true);
        movable = true;
    }

    /** Показывает уведомление в острове; если остров выключен, пишет в чат. */
    public static void push(String text, int color) {
        DynamicIsland d = Modules.DYNAMIC_ISLAND;
        if (d != null && d.isEnabled()) {
            d.notice = text;
            d.noticeColor = color;
            d.noticeUntil = System.currentTimeMillis() + 4000;
        } else {
            Friends.say(text);
        }
    }

    /** Уведомление только в острове (без дублирования в чат, если остров выключен). */
    public static void notice(String text, int color) {
        DynamicIsland d = Modules.DYNAMIC_ISLAND;
        if (d != null && d.isEnabled()) {
            d.notice = text;
            d.noticeColor = color;
            d.noticeUntil = System.currentTimeMillis() + 4000;
        }
    }

    /** true, если FPS показывает остров (тогда его не дублируют ватермарк и инфо-панель). */
    public static boolean owns() {
        DynamicIsland d = Modules.DYNAMIC_ISLAND;
        return d != null && d.isEnabled() && d.fps.get();
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        long day = Math.floorMod(mc.level.getDayTime(), 24000L);
        int hours = (int) ((day / 1000 + 6) % 24);
        int minutes = (int) ((day % 1000) * 60 / 1000);
        boolean daylight = day < 12000;
        int period = day < 1000 ? 0 : day < 12000 ? 1 : day < 13000 ? 2 : 3;
        float rain = mc.level.getRainLevel(1f);
        float thunder = mc.level.getThunderLevel(1f);
        int wState = thunder > 0.5f ? 2 : rain > 0.5f ? 1 : 0;
        String wText = wState == 2 ? "Гроза" : wState == 1 ? "Дождь" : "Ясно";

        long now = System.currentTimeMillis();
        if (notices.get()) {
            if (lastPeriod >= 0 && period != lastPeriod) {
                notice = switch (period) {
                    case 0 -> "Рассвет";
                    case 1 -> "Наступил день";
                    case 2 -> "Закат";
                    default -> "Наступила ночь";
                };
                noticeColor = -1;
                noticeUntil = now + 3000;
            }
            if (lastWeather >= 0 && wState != lastWeather) {
                notice = wState == 0 ? "Погода прояснилась" : wState == 1 ? "Начался дождь" : "Началась гроза";
                noticeColor = -1;
                noticeUntil = now + 3000;
            }
        }
        lastPeriod = period;
        lastWeather = wState;

        // сегменты: [цвет значка, текст]
        List<int[]> colors = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        if (realTime.get()) {
            colors.add(new int[]{0xFFB794F6});
            texts.add(LocalTime.now().format(FMT));
        }
        if (gameTime.get()) {
            colors.add(new int[]{daylight ? 0xFFFFD43B : 0xFF8FB4FF});
            texts.add(String.format("%02d:%02d", hours, minutes));
        }
        if (weather.get()) {
            colors.add(new int[]{wState == 0 ? 0xFFFFA94D : wState == 1 ? 0xFF74C0FC : 0xFFB197FC});
            texts.add(wText);
        }
        if (fps.get()) {
            int f = FpsMeter.get();
            colors.add(new int[]{f >= 50 ? 0xFF69DB7C : f >= 25 ? 0xFFFFD43B : 0xFFFF6B6B});
            texts.add(f + " FPS");
        }
        boolean showNotice = now < noticeUntil;
        if (texts.isEmpty() && !showNotice) {
            return;
        }
        int inner = 0;
        for (String s : texts) {
            inner += 10 + mc.font.width(dev.darkcare.util.UiFont.c(s)) + 10;
        }
        int target = Math.max(inner, 40) + 12;
        int h = 15;
        if (showNotice) {
            target = Math.max(target, mc.font.width(dev.darkcare.util.UiFont.c(notice)) + 30);
            h = 28;
        }
        curW += (target - curW) * 0.25f;
        if (Math.abs(target - curW) < 0.6f) {
            curW = target;
        }
        int w = Math.round(curW);
        int sw = mc.getWindow().getGuiScaledWidth();
        int[] pos = place(sw, mc.getWindow().getGuiScaledHeight(), w, h, (sw - w) / 2, 3);
        int x = pos[0];
        int y = pos[1];
        Draw.rrect(g, x - 1, y - 1, w + 2, h + 2, 8, 0x40FFFFFF);
        Draw.rrect(g, x, y, w, h, 7, 0xF0090910);

        int cx = x + 8;
        for (int i = 0; i < texts.size(); i++) {
            Draw.rrect(g, cx, y + 5, 5, 5, 2, colors.get(i)[0]);
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(texts.get(i)), cx + 8, y + 4, 0xFFF0F0F5);
            cx += 10 + mc.font.width(dev.darkcare.util.UiFont.c(texts.get(i))) + 10;
            if (i < texts.size() - 1) {
                g.fill(cx - 6, y + 4, cx - 5, y + 11, 0x40FFFFFF);
            }
        }
        if (showNotice) {
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(notice), x + (w - mc.font.width(dev.darkcare.util.UiFont.c(notice))) / 2, y + 17, noticeColor != -1 ? noticeColor : GuiTheme.accent());
        }
    }
}
