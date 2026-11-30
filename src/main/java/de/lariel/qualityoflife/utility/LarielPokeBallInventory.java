package de.lariel.qualityoflife.utility;

import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBall;
import com.pixelmonmod.pixelmon.items.PokeBallItem;
import com.pixelmonmod.pixelmon.items.PokeBallPart;
import com.pixelmonmod.pixelmon.items.PokeBagItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class LarielPokeBallInventory {
    private LarielPokeBallInventory() {
    }

    public static Map<String, Integer> getBallCounts(Player player) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        forEachPlayerStack(player, stack -> addBallCount(stack, counts));
        forEachPokeBag(player, bag -> {
            for (int slot = 0; slot < bag.getInventory().getContainerSize(); slot++) {
                addBallCount(bag.getInventory().getItem(slot), counts);
            }
        });
        return counts;
    }

    public static boolean consumeBall(ServerPlayer player, String pokeBallId) {
        for (ItemStack stack : getPlayerStacks(player)) {
            if (isBall(stack, pokeBallId)) {
                stack.shrink(1);
                player.getInventory().setChanged();
                return true;
            }
        }

        for (ItemStack bagStack : getPlayerStacks(player)) {
            if (!(bagStack.getItem() instanceof PokeBagItem)) continue;
            var bag = PokeBagItem.PokeBag.readFromItemStack(player, bagStack);
            if (bag == null) continue;

            for (int slot = 0; slot < bag.getInventory().getContainerSize(); slot++) {
                ItemStack stack = bag.getInventory().getItem(slot);
                if (isBall(stack, pokeBallId)) {
                    stack.shrink(1);
                    if (stack.isEmpty()) bag.getInventory().setItem(slot, ItemStack.EMPTY);
                    bag.writeToStack(bagStack, player.registryAccess());
                    player.getInventory().setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    private static void addBallCount(ItemStack stack, Map<String, Integer> counts) {
        if (stack.isEmpty() || !(stack.getItem() instanceof PokeBallItem)) return;
        PokeBallPart.getPokeBall(stack).ifPresent(ball ->
                counts.merge(ball.getName(), stack.getCount(), Integer::sum));
    }

    private static boolean isBall(ItemStack stack, String pokeBallId) {
        return !stack.isEmpty() && stack.getItem() instanceof PokeBallItem
                && PokeBallPart.getPokeBall(stack).map(PokeBall::getName).filter(pokeBallId::equals).isPresent();
    }

    private static void forEachPlayerStack(Player player, Consumer<ItemStack> action) {
        for (ItemStack stack : getPlayerStacks(player)) action.accept(stack);
    }

    private static void forEachPokeBag(Player player, Consumer<PokeBagItem.PokeBag> action) {
        for (ItemStack stack : getPlayerStacks(player)) {
            if (stack.getItem() instanceof PokeBagItem) {
                var bag = PokeBagItem.PokeBag.readFromItemStack(player, stack);
                if (bag != null) action.accept(bag);
            }
        }
    }

    private static Iterable<ItemStack> getPlayerStacks(Player player) {
        return () -> java.util.stream.Stream.concat(
                        java.util.stream.Stream.concat(player.getInventory().items.stream(), player.getInventory().armor.stream()),
                        player.getInventory().offhand.stream())
                .iterator();
    }
}
