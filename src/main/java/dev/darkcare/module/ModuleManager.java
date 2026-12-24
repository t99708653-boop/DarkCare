package dev.darkcare.module;

import dev.darkcare.DarkCare;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.macro.MacroManager;
import dev.darkcare.module.impl.*;
import dev.darkcare.module.impl.ArmorHud;
import dev.darkcare.module.impl.CritEffects;
import dev.darkcare.module.impl.FovChanger;
import dev.darkcare.module.impl.FpsBoost;
import dev.darkcare.module.impl.GroundItems;
import dev.darkcare.module.impl.GuiTheme;
import dev.darkcare.module.impl.InfoHud;
import dev.darkcare.module.impl.KillEffects;
import dev.darkcare.module.impl.ModuleList;
import dev.darkcare.module.impl.NoHurtCam;
import dev.darkcare.module.impl.PotionsHud;
import dev.darkcare.module.impl.Watermark;
import dev.darkcare.module.impl.Zoom;
import dev.darkcare.util.KeyPoller;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<DcModule> MODULES = new ArrayList<>();

    private ModuleManager() {
    }

    public static void init() {
        Modules.FPS_BOOST = reg(new FpsBoost());
        Modules.KILL_EFFECTS = reg(new KillEffects());
        Modules.CRIT_EFFECTS = reg(new CritEffects());
        Modules.GROUND_ITEMS = reg(new GroundItems());
        Modules.FOV = reg(new FovChanger());
        Modules.ZOOM = reg(new Zoom());
        Modules.NO_HURT_CAM = reg(new NoHurtCam());
        Modules.WATERMARK = reg(new Watermark());
        Modules.MODULE_LIST = reg(new ModuleList());
        Modules.INFO_HUD = reg(new InfoHud());
        Modules.ARMOR_HUD = reg(new ArmorHud());
        Modules.POTIONS_HUD = reg(new PotionsHud());
        Modules.WORLD = reg(new WorldMod());
        Modules.NAME_TAG = reg(new NameTag());
        Modules.BETTER_NEAR = reg(new BetterNear());
        Modules.WAYPOINTS = reg(new Waypoints());
        Modules.AUTO_TOOLS = reg(new AutoTools());
        Modules.AUTO_SPRINT = reg(new AutoSprint());
        Modules.HOTBAR = reg(new HotbarMod());
        Modules.SCOREBOARD = reg(new ScoreboardMod());
        Modules.TAB = reg(new TabMod());
        Modules.CHAT_ANIM = reg(new ChatAnim());
        Modules.CHAT_MOD = reg(new ChatMod());
        Modules.DYNAMIC_ISLAND = reg(new DynamicIsland());
        Modules.COSMETICS = reg(new Cosmetics());
        Modules.CLICK_PEARL = reg(new ClickPearl());
        Modules.ITEM_PHYSICS = reg(new ItemPhysics());
        Modules.NIGHT_VISION = reg(new NightVision());
        Modules.FRIENDS = reg(new Friends());
        Modules.FAST_BOW = reg(new FastBow());
        Modules.TRAILS = reg(new Trails());
        Modules.NICK_HIDE = reg(new NickHide());
        Modules.EVENTS = reg(new EventTracker());
        Modules.STRETCH = reg(new StretchScreen());
        Modules.FREECAM = reg(new FreeCam());
        Modules.FREELOOK = reg(new FreeLook());
        Modules.FRIEND_TRACKER = reg(new FriendTracker());
        Modules.AUTO_SHIFT = reg(new AutoShift());
        Modules.AUTO_POTION = reg(new AutoPotion());
        Modules.STAFF_WATCH = reg(new StaffWatch());
        Modules.RECIPE_HELPER = reg(new RecipeHelper());
        Modules.FX_SETTINGS = reg(new FxSettings());
        Modules.AUTO_EAT = reg(new AutoEat());
        Modules.HAND_ANIM = reg(new HandAnim());
        Modules.AMBIENT_FX = reg(new AmbientFx());
        Modules.AUTO_FARM = reg(new AutoFarm());
        Modules.AUTO_FISH = reg(new AutoFish());
        Modules.SHULKER_PEEK = reg(new ShulkerPeek());
        Modules.CHEST_FINDER = reg(new ChestFinder());
        Modules.SPAWNER_FINDER = reg(new SpawnerFinder());
        Modules.HITBOXES = reg(new HitBoxes());
        Modules.EMOTES = reg(new Emotes());
        Modules.KEYSTROKES = reg(new Keystrokes());
        Modules.AUTO_CLICKER = reg(new AutoClicker());
        Modules.TRAJECTORY = reg(new Trajectory());
        Modules.SWORD_STYLE = reg(new SwordStyle());
        Modules.THEME = reg(new GuiTheme());
    }

    private static <T extends DcModule> T reg(T module) {
        MODULES.add(module);
        return module;
    }

    public static List<DcModule> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<DcModule> byCategory(Category category) {
        List<DcModule> out = new ArrayList<>();
        for (DcModule m : MODULES) {
            if (m.category == category) {
                out.add(m);
            }
        }
        return out;
    }

    public static void tick(Minecraft mc) {
        ConfigManager.tick();
        if (mc.player == null || mc.level == null) {
            return;
        }
        try {
            FovController.tick(mc);
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Ошибка FovController", t);
        }

        // Клавиши модулей и макросы работают только когда нет открытого экрана (меню, чат, инвентарь).
        dev.darkcare.util.Diag.tick();
        dev.darkcare.util.Perf.tickDone();
        KeyPoller.beginTick();
        boolean canAct = mc.screen == null;
        for (DcModule m : MODULES) {
            if (m.key() >= 0 && m.togglesOnKey() && KeyPoller.edge(m.key()) && canAct) {
                m.toggle();
                dev.darkcare.module.impl.DynamicIsland.notice(m.name + (m.isEnabled() ? ": включено" : ": выключено"),
                        m.isEnabled() ? 0xFF69DB7C : 0xFFFF8787);
            }
        }
        try {
            MacroManager.tick(mc);
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Ошибка макросов", t);
        }

        for (DcModule m : MODULES) {
            if (!m.isEnabled()) {
                continue;
            }
            if (m.category == Category.HIDDEN && !Secret.unlocked) {
                continue;
            }
            long t0 = System.nanoTime();
            try {
                m.onTick(mc);
                dev.darkcare.util.Perf.tick(m.id, System.nanoTime() - t0);
            } catch (Throwable t) {
                fail(m, t);
            }
        }
    }

    public static void fail(DcModule m, Throwable t) {
        DarkCare.LOGGER.error("Модуль {} выключен из-за ошибки", m.id, t);
        m.loadEnabled(false);
        ConfigManager.markDirty();
    }
}
