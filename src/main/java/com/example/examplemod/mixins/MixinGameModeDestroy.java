package com.example.examplemod.mixins;

import com.example.examplemod.TweakConfig;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Breaking grid: only allow breaking blocks on grid intersections. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MixinGameModeDestroy
{
    @Inject(method = "startDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void gridCheck(BlockPos pos, Direction facing, CallbackInfoReturnable<Boolean> cir)
    {
        if (!TweakConfig.on("breakingGrid")) return;
        int size = Math.max(2, TweakConfig.num("breakingGridSize"));
        if (Math.floorMod(pos.getX(), size) != 0 || Math.floorMod(pos.getZ(), size) != 0)
        {
            cir.setReturnValue(false);
        }
    }
}
