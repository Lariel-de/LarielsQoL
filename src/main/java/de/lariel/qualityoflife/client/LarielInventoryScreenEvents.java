package de.lariel.qualityoflife.client;

import com.pixelmonmod.pixelmon.container.PokeBagContainer;
import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.network.packet.LarielContainerInventoryPacket;
import de.lariel.qualityoflife.network.packet.LarielPokeBagRefillPacket;
import de.lariel.qualityoflife.utility.LarielContainerInventoryHelper;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = LarielsQoL.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public class LarielInventoryScreenEvents {
    @SubscribeEvent
    public static void onInventoryScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof PokeBagContainer.Screen screen) {
            event.addListener(Button.builder(
                            Component.translatable("inventory.larielsqualityoflife.refill_poke_bag"),
                            button -> PacketDistributor.sendToServer(new LarielPokeBagRefillPacket(true)))
                    .bounds(screen.getGuiLeft() + 180, screen.getGuiTop() + 5, 72, 20)
                    .build());
            return;
        }

        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || LarielContainerInventoryHelper.isUnsupportedContainer(screen.getMenu())) {
            return;
        }

        event.addListener(Button.builder(
                        Component.translatable("inventory.larielsqualityoflife.refill_container"),
                        button -> PacketDistributor.sendToServer(new LarielContainerInventoryPacket(false)))
                .bounds(screen.getGuiLeft() + 180, screen.getGuiTop() + 5, 72, 20)
                .build());
        event.addListener(Button.builder(
                        Component.translatable("inventory.larielsqualityoflife.take_all_from_container"),
                        button -> PacketDistributor.sendToServer(new LarielContainerInventoryPacket(true)))
                .bounds(screen.getGuiLeft() + 180, screen.getGuiTop() + 28, 72, 20)
                .build());
    }
}
