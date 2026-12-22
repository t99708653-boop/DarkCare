package dev.darkcare.mixin;

import dev.darkcare.util.DcItemState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemStateMixin implements DcItemState {
    @Unique
    private boolean darkcare$air;

    @Override
    public boolean darkcare$airborne() {
        return darkcare$air;
    }

    @Override
    public void darkcare$setAirborne(boolean value) {
        darkcare$air = value;
    }
}
