package cn.autoforged.yuzusoft.network.payload;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端在亲吻成功后发给触发玩家的镜头演出指令（S2C，并入自 kiss 工程）。
 * entityId 为被亲吻实体在该侧运行时内的实体 id。
 */
public record KissCinematicPayload(int entityId) implements CustomPacketPayload {
    public static final Type<KissCinematicPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "kiss_cinematic"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KissCinematicPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    KissCinematicPayload::entityId,
                    KissCinematicPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
