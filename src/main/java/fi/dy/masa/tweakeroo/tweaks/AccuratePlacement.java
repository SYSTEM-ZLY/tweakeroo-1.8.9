package fi.dy.masa.tweakeroo.tweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;
import fi.dy.masa.tweakeroo.config.Hotkeys;

/**
 * Accurate block placement for 1.8.9, implemented without Mixin/ASM.
 *
 * With the modifier key held, the exact spot where the crosshair hits a block
 * face decides which adjacent face is used for the placement. That lets you
 * put orientable blocks (pistons, observers, dispensers, stairs, ... ) against
 * any face while looking at a single block - the same idea as Tweakeroo's
 * AccurateBlockPlacement on 1.12.2.
 *
 * How it works on 1.8.9: EntityRenderer.getMouseOver() rebuilds
 * Minecraft.objectMouseOver every render frame. In RenderTickEvent.END (fired
 * right after that, before the next runTick() reads the hit in
 * rightClickMouse) we rewrite the sideHit/hitVec on that public object. The
 * rewritten side travels to the server inside C08PacketPlayerBlockPlacement,
 * so the server places against the same face - no client-only ghost blocks.
 */
public final class AccuratePlacement
{
    private AccuratePlacement() {}

    public static void onRenderTick(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_ACCURATE_PLACEMENT.isEnabled()) return;
        int key = Hotkeys.ACCURATE_PLACEMENT.getKeyCode();
        if (key == 0 || !Keyboard.isKeyDown(key)) return;
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) return;

        MovingObjectPosition hit = mc.objectMouseOver;
        // getMouseOver() assigns a fresh object each frame, so this is always
        // the raytrace result for the current frame.
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (hit.sideHit == null || hit.hitVec == null) return;

        BlockPos pos = hit.getBlockPos();
        if (pos == null) return;

        double x = hit.hitVec.xCoord - pos.getX();
        double y = hit.hitVec.yCoord - pos.getY();
        double z = hit.hitVec.zCoord - pos.getZ();

        EnumFacing side = chooseFacing(hit.sideHit, x, y, z,
                Configs.ACCURATE_PLACEMENT_THRESHOLD.getIntegerValue() / 100.0D);
        if (side == hit.sideHit) return;

        // Snap the coordinate on the chosen axis to that face's boundary, so
        // the hitX/hitY/hitZ vanilla derives from hitVec agree with the new
        // side when it builds the placement packet.
        double nx = x, ny = y, nz = z;
        switch (side)
        {
            case WEST:  nx = 0.0D; break;
            case EAST:  nx = 1.0D; break;
            case DOWN:  ny = 0.0D; break;
            case UP:    ny = 1.0D; break;
            case NORTH: nz = 0.0D; break;
            case SOUTH: nz = 1.0D; break;
        }

        hit.sideHit = side;
        hit.hitVec = new Vec3(pos.getX() + nx, pos.getY() + ny, pos.getZ() + nz);
    }

    /**
     * Picks the face whose direction the crosshair is closest to, considering
     * only the two axes perpendicular to the originally hit face. A threshold
     * greater than zero keeps the original face when the offset is small.
     */
    private static EnumFacing chooseFacing(EnumFacing current, double x, double y, double z, double threshold)
    {
        EnumFacing facing = current;
        double best = threshold;
        EnumFacing.Axis axis = current.getAxis();

        if (axis != EnumFacing.Axis.X)
        {
            if (x > 0.5D && x - 0.5D > best) { best = x - 0.5D; facing = EnumFacing.EAST; }
            if (x < 0.5D && 0.5D - x > best) { best = 0.5D - x; facing = EnumFacing.WEST; }
        }
        if (axis != EnumFacing.Axis.Y)
        {
            if (y > 0.5D && y - 0.5D > best) { best = y - 0.5D; facing = EnumFacing.UP; }
            if (y < 0.5D && 0.5D - y > best) { best = 0.5D - y; facing = EnumFacing.DOWN; }
        }
        if (axis != EnumFacing.Axis.Z)
        {
            if (z > 0.5D && z - 0.5D > best) { best = z - 0.5D; facing = EnumFacing.SOUTH; }
            if (z < 0.5D && 0.5D - z > best) { best = 0.5D - z; facing = EnumFacing.NORTH; }
        }
        return facing;
    }
}
