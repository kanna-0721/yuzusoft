package cn.autoforged.yuzusoft.network.payload;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.DualFormMobEntity;
import cn.autoforged.yuzusoft.perfume.PerfumeKissEvents;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 远距离形态切换：玩家空手右键空中、准星对准悬浮中的乃爱时由客户端发送。
 * 服务端只负责把攻击形态切回普通形态（退出风暴、恢复重力由实体自身 tick 处理）。
 */
public record ToggleFormPayload(int entityId) implements CustomPacketPayload {
    public static final Type<ToggleFormPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "toggle_form"));

    public static final StreamCodec<ByteBuf, ToggleFormPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ToggleFormPayload::entityId,
                    ToggleFormPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToggleFormPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Entity entity = player.level().getEntity(payload.entityId());
            if (!(entity instanceof DualFormMobEntity mob)) {
                return;
            }
            // 客户端按 12 格射线判定，这里放宽到 16 格，防止伪造数据包做超远距离操作
            if (mob.distanceToSqr(player) > 16.0D * 16.0D) {
                return;
            }
            if (PerfumeKissEvents.isKissing(mob)) {
                return;
            }
            // 只处理「攻击形态 -> 普通形态」；反向切换仍需贴近交互，避免误触
            if (!mob.isAngry()) {
                return;
            }
            mob.toggleAngryForm();
        });
    }
}
