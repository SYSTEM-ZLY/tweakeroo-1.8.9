package com.example.examplemod;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayer;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;

/** HUD: coordinates and extended info via Forge's overlay layer system. */
public final class HudOverlay
{
    private static final Identifier ID = Identifier.fromNamespaceAndPath(
        Tweakeroo1211.MODID, "hud");

    private HudOverlay() {}

    public static void register(AddGuiOverlayLayersEvent event)
    {
        ForgeLayeredDraw layers = event.getLayeredDraw();
        layers.addAbove(ForgeLayeredDraw.CONTEXTUAL_INFO, ID, HudOverlay::render);
    }

    private static void render(GuiGraphics gui, DeltaTracker delta)
    {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (mc.options.hideGui) return;

        if (TweakConfig.on("showCoords"))
        {
            String coords = String.format("XYZ: %.1f / %.1f / %.1f  (%d, %d, %d)",
                player.getX(), player.getY(), player.getZ(),
                (int) player.getX(), (int) player.getY(), (int) player.getZ());
            gui.drawString(mc.font, coords, 4, 4, 0xFFFFFF);
        }

        if (TweakConfig.on("hudExtra"))
        {
            int fps = mc.getFps();
            ItemStack held = player.getMainHandItem();
            String dur = held.isEmpty() || !held.isDamageableItem() ? "-"
                : String.valueOf(held.getMaxDamage() - held.getDamageValue());
            String line = "FPS: " + fps + "  Dur: " + dur;
            gui.drawString(mc.font, line, 4, 16, 0xFFFFFF);
        }
    }
}
