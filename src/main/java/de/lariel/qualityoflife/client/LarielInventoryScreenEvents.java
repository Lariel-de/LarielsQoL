package de.lariel.qualityoflife.client;

import com.pixelmonmod.pixelmon.container.PokeBagContainer;
import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.network.packet.LarielPokeBagRefillPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = LarielsQoL.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
public class LarielInventoryScreenEvents {
    @SubscribeEvent
    public static void onInventoryScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof PokeBagContainer.Screen screen)) return;

        event.addListener(Button.builder(
                        Component.translatable("inventory.larielsqualityoflife.refill_poke_bag"),
                        button -> PacketDistributor.sendToServer(new LarielPokeBagRefillPacket(true)))
                .bounds(screen.getGuiLeft() + 180, screen.getGuiTop() + 5, 72, 20)
                .build());
    }
}
