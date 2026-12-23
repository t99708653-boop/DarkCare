package dev.darkcare.gui;

import dev.darkcare.Compat;
import dev.darkcare.account.AccountManager;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.macro.Macro;
import dev.darkcare.macro.MacroManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.module.Modules;
import dev.darkcare.module.impl.GuiTheme;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.setting.TextSetting;
import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.impl.Friends;
import dev.darkcare.setting.Setting;
import dev.darkcare.util.KeyNames;
import dev.darkcare.waypoint.Waypoint;
import dev.darkcare.waypoint.WaypointManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Окно DarkCare: небольшое окно по центру с плавным появлением, боковое меню разделов,
 * карточки функций с круглыми переключателями, страница настроек у каждой функции,
 * вкладки "Макросы" и "Аккаунты". Все прокручивается (колесо или перетаскивание пальцем).
 */
public final class ClickGuiScreen extends Screen {
    private static final int SIDEBAR = 86;
    private static final int HEADER = 28;

    private static final int BG = 0xF20E0E12;
    private static final int SIDE_BG = 0xF2121217;
    private static final int CARD = 0xFF17171D;
    private static final int CARD_HOVER = 0xFF1E1E26;
    private static final int OFF_TRACK = 0xFF34343E;
    private static final int OFF_KNOB = 0xFF8A8A96;
    private static final int TEXT = 0xFFF0F0F5;
    private static final int DIM = 0xFF8A8A96;
    private static final int GOOD = 0xFF7CE0A0;
    private static final int BAD = 0xFFE07C7C;

    private enum Kind { MODULES, MACROS, WAYPOINTS, FRIENDS, ACCOUNTS, NEWS }

    private record Tab(String title, Category category, Kind kind) {
    }

    private static final List<Tab> TABS = new ArrayList<>();

    static {
        for (Category c : Category.values()) {
            if (c != Category.HIDDEN) {
                TABS.add(new Tab(c.title, c, Kind.MODULES));
            }
        }
        TABS.add(new Tab("Макросы", null, Kind.MACROS));
        TABS.add(new Tab("Метки", null, Kind.WAYPOINTS));
        TABS.add(new Tab("Друзья", null, Kind.FRIENDS));
        TABS.add(new Tab("Профиль", null, Kind.ACCOUNTS));
        TABS.add(new Tab("Что нового", null, Kind.NEWS));
    }

    // состояние сохраняется между открытиями
    private static int selectedTab;
    private static DcModule openModule;
    private static String search = "";

    private static String status = "";
    private static int statusColor = DIM;
    private static String nickInput = "";

    private final Map<Object, Float> anims = new HashMap<>();
    private long openedAt;
    private float alpha = 1f;
    private int scroll;
    private int maxScroll;

    // геометрия окна
    private int wx;
    private int wy;
    private int ww;
    private int wh;
    private int cx;
    private int cy;
    private int cw;
    private int ch;

    private List<El> els = new ArrayList<>();
    private El pressed;
    private boolean pressedDrag;
    private double pressX;
    private double pressY;
    private int pressButton;
    private El dragging;

    private TextRef focus;
    private Consumer<Integer> bindTarget;

    /** mode: 0 - любой текст, 1 - ник, 2 - число. */
    private record TextRef(Supplier<String> get, Consumer<String> set, int max, int mode) {
    }

    private abstract static class El {
        int x;
        int y;
        int w;
        int h;

        abstract void draw(GuiGraphics g, int mx, int my);

        /** Клик (отпускание без перетаскивания). */
        boolean click(double mx, double my, int btn) {
            return false;
        }

        /** Слайдер: true, если элемент забирает перетаскивание. */
        boolean press(double mx, double my, int btn) {
            return false;
        }

