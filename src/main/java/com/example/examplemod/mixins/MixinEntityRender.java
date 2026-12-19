package com.example.examplemod.mixins;

import com.example.examplemod.TweakConfig;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide living entities when the toggle is on. */
@Mixin(LivingEntityRenderer.class)
public abstract class MixinEntityRender
{
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void hideEntity(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                            CameraRenderState camera, CallbackInfo ci)
    {
        if (TweakConfig.on("disableEntityRender")) ci.cancel();
    }
}
