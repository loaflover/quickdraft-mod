package io.github.loaflover.quickdraft.mixin;

import io.github.loaflover.quickdraft.Quickdraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Takes over just before drawing starts, so other mods' checks at the top of the method have already run. */
@Mixin(MapItem.class)
public abstract class MapItemMixin {
    @Inject(method = "update", cancellable = true, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;getHoldingPlayer(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData$HoldingPlayer;"))
    private void quickdraft$draw(Level level, Entity entity, MapItemSavedData map, CallbackInfo ci) {
        if (Quickdraft.draw(level, entity, map)) ci.cancel();
    }
}
