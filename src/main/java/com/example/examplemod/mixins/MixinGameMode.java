package com.example.examplemod.mixins;

import com.example.examplemod.TweakConfig;
import com.example.examplemod.Tweakeroo1211;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Accurate + flexible placement via modifying the BlockHitResult handed to useItemOn.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MixinGameMode
{
    private static int placementCount = 0;
    private static int anchorY = Integer.MIN_VALUE;

    @org.spongepowered.asm.mixin.injection.Inject(
        method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
        at = @At("HEAD"), cancellable = true, remap = false)
    private void checkPlacementLimits(net.minecraft.client.player.LocalPlayer player,
                                      net.minecraft.world.InteractionHand hand,
                                      BlockHitResult hit,
                                      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.keyUse.isDown())
        {
            placementCount = 0;
            anchorY = Integer.MIN_VALUE;
            return;
        }
        if (hit == null || hit.getType() != BlockHitResult.Type.BLOCK) return;

        // Same-layer restriction: only allow placing at the first placement's Y.
        if (TweakConfig.on("placementRestriction"))
        {
            int y = hit.getBlockPos().getY();
            if (anchorY == Integer.MIN_VALUE) anchorY = y;
            if (y != anchorY) { cir.setReturnValue(net.minecraft.world.InteractionResult.FAIL); return; }
        }

        // Placement count limit: stop after N placements per hold.
        if (TweakConfig.on("placementLimit"))
        {
            int limit = Math.max(1, TweakConfig.num("placementLimit"));
            if (placementCount >= limit) { cir.setReturnValue(net.minecraft.world.InteractionResult.FAIL); return; }
            placementCount++;
        }
    }

    @ModifyVariable(method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
                    at = @At("HEAD"), argsOnly = true, index = 2, remap = false)
    private BlockHitResult tweakHitResult(BlockHitResult original)
    {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return original;
        if (original == null || original.getType() != BlockHitResult.Type.BLOCK) return original;

        BlockPos pos = original.getBlockPos();
        Direction side = original.getDirection();
        Vec3 hitVec = original.getLocation();

        double hx = hitVec.x - pos.getX();
        double hy = hitVec.y - pos.getY();
        double hz = hitVec.z - pos.getZ();

        // --- Accurate placement: pick adjacent face when aimed near an edge ---
        if (TweakConfig.on("accuratePlacement") && Tweakeroo1211.keyDown("accuratePlacement"))
        {
            double edge = TweakConfig.num("accuratePlacementThreshold") / 100.0D;
            Direction newSide = accurateSide(side, hx, hy, hz, edge);
            if (newSide != side)
            {
                Vec3 newHit = new Vec3(
                    pos.getX() + 0.5D + newSide.getStepX() * 0.5D,
                    pos.getY() + 0.5D + newSide.getStepY() * 0.5D,
                    pos.getZ() + 0.5D + newSide.getStepZ() * 0.5D);
                return new BlockHitResult(newHit, newSide, pos, false);
            }
        }

        // --- Flexible placement: shift to the neighbouring block near an edge ---
        if (TweakConfig.on("flexiblePlacement") && Tweakeroo1211.keyDown("flexiblePlacement"))
        {
            double edge = TweakConfig.num("flexiblePlacementEdge") / 100.0D;
            Direction shift = flexibleShift(side, hx, hy, hz, edge);
            if (shift != null)
            {
                BlockPos newPos = pos.relative(shift);
                Vec3 newHit = new Vec3(
                    newPos.getX() + 0.5D - shift.getStepX() * 0.5D,
                    newPos.getY() + 0.5D - shift.getStepY() * 0.5D,
                    newPos.getZ() + 0.5D - shift.getStepZ() * 0.5D);
                return new BlockHitResult(newHit, shift.getOpposite(), newPos, false);
            }
        }

        return original;
    }

    /** Pick the perpendicular face whose edge the aim point is closest to. */
    private static Direction accurateSide(Direction side, double hx, double hy, double hz, double edge)
    {
        double best = edge;
        Direction chosen = side;
        // horizontal faces: choose among N/S/E/W based on the nearer edge
        if (side.getAxis() == Direction.Axis.Y)
        {
            double dWest = hx, dEast = 1.0D - hx, dNorth = hz, dSouth = 1.0D - hz;
            if (dWest < best) { best = dWest; chosen = Direction.WEST; }
            if (dEast < best) { best = dEast; chosen = Direction.EAST; }
            if (dNorth < best) { best = dNorth; chosen = Direction.NORTH; }
            if (dSouth < best) { best = dSouth; chosen = Direction.SOUTH; }
        }
        else if (side.getAxis() == Direction.Axis.Z)
        {
            if (hx < best) chosen = Direction.WEST;
            else if (1.0D - hx < best) chosen = Direction.EAST;
            else if (hy > 1.0D - best) chosen = Direction.UP;
            else if (hy < best) chosen = Direction.DOWN;
        }
        else
        {
            if (hz < best) chosen = Direction.NORTH;
            else if (1.0D - hz < best) chosen = Direction.SOUTH;
            else if (hy > 1.0D - best) chosen = Direction.UP;
            else if (hy < best) chosen = Direction.DOWN;
        }
        return chosen;
    }

    /** For flexible placement, shift the target block toward the nearest edge. */
    private static Direction flexibleShift(Direction side, double hx, double hy, double hz, double edge)
    {
        if (side.getAxis() == Direction.Axis.Y)
        {
            double dWest = hx, dEast = 1.0D - hx, dNorth = hz, dSouth = 1.0D - hz;
            double min = Math.min(Math.min(dWest, dEast), Math.min(dNorth, dSouth));
            if (min >= edge) return null;
            if (min == dWest) return Direction.WEST;
            if (min == dEast) return Direction.EAST;
            if (min == dNorth) return Direction.NORTH;
            return Direction.SOUTH;
        }
        return null;
    }
}
