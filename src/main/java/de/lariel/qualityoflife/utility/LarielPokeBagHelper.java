package de.lariel.qualityoflife.utility;

import com.pixelmonmod.pixelmon.items.PokeBagItem;
import com.pixelmonmod.pixelmon.container.PokeBagContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;

public class LarielPokeBagHelper {
    public static void openFirstPokeBag(ServerPlayer player) {
        var chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chestStack.getItem() instanceof PokeBagItem) {
            openPokeBag(chestStack, player);
            return;
        }

        for (var stack : player.getInventory().items) {
            if (stack.getItem() instanceof PokeBagItem) {
                openPokeBag(stack, player);
                return;
            }
        }

        player.sendSystemMessage(Component.translatable("key.larielsqualityoflife.no_poke_bag_found"));
    }

    public static void refillOpenPokeBag(ServerPlayer player) {
        if (!(player.containerMenu instanceof PokeBagContainer pokeBagMenu)) return;

        var bagStack = findOpenPokeBagStack(player);
        if (bagStack == null) return;

        var refilled = false;
        var bagSlotCount = pokeBagMenu.slots.getFirst().container.getContainerSize();
        for (var bagSlot = 0; bagSlot < bagSlotCount; bagSlot++) {
            var slot = pokeBagMenu.slots.get(bagSlot);
            var bagItem = slot.getItem();
            if (bagItem.isEmpty()) continue;

            var capacity = Math.min(bagItem.getMaxStackSize(), slot.getMaxStackSize()) - bagItem.getCount();
            if (capacity <= 0) continue;

            for (var playerSlot = 0; playerSlot < player.getInventory().items.size() && capacity > 0; playerSlot++) {
                var playerItem = player.getInventory().items.get(playerSlot);
                if (playerItem.isEmpty() || playerItem == bagStack
                        || !ItemStack.isSameItemSameComponents(bagItem, playerItem)) {
                    continue;
                }

                var moved = Math.min(capacity, playerItem.getCount());
                bagItem.grow(moved);
                slot.setChanged();
                playerItem.shrink(moved);
                capacity -= moved;
                refilled = true;

                if (playerItem.isEmpty()) {
                    player.getInventory().items.set(playerSlot, ItemStack.EMPTY);
                }
            }
        }

        if (refilled) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }

    private static ItemStack findOpenPokeBagStack(ServerPlayer player) {
        if (!(player.containerMenu instanceof PokeBagContainer pokeBagMenu)
                || pokeBagMenu.slots.isEmpty()) {
            return null;
        }

        var firstBagSlot = pokeBagMenu.slots.getFirst();
        if (!(firstBagSlot instanceof PokeBagContainer.PokeBagSlot pokeBagSlot)) {
            return null;
        }

        try {
            Field slotField = PokeBagContainer.PokeBagSlot.class.getDeclaredField("slot");
            slotField.setAccessible(true);
            int slot = (int) slotField.get(pokeBagSlot);

            if (slot >= 0 && slot < player.getInventory().items.size()) {
                var stack = player.getInventory().items.get(slot);
                return stack.getItem() instanceof PokeBagItem ? stack : null;
            }

            var chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
            return chestStack.getItem() instanceof PokeBagItem ? chestStack : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static void openPokeBag(ItemStack stack, ServerPlayer player) {
        PokeBagItem.openPokeBag(stack, player);
    }
}
