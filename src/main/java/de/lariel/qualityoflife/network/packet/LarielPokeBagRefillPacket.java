package de.lariel.qualityoflife.network.packet;

import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.network.packet.base.LarielPacketBase;
import de.lariel.qualityoflife.utility.LarielPokeBagHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public class LarielPokeBagRefillPacket extends LarielPacketBase {
    public static final StreamCodec<RegistryFriendlyByteBuf, LarielPokeBagRefillPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, packet -> packet.sync,
                    LarielPokeBagRefillPacket::new
            );
    public static final Type<LarielPokeBagRefillPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LarielsQoL.MOD_ID, "poke_bag_refill_packet"));

    public LarielPokeBagRefillPacket(boolean sync) {
        super(sync);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    protected void handlePacket(IPayloadContext context) {
        LarielPokeBagHelper.refillFirstPokeBag((ServerPlayer) context.player());
    }
}
