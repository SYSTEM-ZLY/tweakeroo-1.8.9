package fi.dy.masa.tweakeroo.tweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;
import fi.dy.masa.tweakeroo.config.FeatureToggle;

/**
 * Edge guard ("fake sneaking") for 1.8.9.
 *
 * Previous approach forced movementInput.sneak = true so vanilla's sneaking
 * edge protection in Entity.moveEntity() would stop the player. That caused
 * rubber-banding on servers: the client's position was clamped at the edge
 * while C0CPacketInput still reported moveForward = 1.0 and a sneak state
 * that flipped within the same tick (super.updatePlayerMoveState() resets it
 * from the keyboard). The server sees input and position that disagree and
 * pulls the player back.
 *
 * This version never touches sneak. Instead it looks one short step ahead in
 * the direction the player is actually moving and, if that spot has no
 * support, zeroes the movement input. Client position and the input packet
 * then stay consistent, so there is nothing for the server to correct.
 * Walking back towards safety is never blocked.
 */
public final class FakeSneaking
{
    private static final double LOOK_AHEAD = 0.4D;

    private FakeSneaking() {}

    public static void onClientTick(Minecraft mc)
    {
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null) return;
        if (!(player.movementInput instanceof EdgeGuardInput))
        {
            player.movementInput = new EdgeGuardInput(mc.gameSettings, mc);
        }
    }

    /** Unloaded chunks report "air"; treat them as supported to avoid false edges. */
    private static boolean isAirAt(Minecraft mc, double x, double y, double z)
    {
        BlockPos pos = new BlockPos(x, y, z);
        if (!mc.theWorld.isBlockLoaded(pos)) return false;
        return mc.theWorld.isAirBlock(pos);
    }

    /** A spot is safe if the centre block is solid or any hitbox corner still is. */
    private static boolean isSupported(Minecraft mc, double x, double z, double y, double r)
    {
        if (!isAirAt(mc, x, y, z)) return true;
        return !isAirAt(mc, x - r, y, z - r) || !isAirAt(mc, x + r, y, z - r)
            || !isAirAt(mc, x - r, y, z + r) || !isAirAt(mc, x + r, y, z + r);
    }

    private static void restrictMovement(Minecraft mc, MovementInput input)
    {
        if (!FeatureToggle.TWEAK_FAKE_SNEAKING.isEnabled()) return;
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null || !player.onGround) return;
        // Player is sneaking on purpose, or is placing a block (bridging): stay out of the way.
        if (input.sneak || input.jump || mc.gameSettings.keyBindUseItem.isKeyDown()) return;

        float forward = input.moveForward;
        float strafe = input.moveStrafe;
        if (forward == 0.0F && strafe == 0.0F) return;

        double yaw = Math.toRadians(player.rotationYaw);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double dx = (double) strafe * cos - (double) forward * sin;
        double dz = (double) forward * cos + (double) strafe * sin;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0e-4D) return;

        double px = player.posX + dx / length * LOOK_AHEAD;
        double pz = player.posZ + dz / length * LOOK_AHEAD;
        double r = player.width * 0.45D;
        double y = player.posY - 0.5D;

        if (!isSupported(mc, px, pz, y, r))
        {
            input.moveForward = 0.0F;
            input.moveStrafe = 0.0F;
        }
    }

    private static void applyAutoSprint(Minecraft mc, MovementInput input)
    {
        if (!FeatureToggle.TWEAK_AUTO_SPRINT.isEnabled()) return;
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.currentScreen != null) return;
        boolean shouldSprint = input.moveForward > 0.8F && !input.sneak
                && !mc.gameSettings.keyBindUseItem.isKeyDown() && !player.isSneaking();
        if (player.isSprinting() != shouldSprint) player.setSprinting(shouldSprint);
    }

    private static final class EdgeGuardInput extends MovementInputFromOptions
    {
        private final Minecraft mc;

        EdgeGuardInput(GameSettings settings, Minecraft mc)
        {
            super(settings);
            this.mc = mc;
        }

        @Override
        public void updatePlayerMoveState()
        {
            super.updatePlayerMoveState();
            restrictMovement(this.mc, this);
            applyAutoSprint(this.mc, this);
        }
    }
}
