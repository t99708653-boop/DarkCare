package dev.darkcare;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.impl.Friends;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.List;

/** Команды чата: /dc friend add|remove|list. */
public final class DcCommands {
    private DcCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("dc")
                        .then(ClientCommandManager.literal("debug").executes(c -> {
                            say("Косметика: слоёв " + dev.darkcare.cosmetic.CosmeticLayer.created
                                    + ", вызовов " + dev.darkcare.cosmetic.CosmeticLayer.submitted
                                    + ", нарисовано наборов " + dev.darkcare.cosmetic.CosmeticLayer.drawn
                                    + ", ошибка: " + dev.darkcare.cosmetic.CosmeticLayer.lastError);
                            say(dev.darkcare.util.Diag.report());
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("update").executes(c -> {
                            UpdateCheck.download();
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("perf").executes(c -> {
                            say(dev.darkcare.util.Perf.report());
                            dev.darkcare.util.Perf.reset();
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("emote")
                                .then(ClientCommandManager.argument("name", StringArgumentType.greedyString()).executes(c -> {
                                    String n = StringArgumentType.getString(c, "name");
                                    if (n.equalsIgnoreCase("stop")) {
                                        dev.darkcare.module.impl.Emotes.stop();
                                    } else if (!dev.darkcare.module.impl.Emotes.playByName(n)) {
                                        say("Нет такой эмоции: " + String.join(", ", dev.darkcare.module.impl.EmoteAnims.NAMES));
                                    }
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("friendmark")
                                .then(ClientCommandManager.literal("yes").executes(c -> {
                                    say(dev.darkcare.module.impl.FriendTracker.answer(null, true));
                                    return 1;
                                }).then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                                    say(dev.darkcare.module.impl.FriendTracker.answer(StringArgumentType.getString(c, "name"), true));
                                    return 1;
                                })))
                                .then(ClientCommandManager.literal("no").executes(c -> {
                                    say(dev.darkcare.module.impl.FriendTracker.answer(null, false));
                                    return 1;
                                }).then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                                    say(dev.darkcare.module.impl.FriendTracker.answer(StringArgumentType.getString(c, "name"), false));
                                    return 1;
                                }))))
                        .then(ClientCommandManager.literal("friend")
                                .then(ClientCommandManager.literal("add")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                                .executes(c -> add(c))))
                                .then(ClientCommandManager.literal("remove")
                                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                                .executes(c -> remove(c))))
                                .then(ClientCommandManager.literal("list").executes(c -> list())))));
    }

    private static int add(CommandContext<FabricClientCommandSource> c) {
        String n = StringArgumentType.getString(c, "name");
        say(FriendManager.add(n) ? n + " добавлен в друзья" : n + " уже в друзьях");
        return 1;
    }

    private static int remove(CommandContext<FabricClientCommandSource> c) {
        String n = StringArgumentType.getString(c, "name");
        say(FriendManager.remove(n) ? n + " удалён из друзей" : n + " не найден");
        return 1;
    }

    private static int list() {
        List<String> all = FriendManager.all();
        say(all.isEmpty() ? "Друзей нет" : "Друзья: " + String.join(", ", all));
        return 1;
    }

    /** Короткое уведомление в Dynamic Island и полное сообщение в чат. */
    static void notify(String island, String chat) {
        Friends.say(chat);
        dev.darkcare.module.impl.DynamicIsland.notice(island, 0xFFC084FC);
    }

    /** Сообщение в чат и уведомление в Dynamic Island (команды и бинды). */
    private static void say(String text) {
        Friends.say(text);
        String t = text.length() > 40 ? text.substring(0, 40) + "…" : text;
        dev.darkcare.module.impl.DynamicIsland.notice(t, 0xFFC084FC);
    }
}
