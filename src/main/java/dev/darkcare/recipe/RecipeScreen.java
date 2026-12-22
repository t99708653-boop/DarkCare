package dev.darkcare.recipe;

import dev.darkcare.module.impl.GuiTheme;
import dev.darkcare.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Окно подсказки: как получить предмет (крафт, печь, камнерез, кузнечный стол, зельеварка). */
public final class RecipeScreen extends Screen {
    private final Screen parent;
    private final ItemStack target;
    private final List<RecipeIndex.Recipe> recipes;
    private final List<Brewing.Step> brew;
    private int page;

    private record Hit(int x, int y, Item item) {
    }

    private final List<Hit> hits = new ArrayList<>();

    public RecipeScreen(Screen parent, ItemStack target) {
        super(Component.literal("Рецепт"));
        this.parent = parent;
        this.target = target.copyWithCount(1);
        this.recipes = RecipeIndex.forItem(target.getItem());
        this.brew = Brewing.path(target);
    }

    private int pages() {
        return recipes.size() + (brew != null ? 1 : 0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private static ItemStack pick(List<Item> opts) {
        if (opts.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int i = (int) ((System.currentTimeMillis() / 900L) % opts.size());
        return new ItemStack(opts.get(i));
    }

    private void slot(GuiGraphics g, int x, int y, ItemStack st, int mx, int my) {
        Draw.rrect(g, x - 1, y - 1, 18, 18, 3, 0xFF1C1C28);
        if (st.isEmpty()) {
            return;
        }
        g.renderItem(st, x, y);
        if (st.getCount() > 1) {
            g.renderItemDecorations(this.font, st, x, y);
        }
        hits.add(new Hit(x, y, st.getItem()));
    }

    private void label(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, dev.darkcare.util.UiFont.c(s), x, y, color);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, 0x90000000);
        hits.clear();
        int w = 200;
        int h = 130;
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        int accent = GuiTheme.accent();
        Draw.rrect(g, x - 1, y - 1, w + 2, h + 2, 9, (accent & 0xFFFFFF) | 0x80000000);
        Draw.rrect(g, x, y, w, h, 8, 0xFF12121A);
        g.renderItem(target, x + 8, y + 7);
        label(g, this.font.plainSubstrByWidth(target.getHoverName().getString(), w - 90), x + 28, y + 11, 0xFFFFFFFF);
        int n = pages();
        if (n == 0) {
            label(g, RecipeIndex.error != null ? "Рецепты недоступны: " + RecipeIndex.error : "Для этого предмета нет рецепта", x + 10, y + 50, 0xFFB0B0C0);
            label(g, "Esc - назад", x + 10, y + h - 14, 0xFF77778A);
            return;
        }
        page = Math.max(0, Math.min(n - 1, page));
        String pg = (page + 1) + "/" + n;
        label(g, "<", x + w - 52, y + 11, page > 0 ? accent : 0xFF55556A);
        label(g, pg, x + w - 40, y + 11, 0xFFB0B0C0);
        label(g, ">", x + w - 14, y + 11, page < n - 1 ? accent : 0xFF55556A);

        int cy = y + 32;
        if (page < recipes.size()) {
            RecipeIndex.Recipe r = recipes.get(page);
            String name = switch (r.kind()) {
                case "craft" -> "Верстак";
                case "smelt" -> "Печь";
                case "blast" -> "Плавильная печь";
                case "smoke" -> "Коптильня";
                case "campfire" -> "Костёр";
                case "stonecut" -> "Камнерез";
                default -> "Кузнечный стол";
            };
            label(g, name, x + 10, cy - 4, accent);
            if (r.kind().equals("craft")) {
                for (int i = 0; i < 9; i++) {
                    slot(g, x + 14 + (i % 3) * 20, cy + 10 + (i / 3) * 20, pick(r.slots().get(i)), mx, my);
                }
                label(g, "\u2192", x + 92, cy + 36, 0xFFFFFFFF);
                slot(g, x + 120, cy + 30, new ItemStack(r.result(), r.count()), mx, my);
            } else {
                int sx = x + 20;
                for (List<Item> o : r.slots()) {
                    slot(g, sx, cy + 30, pick(o), mx, my);
                    sx += 22;
                }
                label(g, "\u2192", x + 92, cy + 34, 0xFFFFFFFF);
                slot(g, x + 120, cy + 30, new ItemStack(r.result(), r.count()), mx, my);
                if (r.kind().equals("smelt") || r.kind().equals("blast") || r.kind().equals("smoke")) {
                    label(g, "Нужно топливо (уголь, дерево и т.п.)", x + 10, cy + 62, 0xFF8888A0);
                }
            }
        } else {
            label(g, "Зельеварка (с водой в бутылках)", x + 10, cy - 4, accent);
            if (brew.isEmpty()) {
                label(g, "Это уже обычная вода", x + 10, cy + 20, 0xFFB0B0C0);
            }
            int row = 0;
            for (Brewing.Step s : brew) {
                if (row >= 4) {
                    break;
                }
                int ry = cy + 8 + row * 22;
                label(g, "+", x + 12, ry + 4, 0xFFFFFFFF);
                slot(g, x + 24, ry, s.ingredient(), mx, my);
                label(g, "\u2192", x + 50, ry + 4, 0xFFFFFFFF);
                slot(g, x + 66, ry, s.result(), mx, my);
                label(g, this.font.plainSubstrByWidth(s.result().getHoverName().getString(), 100), x + 88, ry + 4, 0xFFB0B0C0);
                row++;
            }
            if (brew.size() > 4) {
                label(g, "... и ещё шагов: " + (brew.size() - 4), x + 10, cy + 8 + 4 * 22, 0xFF8888A0);
            }
        }
        label(g, "Нажми на предмет - его рецепт. Esc - назад", x + 10, y + h - 14, 0xFF77778A);
        for (Hit hit : hits) {
            if (mx >= hit.x && mx < hit.x + 16 && my >= hit.y && my < hit.y + 16) {
                Component nm = new ItemStack(hit.item).getHoverName();
                int tw = this.font.width(dev.darkcare.util.UiFont.c(nm));
                Draw.rrect(g, mx + 8, my - 16, tw + 8, 14, 4, 0xF0000000);
                g.drawString(this.font, dev.darkcare.util.UiFont.c(nm), mx + 12, my - 13, 0xFFFFFFFF);
                break;
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int w = 200;
        int h = 130;
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        if (my >= y + 6 && my < y + 24) {
            if (mx >= x + w - 56 && mx < x + w - 44 && page > 0) {
                page--;
                return true;
            }
            if (mx >= x + w - 18 && mx < x + w - 4 && page < pages() - 1) {
                page++;
                return true;
            }
        }
        for (Hit hit : hits) {
            if (mx >= hit.x && mx < hit.x + 16 && my >= hit.y && my < hit.y + 16) {
                Minecraft.getInstance().setScreen(new RecipeScreen(this, new ItemStack(hit.item)));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int k = event.key();
        if (k == 263 && page > 0) {
            page--;
            return true;
        }
        if (k == 262 && page < pages() - 1) {
            page++;
            return true;
        }
        return super.keyPressed(event);
    }
}
