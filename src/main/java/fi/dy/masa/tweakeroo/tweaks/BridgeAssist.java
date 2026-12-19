package fi.dy.masa.tweakeroo.tweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;
import fi.dy.masa.tweakeroo.config.Hotkeys;

/**
 * Bedrock-style bridging assist for 1.8.9.
 *
 * In Bedrock you can hold the place button and walk forward without aiming
 * at a block face. Here we compute the block position one step in front of
 * the player at foot level, find a solid neighbour whose face points at that
 * position, and perform a normal right-click placement through
 * PlayerControllerMP.onPlayerRightClick(). That keeps the client and the
 * server consistent (a real C08PacketPlayerBlockPlacement is sent), instead
 * of spoofing blocks only on the client.
 *
 * Placement is throttled and only fires while on the ground, so it will not
 * fire while looking at a wall or standing still. Note that automatic block
 * placement may be flagged by anti-cheats on public servers.
 */
public final class BridgeAssist
{
    private static final EnumFacing[] SUPPORT_CANDIDATES = {
        EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.UP
    };
    private static int cooldown = 0;

    private BridgeAssist() {}

    /**
     * Whether bridging is currently being requested. Used both by the tick
     * handler (to place blocks) and by the Minecraft right-click Mixin (to
     * suppress the vanilla placement so a held right button cannot place two
     * blocks per interval). Keeping both on the same predicate means "hold
     * right click + walk forward" works even with fast right click enabled.
     */
    public static boolean isActive(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_BRIDGE_ASSIST.isEnabled()) return false;
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) return false;

        int key = Hotkeys.BRIDGE_ASSIST.getKeyCode();
        boolean byHotkey = key != 0 && Keyboard.isKeyDown(key);
        // Reverse mode: place behind the player while walking backwards, so
        // use the back key (S) instead of forward (W).
        boolean reverse = FeatureToggle.TWEAK_REVERSE_BRIDGING.isEnabled();
        boolean moveKey = reverse ? mc.gameSettings.keyBindBack.isKeyDown()
                                  : mc.gameSettings.keyBindForward.isKeyDown();
        boolean byUseItem = mc.gameSettings.keyBindUseItem.isKeyDown() && moveKey;
        return byHotkey || byUseItem;
    }

    public static void onClientTick(Minecraft mc)
    {
        if (cooldown > 0) { cooldown--; return; }
        if (!isActive(mc)) return;

        EntityPlayerSP player = mc.thePlayer;
        WorldClient world = mc.theWorld;
        // Conservative mode: only place while grounded. Scaffold/air-place
        // anti-cheats flag blocks placed while the player is falling; real
        // bridging is done standing on the last block and placing ahead.
        if (!player.onGround) return;

        ItemStack stack = getPlaceable(mc, player);
        if (stack == null) return;

        double rad = Math.toRadians(player.rotationYaw);
        double fx = -Math.sin(rad);
        double fz = Math.cos(rad);
        // Reverse bridging: keep the view direction (yaw) but place the block
        // behind the player by flipping the horizontal direction vector.
        if (FeatureToggle.TWEAK_REVERSE_BRIDGING.isEnabled())
        {
            fx = -fx;
            fz = -fz;
        }
        int tx = (int) Math.floor(player.posX + fx * 0.8D);
        int tz = (int) Math.floor(player.posZ + fz * 0.8D);
        int ty = (int) Math.floor(player.posY) - 1;
        BlockPos target = new BlockPos(tx, ty, tz);

        if (!world.isBlockLoaded(target) || !world.isAirBlock(target)) return;

        EnumFacing preferred = Math.abs(fx) > Math.abs(fz)
                ? (fx > 0 ? EnumFacing.EAST : EnumFacing.WEST)
                : (fz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
        EnumFacing face = findSupportFace(world, target, preferred);
        if (face == null || mc.playerController == null) return;

        BlockPos clickPos = target.offset(face.getOpposite());
        Vec3 hit = new Vec3(clickPos.getX() + 0.5D + face.getFrontOffsetX() * 0.5D,
                            clickPos.getY() + 0.5D + face.getFrontOffsetY() * 0.5D,
                            clickPos.getZ() + 0.5D + face.getFrontOffsetZ() * 0.5D);

        mc.playerController.onPlayerRightClick(player, world, stack, clickPos, face, hit);
        cooldown = Configs.BRIDGE_INTERVAL.getIntegerValue();
    }

    /** Returns the facing from the clicked neighbour towards the empty target. */
    private static EnumFacing findSupportFace(WorldClient world, BlockPos target, EnumFacing preferred)
    {
        BlockPos back = target.offset(preferred.getOpposite());
        if (world.isBlockLoaded(back) && !world.isAirBlock(back)) return preferred;

        for (EnumFacing facing : SUPPORT_CANDIDATES)
        {
            BlockPos neighbor = target.offset(facing.getOpposite());
            if (world.isBlockLoaded(neighbor) && !world.isAirBlock(neighbor)) return facing;
        }
        return null;
    }

    private static ItemStack getPlaceable(Minecraft mc, EntityPlayerSP player)
    {
        InventoryPlayer inv = player.inventory;
        ItemStack current = inv.getCurrentItem();
        if (isPlaceable(current)) return current;

        for (int i = 0; i < 9; i++)
        {
            ItemStack stack = inv.getStackInSlot(i);
            if (isPlaceable(stack))
            {
                inv.currentItem = i;
                if (mc.getNetHandler() != null)
                {
                    mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(i));
                }
                return null; // wait a tick so the server knows the new held slot
            }
        }
        return null;
    }

    private static boolean isPlaceable(ItemStack stack)
    {
        return stack != null && stack.stackSize > 0 && stack.getItem() instanceof ItemBlock;
    }
}
