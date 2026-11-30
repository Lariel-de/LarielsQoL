package de.lariel.qualityoflife.network.packet;

import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.capture.LarielIWantService;
import de.lariel.qualityoflife.network.packet.base.LarielPacketBase;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public final class LarielIWantSyncRequestPacket extends LarielPacketBase {
    public static final StreamCodec<RegistryFriendlyByteBuf, LarielIWantSyncRequestPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, packet -> true,
                    LarielIWantSyncRequestPacket::new
            );

    public static final Type<LarielIWantSyncRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LarielsQoL.MOD_ID, "i_want_sync_request"));

    public LarielIWantSyncRequestPacket(boolean sync) {
        super(true);
    }

    @Override
    protected void handlePacket(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            LarielIWantService.getInstance().synchronize(player);
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
