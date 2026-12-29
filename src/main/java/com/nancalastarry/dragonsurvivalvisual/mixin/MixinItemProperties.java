package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Guards individual delayed item data component initializers so that when a
 * remote server omits a Dragon Survival or DS-addon dynamic registry element
 * (e.g. a music disc's jukebox song), only that single component is skipped
 * while later steps (item name, model, etc.) still run cleanly.
 */
@Mixin(Item.Properties.class)
public abstract class MixinItemProperties {

    @WrapOperation(
            method = {"delayedComponent", "delayedHolderComponent"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/component/DataComponentInitializers$Initializer;andThen(Lnet/minecraft/core/component/DataComponentInitializers$Initializer;)Lnet/minecraft/core/component/DataComponentInitializers$Initializer;"
            )
    )
    private DataComponentInitializers.Initializer<Item> dsv$guardDelayedComponent(
            DataComponentInitializers.Initializer<Item> instance,
            DataComponentInitializers.Initializer<Item> next,
            Operation<DataComponentInitializers.Initializer<Item>> original) {
        if (next == null) {
            return original.call(instance, null);
        }
        DataComponentInitializers.Initializer<Item> guarded = (builder, registries, key) -> {
            try {
                next.run(builder, registries, key);
            } catch (IllegalStateException e) {
                if (!DragonAddonRegistry.shouldSkipMissingRegistryComponent(key, e)) {
                    throw e;
                }
            }
        };
        return original.call(instance, guarded);
    }
}
