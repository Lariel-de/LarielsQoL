package de.lariel.qualityoflife.utility;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;

public class LarielContainerInventoryHelper {
    private static final int PLAYER_INVENTORY_SLOT_COUNT = 36;

    public static boolean isUnsupportedContainer(AbstractContainerMenu menu) {
        return !(menu instanceof ChestMenu) && !(menu instanceof ShulkerBoxMenu);
    }

    public static void refillContainer(ServerPlayer player) {
        var menu = player.containerMenu;
        if (isUnsupportedContainer(menu)) return;

        var containerSlotCount = getContainerSlotCount(menu);
        if (containerSlotCount <= 0) return;

        for (var containerIndex = 0; containerIndex < containerSlotCount; containerIndex++) {
            var containerSlot = menu.slots.get(containerIndex);
            var containerItem = containerSlot.getItem();
            if (containerItem.isEmpty()) continue;

            var capacity = containerSlot.getMaxStackSize(containerItem) - containerItem.getCount();
            for (var playerIndex = containerSlotCount;
                 playerIndex < menu.slots.size() && capacity > 0;
                 playerIndex++) {
                var playerSlot = menu.slots.get(playerIndex);
                var playerItem = playerSlot.getItem();
                if (playerItem.isEmpty() || !containerSlot.mayPlace(playerItem)
                        || !ItemStack.isSameItemSameComponents(containerItem, playerItem)) {
                    continue;
                }

                var moved = Math.min(capacity, playerItem.getCount());
                containerItem.grow(moved);
                containerSlot.setChanged();
                playerItem.shrink(moved);
                playerSlot.setChanged();
                capacity -= moved;

                if (playerItem.isEmpty()) {
                    playerSlot.set(ItemStack.EMPTY);
                }
            }
        }

        player.getInventory().setChanged();
        menu.broadcastChanges();
    }

    public static void takeAllFromContainer(ServerPlayer player) {
        var menu = player.containerMenu;
        if (isUnsupportedContainer(menu)) return;

        var containerSlotCount = getContainerSlotCount(menu);
        for (var containerIndex = 0; containerIndex < containerSlotCount; containerIndex++) {
            var containerSlot = menu.slots.get(containerIndex);
            var containerItem = containerSlot.getItem();
            if (containerItem.isEmpty()) continue;

            player.getInventory().add(containerItem);
            if (containerItem.isEmpty()) {
                containerSlot.set(ItemStack.EMPTY);
            } else {
                containerSlot.setChanged();
            }
        }

        player.getInventory().setChanged();
        menu.broadcastChanges();
    }

    private static int getContainerSlotCount(AbstractContainerMenu menu) {
        return Math.max(0, menu.slots.size() - PLAYER_INVENTORY_SLOT_COUNT);
    }
}
