package dev.darkcare.gui;

import dev.darkcare.account.AccountManager;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ClickGUI DarkCare.
 * ЛКМ по модулю - включить/выключить, ПКМ - развернуть настройки. Заголовок панели:
 * ЛКМ-перетаскивание, ПКМ - свернуть. Колесо мыши прокручивает панель под курсором.
 * Закрытие: Esc или повторное нажатие клавиши 0.
 */
public final class ClickGuiScreen extends Screen {
    private static final int PW = 138;
    private static final int HEADER = 16;
    private static final int ROW = 13;
    private static final int GAP = 8;

    private static final int COL_BG = 0xE6101018;
    private static final int COL_HEADER = 0xF01A1A2E;
    private static final int COL_ACCENT = 0xFF8B5CF6;
    private static final int COL_ROW = 0xC0181824;
    private static final int COL_ROW_HOVER = 0xC8262640;
    private static final int COL_ROW_ON = 0xC83A2A66;
    private static final int COL_SUB = 0xC00E0E16;
    private static final int COL_SUB_HOVER = 0xC81A1A2A;
    private static final int COL_TEXT = 0xFFE6E6F0;
    private static final int COL_DIM = 0xFF9A9AB0;
    private static final int COL_GOOD = 0xFF7CE0A0;
    private static final int COL_BAD = 0xFFE07C7C;

    private static final Map<String, PanelState> STATES = new HashMap<>();
    private static final Set<DcModule> EXPANDED = new HashSet<>();

    private static final class PanelState {
        int x;
        int y;
        boolean collapsed;
        int scroll;
    }

    private interface RowDraw {
        void draw(GuiGraphics g, int x, int y, int w, boolean hover);
    }

    private static final class Row {
        final int h;
        final RowDraw draw;
        Runnable left;
        Runnable right;
        NumberSetting slider;
        String tip;

        Row(int h, RowDraw draw) {
            this.h = h;
            this.draw = draw;
        }
    }

    private record Rect(int x1, int y1, int x2, int y2) {
        boolean contains(double mx, double my) {
            return mx >= x1 && mx < x2 && my >= y1 && my < y2;
        }
    }

    private record Hit(Rect rect, Row row) {
    }

    private record PanelArea(Rect header, Rect body, PanelState state) {
    }

    private final List<Hit> hits = new ArrayList<>();
    private final List<PanelArea> areas = new ArrayList<>();

    private PanelState draggingPanel;
    private int dragDx;
    private int dragDy;
    private Hit sliderHit;

    private boolean inputFocused;
    private final StringBuilder input = new StringBuilder();
    private String status = "";
    private boolean statusGood = true;
    private String hoverTip;

    public ClickGuiScreen() {
        super(Component.literal("DarkCare"));
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private static String fit(String s, int maxW) {
        Font f = font();
        if (f.width(s) <= maxW) {
            return s;
        }
        return f.plainSubstrByWidth(s, Math.max(1, maxW - f.width(".."))) + "..";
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

    // ------------------------------------------------------------------ отрисовка

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x70000000);
        hits.clear();
        areas.clear();
        hoverTip = null;

        int index = 0;
        for (Category c : Category.values()) {
            drawPanel(g, mouseX, mouseY, c.title, c.name(), index++, moduleRows(c));
        }
        drawPanel(g, mouseX, mouseY, "Аккаунты", "ACCOUNTS", index, accountRows());

        Font f = font();
        String hint = hoverTip != null ? hoverTip
                : "ЛКМ - вкл/выкл   ПКМ - настройки   Колесо - прокрутка   0 / Esc - закрыть";
        int tw = f.width(hint);
        int tx = (this.width - tw) / 2;
        int ty = this.height - 16;
        g.fill(tx - 6, ty - 3, tx + tw + 6, ty + 11, 0xC0101018);
        g.drawString(f, hint, tx, ty, hoverTip != null ? COL_TEXT : COL_DIM);
    }

