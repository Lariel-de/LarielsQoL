package de.lariel.qualityoflife.utility;

import com.pixelmonmod.pixelmon.items.PokeBagItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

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

    public static void refillFirstPokeBag(ServerPlayer player) {
        var bagStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(bagStack.getItem() instanceof PokeBagItem)) {
            bagStack = null;
            for (var stack : player.getInventory().items) {
                if (stack.getItem() instanceof PokeBagItem) {
                    bagStack = stack;
                    break;
                }
            }
        }

        if (bagStack == null) {
            player.sendSystemMessage(Component.translatable("key.larielsqualityoflife.no_poke_bag_found"));
            return;
        }

        var bag = PokeBagItem.PokeBag.readFromItemStack(player, bagStack);
        if (bag == null) return;

        var refilled = false;
        for (var bagSlot = 0; bagSlot < bag.getInventory().getContainerSize(); bagSlot++) {
            var bagItem = bag.getInventory().getItem(bagSlot);
            if (bagItem.isEmpty()) continue;

            var capacity = Math.min(bagItem.getMaxStackSize(), bag.getInventory().getMaxStackSize()) - bagItem.getCount();
            if (capacity <= 0) continue;

            for (var playerSlot = 0; playerSlot < player.getInventory().items.size() && capacity > 0; playerSlot++) {
                var playerItem = player.getInventory().items.get(playerSlot);
                if (playerItem.isEmpty() || playerItem == bagStack
                        || !ItemStack.isSameItemSameComponents(bagItem, playerItem)) {
                    continue;
                }

                var moved = Math.min(capacity, playerItem.getCount());
                bagItem.grow(moved);
                playerItem.shrink(moved);
                capacity -= moved;
                refilled = true;

                if (playerItem.isEmpty()) {
                    player.getInventory().items.set(playerSlot, ItemStack.EMPTY);
                }
            }
        }

        if (refilled) {
            bag.writeToStack(bagStack, player.registryAccess());
            player.getInventory().setChanged();
        }
    }

    private static void openPokeBag(ItemStack stack, ServerPlayer player) {
        PokeBagItem.openPokeBag(stack, player);
    }
}
