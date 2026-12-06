package fi.dy.masa.malilib.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.ChatComponentText;

public final class InfoUtils
{
    private InfoUtils() {}

    public static void printMessage(String message)
    {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player != null)
        {
            player.addChatMessage(new ChatComponentText("\u00a76[Tweakeroo89]\u00a7r " + message));
        }
    }
}
