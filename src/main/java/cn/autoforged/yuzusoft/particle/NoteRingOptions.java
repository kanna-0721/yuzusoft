package cn.autoforged.yuzusoft.particle;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * 音符环粒子参数（并入自 toxic_drummer 工程）：不再携带角度，整环粒子一次发包，
 * 每个粒子在同 tick 内由客户端随机分配方向。
 */
public record NoteRingOptions() implements ParticleOptions {
    public static final MapCodec<NoteRingOptions> CODEC = MapCodec.unit(new NoteRingOptions());

    public static final StreamCodec<RegistryFriendlyByteBuf, NoteRingOptions> STREAM_CODEC =
        StreamCodec.unit(new NoteRingOptions());

    @Override
    public ParticleType<?> getType() {
        return ModParticles.NOTE_RING.get();
    }
}