        void drag(double mx) {
        }

        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public ClickGuiScreen() {
        super(Component.literal("DarkCare"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ConfigManager.save();
        super.onClose();
    }

    // ------------------------------------------------------------------ утилиты рисования

    private int al(int argb) {
        int a = (int) ((argb >>> 24) * alpha);
        return (Math.max(a, 5) << 24) | (argb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int ar = a >> 16 & 255;
        int ag = a >> 8 & 255;
        int ab = a & 255;
        int r = (int) (ar + ((b >> 16 & 255) - ar) * t);
        int gg = (int) (ag + ((b >> 8 & 255) - ag) * t);
        int bb = (int) (ab + ((b & 255) - ab) * t);
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }

    private float anim(Object key, float target) {
        float v = anims.getOrDefault(key, target);
        v += (target - v) * 0.3f;
        if (Math.abs(target - v) < 0.01f) {
            v = target;
        }
        anims.put(key, v);
        return v;
    }

    /** Скруглённый прямоугольник. */
    private void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        int c = al(color);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, c);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, c);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, c);
        }
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, dev.darkcare.util.UiFont.c(s), x, y, al(color));
    }

    private void textRight(GuiGraphics g, String s, int right, int y, int color) {
        g.drawString(this.font, dev.darkcare.util.UiFont.c(s), right - this.font.width(dev.darkcare.util.UiFont.c(s)), y, al(color));
    }

    private String fit(String s, int maxW) {
        Font f = this.font;
        if (f.width(dev.darkcare.util.UiFont.c(s)) <= maxW) {
            return s;
        }
        while (s.length() > 1 && f.width(dev.darkcare.util.UiFont.c(s + "…")) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }

    /** Круглый переключатель в стиле RealVisuals. */
    private void pill(GuiGraphics g, Object key, int x, int y, boolean on) {
        float t = anim(key, on ? 1f : 0f);
        int track = mix(OFF_TRACK, GuiTheme.accent(), t);
        rrect(g, x, y, 24, 12, 6, track);
        int knob = mix(OFF_KNOB, 0xFFFFFFFF, t);
        int kx = x + 2 + Math.round(12 * t);
        rrect(g, kx, y + 2, 8, 8, 4, knob);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean hover, boolean accent) {
        int bg = accent ? mix(GuiTheme.accent(), 0xFF000000, hover ? 0.05f : 0.2f) : hover ? CARD_HOVER : CARD;
        rrect(g, x, y, w, h, 4, bg);
        int tw = this.font.width(dev.darkcare.util.UiFont.c(label));
        text(g, label, x + (w - tw) / 2, y + (h - 8) / 2, accent ? 0xFFFFFFFF : TEXT);
    }

    private void field(GuiGraphics g, int x, int y, int w, int h, String value, String placeholder, boolean focused) {
        rrect(g, x, y, w, h, 4, focused ? 0xFF22222C : CARD);
        if (focused) {
            g.fill(x + 3, y + h - 2, x + w - 3, y + h - 1, al(GuiTheme.accent()));
        }
        String shown = value;
        int maxW = w - 12;
        while (this.font.width(dev.darkcare.util.UiFont.c(shown + "_")) > maxW && shown.length() > 0) {
            shown = shown.substring(1);
        }
        if (value.isEmpty() && !focused) {
            text(g, placeholder, x + 6, y + (h - 8) / 2, DIM);
        } else {
            boolean caret = focused && (System.currentTimeMillis() / 450) % 2 == 0;
            text(g, shown + (caret ? "_" : ""), x + 6, y + (h - 8) / 2, TEXT);
        }
    }

    // ------------------------------------------------------------------ отрисовка

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float t = GuiTheme.animated() ? Math.min(1f, (System.currentTimeMillis() - openedAt) / 260f) : 1f;
        float e = 1f - (1f - t) * (1f - t) * (1f - t);
        alpha = e;
        float scale = 0.82f + 0.18f * e;

        float ss = GuiTheme.sizeScale();
        ww = Math.min(this.width - 10, (int) (430 * ss));
        wh = Math.min(this.height - 10, (int) (262 * ss));
        wx = (this.width - ww) / 2;
        wy = (this.height - wh) / 2;
        cx = wx + SIDEBAR + 10;
        cy = wy + HEADER + 2;
        cw = ww - SIDEBAR - 20;
        ch = wh - HEADER - 8;

        g.fill(0, 0, this.width, this.height, ((int) (GuiTheme.dimAlpha() * e) << 24));

        g.pose().pushMatrix();
        float mx0 = this.width / 2f;
        float my0 = this.height / 2f;
        g.pose().translate(mx0, my0);
        g.pose().scale(scale, scale);
        g.pose().translate(-mx0, -my0);

        rrect(g, wx - 1, wy - 1, ww + 2, wh + 2, 7, 0x30FFFFFF);
        rrect(g, wx, wy, ww, wh, 6, BG);
        drawSidebar(g, mouseX, mouseY);
        drawHeader(g, mouseX, mouseY);

        buildElements();
        g.enableScissor(cx - 2, cy, cx + cw + 2, cy + ch);
        for (El el : els) {
            if (el.y + el.h >= cy && el.y <= cy + ch) {
                el.draw(g, mouseX, mouseY);
            }
        }
        g.disableScissor();

        // полоса прокрутки
        if (maxScroll > 0) {
            int trackH = ch;
            int barH = Math.max(14, trackH * ch / (ch + maxScroll));
            int barY = cy + (trackH - barH) * scroll / maxScroll;
            g.fill(wx + ww - 5, barY, wx + ww - 3, barY + barH, al(0x66FFFFFF));
        }
        g.pose().popMatrix();
    }

    private int pitch() {
        int avail = wh - 32 - 38;
        return Math.max(15, Math.min(23, avail / TABS.size()));
    }

    private void drawSidebar(GuiGraphics g, int mx, int my) {
        rrect(g, wx, wy, SIDEBAR, wh, 6, SIDE_BG);
        g.fill(wx + SIDEBAR - 6, wy, wx + SIDEBAR, wy + wh, al(SIDE_BG));
        g.fill(wx + SIDEBAR, wy + 4, wx + SIDEBAR + 1, wy + wh - 4, al(0xFF22222A));

        rrect(g, wx + 10, wy + 9, 12, 12, 3, GuiTheme.accent());
        text(g, "DarkCare", wx + 27, wy + 11, TEXT);

        int y = wy + 32;
        int pitch = pitch();
        for (int i = 0; i < TABS.size(); i++) {
            Tab tab = TABS.get(i);
            boolean sel = i == selectedTab && search.isEmpty();
            boolean hover = mx >= wx + 6 && mx < wx + SIDEBAR - 6 && my >= y && my < y + pitch - 3;
            float a = anim("tab" + i, sel ? 1f : 0f);
            if (a > 0.02f) {
                rrect(g, wx + 6, y, SIDEBAR - 12, pitch - 3, 8, mix(0xFF121217, GuiTheme.accent(), a));
            } else if (hover) {
                rrect(g, wx + 6, y, SIDEBAR - 12, pitch - 3, 8, CARD_HOVER);
            }
            rrect(g, wx + 14, y + (pitch - 9) / 2, 6, 6, 2, sel ? 0xFFFFFFFF : DIM);
            text(g, fit(tab.title(), SIDEBAR - 40), wx + 26, y + (pitch - 11) / 2, sel ? 0xFFFFFFFF : 0xFFB8B8C4);
            y += pitch;
        }

        // профиль внизу
        int py = wy + wh - 30;
        g.fill(wx + 8, py - 3, wx + SIDEBAR - 8, py - 2, al(0xFF22222A));
        String nick = AccountManager.current();
        rrect(g, wx + 9, py + 2, 18, 18, 9, GuiTheme.accent());
        String letter = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase(Locale.ROOT);
        text(g, letter, wx + 18 - this.font.width(dev.darkcare.util.UiFont.c(letter)) / 2, py + 7, 0xFFFFFFFF);
        text(g, fit(nick, SIDEBAR - 42), wx + 32, py + 3, TEXT);
        text(g, "Аккаунт", wx + 32, py + 13, DIM);
    }

    private void drawHeader(GuiGraphics g, int mx, int my) {
        String title = !search.isEmpty() ? "Поиск" : openModule != null ? openModule.name : TABS.get(selectedTab).title();
        text(g, title, wx + SIDEBAR + 12, wy + 10, TEXT);
        g.fill(wx + SIDEBAR + 1, wy + HEADER, wx + ww - 4, wy + HEADER + 1, al(0xFF22222A));

        int sw = Math.min(110, cw - 80);
        int sx = wx + ww - 30 - sw;
        field(g, sx, wy + 6, sw, 16, search, "Поиск", focus != null && focus.get() == SEARCH.get());

        boolean hover = mx >= wx + ww - 22 && mx < wx + ww - 6 && my >= wy + 6 && my < wy + 22;
        rrect(g, wx + ww - 22, wy + 6, 16, 16, 8, hover ? 0xFF5A2A2A : CARD);
        text(g, "x", wx + ww - 17, wy + 10, TEXT);
    }

    private static final TextRef SEARCH = new TextRef(() -> search, v -> search = v, 20, 0);

    // ------------------------------------------------------------------ элементы страницы

    private void buildElements() {
        List<El> out = new ArrayList<>();
        int top = cy + 4 - scroll;
        int bottom;
        if (!search.isEmpty()) {
            bottom = buildModules(out, searchResults(), top);
        } else if (openModule != null) {
            bottom = buildSettings(out, openModule, top);
        } else {
            Tab tab = TABS.get(selectedTab);
            bottom = switch (tab.kind()) {
                case MODULES -> buildModules(out, ModuleManager.byCategory(tab.category()), top);
                case MACROS -> buildMacros(out, top);
                case WAYPOINTS -> buildWaypoints(out, top);
                case FRIENDS -> buildFriends(out, top);
                case ACCOUNTS -> buildAccounts(out, top);
                case NEWS -> buildNews(out, top);
            };
        }
        int total = bottom - top + 8;
        maxScroll = Math.max(0, total - ch + 4);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        els = out;
    }

    private List<DcModule> searchResults() {
        String q = search.toLowerCase(Locale.ROOT);
        List<DcModule> out = new ArrayList<>();
        for (DcModule m : ModuleManager.all()) {
            if (m.category == Category.HIDDEN && !dev.darkcare.module.Secret.unlocked) {
                continue;
            }
            if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(m);
            }
        }
        return out;
    }

    private int buildModules(List<El> out, List<DcModule> mods, int top) {
        int gap = 8;
        int colW = (cw - gap) / 2;
        int rowH = 42;
        int y = top;
        for (int i = 0; i < mods.size(); i++) {
            DcModule m = mods.get(i);
            El el = new ModuleCard(m);
            el.x = cx + (i % 2) * (colW + gap);
            el.y = top + (i / 2) * (rowH + gap);
            el.w = colW;
            el.h = rowH;
            out.add(el);
            y = el.y + rowH;
        }
        if (mods.isEmpty()) {
            El el = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    text(g, "Ничего не найдено", x, y, DIM);
                }
            };
            el.x = cx;
            el.y = top + 6;
            el.w = cw;
            el.h = 12;
            out.add(el);
            y = el.y + 12;
        }
        return y;
    }

    private final class ModuleCard extends El {
        final DcModule m;

        ModuleCard(DcModule m) {
            this.m = m;
        }

        private boolean onPill(double mx, double my) {
            return mx >= x + w - 36 && mx < x + w - 2 && my >= y + 2 && my < y + 24;
        }

        private boolean onBind(double mx, double my) {
            return !onPill(mx, my) && mx >= x + w - 36 - 52 && mx < x + w - 36 && my >= y + 2 && my < y + 24;
        }

        @Override
        void draw(GuiGraphics g, int mx, int my) {
            boolean hover = inside(mx, my) && my >= cy && my < cy + ch;
            rrect(g, x, y, w, h, 6, hover ? CARD_HOVER : CARD);
            text(g, fit(m.name, w - 100), x + 9, y + 8, TEXT);
            boolean listening = bindTarget != null && bindKeyOwner == m;
            String bind = listening ? "..." : m.key() < 0 ? "None" : KeyNames.name(m.key());
            textRight(g, bind, x + w - 36, y + 9, listening ? GuiTheme.accent() : DIM);
            pill(g, m, x + w - 32, y + 8, m.isEnabled());
            List<FormattedCharSequence> lines = font.split(Component.literal(m.description), w - 18);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                g.drawString(font, dev.darkcare.util.UiFont.c(lines.get(i)), x + 9, y + 22 + i * 10, al(DIM));
            }
        }

        @Override
        boolean click(double mx, double my, int btn) {
            if (onPill(mx, my)) {
                m.toggle();
            } else if (onBind(mx, my)) {
                listenBind(m, v -> m.setKey(v));
            } else if (btn == 1) {
                m.toggle();
            } else {
                openModule = m;
                scroll = 0;
            }
            return true;
        }
    }

    private DcModule bindKeyOwner;

    private void listenBind(DcModule owner, Consumer<Integer> setter) {
        bindKeyOwner = owner;
        bindTarget = setter;
    }

    // --- страница настроек модуля

    private int buildSettings(List<El> out, DcModule m, int top) {
        int y = top;
        El back = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                boolean hover = inside(mx, my);
                button(g, x, y, w, h, "<  Назад", hover, false);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                openModule = null;
                scroll = 0;
                return true;
            }
        };
        back.x = cx;
        back.y = y;
        back.w = 64;
        back.h = 18;
        out.add(back);

        El desc = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                List<FormattedCharSequence> lines = font.split(Component.literal(m.description), w - 4);
                for (int i = 0; i < lines.size(); i++) {
                    g.drawString(font, dev.darkcare.util.UiFont.c(lines.get(i)), x, y + i * 10, al(DIM));
                }
            }
        };
        desc.x = cx + 72;
        desc.y = y + 1;
        desc.w = cw - 72;
        desc.h = 18;
        out.add(desc);
        y += 26;

        y = addRow(out, y, 26, "Включено", (g, el, mx, my) -> pill(g, m, el.x + el.w - 32, el.y + 7, m.isEnabled()),
                (mx, my, b) -> m.toggle());
        y = addRow(out, y, 26, "Клавиша", (g, el, mx, my) -> {
            boolean listening = bindTarget != null && bindKeyOwner == m;
            String label = listening ? "нажмите клавишу..." : m.key() < 0 ? "None" : KeyNames.name(m.key());
            textRight(g, label, el.x + el.w - 8, el.y + 9, listening ? GuiTheme.accent() : TEXT);
        }, (mx, my, b) -> listenBind(m, m::setKey));

        for (Setting s : m.settings()) {
            if (s instanceof BoolSetting bs) {
                y = addRow(out, y, 26, bs.name, (g, el, mx, my) -> pill(g, bs, el.x + el.w - 32, el.y + 7, bs.get()),
                        (mx, my, b) -> bs.toggle());
            } else if (s instanceof ModeSetting ms) {
                y = addRow(out, y, 26, ms.name, (g, el, mx, my) -> {
                    String v = "<  " + ms.get() + "  >";
                    textRight(g, fit(v, el.w / 2), el.x + el.w - 8, el.y + 9, GuiTheme.accent());
                }, (mx, my, b) -> {
                    if (b == 1) {
                        ms.prev();
                    } else {
                        ms.next();
                    }
                });
            } else if (s instanceof NumberSetting ns) {
                y = addSlider(out, y, ns);
            } else if (s instanceof TextSetting ts) {
                TextRef ref = TEXT_REFS.computeIfAbsent(ts, k -> new TextRef(ts::get, ts::set, ts.max, 0));
                y = addRow(out, y, 26, "", (g, el, mx, my) -> {
                    int fx = el.x + el.w / 2 - 20;
                    text(g, fit(ts.name, fx - el.x - 12), el.x + 9, el.y + 9, TEXT);
                    field(g, fx, el.y + 3, el.x + el.w - fx - 4, 20, ts.get(), ts.hint, focus != null && focus.get() == ref.get());
                }, (mx, my, b) -> focus = ref);
            }
        }
        if (m.actionLabel() != null) {
            El act = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    button(g, x, y, w, h, m.actionLabel(), inside(mx, my), true);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    m.action();
                    status = "Скопировано в буфер обмена";
                    return true;
                }
            };
            act.x = cx;
            act.y = y;
            act.w = cw;
            act.h = 22;
            out.add(act);
            y += 27;
        }
        if (m.movable) {
            El mv = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    button(g, x, y, w, h, "Переместить окно на экране", inside(mx, my), false);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    Minecraft.getInstance().setScreen(new HudEditorScreen(new ClickGuiScreen()));
                    return true;
                }
            };
            mv.x = cx;
            mv.y = y;
            mv.w = cw;
            mv.h = 22;
            out.add(mv);
            y += 27;
        }
        return y;
    }

    private interface RowPaint {
        void paint(GuiGraphics g, El el, int mx, int my);
    }

    private interface RowClick {
        void click(double mx, double my, int btn);
    }

    private int addRow(List<El> out, int y, int h, String label, RowPaint paint, RowClick click) {
        El el = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                boolean hover = inside(mx, my) && my >= cy && my < cy + ch;
                rrect(g, x, y, w, h, 5, hover ? CARD_HOVER : CARD);
                text(g, fit(label, w - 110), x + 9, y + (h - 8) / 2, TEXT);
                paint.paint(g, this, mx, my);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                click.click(mx, my, btn);
                return true;
            }
        };
        el.x = cx;
        el.y = y;
        el.w = cw;
        el.h = h;
        out.add(el);
        return y + h + 5;
    }

    private int addSlider(List<El> out, int y, NumberSetting ns) {
        El el = new El() {
            private int trackX() {
                return x + 9;
            }

            private int trackW() {
                return w - 18;
            }

            private void setFrom(double mx) {
                double f = (mx - trackX()) / trackW();
                f = Math.max(0, Math.min(1, f));
                ns.set(ns.min + f * (ns.max - ns.min));
            }

            @Override
            void draw(GuiGraphics g, int mx, int my) {
                rrect(g, x, y, w, h, 5, CARD);
                text(g, fit(ns.name, w - 60), x + 9, y + 6, TEXT);
                textRight(g, ns.display(), x + w - 9, y + 6, GuiTheme.accent());
                float f = (float) anim(ns, (float) ns.fraction());
                rrect(g, trackX(), y + 21, trackW(), 4, 2, OFF_TRACK);
                int fw = Math.max(4, Math.round(trackW() * f));
                rrect(g, trackX(), y + 21, fw, 4, 2, GuiTheme.accent());
                rrect(g, trackX() + fw - 4, y + 19, 8, 8, 4, 0xFFFFFFFF);
            }

            @Override
            boolean press(double mx, double my, int btn) {
                setFrom(mx);
                return true;
            }

            @Override
            void drag(double mx) {
                setFrom(mx);
            }
        };
        el.x = cx;
        el.y = y;
        el.w = cw;
        el.h = 32;
        out.add(el);
        return y + 37;
    }

    // --- макросы

    private int buildMacros(List<El> out, int top) {
        int y = top;
        El info = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                List<FormattedCharSequence> lines = font.split(Component.literal(
                        "Назначьте клавишу и текст: по нажатию клавиши в игре отправится сообщение. "
                                + "Если текст начинается с /, это команда."), w);
                for (int i = 0; i < lines.size(); i++) {
                    g.drawString(font, dev.darkcare.util.UiFont.c(lines.get(i)), x, y + i * 10, al(DIM));
                }
            }
        };
        info.x = cx;
        info.y = y;
        info.w = cw;
        info.h = 24;
        out.add(info);
        y += 30;

        for (Macro m : new ArrayList<>(MacroManager.all())) {
            El row = new El() {
                private boolean onKey(double mx) {
                    return mx >= x && mx < x + 56;
                }

                private boolean onDel(double mx) {
                    return mx >= x + w - 20;
                }

                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    boolean listening = bindTarget != null && bindMacro == m;
                    String k = listening ? "..." : m.key < 0 ? "None" : KeyNames.name(m.key);
                    button(g, x, y, 56, h, k, inside(mx, my) && onKey(mx), listening);
                    TextRef ref = macroRef(m);
                    field(g, x + 61, y, w - 61 - 25, h, m.text, "Текст или /команда", focus != null && focus.get() == ref.get());
                    button(g, x + w - 20, y, 20, h, "x", inside(mx, my) && onDel(mx), false);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    if (onKey(mx)) {
                        bindMacro = m;
                        bindKeyOwner = null;
                        bindTarget = v -> {
                            m.key = v;
                            MacroManager.markDirty();
                        };
                    } else if (onDel(mx)) {
                        MacroManager.remove(m);
                    } else {
                        focus = macroRef(m);
                    }
                    return true;
                }
            };
            row.x = cx;
            row.y = y;
            row.w = cw;
            row.h = 22;
            out.add(row);
            y += 27;
        }

        El add = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                boolean full = MacroManager.all().size() >= MacroManager.MAX_MACROS;
                button(g, x, y, w, h, full ? "Достигнут лимит макросов" : "+  Добавить макрос", inside(mx, my), !full);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                Macro m = MacroManager.add();
                if (m != null) {
                    focus = macroRef(m);
                }
                return true;
            }
        };
        add.x = cx;
        add.y = y;
        add.w = cw;
        add.h = 22;
        out.add(add);
        return y + 22;
    }

    private Macro bindMacro;
    private final Map<Macro, TextRef> macroRefs = new HashMap<>();

    private TextRef macroRef(Macro m) {
        return macroRefs.computeIfAbsent(m, k -> new TextRef(() -> k.text, v -> {
            k.text = v;
            MacroManager.markDirty();
        }, 100, 0));
    }


    // --- друзья

    private static final Map<TextSetting, TextRef> TEXT_REFS = new HashMap<>();
    private static String friendInput = "";
    private static final TextRef FRIEND = new TextRef(() -> friendInput, v -> friendInput = v, 16, 1);

    private int buildFriends(List<El> out, int top) {
        int y = top;
        El info = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                List<FormattedCharSequence> lines = font.split(Component.literal(
                        "Друзей нельзя ударить. Также: команда /dc friend add ник или клавиша на игрока под прицелом "
                                + "(задаётся в настройках функции Друзья)."), w);
                for (int i = 0; i < lines.size(); i++) {
                    g.drawString(font, dev.darkcare.util.UiFont.c(lines.get(i)), x, y + i * 10, al(DIM));
                }
            }
        };
        info.x = cx;
        info.y = y;
        info.w = cw;
        info.h = 34;
        out.add(info);
        y += 40;

        El add = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                field(g, x, y, w - 92, h, friendInput, "ник друга", focus != null && focus.get() == FRIEND.get());
                button(g, x + w - 86, y, 86, h, "Добавить", inside(mx, my) && mx >= x + w - 86, true);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                if (mx >= x + w - 86) {
                    if (!friendInput.isBlank()) {
                        FriendManager.add(friendInput.trim());
                        friendInput = "";
                    }
                } else {
                    focus = FRIEND;
                }
                return true;
            }
        };
        add.x = cx;
        add.y = y;
        add.w = cw;
        add.h = 22;
        out.add(add);
        y += 27;

        for (String name : FriendManager.all()) {
            El row = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    rrect(g, x, y, w, h, 5, CARD);
                    boolean on = Friends.online(name);
                    rrect(g, x + 9, y + 8, 6, 6, 3, on ? GOOD : 0xFF666677);
                    text(g, fit(name, w - 120), x + 21, y + 7, on ? GOOD : TEXT);
                    textRight(g, on ? "в сети" : "не в сети", x + w - 32, y + 7, on ? GOOD : DIM);
                    button(g, x + w - 24, y + 3, 18, 16, "x", inside(mx, my) && mx >= x + w - 24, false);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    if (mx >= x + w - 24) {
                        FriendManager.remove(name);
                    }
                    return true;
                }
            };
            row.x = cx;
            row.y = y;
            row.w = cw;
            row.h = 22;
            out.add(row);
            y += 27;
        }
        return y;
    }

    // --- метки

    private static String wpName = "";
    private static String wpX = "";
    private static String wpY = "";
    private static String wpZ = "";
    private static final TextRef WP_NAME = new TextRef(() -> wpName, v -> wpName = v, 24, 0);
    private static final TextRef WP_X = new TextRef(() -> wpX, v -> wpX = v, 8, 2);
    private static final TextRef WP_Y = new TextRef(() -> wpY, v -> wpY = v, 6, 2);
    private static final TextRef WP_Z = new TextRef(() -> wpZ, v -> wpZ = v, 8, 2);

    private static int parse(String v, int def) {
        try {
            return Integer.parseInt(v.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private int buildWaypoints(List<El> out, int top) {
        int y = top;
        El info = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                List<FormattedCharSequence> lines = font.split(Component.literal(
                        "Введите название и координаты: у прицела появится стрелка в сторону метки и расстояние до неё."), w);
                for (int i = 0; i < lines.size(); i++) {
                    g.drawString(font, dev.darkcare.util.UiFont.c(lines.get(i)), x, y + i * 10, al(DIM));
                }
            }
        };
        info.x = cx;
        info.y = y;
        info.w = cw;
        info.h = 22;
        out.add(info);
        y += 26;

        El name = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                field(g, x, y, w, h, wpName, "Название метки", focus != null && focus.get() == WP_NAME.get());
            }

            @Override
            boolean click(double mx, double my, int btn) {
                focus = WP_NAME;
                return true;
            }
        };
        name.x = cx;
        name.y = y;
        name.w = cw;
        name.h = 20;
        out.add(name);
        y += 25;

        int third = (cw - 10) / 3;
        TextRef[] refs = {WP_X, WP_Y, WP_Z};
        String[] hints = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            El f = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    field(g, x, y, w, h, refs[idx].get().get(), hints[idx], focus != null && focus.get() == refs[idx].get());
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    focus = refs[idx];
                    return true;
                }
            };
            f.x = cx + i * (third + 5);
            f.y = y;
            f.w = third;
            f.h = 20;
            out.add(f);
        }
        y += 25;

        El buttons = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                int half = (w - 5) / 2;
                button(g, x, y, half, h, "Моя позиция", inside(mx, my) && mx < x + half, false);
                button(g, x + half + 5, y, w - half - 5, h, "+  Добавить метку", inside(mx, my) && mx >= x + half + 5, true);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                Minecraft mc = Minecraft.getInstance();
                int half = (w - 5) / 2;
                if (mx < x + half) {
                    if (mc.player != null) {
                        wpX = String.valueOf((int) Math.floor(mc.player.getX()));
                        wpY = String.valueOf((int) Math.floor(mc.player.getY()));
                        wpZ = String.valueOf((int) Math.floor(mc.player.getZ()));
                    }
                } else if (!wpX.isBlank() && !wpZ.isBlank()) {
                    int py = mc.player != null ? (int) Math.floor(mc.player.getY()) : 64;
                    if (WaypointManager.add(wpName, parse(wpX, 0), parse(wpY, py), parse(wpZ, 0)) != null) {
                        wpName = "";
                        wpX = "";
                        wpY = "";
                        wpZ = "";
                    }
                }
                return true;
            }
        };
        buttons.x = cx;
        buttons.y = y;
        buttons.w = cw;
        buttons.h = 20;
        out.add(buttons);
        y += 28;

        for (Waypoint wp : new ArrayList<>(WaypointManager.all())) {
            El row = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    rrect(g, x, y, w, h, 5, CARD);
                    text(g, fit(wp.name, w - 130), x + 9, y + 6, TEXT);
                    text(g, wp.x + " " + wp.y + " " + wp.z, x + 9, y + 18, DIM);
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) {
                        int d = (int) Math.round(Math.hypot(wp.x + 0.5 - mc.player.getX(), wp.z + 0.5 - mc.player.getZ()));
                        textRight(g, d + "м", x + w - 70, y + 6, GuiTheme.accent());
                    }
                    pill(g, wp, x + w - 58, y + 8, wp.visible);
                    button(g, x + w - 26, y + 8, 18, 14, "x", inside(mx, my) && mx >= x + w - 26, false);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    if (mx >= x + w - 26) {
                        WaypointManager.remove(wp);
                    } else if (mx >= x + w - 62) {
                        wp.visible = !wp.visible;
                        WaypointManager.save();
                    }
                    return true;
                }
            };
            row.x = cx;
            row.y = y;
            row.w = cw;
            row.h = 31;
            out.add(row);
            y += 36;
        }
        return y;
    }

    // --- аккаунты

    private static String cfgInput = "";
    private static final TextRef CFG = new TextRef(() -> cfgInput, v -> cfgInput = v, 24, 3);
    private static String passInput = "";
    private static final TextRef PASS = new TextRef(() -> passInput, v -> passInput = v, 24, 0);
    private static final TextRef NICK = new TextRef(() -> nickInput, v -> nickInput = v, 16, 1);

    private boolean resetArmed;

    private int buildNews(List<El> out, int top) {
        int y = top;
        for (dev.darkcare.gui.NewsData.Entry e : dev.darkcare.gui.NewsData.ENTRIES) {
            int h = 22 + e.lines().size() * 11;
            El el = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    rrect(g, x, y, w, h, 6, CARD);
                    text(g, "Версия " + e.version(), x + 9, y + 7, GuiTheme.accent());
                    int ty = y + 20;
                    for (String l : e.lines()) {
                        text(g, fit("\u2022 " + l, w - 18), x + 9, ty, TEXT);
                        ty += 11;
                    }
                }
            };
            el.x = cx;
            el.y = y;
            el.w = cw;
            el.h = h;
            out.add(el);
            y += h + 6;
        }
        return y;
    }

    private int buildAccounts(List<El> out, int top) {
        int y = top;

        El info = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                rrect(g, x, y, w, h, 6, CARD);
                text(g, "Сейчас", x + 9, y + 7, DIM);
                text(g, AccountManager.current(), x + 9, y + 18, GOOD);
                text(g, "Исходный", x + w / 2, y + 7, DIM);
                text(g, AccountManager.originalName(), x + w / 2, y + 18, TEXT);
                boolean hover = inside(mx, my) && mx >= x + w - 78 && my >= y + 24;
                button(g, x + w - 82, y + 28, 74, 14, "Вернуть", hover, false);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                if (mx >= x + w - 82 && my >= y + 28) {
                    afterSwitch(AccountManager.restoreOriginal());
                }
                return true;
            }
        };
        info.x = cx;
        info.y = y;
        info.w = cw;
        info.h = 46;
        out.add(info);
        y += 51;

        GuiTheme theme = Modules.THEME;
        if (theme != null) {
            y = addRow(out, y, 26, "Переподключаться после смены",
                    (g, el, mx, my) -> pill(g, theme.reconnect, el.x + el.w - 32, el.y + 7, theme.reconnect.get()),
                    (mx, my, b) -> theme.reconnect.toggle());
        }

        for (String name : new ArrayList<>(AccountManager.accounts())) {
            El row = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    boolean cur = name.equals(AccountManager.current());
                    rrect(g, x, y, w, h, 5, CARD);
                    text(g, fit(name, w - 100), x + 9, y + 7, cur ? GOOD : TEXT);
                    button(g, x + w - 82, y + 3, 54, 16, cur ? "Активен" : "Войти", inside(mx, my) && mx >= x + w - 82 && mx < x + w - 28, !cur);
                    button(g, x + w - 24, y + 3, 18, 16, "x", inside(mx, my) && mx >= x + w - 24, false);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    if (mx >= x + w - 24) {
                        AccountManager.remove(name);
                    } else if (mx >= x + w - 82 && !name.equals(AccountManager.current())) {
                        afterSwitch(AccountManager.switchTo(name));
                    }
                    return true;
                }
            };
            row.x = cx;
            row.y = y;
            row.w = cw;
            row.h = 22;
            out.add(row);
            y += 27;
        }

        El add = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                field(g, x, y, w - 112, h, nickInput, "новый ник", focus != null && focus.get() == NICK.get());
                button(g, x + w - 106, y, 106, h, "Добавить и войти", inside(mx, my) && mx >= x + w - 106, true);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                if (mx >= x + w - 106) {
                    afterSwitch(AccountManager.addAndSwitch(nickInput.trim()));
                    if (statusColor == GOOD) {
                        nickInput = "";
                    }
                } else {
                    focus = NICK;
                }
                return true;
            }
        };
        add.x = cx;
        add.y = y;
        add.w = cw;
        add.h = 22;
        out.add(add);
        y += 27;

        El idCard = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                rrect(g, x, y, w, h, 6, CARD);
                text(g, "ID установки", x + 9, y + 7, DIM);
                text(g, dev.darkcare.util.ClientId.get(), x + 9, y + 18, GuiTheme.accent());
                boolean hover = inside(mx, my) && mx >= x + w - 132;
                button(g, x + w - 128, y + 11, 120, 16, resetArmed ? "Точно сбросить?" : "Сбросить конфиг", hover, resetArmed);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                if (mx >= x + w - 132) {
                    if (resetArmed) {
                        ConfigManager.resetAll();
                        resetArmed = false;
                        status = "Конфиг сброшен. Сохранённые конфиги можно загрузить снова";
                        statusColor = GOOD;
                        buildElements();
                    } else {
                        resetArmed = true;
                    }
                }
                return true;
            }
        };
        idCard.x = cx;
        idCard.y = y;
        idCard.w = cw;
        idCard.h = 38;
        out.add(idCard);
        y += 43;

        El cfgHead = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                String act = ConfigManager.activeProfile();
                text(g, "Конфиги" + (act.isEmpty() ? "" : "  (активный: " + act + ")"), x, y + 2, TEXT);
            }
        };
        cfgHead.x = cx;
        cfgHead.y = y;
        cfgHead.w = cw;
        cfgHead.h = 14;
        out.add(cfgHead);
        y += 16;

        for (String cname : ConfigManager.profiles()) {
            El row = new El() {
                @Override
                void draw(GuiGraphics g, int mx, int my) {
                    boolean cur = cname.equals(ConfigManager.activeProfile());
                    rrect(g, x, y, w, h, 5, CARD);
                    text(g, fit(cname, w - 150), x + 9, y + 7, cur ? GOOD : TEXT);
                    button(g, x + w - 138, y + 3, 56, 16, "Загрузить", inside(mx, my) && mx >= x + w - 138 && mx < x + w - 82, !cur);
                    button(g, x + w - 78, y + 3, 52, 16, "Сохранить", inside(mx, my) && mx >= x + w - 78 && mx < x + w - 26, false);
                    button(g, x + w - 24, y + 3, 18, 16, "x", inside(mx, my) && mx >= x + w - 24, false);
                }

                @Override
                boolean click(double mx, double my, int btn) {
                    String err = null;
                    if (mx >= x + w - 24) {
                        ConfigManager.deleteProfile(cname);
                    } else if (mx >= x + w - 78) {
                        err = ConfigManager.saveProfile(cname);
                        status = err == null ? "Конфиг «" + cname + "» сохранён" : err;
                    } else if (mx >= x + w - 138) {
                        err = ConfigManager.loadProfile(cname);
                        status = err == null ? "Конфиг «" + cname + "» загружен" : err;
                    }
                    statusColor = err == null ? GOOD : BAD;
                    return true;
                }
            };
            row.x = cx;
            row.y = y;
            row.w = cw;
            row.h = 22;
            out.add(row);
            y += 27;
        }

        El newCfg = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                field(g, x, y, w - 112, h, cfgInput, "название нового конфига", focus != null && focus.get() == CFG.get());
                button(g, x + w - 106, y, 106, h, "Создать конфиг", inside(mx, my) && mx >= x + w - 106, true);
            }

            @Override
            boolean click(double mx, double my, int btn) {
                if (mx >= x + w - 106) {
                    String err = ConfigManager.saveProfile(cfgInput.trim());
                    statusColor = err == null ? GOOD : BAD;
                    status = err == null ? "Конфиг «" + cfgInput.trim() + "» создан" : err;
                    if (err == null) {
                        cfgInput = "";
                    }
                } else {
                    focus = CFG;
                }
                return true;
            }
        };
        newCfg.x = cx;
        newCfg.y = y;
        newCfg.w = cw;
        newCfg.h = 22;
        out.add(newCfg);
        y += 27;

        El st = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                if (!status.isEmpty()) {
                    List<FormattedCharSequence> lines = font.split(Component.literal(status), w);
                    for (int i = 0; i < lines.size(); i++) {
                        g.drawString(font, dev.darkcare.util.UiFont.c(lines.get(i)), x, y + i * 10, al(statusColor));
                    }
                }
                String hint = "Работает с офлайн-никами (серверы без лицензии и одиночная игра). "
                        + "Лицензионный вход Microsoft не поддерживается.";
                List<FormattedCharSequence> hl = font.split(Component.literal(hint), w);
                int off = status.isEmpty() ? 0 : 22;
                for (int i = 0; i < hl.size(); i++) {
                    g.drawString(font, dev.darkcare.util.UiFont.c(hl.get(i)), x, y + off + i * 10, al(DIM));
                }
            }
        };
        st.x = cx;
        st.y = y;
        st.w = cw;
        st.h = 50;
        out.add(st);
        y += 50;

        El secret = new El() {
            @Override
            void draw(GuiGraphics g, int mx, int my) {
                rrect(g, x, y, w, h, 6, CARD);
                text(g, "Скрытое меню", x + 9, y + 7, DIM);
                if (dev.darkcare.module.Secret.unlocked) {
                    text(g, "Открыто", x + 9, y + 20, GOOD);
                    button(g, x + w - 112, y + 14, 104, 16, "Перейти во вкладку", inside(mx, my) && mx >= x + w - 112, true);
                } else {
                    field(g, x + 9, y + 18, w - 130, 16, "*".repeat(passInput.length()), "пароль", focus != null && focus.get() == PASS.get());
                    button(g, x + w - 112, y + 18, 104, 16, "Открыть", inside(mx, my) && mx >= x + w - 112, true);
                }
            }

            @Override
            boolean click(double mx, double my, int btn) {
                if (mx >= x + w - 112) {
                    if (!dev.darkcare.module.Secret.unlocked) {
                        if (!dev.darkcare.module.Secret.tryUnlock(passInput)) {
                            status = "Неверный пароль";
                            statusColor = BAD;
                            return true;
                        }
                        passInput = "";
                        focus = null;
                        status = "Скрытое меню открыто";
                        statusColor = GOOD;
                    }
                    Tab hidden = null;
                    for (Tab t : TABS) {
                        if (t.category() == Category.HIDDEN) {
                            hidden = t;
                        }
                    }
                    if (hidden == null) {
                        hidden = new Tab("Скрытое", Category.HIDDEN, Kind.MODULES);
                        TABS.add(hidden);
                    }
                    selectedTab = TABS.indexOf(hidden);
                    openModule = null;
                    scroll = 0;
                    buildElements();
                } else {
                    focus = PASS;
                }
                return true;
            }
        };
        secret.x = cx;
        secret.y = y;
        secret.w = cw;
        secret.h = 40;
        out.add(secret);
        return y + 46;
    }

    private void afterSwitch(String error) {
        Minecraft mc = Minecraft.getInstance();
        if (error != null) {
            status = error;
            statusColor = BAD;
            return;
        }
        statusColor = GOOD;
        status = "Аккаунт: " + AccountManager.current();
        if (Compat.hasServer(mc)) {
            GuiTheme theme = Modules.THEME;
            if (theme == null || theme.reconnect.get()) {
                try {
                    status += ". Переподключаюсь...";
                    Compat.reconnect(mc);
                } catch (Throwable t) {
                    status = "Ник сменён, но переподключиться не вышло: зайдите на сервер заново";
                }
            } else {
                status += ". Ник применится при следующем входе на сервер.";
            }
        }
    }

    // ------------------------------------------------------------------ ввод

    private El hit(double mx, double my) {
        if (mx < cx - 2 || mx > cx + cw + 2 || my < cy || my > cy + ch) {
            return null;
        }
        for (int i = els.size() - 1; i >= 0; i--) {
            El el = els.get(i);
            if (el.inside(mx, my)) {
                return el;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (System.currentTimeMillis() - openedAt < 260 && GuiTheme.animated()) {
            return true;
        }
        double mx = event.x();
        double my = event.y();
        int btn = event.button();
        if (bindTarget != null) {
            // во время назначения клавиши: средняя и боковые кнопки мыши тоже подходят
            if (btn >= 2) {
                bindTarget.accept(1000 + btn);
            }
            bindTarget = null;
            bindMacro = null;
            bindKeyOwner = null;
            return true;
        }
        focus = null;
        bindTarget = null;
        bindMacro = null;
        bindKeyOwner = null;

        // крестик
        if (mx >= wx + ww - 22 && mx < wx + ww - 6 && my >= wy + 6 && my < wy + 22) {
            onClose();
            return true;
        }
        // поиск
        int sw = Math.min(110, cw - 80);
        int sx = wx + ww - 30 - sw;
        if (mx >= sx && mx < sx + sw && my >= wy + 6 && my < wy + 22) {
            focus = SEARCH;
            return true;
        }
        // боковое меню
        if (mx >= wx + 6 && mx < wx + SIDEBAR - 6 && my >= wy + 32) {
            int i = (int) ((my - (wy + 32)) / pitch());
            if (i >= 0 && i < TABS.size()) {
                selectedTab = i;
                openModule = null;
                search = "";
                scroll = 0;
            }
            return true;
        }
        pressed = null;
        pressedDrag = false;
        dragging = null;
        pressX = mx;
        pressY = my;
        pressButton = btn;
        El el = hit(mx, my);
        if (el != null) {
            if (el.press(mx, my, btn)) {
                dragging = el;
            } else {
                pressed = el;
            }
        } else if (mx >= cx && mx <= cx + cw && my >= cy && my <= cy + ch) {
            pressed = null;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (pressed != null && !pressedDrag) {
            pressed.click(event.x(), event.y(), pressButton);
        }
        pressed = null;
        dragging = null;
        pressedDrag = false;
        ConfigManager.markDirty();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            dragging.drag(event.x());
            return true;
        }
        if (Math.abs(event.y() - pressY) > 4 || pressedDrag) {
            pressedDrag = true;
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) dy));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY) * 20));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (bindTarget != null) {
            if (key != GLFW.GLFW_KEY_ESCAPE) {
                bindTarget.accept(key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE ? -1 : key);
            }
            bindTarget = null;
            bindMacro = null;
            bindKeyOwner = null;
            return true;
        }
        if (focus != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                focus = null;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                String v = focus.get().get();
                if (!v.isEmpty()) {
                    focus.set().accept(v.substring(0, v.length() - 1));
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_0 || key == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (focus == null) {
            return super.charTyped(event);
        }
        int cp = event.codepoint();
        String v = focus.get().get();
        boolean ok = switch (focus.mode()) {
            case 1 -> cp < 128 && (Character.isLetterOrDigit(cp) || cp == '_');
            case 2 -> (cp >= '0' && cp <= '9') || (cp == '-' && v.isEmpty());
            case 3 -> Character.isLetterOrDigit(cp) || cp == '_' || cp == '-';
            default -> cp >= 32 && cp != 127;
        };
        if (ok && v.length() < focus.max()) {
            focus.set().accept(v + new String(Character.toChars(cp)));
            if (focus == SEARCH) {
                scroll = 0;
            }
        }
        return true;
    }
}
