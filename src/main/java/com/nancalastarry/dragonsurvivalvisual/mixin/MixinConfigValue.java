package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraftforge.common.ForgeConfigSpec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ForgeConfigSpec.ConfigValue.class, remap = false)
public abstract class MixinConfigValue<T> {
    @Shadow
    private T cachedValue;

    @Shadow
    private ForgeConfigSpec spec;

    @Shadow
    public abstract T getDefault();

    @Inject(method = "get()Ljava/lang/Object;", at = @At("HEAD"), cancellable = true)
    private void dsv$fallbackDefaultOnGet(CallbackInfoReturnable<T> cir) {
        if (this.cachedValue == null
                && this.spec != null
                && !this.spec.isLoaded()
                && VisualRenderContext.isConnectedToNonDsServer()) {
            cir.setReturnValue(this.getDefault());
        }
    }
}
