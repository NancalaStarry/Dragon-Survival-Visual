package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fallback for DragonBody.getRandom on vanilla servers or inside visual render scopes,
 * where the synced datapack DragonBody registry is empty.
 */
@Mixin(value = DragonBody.class, remap = false)
public abstract class MixinDragonBody {

    @Inject(method = "getRandom", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$fallbackGetRandom(
            HolderLookup.Provider provider,
            Holder<DragonSpecies> species,
            CallbackInfoReturnable<Holder<DragonBody>> cir) {
        if (VisualRenderContext.serverSupportsDragonSurvival()) {
            return;
        }
        if (species != null && species.value() != null && species.value().bodies().size() > 0) {
            cir.setReturnValue(species.value().bodies().get(0));
        } else {
            cir.setReturnValue(VisualDragonFactory.getBody("center"));
        }
    }
}
