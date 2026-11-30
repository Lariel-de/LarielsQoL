package de.lariel.qualityoflife.client.screen;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBall;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBallRegistry;
import com.pixelmonmod.pixelmon.api.storage.StorageProxy;
import com.pixelmonmod.pixelmon.client.gui.npc.widget.DropDownWidget;
import com.pixelmonmod.pixelmon.items.PokeBallItem;
import de.lariel.qualityoflife.network.packet.LarielPokeBallChangerApplyPacket;
import de.lariel.qualityoflife.utility.LarielPokeBallInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class LarielPokeBallChangerScreen extends Screen {
    private final List<PokemonChoice> pokemonChoices = new ArrayList<>();
    private List<PokeBall> availableBalls = new ArrayList<>();
    private Map<String, Integer> ballCounts = Map.of();
    private DropDownWidget<PokemonChoice> pokemonDropDown;
    private DropDownWidget<PokeBall> ballDropDown;
    private Button applyButton;
    private Component statusMessage;
    private long statusUntil;
    private int statusColor = 0xFFFFFFFF;
    private boolean requestPending;

    public LarielPokeBallChangerScreen() {
        super(Component.translatable("pokeballchanger.larielsqualityoflife.title"));
    }

    @Override
    protected void init() {
        super.init();
        loadPokemon();
        loadAvailableBalls();

        int panelX = (width - 340) / 2;
        int panelY = 45;

        pokemonDropDown = new DropDownWidget<>(panelX + 15, panelY + 25, 150, 20);
        pokemonDropDown.setOptionConverter(choice -> choice == null ? "" : choice.label());
        pokemonDropDown.setOptions(new ArrayList<>(pokemonChoices), pokemonChoices.isEmpty() ? null : pokemonChoices.getFirst());
        pokemonDropDown.setOrdered();
        pokemonDropDown.setOnSelected(choice -> updateApplyButtonState());
        addRenderableWidget(pokemonDropDown);

        ballDropDown = new DropDownWidget<>(panelX + 175, panelY + 25, 150, 20);
        ballDropDown.setOptionConverter(ball -> ball == null ? ""
                : ball.getTranslatedName().getString() + " x" + ballCounts.get(ball.getName()));
        ballDropDown.setOptions(new ArrayList<>(availableBalls), availableBalls.isEmpty() ? null : availableBalls.getFirst());
        ballDropDown.setOrdered();
        ballDropDown.setOnSelected(ball -> updateApplyButtonState());
        addRenderableWidget(ballDropDown);

        applyButton = Button.builder(Component.translatable("pokeballchanger.larielsqualityoflife.apply"), button -> apply())
                .size(100, 20)
                .pos(width / 2 - 50, panelY + 75)
                .build();
        addRenderableWidget(applyButton);
        updateApplyButtonState();
    }

    private void loadPokemon() {
        pokemonChoices.clear();
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var storage = StorageProxy.getPartyNow(player.getUUID());
        if (storage == null) return;

        var team = storage.getTeam(Objects::nonNull);
        for (int index = 0; index < team.size(); index++) {
            Pokemon pokemon = team.get(index);
            pokemonChoices.add(new PokemonChoice(pokemon,
                    (index + 1) + ". " + pokemon.getSpecies().getTranslatedName().getString()));
        }
    }

    private void loadAvailableBalls() {
        var player = Minecraft.getInstance().player;
        ballCounts = player == null ? Map.of() : LarielPokeBallInventory.getBallCounts(player);
        availableBalls = PokeBallRegistry.getAll().stream()
                .filter(ball -> ballCounts.getOrDefault(ball.getName(), 0) > 0)
                .sorted(Comparator.comparing(ball -> ball.getTranslatedName().getString()))
                .toList();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelX = (width - 340) / 2;
        int panelY = 45;
        graphics.fill(panelX, panelY, panelX + 340, panelY + 110, 0xAA000000);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.pokemon"), panelX + 15, panelY + 10, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.pokeball"), panelX + 175, panelY + 10, 0xFFFFFF);

        PokemonChoice selectedPokemon = pokemonDropDown == null ? null : pokemonDropDown.getSelected();
        PokeBall selectedBall = ballDropDown == null ? null : ballDropDown.getSelected();
        if (selectedPokemon != null) {
            graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.currentball",
                    selectedPokemon.pokemon().getBall().getTranslatedName()), panelX + 15, panelY + 55, 0xCCCCCC);
        } else {
            graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.nopokemon"),
                    panelX + 15, panelY + 55, 0xAAAAAA);
        }
        if (selectedBall != null) {
            graphics.renderItem(PokeBallItem.of(selectedBall), panelX + 250, panelY + 55);
            graphics.drawString(font, "x1", panelX + 271, panelY + 60, 0xFFFFFF);
        } else {
            graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.noballs"),
                    panelX + 175, panelY + 55, 0xAAAAAA);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
        if (statusMessage != null && System.currentTimeMillis() < statusUntil) {
            graphics.drawCenteredString(font, statusMessage, width / 2, height - 25, statusColor);
        }
    }

    private void apply() {
        PokemonChoice pokemon = pokemonDropDown.getSelected();
        PokeBall ball = ballDropDown.getSelected();
        if (pokemon == null || ball == null || requestPending) return;
        requestPending = true;
        updateApplyButtonState();
        PacketDistributor.sendToServer(new LarielPokeBallChangerApplyPacket(pokemon.pokemon().getUUID(), ball.getName()));
    }

    public void refreshAfterApply(boolean success) {
        if (!success) {
            requestPending = false;
            updateApplyButtonState();
            return;
        }

        PokemonChoice selectedPokemon = pokemonDropDown.getSelected();
        PokeBall selectedBall = ballDropDown.getSelected();
        if (selectedPokemon != null && selectedBall != null) {
            selectedPokemon.pokemon().setBall(selectedBall);
            ballCounts = new java.util.LinkedHashMap<>(ballCounts);
            ballCounts.computeIfPresent(selectedBall.getName(), (id, count) -> count - 1);
        }

        availableBalls = PokeBallRegistry.getAll().stream()
                .filter(ball -> ballCounts.getOrDefault(ball.getName(), 0) > 0)
                .sorted(Comparator.comparing(ball -> ball.getTranslatedName().getString()))
                .toList();
        if (pokemonDropDown != null) {
            pokemonDropDown.setOptions(new ArrayList<>(pokemonChoices), selectedPokemon);
        }
        if (ballDropDown != null) {
            PokeBall nextSelectedBall = availableBalls.contains(selectedBall)
                    ? selectedBall : availableBalls.isEmpty() ? null : availableBalls.getFirst();
            ballDropDown.setOptions(new ArrayList<>(availableBalls), nextSelectedBall);
        }
        requestPending = false;
        updateApplyButtonState();
    }

    public void showStatus(Component message, int durationTicks, boolean success) {
        statusMessage = message;
        statusColor = success ? 0xFF55FF55 : 0xFFFF5555;
        statusUntil = System.currentTimeMillis() + durationTicks * 50L;
    }

    private void updateApplyButtonState() {
        if (applyButton == null || pokemonDropDown == null || ballDropDown == null) return;
        PokemonChoice pokemon = pokemonDropDown.getSelected();
        PokeBall ball = ballDropDown.getSelected();
        applyButton.active = !requestPending && pokemon != null && ball != null
                && !ball.equals(pokemon.pokemon().getBall());
    }

    private record PokemonChoice(Pokemon pokemon, String label) {
    }
}
