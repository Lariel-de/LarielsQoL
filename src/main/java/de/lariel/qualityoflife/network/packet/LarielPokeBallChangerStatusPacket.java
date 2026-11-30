package de.lariel.qualityoflife.network.packet;

import de.lariel.qualityoflife.LarielsQoL;
import de.lariel.qualityoflife.client.screen.LarielPokeBallChangerScreen;
import de.lariel.qualityoflife.network.packet.base.LarielPacketBase;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public class LarielPokeBallChangerStatusPacket extends LarielPacketBase {
    public static final StreamCodec<RegistryFriendlyByteBuf, LarielPokeBallChangerStatusPacket> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, packet -> packet.message,
                    ByteBufCodecs.BOOL, packet -> packet.success,
                    LarielPokeBallChangerStatusPacket::new);
    public static final Type<LarielPokeBallChangerStatusPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LarielsQoL.MOD_ID, "poke_ball_changer_status_packet"));

    private final String message;
    private final boolean success;

    public LarielPokeBallChangerStatusPacket(String message, boolean success) {
        super(true);
        this.message = message;
        this.success = success;
    }

    @Override
    protected void handlePacket(IPayloadContext context) {
        Minecraft.getInstance().execute(() -> {
            if (Minecraft.getInstance().screen instanceof LarielPokeBallChangerScreen screen) {
                screen.showStatus(Component.translatable(message), 100, success);
                screen.refreshAfterApply(success);
            }
        });
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