    private void drawPanel(GuiGraphics g, int mx, int my, String title, String key, int index, List<Row> rows) {
        int perRow = Math.max(1, (this.width - 10) / (PW + GAP));
        PanelState st = STATES.computeIfAbsent(key, k -> {
            PanelState s = new PanelState();
            s.x = 10 + (index % perRow) * (PW + GAP);
            s.y = 10 + (index / perRow) * 40;
            return s;
        });
        st.x = Math.max(0, Math.min(this.width - PW, st.x));
        st.y = Math.max(0, Math.min(this.height - HEADER, st.y));

        Font f = font();
        Rect header = new Rect(st.x, st.y, st.x + PW, st.y + HEADER);
        g.fill(header.x1(), header.y1(), header.x2(), header.y2(), COL_HEADER);
        g.fill(header.x1(), header.y2() - 1, header.x2(), header.y2(), COL_ACCENT);
        g.drawString(f, title, st.x + 6, st.y + 4, COL_TEXT);
        g.drawString(f, st.collapsed ? "+" : "-", st.x + PW - 10, st.y + 4, COL_DIM);

        int top = st.y + HEADER;
        if (st.collapsed) {
            areas.add(new PanelArea(header, new Rect(st.x, top, st.x + PW, top), st));
            return;
        }

        int total = 0;
        for (Row r : rows) {
            total += r.h;
        }
        int maxH = Math.max(40, this.height - top - 24);
        int visible = Math.min(total, maxH);
        st.scroll = Math.max(0, Math.min(Math.max(0, total - visible), st.scroll));

        Rect body = new Rect(st.x, top, st.x + PW, top + visible);
        areas.add(new PanelArea(header, body, st));
        g.fill(body.x1(), body.y1(), body.x2(), body.y2(), COL_BG);

        g.enableScissor(body.x1(), body.y1(), body.x2(), body.y2());
        int yy = top - st.scroll;
        for (Row r : rows) {
            int y1 = yy;
            int y2 = yy + r.h;
            if (y2 > body.y1() && y1 < body.y2()) {
                Rect visibleRect = new Rect(st.x, Math.max(y1, body.y1()), st.x + PW, Math.min(y2, body.y2()));
                boolean hover = visibleRect.contains(mx, my);
                r.draw.draw(g, st.x, y1, PW, hover);
                hits.add(new Hit(visibleRect, r));
                if (hover && r.tip != null) {
                    hoverTip = r.tip;
                }
            }
            yy = y2;
        }
        g.disableScissor();

        if (total > visible) {
            int barH = Math.max(12, visible * visible / total);
            int barY = body.y1() + (int) ((double) st.scroll / (total - visible) * (visible - barH));
            g.fill(body.x2() - 2, barY, body.x2(), barY + barH, COL_ACCENT);
        }
    }

    // ------------------------------------------------------------------ строки модулей

    private List<Row> moduleRows(Category category) {
        List<Row> rows = new ArrayList<>();
        for (DcModule m : ModuleManager.byCategory(category)) {
            boolean hasSettings = !m.settings().isEmpty();
            Row row = new Row(ROW, (g, x, y, w, hover) -> {
                boolean on = m.isEnabled();
                g.fill(x, y, x + w, y + ROW, on ? COL_ROW_ON : hover ? COL_ROW_HOVER : COL_ROW);
                g.fill(x, y, x + 2, y + ROW, on ? COL_ACCENT : 0xFF2A2A40);
                g.drawString(font(), fit(m.name, w - 24), x + 7, y + 3, on ? 0xFFFFFFFF : COL_TEXT);
                if (hasSettings) {
                    g.drawString(font(), EXPANDED.contains(m) ? "v" : ">", x + w - 11, y + 3, COL_DIM);
                }
            });
            row.left = m::toggle;
            row.right = () -> {
                if (hasSettings && !EXPANDED.remove(m)) {
                    EXPANDED.add(m);
                }
            };
            row.tip = m.description + (hasSettings ? "  (ПКМ - настройки)" : "");
            rows.add(row);

            if (hasSettings && EXPANDED.contains(m)) {
                for (Setting s : m.settings()) {
                    rows.add(settingRow(s));
                }
            }
        }
        return rows;
    }

