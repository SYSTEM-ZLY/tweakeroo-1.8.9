package com.example.examplemod.mixins;

import com.example.examplemod.TweakConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin into Minecraft for client-side click/fast-place tweaks.
 */
@Mixin(Minecraft.class)
public abstract class MixinLocalPlayer
{
    @Accessor(value = "rightClickDelay", remap = false)
    abstract void setRightClickDelay(int value);

    @Accessor(value = "missTime", remap = false)
    abstract void setMissTime(int value);

    private int fastRightCounter = 0;

    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void onTickTail(CallbackInfo ci)
    {
        if (TweakConfig.on("fastRightClick"))
        {
            int interval = Math.max(1, TweakConfig.num("fastRightClickInterval"));
            if (++this.fastRightCounter >= interval)
            {
                this.fastRightCounter = 0;
                this.setRightClickDelay(0);
            }
        }
        else
        {
            this.fastRightCounter = 0;
        }

        // Fast left click: clear the attack cooldown every tick.
        if (TweakConfig.on("fastLeftClick")) this.setMissTime(0);
    }
}
