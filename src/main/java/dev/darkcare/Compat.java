package dev.darkcare;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
}
