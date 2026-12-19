package com.example.examplemod;

import net.minecraftforge.client.event.ComputeFovModifierEvent;

/** Render-related tweaks (FOV zoom). */
public final class RenderTweaks
{
    private RenderTweaks() {}

    public static void onFov(ComputeFovModifierEvent event)
    {
        if (!TweakConfig.on("zoom")) return;
        if (!Tweakeroo1211.keyDown("zoom")) return;
        float zoomFov = Math.max(1, TweakConfig.num("zoomFov"));
        // Vanilla default FOV is 70; zoomFov is the target FOV.
        float target = zoomFov / 70.0F;
        event.setNewFovModifier(target);
    }
}
