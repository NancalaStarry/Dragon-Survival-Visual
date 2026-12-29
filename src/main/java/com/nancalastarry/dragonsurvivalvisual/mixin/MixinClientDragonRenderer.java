package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enters and exits VisualRenderContext scope around DragonSurvival's client render
 * and local animation-input entry points (MC 26.1.2 RenderState pipeline).
 */
@Mixin(value = ClientDragonRenderer.class, remap = false)
public abstract class MixinClientDragonRenderer {

    @Unique
    private static final ThreadLocal<Boolean> dsv$savedFirstPerson = new ThreadLocal<>();

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedRenderDragon = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "renderDragon", at = @At("HEAD"), remap = false)
    private static void dsv$enterRenderDragon(RenderPlayerEvent.Pre event, CallbackInfo ci) {
        if (!VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            return;
        }
        VisualRenderContext.pushScope();
        dsv$pushedRenderDragon.set(Boolean.TRUE);
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null && event.getRenderState() instanceof AvatarRenderState avatarState) {
            Entity entity = mc.level.getEntity(avatarState.id);
            if (entity instanceof Player player && VisualRenderContext.shouldRenderAsVisualDragon(player)) {
                dsv$savedFirstPerson.set(ClientDragonRenderer.renderInFirstPerson);
                ClientDragonRenderer.renderInFirstPerson = VisualConfigManager.get().renderInFirstPerson;
            }
        }
    }

    @Inject(method = "renderDragon", at = @At("RETURN"), remap = false)
    private static void dsv$exitRenderDragon(RenderPlayerEvent.Pre event, CallbackInfo ci) {
        Boolean saved = dsv$savedFirstPerson.get();
        if (saved != null) {
            ClientDragonRenderer.renderInFirstPerson = saved;
            dsv$savedFirstPerson.remove();
        }
        if (Boolean.TRUE.equals(dsv$pushedRenderDragon.get())) {
            dsv$pushedRenderDragon.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }

    @Inject(method = "setDragonMovementData", at = @At("HEAD"), remap = false)
    private static void dsv$enterMovementData(Player player, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
        }
    }

    @Inject(method = "setDragonMovementData", at = @At("RETURN"), remap = false)
    private static void dsv$exitMovementData(Player player, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.popScope();
        }
    }

    @Inject(method = "tickDragonAnimations", at = @At("HEAD"), remap = false)
    private static void dsv$enterTickAnimations(PlayerTickEvent.Post event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
        }
    }

    @Inject(method = "tickDragonAnimations", at = @At("RETURN"), remap = false)
    private static void dsv$exitTickAnimations(PlayerTickEvent.Post event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.popScope();
        }
    }

    @Inject(method = "updateBiteInput", at = @At("HEAD"), remap = false)
    private static void dsv$enterBiteInput(InputEvent.InteractionKeyMappingTriggered event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
        }
    }

    @Inject(method = "updateBiteInput", at = @At("RETURN"), remap = false)
    private static void dsv$exitBiteInput(InputEvent.InteractionKeyMappingTriggered event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.popScope();
        }
    }

    @Inject(method = "updateFirstPersonDataAndSendMovementData", at = @At("HEAD"), remap = false)
    private static void dsv$enterTickData(ClientTickEvent.Post event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
        }
    }

    @Inject(method = "updateFirstPersonDataAndSendMovementData", at = @At("RETURN"), remap = false)
    private static void dsv$exitTickData(ClientTickEvent.Post event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.popScope();
        }
    }
}
