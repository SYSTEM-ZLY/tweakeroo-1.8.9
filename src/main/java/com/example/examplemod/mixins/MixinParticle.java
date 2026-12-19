package com.example.examplemod.mixins;

import com.example.examplemod.TweakConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Disable particles. Both "all particles" and "block-breaking particles" gates. */
@Mixin(ParticleEngine.class)
public abstract class MixinParticle
{
    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void onAddParticle(Particle particle, CallbackInfo ci)
    {
        if (TweakConfig.on("disableParticles")) ci.cancel();
    }
}
