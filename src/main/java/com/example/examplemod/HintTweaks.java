package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.HashSet;
import java.util.Set;

/** Potion expiry reminder. */
public final class HintTweaks
{
    private static final Set<String> warned = new HashSet<>();

    private HintTweaks() {}

    public static void onTick(Minecraft mc)
    {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        if (!TweakConfig.on("potionWarning"))
        {
            warned.clear();
            return;
        }

        for (MobEffectInstance effect : player.getActiveEffects())
        {
            int duration = effect.getDuration();
            String key = effect.getEffect().value().getDescriptionId();
            if (duration <= 200 && duration > 0 && !warned.contains(key))
            {
                mc.player.displayClientMessage(
                    Component.literal("药水即将到期: " + effect.getEffect().value().getDisplayName().getString()
                        + " (" + (duration / 20) + "s)"), false);
                warned.add(key);
            }
            if (duration > 200) warned.remove(key);
        }
    }
}
