package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin 进 DataMapType record，拦截 mandatorySync() 访问器方法。
 * 对于 dragonsurvival 命名空间的数据映射，强制返回 false（非强制同步），
 * 这样客户端连接到没有 DragonSurvival 的服务器时不会被踢出。
 */
@Mixin(value = DataMapType.class, remap = false)
public abstract class MixinADMapTypeBuilder {

    /**
     * 拦截 DataMapType.mandatorySync() 方法。
     * 如果该数据映射属于 dragonsurvival 命名空间，返回 false。
     */
    @Inject(method = "mandatorySync", at = @At("HEAD"), cancellable = true, remap = false)
    private void overrideMandatorySync(CallbackInfoReturnable<Boolean> cir) {
        try {
            // 获取当前 DataMapType 的 id
            DataMapType<?, ?> self = (DataMapType<?, ?>) (Object) this;
            ResourceLocation id = self.id();
            if (id != null && "dragonsurvival".equals(id.getNamespace())) {
                boolean shouldBypass;
                try {
                    shouldBypass = BridgeConfig.BYPASS_REGISTRY_CHECK.get();
                } catch (Exception configEx) {
                    // 配置尚未初始化（极早期加载阶段），默认启用绕过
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
            // 安全措施：如果出错，不干扰原始逻辑
            DragonSurvivalVisual.LOGGER.warn("Error in mandatorySync override", e);
        }
    }
}