package de.lariel.qualityoflife.network.packet;

import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.client.screen.LarielPokeBallChangerScreen;
import de.lariel.qualityoflife.client.screen.services.LarielScreenService;
import de.lariel.qualityoflife.network.packet.base.LarielPacketBase;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class LarielPokeBallChangerOpenScreenPacket extends LarielPacketBase {
    public static final StreamCodec<RegistryFriendlyByteBuf, LarielPokeBallChangerOpenScreenPacket> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, packet -> packet.sync,
                    LarielPokeBallChangerOpenScreenPacket::new);
    public static final Type<LarielPokeBallChangerOpenScreenPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LarielsQoL.MOD_ID, "poke_ball_changer_open_screen_packet"));

    public LarielPokeBallChangerOpenScreenPacket(boolean sync) {
        super(sync);
    }

    @Override
    protected void handlePacket(net.neoforged.neoforge.network.handling.IPayloadContext context) {
        LarielScreenService.openScreen(new LarielPokeBallChangerScreen());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
