package cn.autoforged.yuzusoft.entity.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;

/**
 * 绿色音符环粒子（并入自 toxic_drummer 工程）：从鼓点中心沿随机角度向外飘散，逐渐淡出。
 * 方向在客户端生成时随机取，因此整环只需服务端发一个粒子包。
 * 贴图由 NeoForge 按粒子 ID 从 assets/yuzusoft/particles/note_ring.json 自动装配。
 */
public class NoteRingParticle extends TextureSheetParticle {
    private static final float OUTWARD_SPEED = 0.42F;
    private static final float FULL_CIRCLE = (float) (Math.PI * 2.0);

    public NoteRingParticle(ClientLevel level, double x, double y, double z) {
        this(level, x, y, z, level.random.nextFloat() * FULL_CIRCLE);
    }

    private NoteRingParticle(ClientLevel level, double x, double y, double z, float angle) {
        super(level, x, y, z,
            Mth.cos(angle) * OUTWARD_SPEED,
            0.055 + level.random.nextDouble() * 0.035,
            Mth.sin(angle) * OUTWARD_SPEED);
        this.lifetime = 26 + level.random.nextInt(8);
        this.quadSize = 0.24F + level.random.nextFloat() * 0.12F;
        this.gravity = -0.0025F; // 音符轻轻上浮
        this.friction = 0.96F;   // 逐渐减速，形成“扩散后悬停”的观感
    }

    @Override
    public void tick() {
        super.tick();
        this.alpha = Math.max(0.0F, 1.0F - (float) this.age / (float) this.lifetime);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
