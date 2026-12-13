package fi.dy.masa.tweakeroo.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;
import fi.dy.masa.tweakeroo.config.Hotkeys;

/**
 * Flexible block placement: with the modifier held, clicking near the edge of
 * a face redirects the target block one cell along that edge. This lets you
 * place against the seam between two blocks, something vanilla cannot do.
 */
@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerMP
{
    @ModifyVariable(
            method = "onPlayerRightClick(Lnet/minecraft/client/entity/EntityPlayerSP;"
                   + "Lnet/minecraft/client/multiplayer/WorldClient;"
                   + "Lnet/minecraft/item/ItemStack;"
                   + "Lnet/minecraft/util/BlockPos;"
                   + "Lnet/minecraft/util/EnumFacing;"
                   + "Lnet/minecraft/util/Vec3;)Z",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true)
    private BlockPos tweakeroo$flexiblePos(BlockPos pos)
    {
        if (!FeatureToggle.TWEAK_FLEXIBLE_PLACEMENT.isEnabled()) return pos;
        int key = Hotkeys.FLEXIBLE_PLACEMENT.getKeyCode();
        if (key == 0 || !Keyboard.isKeyDown(key)) return pos;

        // Recover the hit vec from the player's current mouse-over. It is the
        // same raytrace the click handler is about to use.
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc == null || mc.objectMouseOver == null) return pos;
        if (mc.objectMouseOver.getBlockPos() == null) return pos;
        if (!mc.objectMouseOver.getBlockPos().equals(pos)) return pos;

        Vec3 hit = mc.objectMouseOver.hitVec;
        double hx = hit.xCoord - pos.getX();
        double hy = hit.yCoord - pos.getY();
        double hz = hit.zCoord - pos.getZ();
        double edge = Configs.FLEXIBLE_PLACEMENT_EDGE.getIntegerValue() / 100.0D;

        // Redirect toward the nearest in-face edge (ignore the hit face's own
        // axis). Only one cell, only along X/Z for a predictable bridge feel.
        if (hx < edge) return pos.west();
        if (hx > 1.0D - edge) return pos.east();
        if (hz < edge) return pos.north();
        if (hz > 1.0D - edge) return pos.south();
        return pos;
    }

    /** Breaking grid: only allow mining blocks whose X and Z sit on the grid. */
    @Inject(method = "onPlayerDamageBlock(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)Z",
            at = @At("HEAD"), cancellable = true)
    private void tweakeroo$breakingGrid(BlockPos pos, EnumFacing facing,
                                        CallbackInfoReturnable<Boolean> ci)
    {
        if (!FeatureToggle.TWEAK_BREAKING_GRID.isEnabled()) return;
        int grid = Math.max(2, Configs.BREAKING_GRID_SIZE.getIntegerValue());
        int x = Math.floorDiv(pos.getX(), grid);
        int z = Math.floorDiv(pos.getZ(), grid);
        // Allow only the cell at the grid intersection.
        if (pos.getX() != x * grid || pos.getZ() != z * grid)
        {
            ci.setReturnValue(false);
        }
    }
}
