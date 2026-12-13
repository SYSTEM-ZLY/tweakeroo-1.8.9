package fi.dy.masa.tweakeroo.tweaks;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.malilib.config.ConfigBoolean;
import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.gui.ConfigGui;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.tweakeroo.config.Configs;
import fi.dy.masa.tweakeroo.config.FeatureToggle;
import fi.dy.masa.tweakeroo.config.Hotkeys;

/**
 * All client-side tweaks, implemented with Forge events only (no Mixin / ASM).
 * Registered on both the Forge and the FML event buses.
 */
public class TweakHandler
{
    private static float savedGamma = -1.0F;
    private static float savedFov = -1.0F;
    private static float savedFlySpeed = -1.0F;

    // These two Minecraft fields are private in 1.8.9. Both the MCP name
    // (dev workspace) and the SRG name (after reobf / at runtime) are tried,
    // because reobfuscation does not rewrite reflection strings.
    private static final Field FIELD_RIGHT_CLICK_DELAY = findField(
            "rightClickDelayTimer", "field_71467_ac");
    private static final Field FIELD_LEFT_CLICK_COUNTER = findField(
            "leftClickCounter", "field_71429_W");

    private static Field findField(String... names)
    {
        for (String name : names)
        {
            try
            {
                Field field = Minecraft.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }
            catch (Exception ignored) {}
        }
        return null;
    }

    private static void setIntField(Object target, Field field, int value)
    {
        if (field == null) return;
        try { field.setInt(target, value); }
        catch (Exception ignored) {}
    }

