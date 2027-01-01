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
import net.fabricmc.loader.api.FabricLoader;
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
        dev.darkcare.module.impl.KillEffects.hook();
        HudWrappers.register();

        // Встроенные ресурспаки с 3D-мечами: катаны включены сразу, остальные выбираются в «Ресурспаки»
        FabricLoader.getInstance().getModContainer("darkcare").ifPresent(c -> {
            String[][] packs = {{"katana", "DarkCare: Катаны"}, {"neon", "DarkCare: Неоновые клинки"}, {"rapier", "DarkCare: Рапиры"}};
            for (String[] pk : packs) {
                net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("darkcare", "darkcare_" + pk[0]), c,
                        Component.literal(pk[1]),
                        pk[0].equals("katana") ? net.fabricmc.fabric.api.resource.ResourcePackActivationType.DEFAULT_ENABLED
                                : net.fabricmc.fabric.api.resource.ResourcePackActivationType.NORMAL);
            }
        });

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
            UpdateCheck.tick(mc);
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
                // рисуем и ловим клик сами: виджет в чате мог перехватывать Enter, стрелки и Tab
                int bx = width - 88;
                int by = height - 32;
                net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((scr, g, mx, my, dt) -> {
                    boolean hover = mx >= bx && mx < bx + 84 && my >= by && my < by + 14;
                    dev.darkcare.util.Draw.rrect(g, bx, by, 84, 14, 4, hover ? 0xFF8B5CF6 : 0xE022222C);
                    g.drawString(client.font, dev.darkcare.util.UiFont.c("DarkCare: HUD"), bx + 6, by + 3, 0xFFFFFFFF);
                });
                net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((scr, click) -> {
                    if (click.button() == 0 && click.x() >= bx && click.x() < bx + 84 && click.y() >= by && click.y() < by + 14) {
                        client.setScreen(new HudEditorScreen(null));
                        return false;
                    }
                    return true;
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
