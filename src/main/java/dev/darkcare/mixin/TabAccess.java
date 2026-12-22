package dev.darkcare.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

/** Доступ к списку игроков и заголовкам Tab для собственной отрисовки. */
@Mixin(PlayerTabOverlay.class)
public interface TabAccess {
    @Invoker("getPlayerInfos")
    List<PlayerInfo> darkcare$infos();

    @Accessor("header")
    Component darkcare$header();

    @Accessor("footer")
    Component darkcare$footer();
}
