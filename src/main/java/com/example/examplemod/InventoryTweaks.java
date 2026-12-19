package com.example.examplemod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Inventory tweaks: hand restock, durability swap/warning, hotbar cycle. */
public final class InventoryTweaks
{
    private static int cycleTicks = 0;
    private static int warnedSlot = -1;

    private InventoryTweaks() {}

    public static void onTick(Minecraft mc)
    {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        Inventory inv = player.getInventory();

        ItemStack held = inv.getSelectedItem();

        // --- Hand restock: if held slot is empty, pull a block/item from inventory ---
        if (TweakConfig.on("handRestock") && held.isEmpty())
        {
            for (int i = 0; i < inv.getContainerSize(); i++)
            {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty())
                {
                    inv.setItem(inv.getSelectedSlot(), s.copy());
                    inv.setItem(i, ItemStack.EMPTY);
                    break;
                }
            }
        }

        // --- Durability warning: warn once when held item gets low ---
        if (TweakConfig.on("durabilityWarning"))
        {
            int threshold = TweakConfig.num("durabilityWarnThreshold");
            if (!held.isEmpty() && held.isDamageableItem())
            {
                int remaining = held.getMaxDamage() - held.getDamageValue();
                int slot = inv.getSelectedSlot();
                if (remaining <= threshold && remaining > 0 && warnedSlot != slot)
                {
                    mc.player.displayClientMessage(Component.literal("耐久警告: " + held.getHoverName().getString() + " 剩余 " + remaining), false);
                    warnedSlot = slot;
                }
            }
            if (held.isEmpty() || !held.isDamageableItem()) warnedSlot = -1;
        }

        // --- Low durability swap: replace with same item from inventory ---
        if (TweakConfig.on("durabilitySwap") && !held.isEmpty() && held.isDamageableItem())
        {
            int threshold = TweakConfig.num("durabilityThreshold");
            int remaining = held.getMaxDamage() - held.getDamageValue();
            if (remaining <= threshold)
            {
                for (int i = 0; i < inv.getContainerSize(); i++)
                {
                    ItemStack s = inv.getItem(i);
                    if (!s.isEmpty() && s.getItem() == held.getItem() && s != held)
                    {
                        int sel = inv.getSelectedSlot();
                        inv.setItem(sel, s.copy());
                        inv.setItem(i, held.copy());
                        break;
                    }
                }
            }
        }

        // --- Hotbar swap: swap the hotbar (0-8) with the inventory row 9-17 ---
        if (TweakConfig.on("hotbarSwap") && Tweakeroo1211.keyDown("hotbarSwap"))
        {
            KeyMapping km = Tweakeroo1211.KEYS.get("hotbarSwap");
            if (km != null && km.consumeClick())
            {
                for (int i = 0; i < 9; i++)
                {
                    ItemStack a = inv.getItem(i);
                    ItemStack b = inv.getItem(9 + i);
                    inv.setItem(i, b);
                    inv.setItem(9 + i, a);
                }
            }
        }

        // --- Hotbar cycle: periodically switch selected slot ---
        if (TweakConfig.on("hotbarSlotCycle"))
        {
            int interval = Math.max(1, TweakConfig.num("hotbarCycleInterval"));
            int max = Math.max(1, Math.min(9, TweakConfig.num("hotbarCycleMax")));
            if (++cycleTicks >= interval)
            {
                cycleTicks = 0;
                int next = (inv.getSelectedSlot() + 1) % max;
                inv.setSelectedSlot(next);
            }
        }
        else
        {
            cycleTicks = 0;
        }
    }
}
