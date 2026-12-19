package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bedrock-style bridging assist for 1.21.11, with reverse mode.
 * Places a real block through MultiPlayerGameMode.useItemOn (sends C08).
 */
public final class BridgeTweak
{
    private static int cooldown = 0;

    private BridgeTweak() {}

    public static boolean isActive(Minecraft mc)
    {
        if (!TweakConfig.on("bridgeAssist")) return false;
        if (mc.player == null || mc.level == null || mc.screen != null) return false;

        boolean byHotkey = Tweakeroo1211.keyDown("bridgeAssist");
        boolean byUseItem = mc.options.keyUse.isDown()
                && (TweakConfig.on("reverseBridging") ? mc.options.keyDown.isDown() : mc.options.keyUp.isDown());
        return byHotkey || byUseItem;
    }

    public static void onTick(Minecraft mc)
    {
        if (cooldown > 0) { cooldown--; return; }
        if (!isActive(mc)) return;

        LocalPlayer player = mc.player;
        Level level = mc.level;
        // Conservative: only place while grounded.
        if (!player.onGround()) return;

        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) return;

        Direction facing = Direction.fromYRot(player.getYRot());
        if (TweakConfig.on("reverseBridging")) facing = facing.getOpposite();

        int tx = (int) Math.floor(player.getX() + facing.getStepX() * 0.8D);
        int tz = (int) Math.floor(player.getZ() + facing.getStepZ() * 0.8D);
        int ty = (int) Math.floor(player.getY()) - 1;
        BlockPos target = new BlockPos(tx, ty, tz);

        if (!level.isLoaded(target) || !level.getBlockState(target).isAir()) return;

        Direction face = findSupportFace(level, target, facing);
        if (face == null || mc.gameMode == null) return;

        BlockPos clickPos = target.relative(face.getOpposite());
        Vec3 hit = new Vec3(
            clickPos.getX() + 0.5D + face.getStepX() * 0.5D,
            clickPos.getY() + 0.5D + face.getStepY() * 0.5D,
            clickPos.getZ() + 0.5D + face.getStepZ() * 0.5D);
        BlockHitResult hitResult = new BlockHitResult(hit, face, clickPos, false);

        InteractionResult result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hitResult);
        cooldown = Math.max(1, TweakConfig.num("bridgeInterval"));
    }

    private static Direction findSupportFace(Level level, BlockPos target, Direction preferred)
    {
        BlockPos back = target.relative(preferred.getOpposite());
        BlockState s = level.getBlockState(back);
        if (level.isLoaded(back) && !s.isAir()) return preferred;

        Direction[] candidates = { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP };
        for (Direction d : candidates)
        {
            BlockPos neighbor = target.relative(d.getOpposite());
            if (level.isLoaded(neighbor) && !level.getBlockState(neighbor).isAir()) return d;
        }
        return null;
    }
}
