package de.lariel.qualityoflife.capture;

import com.pixelmonmod.pixelmon.api.events.PixelmonFaintEvent;
import com.pixelmonmod.pixelmon.api.events.battles.AttackEvent;
import com.pixelmonmod.pixelmon.api.events.battles.BattleEndEvent;
import com.pixelmonmod.pixelmon.api.events.battles.BattleStartedEvent;
import com.pixelmonmod.pixelmon.battles.BattleRegistry;
import com.pixelmonmod.pixelmon.battles.controller.BattleController;
import com.pixelmonmod.pixelmon.battles.controller.participants.BattleParticipant;
import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.network.packet.LarielIWantStatusPacket;
import de.lariel.qualityoflife.network.server.LarielNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import org.apache.logging.log4j.Logger;

import java.util.*;

public final class LarielIWantService {
    private static final LarielIWantService INSTANCE = new LarielIWantService();
    private static final Logger logger = LarielsQoL.getLogger();
    private final Map<BattleController, BattleState> battles = new IdentityHashMap<>();

    private LarielIWantService() {
    }

    public static LarielIWantService getInstance() {
        return INSTANCE;
    }

    @SubscribeEvent
    public void onBattleStarted(BattleStartedEvent.Post event) {
        var state = new BattleState(event.getBattleController());
        battles.put(event.getBattleController(), state);

        sendState(state);
    }

    @SubscribeEvent
    public void onBattleEnded(BattleEndEvent event) {
        battles.remove(event.getBattleController());

        for (var player : event.getPlayers()) {
            if (player instanceof ServerPlayer serverPlayer) {
                LarielNetwork.sendToClient(serverPlayer, LarielIWantStatusPacket.empty());
            }
        }
    }

    @SubscribeEvent
    public void onDamage(AttackEvent.Damage event) {
        var state = battles.get(event.getBattleController());
        if (state == null || state.protectedPokemon == null
                || !state.protectedPokemon.equals(event.target.getPokemonUUID())) {
            return;
        }

        var maxDamage = event.target.getHealth() - 1.0D;
        event.damage = maxDamage <= 0.0D ? 0.0D : Math.min(event.damage, maxDamage);
    }

    @SubscribeEvent
    public void onProtectedPokemonFaint(PixelmonFaintEvent.Pre event) {
        var pokemon = event.getPokemon();
        if (!isProtected(pokemon.getUUID())) {
            return;
        }

        pokemon.setHealth(1);
        event.setCanceled(true);
    }

    public void synchronize(ServerPlayer player) {
        var state = findOrCreateState(player);
        LarielNetwork.sendToClient(
                player,
                state == null
                        ? LarielIWantStatusPacket.empty()
                        : new LarielIWantStatusPacket(state.wildTargets, state.protectedPokemon)
        );
    }

    public void toggle(ServerPlayer player, UUID targetUuid) {
        var state = findOrCreateState(player);

        if (state == null) {
            return;
        }

        if (!state.wildTargets.contains(targetUuid)) {
            logger.warn(
                    "I want it: Could not resolve target {} in current battle",
                    targetUuid
            );
            return;
        }

        state.protectedPokemon =
                targetUuid.equals(state.protectedPokemon)
                        ? null
                        : targetUuid;

        logger.info(
                "I want it: Protected Pokemon changed to {}",
                state.protectedPokemon
        );

        sendState(state);
    }

    private BattleState findOrCreateState(ServerPlayer player) {
        var battleController = BattleRegistry.getBattle(player);
        if (battleController == null) {
            return null;
        }

        var state = battles.computeIfAbsent(battleController, BattleState::new);
        state.refreshWildTargets();
        return state.players.contains(player) ? state : null;
    }

    private boolean isProtected(UUID pokemonUuid) {
        for (var state : battles.values()) {
            if (pokemonUuid.equals(state.protectedPokemon)) {
                return true;
            }
        }
        return false;
    }

    private void sendState(BattleState state) {
        for (var player : state.players) {
            LarielNetwork.sendToClient(player, new LarielIWantStatusPacket(
                    state.wildTargets,
                    state.protectedPokemon
            ));
        }
    }

    private static final class BattleState {
        private final List<UUID> wildTargets = new ArrayList<>();
        private final List<ServerPlayer> players = new ArrayList<>();
        private final BattleController battleController;
        private UUID protectedPokemon;

        private BattleState(BattleController battleController) {
            this.battleController = battleController;
            for (var participant : battleController.getParticipants(p -> true)) {
                addPlayer(participant);
            }

            refreshWildTargets();
        }

        private void refreshWildTargets() {
            wildTargets.clear();
            var hasTrainer = !battleController.getParticipants(BattleParticipant::isTrainer).isEmpty();
            if (hasTrainer) {
                protectedPokemon = null;
                return;
            }

            for (var participant : battleController.getParticipants(p -> true)) {
                if (participant.isPlayer()) {
                    continue;
                }

                for (var pokemon : participant.controlledPokemon) {
                    if (pokemon.isWildPokemon() && !pokemon.isBoss()
                            && !wildTargets.contains(pokemon.getPokemonUUID())) {
                        wildTargets.add(pokemon.getPokemonUUID());
                    }
                }
            }

            if (protectedPokemon != null && !wildTargets.contains(protectedPokemon)) {
                protectedPokemon = null;
            }
        }

        private void addPlayer(BattleParticipant participant) {
            if (participant.getEntity() instanceof ServerPlayer player && !players.contains(player)) {
                players.add(player);
            }
        }
    }
}
