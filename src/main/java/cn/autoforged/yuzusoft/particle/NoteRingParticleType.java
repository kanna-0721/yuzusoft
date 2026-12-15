package cn.autoforged.yuzusoft.particle;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * 音符环粒子类型（并入自 toxic_drummer 工程）。
 */
public class NoteRingParticleType extends ParticleType<NoteRingOptions> {
    public NoteRingParticleType(boolean overrideLimiter) {
        super(overrideLimiter);
    }

    @Override
    public MapCodec<NoteRingOptions> codec() {
        return NoteRingOptions.CODEC;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, NoteRingOptions> streamCodec() {
        return NoteRingOptions.STREAM_CODEC;
    }
}
