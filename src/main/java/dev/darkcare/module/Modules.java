package dev.darkcare.module;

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

/** Статические ссылки на модули (для миксинов и перекрёстных вызовов). */
public final class Modules {
    public static FpsBoost FPS_BOOST;
    public static KillEffects KILL_EFFECTS;
    public static CritEffects CRIT_EFFECTS;
    public static GroundItems GROUND_ITEMS;
    public static FovChanger FOV;
    public static Zoom ZOOM;
    public static NoHurtCam NO_HURT_CAM;
    public static Watermark WATERMARK;
    public static ModuleList MODULE_LIST;
    public static InfoHud INFO_HUD;
    public static ArmorHud ARMOR_HUD;
    public static PotionsHud POTIONS_HUD;
    public static GuiTheme THEME;
    public static WorldMod WORLD;
    public static NameTag NAME_TAG;
    public static BetterNear BETTER_NEAR;
    public static Waypoints WAYPOINTS;
    public static AutoTools AUTO_TOOLS;
    public static AutoSprint AUTO_SPRINT;
    public static HotbarMod HOTBAR;
    public static ScoreboardMod SCOREBOARD;
    public static TabMod TAB;
    public static ChatAnim CHAT_ANIM;
    public static ChatMod CHAT_MOD;
    public static DynamicIsland DYNAMIC_ISLAND;
    public static Cosmetics COSMETICS;
    public static ClickPearl CLICK_PEARL;
    public static ItemPhysics ITEM_PHYSICS;
    public static NightVision NIGHT_VISION;
    public static Friends FRIENDS;
    public static FastBow FAST_BOW;
    public static Trails TRAILS;
    public static NickHide NICK_HIDE;
    public static EventTracker EVENTS;
    public static StretchScreen STRETCH;
    public static FreeCam FREECAM;
    public static FreeLook FREELOOK;
    public static FriendTracker FRIEND_TRACKER;
    public static AutoShift AUTO_SHIFT;
    public static AutoPotion AUTO_POTION;
    public static StaffWatch STAFF_WATCH;
    public static RecipeHelper RECIPE_HELPER;
    public static FxSettings FX_SETTINGS;
    public static AutoEat AUTO_EAT;
    public static HandAnim HAND_ANIM;
    public static AmbientFx AMBIENT_FX;
    public static AutoFarm AUTO_FARM;
    public static AutoFish AUTO_FISH;
    public static ShulkerPeek SHULKER_PEEK;
    public static ChestFinder CHEST_FINDER;
    public static SpawnerFinder SPAWNER_FINDER;
    public static HitBoxes HITBOXES;
    public static Emotes EMOTES;
    public static Keystrokes KEYSTROKES;
    public static AutoClicker AUTO_CLICKER;
    public static Trajectory TRAJECTORY;
    public static SwordStyle SWORD_STYLE;

    private Modules() {
    }
}