    private int tickCounter = 0;
    private int fastRightTicks = 0;
    private int placementCount = 0;
    private int placementAnchorY = Integer.MIN_VALUE;
    private boolean hadItemLastTick = false;
    private ItemStack lastHeldItem = null;
    private final Set<Integer> warnedPotions = new HashSet<Integer>();
    private final Set<String> warnedDurability = new HashSet<String>();

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event)
    {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return;

        // Leaving a world: GameSettings are global, so restore what we
        // overrode. The free camera belongs to the old WorldClient and must
        // be dropped, otherwise it becomes the view entity in the next world.
        if (mc.thePlayer == null || mc.theWorld == null)
        {
            this.restoreOnWorldExit(mc);
            return;
        }

        if (event.phase != TickEvent.Phase.END) return;

        this.tickCounter++;
        if (this.tickCounter % 20 == 0) ConfigManager.saveIfHotkeysChanged();
        this.applyGammaOverride(mc);
        this.applyZoom(mc);
        this.applyFastClicks(mc);
        BridgeAssist.onClientTick(mc);
        this.applyHandRestock(mc);
        this.applyHotbarCycle(mc);
        this.applyFakeSneaking(mc);
        this.applyDurabilitySwap(mc);
        this.applyDurabilityWarning(mc);
        this.applyPotionWarning(mc);
        this.applyFlySpeed(mc);
        this.resetPlacementCounter(mc);
        FreeCamera.onClientTick(mc);
        RenderTweaks.onClientTick(mc);

        // The toggle can also be switched from the config GUI, so keep the
        // free-camera state in sync with it here as well.
        if (FeatureToggle.TWEAK_FREE_CAMERA.isEnabled() != FreeCamera.isActive())
        {
            FreeCamera.setEnabled(mc, FeatureToggle.TWEAK_FREE_CAMERA.isEnabled());
        }
    }

    private void restoreOnWorldExit(Minecraft mc)
    {
        if (savedGamma >= 0.0F)
        {
            mc.gameSettings.gammaSetting = savedGamma;
            savedGamma = -1.0F;
        }
        if (savedFov >= 0.0F)
        {
            mc.gameSettings.fovSetting = savedFov;
            savedFov = -1.0F;
        }
        // PlayerCapabilities belongs to the player entity, which is gone.
        savedFlySpeed = -1.0F;
        if (FreeCamera.isActive()) FreeCamera.disable();
    }

    private void applyGammaOverride(Minecraft mc)
    {
        GameSettings gs = mc.gameSettings;
        if (FeatureToggle.TWEAK_GAMMA_OVERRIDE.isEnabled())
        {
            if (savedGamma < 0.0F) savedGamma = gs.gammaSetting;
            gs.gammaSetting = Configs.GAMMA_VALUE.getIntegerValue() / 10.0F;
        }
        else if (savedGamma >= 0.0F)
        {
            gs.gammaSetting = savedGamma;
            savedGamma = -1.0F;
        }
    }

    private void applyZoom(Minecraft mc)
    {
        int key = Hotkeys.ZOOM.getKeyCode();
        boolean down = key != 0 && Keyboard.isKeyDown(key) && mc.currentScreen == null;
        if (FeatureToggle.TWEAK_ZOOM.isEnabled() && down)
        {
            if (savedFov < 0.0F) savedFov = mc.gameSettings.fovSetting;
            mc.gameSettings.fovSetting = Configs.ZOOM_FOV.getIntegerValue();
        }
        else if (savedFov >= 0.0F)
        {
            mc.gameSettings.fovSetting = savedFov;
            savedFov = -1.0F;
        }
    }

    private void applyFastClicks(Minecraft mc)
    {
        if (FeatureToggle.TWEAK_FAST_RIGHT_CLICK.isEnabled())
        {
            // Vanilla sets rightClickDelayTimer = 4 after each placement and
            // decrements it every tick. Instead of clearing it unconditionally
            // (which gives 20 placements/sec), only release it once every N
            // ticks so the rate is configurable. N=1 keeps the original speed.
            int interval = Math.max(1, Configs.FAST_RIGHT_CLICK_INTERVAL.getIntegerValue());
            if (++this.fastRightTicks >= interval)
            {
                this.fastRightTicks = 0;
                setIntField(mc, FIELD_RIGHT_CLICK_DELAY, 0);
            }
        }
        else
        {
            this.fastRightTicks = 0;
        }

        if (FeatureToggle.TWEAK_FAST_LEFT_CLICK.isEnabled()) setIntField(mc, FIELD_LEFT_CLICK_COUNTER, 0);
    }

    /*
     * NOTE on inventory tweaks (hand restock / durability swap / hotbar swap):
     * these edit the CLIENT inventory only. On a remote server the server
     * keeps its own inventory and will win on the next container sync. They
     * behave as visual/convenience helpers there; use them in single player
     * or on a LAN world for the full effect. Sending C0EPacketClickWindow to
     * fake a shift-click would be needed for true server-side sync, which is
     * deliberately not done here because an incorrect window click can
     * duplicate or destroy items.
     */
    private void applyHandRestock(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_HAND_RESTOCK.isEnabled())
        {
            this.hadItemLastTick = false;
            this.lastHeldItem = null;
            return;
        }
        InventoryPlayer inv = mc.thePlayer.inventory;
        ItemStack current = inv.getCurrentItem();

        // Remember what was held so we can restock the SAME item instead of
        // grabbing an arbitrary stack out of the backpack.
        if (current != null) this.lastHeldItem = current.copy();

        // Only refill in the tick right after the held stack ran out; otherwise
        // an intentionally empty hand would be filled again on every tick.
        boolean hadItem = this.hadItemLastTick;
        this.hadItemLastTick = current != null;
        if (!hadItem || current != null) return;
        // Never touch containers: slot mapping would no longer be the player
        // inventory and a window click could move/duplicate the wrong items.
        if (mc.currentScreen != null || mc.playerController == null) return;

        ItemStack wanted = this.lastHeldItem;
        if (wanted == null) return;

        // Find a stack of the same item in the main inventory.
        int source = -1;
        for (int i = 9; i < 36; i++)
        {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack != null && stack.isItemEqual(wanted))
            {
                source = i;
                break;
            }
        }
        if (source < 0) return;

        if (mc.isSingleplayer())
        {
            // Local/LAN: a plain swap is enough and avoids a needless packet.
            inv.setInventorySlotContents(inv.currentItem, inv.getStackInSlot(source));
            inv.setInventorySlotContents(source, null);
        }
        else
        {
            // Remote server: go through the real inventory click path so the
            // server moves the item too. Left-click the source slot to pick it
            // up, then left-click the held slot to put it there. getSlotFromInventory
            // gives the correct container slot index (no hardcoded offsets).
            net.minecraft.inventory.Container container = mc.thePlayer.inventoryContainer;
            net.minecraft.inventory.Slot srcSlot = findPlayerSlot(container, inv, source);
            net.minecraft.inventory.Slot dstSlot = findPlayerSlot(container, inv, inv.currentItem);
            if (srcSlot == null || dstSlot == null) return;
            int windowId = container.windowId;
            // Left-click the source stack to pick it up, then left-click the
            // (empty) hand slot to drop it there. Both go out as C0E packets.
            mc.playerController.windowClick(windowId, srcSlot.slotNumber, 0, 0, mc.thePlayer);
            mc.playerController.windowClick(windowId, dstSlot.slotNumber, 0, 0, mc.thePlayer);
        }
    }

    /**
     * Finds the container slot backing a player-inventory index. Plain ItemStack
     * slots are exact java.lang.Object Slot instances; armor slots are an
     * anonymous Slot subclass that reuses inventory indices 32..35, so matching
     * by class avoids grabbing an armor slot by mistake.
     */
    private static net.minecraft.inventory.Slot findPlayerSlot(
            net.minecraft.inventory.Container container, InventoryPlayer inv, int invIndex)
    {
        for (Object obj : container.inventorySlots)
        {
            if (obj == null || obj.getClass() != net.minecraft.inventory.Slot.class) continue;
            net.minecraft.inventory.Slot slot = (net.minecraft.inventory.Slot) obj;
            if (slot.isHere(inv, invIndex)) return slot;
        }
        return null;
    }

    private void applyHotbarCycle(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_HOTBAR_SLOT_CYCLE.isEnabled()) return;
        // Bridging assist owns the held slot while it is enabled; do not fight it.
        if (FeatureToggle.TWEAK_BRIDGE_ASSIST.isEnabled()) return;
        int interval = Configs.HOTBAR_CYCLE_INTERVAL.getIntegerValue();
        int max = Configs.HOTBAR_CYCLE_MAX.getIntegerValue();
        if (this.tickCounter % interval == 0)
        {
            InventoryPlayer inv = mc.thePlayer.inventory;
            inv.currentItem = (inv.currentItem + 1) % max;
            // 1.8.9 does not sync currentItem when a mod changes it directly;
            // PlayerControllerMP.syncCurrentPlayItem() is private, so send the
            // held-item-change packet ourselves to keep the server in sync.
            if (mc.getNetHandler() != null)
            {
                mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(inv.currentItem));
            }
        }
    }

    private void applyFakeSneaking(Minecraft mc)
    {
        FakeSneaking.onClientTick(mc);
    }

    private void applyDurabilitySwap(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_DURABILITY_SWAP.isEnabled()) return;
        InventoryPlayer inv = mc.thePlayer.inventory;
        ItemStack current = inv.getCurrentItem();
        if (current == null || !current.isItemStackDamageable()) return;

        int remaining = current.getMaxDamage() - current.getItemDamage();
        if (remaining > Configs.DURABILITY_THRESHOLD.getIntegerValue()) return;

        for (int i = 0; i < 36; i++)
        {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack == null || stack == current || stack.getItem() != current.getItem()) continue;
            if ((stack.getMaxDamage() - stack.getItemDamage()) > remaining)
            {
                inv.setInventorySlotContents(inv.currentItem, stack);
                inv.setInventorySlotContents(i, current);
                break;
            }
        }
    }

    private void applyDurabilityWarning(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_DURABILITY_WARNING.isEnabled())
        {
            this.warnedDurability.clear();
            return;
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null || !held.isItemStackDamageable())
        {
            this.warnedDurability.clear();
            return;
        }
        int remaining = held.getMaxDamage() - held.getItemDamage();
        String key = held.getItem().getUnlocalizedName();
        if (remaining <= Configs.DURABILITY_WARN_THRESHOLD.getIntegerValue())
        {
            if (!this.warnedDurability.contains(key))
            {
                InfoUtils.printMessage("\u00a7c装备耐久不足: " + held.getDisplayName() + " 剩余 " + remaining);
                this.warnedDurability.add(key);
            }
        }
        else
        {
            this.warnedDurability.remove(key);
        }
    }

    private void applyPotionWarning(Minecraft mc)
    {
        if (!FeatureToggle.TWEAK_POTION_WARNING.isEnabled()) return;
        List<PotionEffect> effects = new ArrayList<PotionEffect>(mc.thePlayer.getActivePotionEffects());
        Set<Integer> activeIds = new HashSet<Integer>();

        for (PotionEffect effect : effects)
        {
            int id = effect.getPotionID();
            activeIds.add(id);
            if (effect.getDuration() <= 200 && !this.warnedPotions.contains(id))
            {
                InfoUtils.printMessage("药水效果 (ID " + id + ") 将在 10 秒内结束");
                this.warnedPotions.add(id);
            }
            else if (effect.getDuration() > 240)
            {
                this.warnedPotions.remove(id);
            }
        }
        // Effects that expired must be forgotten, or the next potion of the
        // same type would never warn again.
        this.warnedPotions.retainAll(activeIds);
    }

    private void applyFlySpeed(Minecraft mc)
    {
        if (FeatureToggle.TWEAK_FLY_SPEED.isEnabled())
        {
            if (savedFlySpeed < 0.0F) savedFlySpeed = mc.thePlayer.capabilities.getFlySpeed();
            if (mc.thePlayer.capabilities.isFlying)
            {
                mc.thePlayer.capabilities.setFlySpeed(Configs.FLY_SPEED.getIntegerValue() * 0.05F);
            }
        }
        else if (savedFlySpeed >= 0.0F)
        {
            mc.thePlayer.capabilities.setFlySpeed(savedFlySpeed);
            savedFlySpeed = -1.0F;
        }
    }

    private void resetPlacementCounter(Minecraft mc)
    {
        if (!mc.gameSettings.keyBindUseItem.isKeyDown())
        {
            this.placementCount = 0;
            this.placementAnchorY = Integer.MIN_VALUE;
        }
    }

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event)
    {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        if (event.entityPlayer == null || !event.entityPlayer.worldObj.isRemote) return;

        if (FeatureToggle.TWEAK_PLACEMENT_LIMIT.isEnabled())
        {
            int limit = Configs.PLACEMENT_LIMIT.getIntegerValue();
            if (this.placementCount >= limit)
            {
                event.setCanceled(true);
                return;
            }
            this.placementCount++;
        }

        if (FeatureToggle.TWEAK_PLACEMENT_RESTRICTION.isEnabled() && event.pos != null)
        {
            if (this.placementAnchorY == Integer.MIN_VALUE) this.placementAnchorY = event.pos.getY();
            else if (event.pos.getY() != this.placementAnchorY) event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event)
    {
        // RenderTickEvent.END fires right after EntityRenderer.getMouseOver()
        // rebuilt objectMouseOver, so rewriting sideHit here is picked up by
        // the next right-click. Kept separate from ClientTickEvent on purpose.
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
        AccuratePlacement.onRenderTick(mc);
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event)
    {
        // Blocks the GUI "close" (gui == null) that a portal dimension change
        // triggers, while leaving normal ESC/click closes untouched.
        if (RenderTweaks.shouldBlockGuiClose(event.gui))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event)
    {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!FeatureToggle.TWEAK_SHOW_COORDS.isEnabled()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;

        String text = String.format("XYZ: %.1f / %.1f / %.1f   Yaw: %.1f  Pitch: %.1f",
                mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
                mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch);
        mc.fontRendererObj.drawStringWithShadow(text, 4, 4, 0xFFFFFF);

        if (FeatureToggle.TWEAK_HUD_EXTRA.isEnabled())
        {
            long t = mc.theWorld.getWorldTime() % 24000L;
            int hour = (int) ((t / 1000L + 6L) % 24L);
            int minute = (int) ((t % 1000L) * 60L / 1000L);
            String biome = "?";
            try
            {
                biome = mc.theWorld.getBiomeGenForCoords(
                        new BlockPos(mc.thePlayer.posX, 0, mc.thePlayer.posZ)).biomeName;
            }
            catch (Exception ignored) {}
            if (biome == null) biome = "?";
            mc.fontRendererObj.drawStringWithShadow(
                    String.format("FPS: %d  时间: %02d:%02d  群系: %s",
                            Minecraft.getDebugFPS(), hour, minute, biome),
                    4, 16, 0xFFFFFF);

            ItemStack held = mc.thePlayer.getHeldItem();
            if (held != null && held.isItemStackDamageable())
            {
                int left = held.getMaxDamage() - held.getItemDamage();
                int color = left <= Configs.DURABILITY_WARN_THRESHOLD.getIntegerValue() ? 0xFF5555 : 0xAAAAAA;
                mc.fontRendererObj.drawStringWithShadow(
                        "手持耐久: " + left + "/" + held.getMaxDamage(), 4, 28, color);
            }
        }
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event)
    {
        if (!FeatureToggle.TWEAK_CHAT_TIMESTAMP.isEnabled()) return;
        if (event.message == null) return;
        Calendar now = Calendar.getInstance();
        String prefix = String.format("\u00a78[%02d:%02d]\u00a7r ",
                now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
        event.message = new ChatComponentText(prefix).appendSibling(event.message);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event)
    {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.currentScreen != null) return;
        if (!Keyboard.getEventKeyState()) return;
        int code = Keyboard.getEventKey();

        // Config screen works from the main menu too. Right Shift is a fixed
        // alias (so it works even with an older cfg that saved F7), F7 is
        // kept for backwards compatibility, X+C mimics the original mod.
        int configKey = Hotkeys.OPEN_CONFIG_GUI.getKeyCode();
        boolean open = Keyboard.isKeyDown(Keyboard.KEY_X) && Keyboard.isKeyDown(Keyboard.KEY_C);
        if (code != 0 && (code == configKey || code == Keyboard.KEY_RSHIFT || code == Keyboard.KEY_F7))
        {
            open = true;
        }
        if (open)
        {
            this.openConfigGui(mc);
            return;
        }

        // Everything below needs a player in a world.
        if (mc.thePlayer == null || mc.theWorld == null) return;

        int snapKey = Hotkeys.SNAP_AIM.getKeyCode();
        if (code != 0 && code == snapKey)
        {
            if (FeatureToggle.TWEAK_SNAP_AIM.isEnabled())
            {
                EntityPlayerSP player = mc.thePlayer;
                float yawStep = Configs.SNAP_AIM_YAW_STEP.getIntegerValue();
                float pitchStep = Configs.SNAP_AIM_PITCH_STEP.getIntegerValue();
                player.rotationYaw = Math.round(player.rotationYaw / yawStep) * yawStep;
                player.rotationPitch = Math.round(player.rotationPitch / pitchStep) * pitchStep;
            }
            return;
        }

        int swapKey = Hotkeys.HOTBAR_SWAP.getKeyCode();
        if (code != 0 && code == swapKey)
        {
            if (FeatureToggle.TWEAK_HOTBAR_SWAP.isEnabled()) this.swapHotbar(mc);
            return;
        }

        int camKey = Hotkeys.FREE_CAMERA_TOGGLE.getKeyCode();
        if (code != 0 && code == camKey)
        {
            FeatureToggle.TWEAK_FREE_CAMERA.setEnabled(!FeatureToggle.TWEAK_FREE_CAMERA.isEnabled());
            FreeCamera.setEnabled(mc, FeatureToggle.TWEAK_FREE_CAMERA.isEnabled());
            InfoUtils.printMessage("灵魂出窍: " + (FreeCamera.isActive() ? "ON" : "OFF"));
            return;
        }

        for (FeatureToggle toggle : FeatureToggle.values())
        {
            int key = toggle.getKeybind().getKeyCode();
            if (key != 0 && key == code)
            {
                toggle.getConfig().toggle();
                InfoUtils.printMessage(toggle.getDisplayName() + ": " + (toggle.isEnabled() ? "ON" : "OFF"));
                ConfigManager.save();
                if (toggle == FeatureToggle.TWEAK_FREE_CAMERA)
                {
                    FreeCamera.setEnabled(mc, toggle.isEnabled());
                }
                return;
            }
        }
    }

    private void openConfigGui(Minecraft mc)
    {
        mc.displayGuiScreen(new ConfigGui(null, new ConfigGui.HotkeyProvider()
        {
            @Override
            public KeyBinding getHotkey(ConfigBoolean config)
            {
                return FeatureToggle.getHotkey(config);
            }
        }));
    }

    private void swapHotbar(Minecraft mc)
    {
        InventoryPlayer inv = mc.thePlayer.inventory;
        for (int hotbar = 0; hotbar < 9; hotbar++)
        {
            // Swap the hotbar row with the bottom row of the main inventory.
            ItemStack a = inv.getStackInSlot(hotbar);
            ItemStack b = inv.getStackInSlot(27 + hotbar);
            inv.setInventorySlotContents(hotbar, b);
            inv.setInventorySlotContents(27 + hotbar, a);
        }
        InfoUtils.printMessage("已交换热键栏与背包底行");
    }
}
