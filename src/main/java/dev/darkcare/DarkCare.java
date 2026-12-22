package dev.darkcare;

import dev.darkcare.account.AccountManager;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.badge.DcUsers;
import dev.darkcare.gui.ClickGuiScreen;
import dev.darkcare.gui.HudEditorScreen;
import dev.darkcare.hud.HudWrappers;
import dev.darkcare.waypoint.WaypointManager;
import dev.darkcare.module.FovController;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.module.Modules;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DarkCare implements ClientModInitializer {
    public static final String MOD_ID = "darkcare";
    public static final Logger LOGGER = LoggerFactory.getLogger("DarkCare");

    public static KeyMapping guiKey;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ConfigManager.load();
        AccountManager.init();
        WaypointManager.load();
        dev.darkcare.friend.FriendManager.load();
        dev.darkcare.module.impl.EventTracker.hook();
        DcCommands.register();
        dev.darkcare.cosmetic.CosmeticLayer.register();
        dev.darkcare.badge.DcUsers.hook();
        HudWrappers.register();

        // Клавиша 0 открывает ClickGUI (меняется в настройках управления).
        guiKey = Compat.registerKey("key.darkcare.gui", GLFW.GLFW_KEY_0);
        Modules.ZOOM.key = Compat.registerKey("key.darkcare.zoom", GLFW.GLFW_KEY_C);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (guiKey.consumeClick()) {
                if (mc.screen == null && mc.level != null) {
                    mc.setScreen(new ClickGuiScreen());
                }
            }
            DcUsers.tick();
            ModuleManager.tick(mc);
        });

        Compat.registerHud(Hud::render);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player) {
                if (dev.darkcare.module.impl.Friends.blocksAttack(entity)) {
                    return InteractionResult.FAIL;
                }
                dev.darkcare.module.impl.AutoSprint.onAttack();
                dev.darkcare.module.impl.AutoShift.onAttack(player);
                try {
                    Modules.KILL_EFFECTS.onAttack(entity);
                    Modules.CRIT_EFFECTS.onAttack(player, entity);
                } catch (Throwable t) {
                    LOGGER.error("Ошибка обработки атаки", t);
                }
            }
            return InteractionResult.PASS;
        });

        // Кнопка DarkCare в главном меню, меню паузы и списке серверов: там удобно сменить аккаунт.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen || screen instanceof PauseScreen
                    || screen instanceof JoinMultiplayerScreen) {
                Screens.getButtons(screen).add(
                        Button.builder(Component.literal("DarkCare"), b -> client.setScreen(new ClickGuiScreen()))
                                .bounds(4, 4, 70, 20)
                                .build());
            }
        });

        // Кнопка в чате (чуть выше строки ввода): редактор расположения HUD
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof ChatScreen) {
                Screens.getButtons(screen).add(new Button(width - 88, height - 32, 84, 14,
                        Component.literal("DarkCare: HUD"), b -> client.setScreen(new HudEditorScreen(null)),
                        Button.DEFAULT_NARRATION) {
                    // не берёт фокус: Enter, стрелки и Tab остаются у строки ввода чата
                    @Override
                    public void setFocused(boolean focused) {
                    }

                    @Override
                    public boolean isFocused() {
                        return false;
                    }

                    @Override
                    public net.minecraft.client.gui.ComponentPath nextFocusPath(
                            net.minecraft.client.gui.navigation.FocusNavigationEvent event) {
                        return null;
                    }

                    @Override
                    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
                        return false;
                    }
                });
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            FovController.restore(client);
            ConfigManager.save();
        });

        LOGGER.info("DarkCare загружен. Меню: клавиша 0.");
    }
}
