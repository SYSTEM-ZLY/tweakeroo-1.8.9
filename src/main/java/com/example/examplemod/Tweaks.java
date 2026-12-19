package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;

/**
 * Runtime tweaks that can be implemented with the public 1.21.11 API.
 * Mixin-based features (placement, rendering, click handling) are added in
 * separate classes once the Mixin environment is wired up.
 */
public final class Tweaks
{
    private Tweaks() {}

    private static double savedGamma = -1;

    public static void onClientTick(Minecraft mc)
    {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        // Gamma override: map 0..100 config to vanilla 0..1 gamma scale.
        if (TweakConfig.on("gammaOverride"))
        {
            if (savedGamma < 0) savedGamma = mc.options.gamma().get();
            mc.options.gamma().set(Math.max(0, Math.min(100, TweakConfig.num("gammaValue"))) / 100.0D);
        }
        else if (savedGamma >= 0)
        {
            mc.options.gamma().set(savedGamma);
            savedGamma = -1;
        }

        // Flying speed multiplier
        if (TweakConfig.on("flySpeed") && player.getAbilities().mayfly)
        {
            Abilities a = player.getAbilities();
            float base = 0.05F * TweakConfig.num("flySpeed");
            a.setFlyingSpeed(base);
        }
        else if (TweakConfig.on("flySpeed") && !player.getAbilities().mayfly)
        {
            // restore default when not flying
            player.getAbilities().setFlyingSpeed(0.05F);
        }
    }

    public static boolean zoomHeld()
    {
        return TweakConfig.on("zoom") && Tweakeroo1211.keyDown("zoom");
    }

    /** Snap aim: while the hotkey is held, quantise yaw/pitch to config steps. */
    public static void snapAim(Minecraft mc)
    {
        if (!TweakConfig.on("snapAim") || !Tweakeroo1211.keyDown("snapAim")) return;
        LocalPlayer player = mc.player;
        if (player == null) return;
        float yawStep = Math.max(1, TweakConfig.num("snapAimYawStep"));
        float pitchStep = Math.max(1, TweakConfig.num("snapAimPitchStep"));
        float yaw = Math.round(player.getYRot() / yawStep) * yawStep;
        float pitch = Math.round(player.getXRot() / pitchStep) * pitchStep;
        player.setYRot(yaw);
        player.setXRot(pitch);
    }
}
