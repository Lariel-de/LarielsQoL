package de.lariel.qualityoflife.client.screen;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBallRegistry;
import com.pixelmonmod.pixelmon.api.storage.StorageProxy;
import com.pixelmonmod.pixelmon.client.gui.ScreenHelper;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class LarielPokeBallChangerScreen extends Screen {
    private static final int PANEL_WIDTH = 155;
    private static final int PANEL_HEIGHT = 170;
    private static final int PANEL_GAP = 20;
    private static final int PANEL_TOP = 45;
    private static final int ROW_HEIGHT = 20;
    private static final int LIST_TOP = 20;
    private static final int LIST_BOTTOM = 150;

    private final List<PokemonChoice> pokemonChoices = new ArrayList<>();
    private List<String> availableBalls = new ArrayList<>();
    private Map<String, Integer> ballCounts = Map.of();
    private int selectedPokemonIndex = -1;
    private int selectedBallIndex = -1;
    private int pokemonScroll;
    private int ballScroll;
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
        selectedPokemonIndex = pokemonChoices.isEmpty() ? -1 : 0;
        selectedBallIndex = availableBalls.isEmpty() ? -1 : 0;
        applyButton = Button.builder(Component.translatable("pokeballchanger.larielsqualityoflife.apply"), button -> apply())
                .size(100, 20)
                .pos(width / 2 - 50, PANEL_TOP + PANEL_HEIGHT + 8)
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
        for (Pokemon pokemon : team) {
            pokemonChoices.add(new PokemonChoice(pokemon,
                    pokemon.getSpecies().getTranslatedName().getString()));
        }
    }

    private void loadAvailableBalls() {
        var player = Minecraft.getInstance().player;
        ballCounts = player == null ? Map.of() : LarielPokeBallInventory.getBallCounts(player);
        availableBalls = PokeBallRegistry.getAll().stream()
                .map(com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBall::getName)
                .filter(ballId -> ballCounts.getOrDefault(ballId, 0) > 0)
                .sorted((first, second) -> ballName(first).compareToIgnoreCase(ballName(second)))
                .toList();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xAA000000);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelX = (width - PANEL_WIDTH * 2 - PANEL_GAP) / 2;
        renderPokemonPanel(graphics, panelX, mouseX, mouseY);
        renderBallPanel(graphics, panelX + PANEL_WIDTH + PANEL_GAP, mouseX, mouseY);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (statusMessage != null && System.currentTimeMillis() < statusUntil) {
            graphics.drawCenteredString(font, statusMessage, width / 2, height - 25, statusColor);
        }
    }

    private void renderPokemonPanel(GuiGraphics graphics, int x, int mouseX, int mouseY) {
        int y = PANEL_TOP;
        graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xAA000000);
        graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.pokemon"),
                x + 6, y + 6, 0xFFFFFF);

        int visibleRows = visibleRows();
        int visibleEnd = Math.min(pokemonChoices.size(), pokemonScroll + visibleRows);
        for (int index = pokemonScroll; index < visibleEnd; index++) {
            int rowY = y + LIST_TOP + (index - pokemonScroll) * ROW_HEIGHT;
            boolean hovered = mouseX >= x && mouseX < x + PANEL_WIDTH
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (index == selectedPokemonIndex || hovered) {
                graphics.fill(x + 3, rowY, x + PANEL_WIDTH - 3, rowY + ROW_HEIGHT, 0x664A90E2);
            }

            Pokemon pokemon = pokemonChoices.get(index).pokemon();
            ScreenHelper.drawImageQuad(pokemon.getSprite(), graphics, x + 5, rowY + 2,
                    16, 16, 0, 0, 1, 1, 1);
            String label = (index + 1) + ". " + pokemonChoices.get(index).label();
            graphics.drawString(font, font.plainSubstrByWidth(label, PANEL_WIDTH - 30),
                    x + 25, rowY + 6, 0xFFFFFF);
        }

        if (pokemonChoices.isEmpty()) {
            graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.nopokemon"),
                    x + 6, y + LIST_TOP + 4, 0xAAAAAA);
        }
        renderScrollIndicator(graphics, x + PANEL_WIDTH - 5, y, pokemonScroll, pokemonChoices.size());
    }

    private void renderBallPanel(GuiGraphics graphics, int x, int mouseX, int mouseY) {
        int y = PANEL_TOP;
        graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xAA000000);
        graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.pokeball"),
                x + 6, y + 6, 0xFFFFFF);

        int visibleRows = visibleRows();
        int visibleEnd = Math.min(availableBalls.size(), ballScroll + visibleRows);
        for (int index = ballScroll; index < visibleEnd; index++) {
            int rowY = y + LIST_TOP + (index - ballScroll) * ROW_HEIGHT;
            boolean hovered = mouseX >= x && mouseX < x + PANEL_WIDTH
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (index == selectedBallIndex || hovered) {
                graphics.fill(x + 3, rowY, x + PANEL_WIDTH - 3, rowY + ROW_HEIGHT, 0x664A90E2);
            }

            String ballId = availableBalls.get(index);
            var ball = findBall(ballId);
            if (ball == null) continue;

            graphics.renderItem(PokeBallItem.of(ball), x + 5, rowY + 2);
            String label = font.plainSubstrByWidth(ball.getTranslatedName().getString(), PANEL_WIDTH - 55);
            graphics.drawString(font, label, x + 25, rowY + 6, 0xFFFFFF);
            graphics.drawString(font, "x" + ballCounts.getOrDefault(ballId, 0),
                    x + PANEL_WIDTH - 30, rowY + 6, 0xFFFFFF);
        }

        if (availableBalls.isEmpty()) {
            graphics.drawString(font, Component.translatable("pokeballchanger.larielsqualityoflife.noballs"),
                    x + 6, y + LIST_TOP + 4, 0xAAAAAA);
        }
        renderScrollIndicator(graphics, x + PANEL_WIDTH - 5, y, ballScroll, availableBalls.size());
    }

    private void renderScrollIndicator(GuiGraphics graphics, int x, int panelY, int scroll, int size) {
        int visibleRows = visibleRows();
        if (size <= visibleRows) return;
        int trackTop = panelY + LIST_TOP;
        int trackHeight = LIST_BOTTOM - LIST_TOP;
        int thumbHeight = Math.max(12, trackHeight * visibleRows / size);
        int maxScroll = size - visibleRows;
        int thumbTop = trackTop + (trackHeight - thumbHeight) * scroll / maxScroll;
        graphics.fill(x, trackTop, x + 2, trackTop + trackHeight, 0x66888888);
        graphics.fill(x, thumbTop, x + 2, thumbTop + thumbHeight, 0xFFDDDDDD);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseY >= PANEL_TOP + LIST_TOP && mouseY < PANEL_TOP + LIST_BOTTOM) {
            int panelX = (width - PANEL_WIDTH * 2 - PANEL_GAP) / 2;
            int row = (int) (mouseY - PANEL_TOP - LIST_TOP) / ROW_HEIGHT;
            if (mouseX >= panelX && mouseX < panelX + PANEL_WIDTH) {
                int index = pokemonScroll + row;
                if (index < pokemonChoices.size()) {
                    selectedPokemonIndex = index;
                    updateApplyButtonState();
                    return true;
                }
            } else if (mouseX >= panelX + PANEL_WIDTH + PANEL_GAP
                    && mouseX < panelX + PANEL_WIDTH * 2 + PANEL_GAP) {
                int index = ballScroll + row;
                if (index < availableBalls.size()) {
                    selectedBallIndex = index;
                    updateApplyButtonState();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int panelX = (width - PANEL_WIDTH * 2 - PANEL_GAP) / 2;
        if (mouseY < PANEL_TOP + LIST_TOP || mouseY >= PANEL_TOP + LIST_BOTTOM) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        if (mouseX >= panelX && mouseX < panelX + PANEL_WIDTH) {
            pokemonScroll = clampScroll(pokemonScroll, pokemonChoices.size(), scrollY);
            return true;
        }
        if (mouseX >= panelX + PANEL_WIDTH + PANEL_GAP
                && mouseX < panelX + PANEL_WIDTH * 2 + PANEL_GAP) {
            ballScroll = clampScroll(ballScroll, availableBalls.size(), scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int clampScroll(int current, int size, double scrollY) {
        return Math.clamp(current - (int) Math.signum(scrollY), 0, Math.max(0, size - visibleRows()));
    }

    private static int visibleRows() {
        return (LIST_BOTTOM - LIST_TOP) / ROW_HEIGHT;
    }

    private void apply() {
        PokemonChoice pokemon = selectedPokemon();
        String ballId = selectedBallId();
        if (pokemon == null || ballId == null || requestPending) return;
        requestPending = true;
        updateApplyButtonState();
        PacketDistributor.sendToServer(new LarielPokeBallChangerApplyPacket(pokemon.pokemon().getUUID(), ballId));
    }

    public void refreshAfterApply(boolean success) {
        if (!success) {
            requestPending = false;
            updateApplyButtonState();
            return;
        }

        PokemonChoice selectedPokemon = selectedPokemon();
        String selectedBall = selectedBallId();
        if (selectedPokemon != null && selectedBall != null) {
            var ball = findBall(selectedBall);
            if (ball != null) selectedPokemon.pokemon().setBall(ball);
            ballCounts = new java.util.LinkedHashMap<>(ballCounts);
            ballCounts.computeIfPresent(selectedBall, (id, count) -> count - 1);
        }

        availableBalls = availableBalls.stream()
                .filter(ball -> ballCounts.getOrDefault(ball, 0) > 0)
                .toList();
        selectedBallIndex = selectedBall == null ? -1 : availableBalls.indexOf(selectedBall);
        if (selectedBallIndex < 0 && !availableBalls.isEmpty()) selectedBallIndex = 0;
        requestPending = false;
        updateApplyButtonState();
    }

    public void showStatus(Component message, int durationTicks, boolean success) {
        statusMessage = message;
        statusColor = success ? 0xFF55FF55 : 0xFFFF5555;
        statusUntil = System.currentTimeMillis() + durationTicks * 50L;
    }

    private void updateApplyButtonState() {
        if (applyButton == null) return;
        PokemonChoice pokemon = selectedPokemon();
        String ballId = selectedBallId();
        applyButton.active = !requestPending && pokemon != null && ballId != null
                && findBall(ballId) != null && !findBall(ballId).equals(pokemon.pokemon().getBall());
    }

    private PokemonChoice selectedPokemon() {
        return selectedPokemonIndex >= 0 && selectedPokemonIndex < pokemonChoices.size()
                ? pokemonChoices.get(selectedPokemonIndex) : null;
    }

    private String selectedBallId() {
        return selectedBallIndex >= 0 && selectedBallIndex < availableBalls.size()
                ? availableBalls.get(selectedBallIndex) : null;
    }

    private static String ballName(String ballId) {
        var ball = findBall(ballId);
        return ball == null ? ballId : ball.getTranslatedName().getString();
    }

    private static com.pixelmonmod.pixelmon.api.pokemon.item.pokeball.PokeBall findBall(String ballId) {
        return PokeBallRegistry.getAll().stream()
                .filter(ball -> ball.getName().equals(ballId))
                .findFirst().orElse(null);
    }

    private record PokemonChoice(Pokemon pokemon, String label) {
    }
}
