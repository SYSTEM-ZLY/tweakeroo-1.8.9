package fi.dy.masa.tweakeroo.tweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovementInputFromOptions;
import fi.dy.masa.tweakeroo.config.FeatureToggle;

/**
 * Fake sneaking / edge guard for 1.8.9.
 *
 * In 1.8.9 EntityPlayerSP.isSneaking() returns movementInput.sneak directly,
 * and Entity.moveEntity() uses isSneaking() to stop the player from walking
 * off an edge. Setting movementInput.sneak at the end of a client tick does
 * NOT work: updatePlayerMoveState() overwrites it from the keyboard on every
 * tick. So this class replaces the player's MovementInput with a subclass
 * that re-applies the flag right after the vanilla input update, and also
 * applies it at the start of each tick so moveEntity() sees it immediately.
 */
public final class FakeSneaking
{
    private FakeSneaking() {}

    public static void onClientTick(Minecraft mc)
    {
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null) return;
        if (!(player.movementInput instanceof SneakInput))
        {
            player.movementInput = new SneakInput(mc.gameSettings, mc);
        }
    }

    public static void onClientTickStart(Minecraft mc)
    {
        EntityPlayerSP player = mc.thePlayer;
        if (player != null && player.movementInput != null && isNearEdge(mc))
        {
            player.movementInput.sneak = true;
        }
    }

    /**
     * True when any corner of the player's hitbox is over air. Checking only
     * the centre block is too late: the centre is still supported while the
     * player is already standing at the edge.
     */
    private static boolean isNearEdge(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_FAKE_SNEAKING.isEnabled()) return false;
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null || !player.onGround) return false;

        double r = player.width * 0.45D;
        double y = player.posY - 0.5D;
        double x = player.posX;
        double z = player.posZ;

        return isAirAt(mc, x - r, y, z - r)
            || isAirAt(mc, x + r, y, z - r)
            || isAirAt(mc, x - r, y, z + r)
            || isAirAt(mc, x + r, y, z + r);
    }

    /**
     * An unloaded chunk reports "air" in WorldClient, which would falsely
     * count as an edge at every chunk border. Ignore unloaded positions.
     */
    private static boolean isAirAt(Minecraft mc, double x, double y, double z)
    {
        BlockPos pos = new BlockPos(x, y, z);
        if (!mc.theWorld.isBlockLoaded(pos)) return false;
        return mc.theWorld.isAirBlock(pos);
    }

    private static final class SneakInput extends MovementInputFromOptions
    {
        private final Minecraft mc;

        SneakInput(GameSettings settings, Minecraft mc)
        {
            super(settings);
            this.mc = mc;
        }

        @Override
        public void updatePlayerMoveState()
        {
            super.updatePlayerMoveState();
            if (isNearEdge(this.mc)) this.sneak = true;
        }
    }
}
