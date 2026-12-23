package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.KeyPoller;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.List;

/** Эмоции и танцы. Видны вам (вид от третьего лица и в F5); другие игроки их не увидят. */
public final class Emotes extends DcModule {
    public final ModeSetting emote = add(new ModeSetting("emote", "Эмоция", List.of(EmoteAnims.NAMES), 0));
    public final NumberSetting duration = add(new NumberSetting("duration", "Длительность (сек)", 12, 3, 120, 1));
    public final BoolSetting stopOnMove = add(new BoolSetting("stop_move", "Прерывать при движении", true));
    public final BoolSetting thirdPerson = add(new BoolSetting("third_person", "Переключать на вид сзади", true));

    private static boolean active;
    private static long startNs;
    private static int index;
    private static long untilNs;
    private static CameraType prevCamera;

    public Emotes() {
        super("emotes", "Эмоции", "Танцы и эмоции: выберите в настройках или кнопкой «Выбрать эмоцию»", Category.EFFECTS, true);
    }

    @Override
    public boolean togglesOnKey() {
        return false;
    }

    @Override
    public String actionLabel() {
        return "Выбрать эмоцию";
    }

    @Override
    public void action() {
        Minecraft.getInstance().setScreen(new EmoteScreen());
    }

    public static boolean playingFor(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        return active && mc.player != null && mc.player.getId() == entityId;
    }

    public static int index() {
        return index;
    }

    public static double time() {
        return (System.nanoTime() - startNs) / 1e9;
    }

    public static void play(int idx) {
        Emotes m = Modules.EMOTES;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || mc.player == null) {
            return;
        }
        m.emote.set(idx);
        index = idx;
        startNs = System.nanoTime();
        untilNs = startNs + (long) (m.duration.get() * 1e9);
        active = true;
        if (m.thirdPerson.get()) {
            prevCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static void stop() {
        if (!active) {
            return;
        }
        active = false;
        Minecraft mc = Minecraft.getInstance();
        if (prevCamera != null && mc.options != null) {
            mc.options.setCameraType(prevCamera);
        }
        prevCamera = null;
    }

    /** Для команды /dc emote: ищет эмоцию по началу названия. */
    public static boolean playByName(String name) {
        String n = name.toLowerCase();
        for (int i = 0; i < EmoteAnims.NAMES.length; i++) {
            if (EmoteAnims.NAMES[i].toLowerCase().startsWith(n)) {
                play(i);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) {
            stop();
            return;
        }
        if (key() >= 0 && mc.screen == null && KeyPoller.edge(key())) {
            if (active) {
                stop();
            } else {
                play(emote.index());
            }
        }
        if (!active) {
            return;
        }
        boolean move = mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown()
                || mc.options.keyRight.isDown() || mc.options.keyJump.isDown();
        if (System.nanoTime() > untilNs || (stopOnMove.get() && move)) {
            stop();
        }
    }

    @Override
    public void onDisable() {
        stop();
    }
}
