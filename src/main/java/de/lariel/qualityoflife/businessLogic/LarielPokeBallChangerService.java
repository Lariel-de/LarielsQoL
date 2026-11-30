package de.lariel.qualityoflife.businessLogic;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBall;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBallRegistry;
import com.pixelmonmod.pixelmon.api.storage.StorageProxy;
import de.lariel.qualityoflife.network.packet.LarielPokeBallChangerStatusPacket;
import de.lariel.qualityoflife.network.server.LarielNetwork;
import de.lariel.qualityoflife.utility.LarielPokeBallInventory;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class LarielPokeBallChangerService {
    private LarielPokeBallChangerService() {
    }

    public static void apply(ServerPlayer player, UUID pokemonId, String pokeBallId) {
        var storage = StorageProxy.getPartyNow(player.getUUID());
        if (storage == null) {
            sendStatus(player, "pokeballchanger.larielsqualityoflife.pokemonunavailable", false);
            return;
        }

        Pokemon pokemon = storage.getTeam(p -> p != null && p.getUUID().equals(pokemonId))
                .stream().findFirst().orElse(null);
        if (pokemon == null) {
            sendStatus(player, "pokeballchanger.larielsqualityoflife.pokemonunavailable", false);
            return;
        }

        PokeBall pokeBall = PokeBallRegistry.getAll().stream()
                .filter(ball -> ball.getName().equals(pokeBallId))
                .findFirst().orElse(null);
        if (pokeBall == null || LarielPokeBallInventory.getBallCounts(player).getOrDefault(pokeBallId, 0) <= 0) {
            sendStatus(player, "pokeballchanger.larielsqualityoflife.ballunavailable", false);
            return;
        }

        if (pokeBall.equals(pokemon.getBall())) {
            sendStatus(player, "pokeballchanger.larielsqualityoflife.sameball", false);
            return;
        }

        if (!LarielPokeBallInventory.consumeBall(player, pokeBallId)) {
            sendStatus(player, "pokeballchanger.larielsqualityoflife.ballunavailable", false);
            return;
        }

        pokemon.setBall(pokeBall);
        storage.set(pokemon.getPosition(), pokemon);
        sendStatus(player, "pokeballchanger.larielsqualityoflife.applied", true);
    }

    private static void sendStatus(ServerPlayer player, String message, boolean success) {
        LarielNetwork.sendToClient(player, new LarielPokeBallChangerStatusPacket(message, success));
    }
}