    private Row settingRow(Setting s) {
        if (s instanceof BoolSetting b) {
            Row r = new Row(ROW, (g, x, y, w, hover) -> {
                g.fill(x, y, x + w, y + ROW, hover ? COL_SUB_HOVER : COL_SUB);
                g.drawString(font(), fit(b.name, w - 34), x + 9, y + 3, COL_TEXT);
                g.drawString(font(), b.get() ? "ВКЛ" : "ВЫКЛ", x + w - 26, y + 3, b.get() ? COL_GOOD : COL_BAD);
            });
            r.left = b::toggle;
            return r;
        }
        if (s instanceof ModeSetting mo) {
            Row r = new Row(ROW, (g, x, y, w, hover) -> {
                g.fill(x, y, x + w, y + ROW, hover ? COL_SUB_HOVER : COL_SUB);
                String value = mo.get();
                int vw = font().width(value);
                g.drawString(font(), fit(mo.name, w - vw - 20), x + 9, y + 3, COL_TEXT);
                g.drawString(font(), value, x + w - vw - 6, y + 3, 0xFFB794F6);
            });
            r.left = mo::next;
            r.right = mo::prev;
            r.tip = "ЛКМ - следующий вариант, ПКМ - предыдущий";
            return r;
        }
        NumberSetting n = (NumberSetting) s;
        Row r = new Row(ROW, (g, x, y, w, hover) -> {
            g.fill(x, y, x + w, y + ROW, hover ? COL_SUB_HOVER : COL_SUB);
            int filled = (int) Math.round((w - 8) * n.fraction());
            g.fill(x + 4, y + ROW - 3, x + w - 4, y + ROW - 1, 0xFF2A2A40);
            g.fill(x + 4, y + ROW - 3, x + 4 + filled, y + ROW - 1, COL_ACCENT);
            String value = n.display();
            int vw = font().width(value);
            g.drawString(font(), fit(n.name, w - vw - 20), x + 9, y + 2, COL_TEXT);
            g.drawString(font(), value, x + w - vw - 6, y + 2, 0xFFB794F6);
        });
        r.slider = n;
        r.tip = "Потяните ползунок мышью";
        return r;
    }

    // ------------------------------------------------------------------ аккаунты

    private List<Row> accountRows() {
        List<Row> rows = new ArrayList<>();

        Row current = new Row(ROW, (g, x, y, w, hover) -> {
            g.fill(x, y, x + w, y + ROW, COL_ROW);
            g.drawString(font(), fit("Сейчас: " + AccountManager.current(), w - 12), x + 7, y + 3, COL_GOOD);
        });
        current.tip = "Новый аккаунт применяется при следующем подключении к серверу";
        rows.add(current);

        Row orig = new Row(ROW, (g, x, y, w, hover) -> {
            g.fill(x, y, x + w, y + ROW, hover ? COL_ROW_HOVER : COL_ROW);
            g.drawString(font(), fit("Исходный: " + AccountManager.originalName(), w - 12), x + 7, y + 3, COL_DIM);
        });
        orig.left = () -> setStatus(AccountManager.restoreOriginal(), "Исходный аккаунт восстановлен");
        orig.tip = "ЛКМ - вернуть аккаунт, с которым запущена игра";
        rows.add(orig);

        for (String name : new ArrayList<>(AccountManager.accounts())) {
            Row r = new Row(ROW, (g, x, y, w, hover) -> {
                boolean active = name.equals(AccountManager.current());
                g.fill(x, y, x + w, y + ROW, active ? COL_ROW_ON : hover ? COL_SUB_HOVER : COL_SUB);
                g.drawString(font(), fit(name, w - 14), x + 9, y + 3, active ? 0xFFFFFFFF : COL_TEXT);
            });
            r.left = () -> setStatus(AccountManager.switchTo(name), "Аккаунт: " + name);
            r.right = () -> AccountManager.remove(name);
            r.tip = "ЛКМ - войти под этим ником, ПКМ - удалить из списка";
            rows.add(r);
        }

        Row field = new Row(ROW + 2, (g, x, y, w, hover) -> {
            g.fill(x, y, x + w, y + ROW + 2, COL_SUB);
            g.fill(x + 4, y + 1, x + w - 4, y + ROW + 1, inputFocused ? 0xFF2A2A44 : 0xFF1C1C2C);
            boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
            String text = input.length() == 0 && !inputFocused ? "новый ник..." : input + (inputFocused && blink ? "_" : "");
            g.drawString(font(), text, x + 7, y + 4, input.length() == 0 && !inputFocused ? COL_DIM : COL_TEXT);
        });
        field.left = () -> inputFocused = true;
        field.tip = "Введите ник (3-16 символов) и нажмите Enter";
        rows.add(field);

        Row add = new Row(ROW, (g, x, y, w, hover) -> {
            g.fill(x, y, x + w, y + ROW, hover ? COL_ROW_HOVER : COL_ROW);
            g.drawString(font(), "+ Добавить и войти", x + 7, y + 3, 0xFFB794F6);
        });
        add.left = this::addAccount;
        rows.add(add);

        if (!status.isEmpty()) {
            Row st = new Row(ROW, (g, x, y, w, hover) -> {
                g.fill(x, y, x + w, y + ROW, COL_BG);
                g.drawString(font(), fit(status, w - 10), x + 6, y + 3, statusGood ? COL_GOOD : COL_BAD);
            });
            rows.add(st);
        }
        return rows;
    }

