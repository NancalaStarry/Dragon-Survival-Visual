package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import net.minecraft.core.component.DataComponentInitializers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Safety net for any data component initializer registered directly via
 * BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(...) when connecting to a
 * remote server missing Dragon Survival or DS-addon dynamic registry entries.
 */
@Mixin(DataComponentInitializers.class)
public abstract class MixinDataComponentInitializers {

    @ModifyVariable(method = "add", at = @At("HEAD"), argsOnly = true)
    private <T> DataComponentInitializers.Initializer<T> dsv$guardInitializer(
            DataComponentInitializers.Initializer<T> original) {
        if (original == null) {
            return null;
        }
        return (builder, registries, elementKey) -> {
            try {
                original.run(builder, registries, elementKey);
            } catch (IllegalStateException e) {
                if (!DragonAddonRegistry.shouldSkipMissingRegistryComponent(elementKey, e)) {
                    throw e;
                }
            }
        };
    }
}
