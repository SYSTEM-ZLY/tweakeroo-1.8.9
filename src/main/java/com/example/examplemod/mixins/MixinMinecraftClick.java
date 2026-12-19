package com.example.examplemod.mixins;

import com.example.examplemod.BridgeTweak;
import com.example.examplemod.TweakConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After Clicker: periodically re-trigger use/attack while held. */
@Mixin(Minecraft.class)
public abstract class MixinMinecraftClick
{
    @Invoker(value = "startUseItem", remap = false)
    abstract void invokeStartUseItem();

    @Invoker(value = "startAttack", remap = false)
    abstract boolean invokeStartAttack();

    private int afterClickerCounter = 0;

    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void afterClickerTick(CallbackInfo ci)
    {
        if (!TweakConfig.on("afterClicker")) return;
        if (TweakConfig.on("fastRightClick")) return; // fast right click handles its own repeat
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        if (BridgeTweak.isActive(mc)) return; // bridging owns the click

        int interval = Math.max(1, TweakConfig.num("afterClickerInterval"));
        if (++this.afterClickerCounter < interval) return;
        this.afterClickerCounter = 0;

        if (mc.options.keyAttack.isDown()) this.invokeStartAttack();
        if (mc.options.keyUse.isDown()) this.invokeStartUseItem();
    }
}
