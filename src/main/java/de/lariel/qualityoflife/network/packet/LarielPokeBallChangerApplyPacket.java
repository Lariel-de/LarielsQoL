package de.lariel.qualityoflife.network.packet;

import de.lariel.qualityoflife.businessLogic.LarielPokeBallChangerService;
import de.lariel.qualityoflife.network.packet.base.LarielPacketBase;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class LarielPokeBallChangerApplyPacket extends LarielPacketBase {
    public static final StreamCodec<RegistryFriendlyByteBuf, LarielPokeBallChangerApplyPacket> CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, packet -> packet.pokemonId,
                    ByteBufCodecs.STRING_UTF8, packet -> packet.pokeBallId,
                    LarielPokeBallChangerApplyPacket::new);
    public static final Type<LarielPokeBallChangerApplyPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("larielsqualityoflife", "poke_ball_changer_apply_packet"));

    private final UUID pokemonId;
    private final String pokeBallId;

    public LarielPokeBallChangerApplyPacket(UUID pokemonId, String pokeBallId) {
        super(true);
        this.pokemonId = pokemonId;
        this.pokeBallId = pokeBallId;
    }

    @Override
    protected void handlePacket(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        context.enqueueWork(() -> LarielPokeBallChangerService.apply(player, pokemonId, pokeBallId));
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
