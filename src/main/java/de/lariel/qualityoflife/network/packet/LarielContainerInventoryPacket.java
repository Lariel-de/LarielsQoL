package de.lariel.qualityoflife.network.packet;

import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.network.packet.base.LarielPacketBase;
import de.lariel.qualityoflife.utility.LarielContainerInventoryHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public class LarielContainerInventoryPacket extends LarielPacketBase {
    public static final StreamCodec<RegistryFriendlyByteBuf, LarielContainerInventoryPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, packet -> packet.takeAll,
                    LarielContainerInventoryPacket::new
            );
    public static final Type<LarielContainerInventoryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LarielsQoL.MOD_ID, "container_inventory_packet"));

    private final boolean takeAll;

    public LarielContainerInventoryPacket(boolean takeAll) {
        super(true);
        this.takeAll = takeAll;
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    protected void handlePacket(IPayloadContext context) {
        var player = (ServerPlayer) context.player();
        if (takeAll) {
            LarielContainerInventoryHelper.takeAllFromContainer(player);
        } else {
            LarielContainerInventoryHelper.refillContainer(player);
        }
    }
}
