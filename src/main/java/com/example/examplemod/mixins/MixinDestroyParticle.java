package com.example.examplemod.mixins;

import com.example.examplemod.TweakConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Disable block-breaking particles. */
@Mixin(ClientLevel.class)
public abstract class MixinDestroyParticle
{
    @Inject(method = "addDestroyBlockEffect(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void onDestroyEffect(BlockPos pos, BlockState state, CallbackInfo ci)
    {
        if (TweakConfig.on("disableBlockBreakingParticles")) ci.cancel();
    }
}
