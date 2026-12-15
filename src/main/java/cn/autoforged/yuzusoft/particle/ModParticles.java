package cn.autoforged.yuzusoft.particle;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 粒子类型注册（并入自 toxic_drummer 工程）。
 */
public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, CycloneSwordMod.MODID);

    /** 绿色音符环：贴图 textures/particle/note_ring.png。 */
    public static final DeferredHolder<ParticleType<?>, NoteRingParticleType> NOTE_RING =
            PARTICLE_TYPES.register("note_ring", () -> new NoteRingParticleType(false));
}
