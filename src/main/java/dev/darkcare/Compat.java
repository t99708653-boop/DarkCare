package dev.darkcare;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.function.BiConsumer;

/**
 * ВСЕ вызовы, которые менялись между версиями Minecraft/Fabric API, собраны здесь.
 * Если после обновления версии проект не собирается - сначала смотрите этот файл.
 */
public final class Compat {
    private static KeyMapping.Category category;

    private Compat() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(DarkCare.MOD_ID, path);
    }

    /** Регистрирует клавишу управления в категории DarkCare. */
    public static KeyMapping registerKey(String translationKey, int glfwKey) {
        if (category == null) {
            category = KeyMapping.Category.register(id("main"));
        }
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping(translationKey, InputConstants.Type.KEYSYM, glfwKey, category));
    }

    /** Регистрирует единый HUD-элемент мода (рисуется под чатом). */
    public static void registerHud(BiConsumer<GuiGraphics, DeltaTracker> renderer) {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"),
                (graphics, deltaTracker) -> renderer.accept(graphics, deltaTracker));
    }

    public static float partialTick(DeltaTracker deltaTracker) {
        return deltaTracker.getGameTimeDeltaPartialTick(false);
    }

    /** Пинг игрока в мс или -1, если недоступен (одиночная игра). */
    public static int ping(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) {
            return -1;
        }
        var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? -1 : info.getLatency();
    }

    /** Клиентское предсказание критического удара (те же условия, что в ванильной атаке). */
    public static boolean isCrit(Player player, Entity target) {
        return player.getAttackStrengthScale(0.5F) > 0.9F
                && player.fallDistance > 0
                && !player.onGround()
                && !player.onClimbable()
                && !player.isInWater()
                && !player.hasEffect(MobEffects.BLINDNESS)
                && !player.isPassenger()
                && target instanceof LivingEntity
                && !player.isSprinting();
    }

    /** Зажата ли клавиша прямо сейчас (по коду GLFW). */
    public static boolean keyDown(int key) {
        Minecraft mc = Minecraft.getInstance();
        if (key >= 1000) {
            return switch (key - 1000) {
                case 0 -> mc.mouseHandler.isLeftPressed();
                case 1 -> mc.mouseHandler.isRightPressed();
                case 2 -> mc.mouseHandler.isMiddlePressed();
                default -> false;
            };
        }
        return InputConstants.isKeyDown(mc.getWindow(), key);
    }

    /** Отправляет сообщение в чат или команду (если начинается с "/"). */
    public static void sendChat(Minecraft mc, String text) {
        if (mc.player == null || mc.player.connection == null) {
            return;
        }
        if (text.startsWith("/")) {
            mc.player.connection.sendCommand(text.substring(1));
        } else {
            mc.player.connection.sendChat(text);
        }
    }

    /** Есть ли текущий сервер (мультиплеер), к которому можно переподключиться. */
    public static boolean hasServer(Minecraft mc) {
        return mc.getCurrentServer() != null && !mc.isLocalServer();
    }

    /** Выходит с текущего сервера и сразу заходит на него снова (уже под новым ником). */
    public static void reconnect(Minecraft mc) {
        ServerData data = mc.getCurrentServer();
        if (data == null) {
            return;
        }
        ServerAddress address = ServerAddress.parseString(data.ip);
        mc.disconnect(new TitleScreen(), false);
        ConnectScreen.startConnecting(new TitleScreen(), mc, address, data, false, null);
    }

    public interface HudWrap {
        void render(GuiGraphics graphics, DeltaTracker deltaTracker, HudElement previous);
    }

    /** Оборачивает стандартный элемент HUD (хотбар, чат, скорборд, таб). */
    public static void wrapHud(Identifier element, HudWrap wrap) {
        HudElementRegistry.replaceElement(element, prev -> (g, dt) -> wrap.render(g, dt, prev));
    }

    // ---- 2D-трансформации GUI (в версиях до 1.21.6 это PoseStack, дальше Matrix3x2fStack)

    public static void pushPose(GuiGraphics g) {
        g.pose().pushMatrix();
    }

    public static void popPose(GuiGraphics g) {
        g.pose().popMatrix();
    }

    public static void translate(GuiGraphics g, float x, float y) {
        g.pose().translate(x, y);
    }

    public static void scale(GuiGraphics g, float x, float y) {
        g.pose().scale(x, y);
    }

    public static void rotate(GuiGraphics g, float radians) {
        g.pose().rotate(radians);
    }

    /** Ник игрока из записи списка игроков. */
    public static String profileName(PlayerInfo info) {
        return info.getProfile().name();
    }

    // ---- частицы: тип ParticleStatus лежит в разных пакетах, поэтому работаем с ним через Object

    public static Object getParticles(net.minecraft.client.Options o) {
        return o.particles().get();
    }

    @SuppressWarnings("unchecked")
    public static void setParticles(net.minecraft.client.Options o, Object status) {
        ((net.minecraft.client.OptionInstance<Object>) (Object) o.particles()).set(status);
    }

    /** 0 - уменьшенные, 1 - минимальные. */
    public static Object particleLevel(int level) {
        return level == 0 ? net.minecraft.server.level.ParticleStatus.DECREASED : net.minecraft.server.level.ParticleStatus.MINIMAL;
    }
}