    private void addAccount() {
        String name = input.toString().trim();
        setStatus(AccountManager.addAndSwitch(name), "Вход под ником " + name);
        if (statusGood) {
            input.setLength(0);
            inputFocused = false;
        }
    }

    private void setStatus(String error, String okMessage) {
        if (error == null) {
            status = okMessage;
            statusGood = true;
        } else {
            status = error;
            statusGood = false;
        }
    }

    // ------------------------------------------------------------------ ввод

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();

        for (PanelArea a : areas) {
            if (a.header().contains(mx, my)) {
                if (button == 0) {
                    draggingPanel = a.state();
                    dragDx = (int) mx - a.state().x;
                    dragDy = (int) my - a.state().y;
                } else if (button == 1) {
                    a.state().collapsed = !a.state().collapsed;
                }
                return true;
            }
        }

        inputFocused = false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.rect().contains(mx, my)) {
                continue;
            }
            Row r = h.row();
            if (r.slider != null && button == 0) {
                sliderHit = h;
                updateSlider(h, mx);
                return true;
            }
            Runnable action = button == 0 ? r.left : button == 1 ? r.right : null;
            if (action != null) {
                action.run();
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingPanel = null;
        sliderHit = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingPanel != null) {
            draggingPanel.x = (int) event.x() - dragDx;
            draggingPanel.y = (int) event.y() - dragDy;
            return true;
        }
        if (sliderHit != null) {
            updateSlider(sliderHit, event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    private void updateSlider(Hit h, double mx) {
        NumberSetting s = h.row().slider;
        double f = (mx - h.rect().x1()) / (double) (h.rect().x2() - h.rect().x1());
        f = Math.max(0.0, Math.min(1.0, f));
        s.set(s.min + f * (s.max - s.min));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        for (PanelArea a : areas) {
            if (a.body().contains(mx, my) || a.header().contains(mx, my)) {
                a.state().scroll -= (int) Math.signum(scrollY) * 14;
                return true;
            }
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (inputFocused) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                inputFocused = false;
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                addAccount();
            } else if (key == GLFW.GLFW_KEY_BACKSPACE && input.length() > 0) {
                input.setLength(input.length() - 1);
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
        if (!inputFocused) {
            return super.charTyped(event);
        }
        int cp = event.codepoint();
        if (cp < 128 && (Character.isLetterOrDigit(cp) || cp == '_') && input.length() < 16) {
            input.append((char) cp);
        }
        return true;
    }
}
