package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forces dragonsurvival DataMaps to be optional sync so connecting to non-DS servers does not kick the client.
 */
@Mixin(value = DataMapType.class, remap = false)
public abstract class MixinADMapTypeBuilder {

    @Inject(method = "mandatorySync", at = @At("HEAD"), cancellable = true, remap = false)
    private void overrideMandatorySync(CallbackInfoReturnable<Boolean> cir) {
        try {
            DataMapType<?, ?> self = (DataMapType<?, ?>) (Object) this;
            Identifier id = self.id();
            if (id != null && "dragonsurvival".equals(id.getNamespace())) {
                boolean shouldBypass;
                try {
                    shouldBypass = BridgeConfig.BYPASS_REGISTRY_CHECK.get();
                } catch (Exception configEx) {
                    shouldBypass = true;
                }
                if (shouldBypass) {
                    cir.setReturnValue(false);
                }
            } else if (id != null
                    && DragonAddonRegistry.isExperimentalAddonBypassEnabled()
                    && DragonAddonRegistry.isDragonSurvivalAddonNamespace(id.getNamespace())) {
                cir.setReturnValue(false);
            }
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Error in mandatorySync override", e);
        }
    }
}
