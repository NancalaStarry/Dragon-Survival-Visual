package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.DragonAltarScreen;
import by.dragonsurvivalteam.dragonsurvival.client.gui.widgets.buttons.AltarTypeButton;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In singleplayer/LAN, when Visual Dragon mode is active on a human player,
 * prompts confirmation before entering Dragon Survival's real species editor
 * and automatically disables Visual Dragon mode if confirmed.
 */
@Mixin(value = AltarTypeButton.class, remap = false)
public abstract class MixinAltarTypeButton {

    @Shadow
    @Final
    private DragonAltarScreen parent;

    @Shadow
    public abstract void initiateDragonForm(@Nullable Holder<DragonSpecies> species);

    @Unique
    private static boolean dsv$bypassConfirm = false;

    @Inject(method = "initiateDragonForm", at = @At("HEAD"), cancellable = true, remap = false)
    private void dsv$confirmDisableVisualMode(@Nullable Holder<DragonSpecies> species, CallbackInfo ci) {
        if (dsv$bypassConfirm || species == null) {
            return;
        }
        if (!VisualRenderContext.isSingleplayerOrLan() || !VisualConfigManager.get().enabled) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || VisualRenderContext.isRealDragon(mc.player)) {
            return;
        }

        ci.cancel();
        mc.setScreen(new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        VisualProfile updated = VisualConfigManager.get().copy();
                        updated.enabled = false;
                        VisualConfigManager.applyAndSave(updated);
                        dsv$bypassConfirm = true;
                        try {
                            this.initiateDragonForm(species);
                        } finally {
                            dsv$bypassConfirm = false;
                        }
                    } else {
                        mc.setScreen(this.parent);
                    }
                },
                Component.translatable("gui.dragonsurvivalvisual.altar_confirm.title"),
                Component.translatable("gui.dragonsurvivalvisual.altar_confirm.message"),
                Component.translatable("gui.dragonsurvivalvisual.altar_confirm.confirm"),
                Component.translatable("gui.dragonsurvivalvisual.altar_confirm.cancel")
        ));
    }
}
