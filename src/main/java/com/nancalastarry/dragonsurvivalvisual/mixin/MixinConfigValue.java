package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModConfigSpec.ConfigValue.class, remap = false)
public abstract class MixinConfigValue<T> {
    @Shadow
    private T cachedValue;

    @Shadow
    private ModConfigSpec spec;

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

    @Inject(method = "getRaw()Ljava/lang/Object;", at = @At("HEAD"), cancellable = true)
    private void dsv$fallbackDefaultOnGetRaw(CallbackInfoReturnable<T> cir) {
        if (this.spec != null
                && !this.spec.isLoaded()
                && VisualRenderContext.isConnectedToNonDsServer()) {
            cir.setReturnValue(this.getDefault());
        }
    }
}
