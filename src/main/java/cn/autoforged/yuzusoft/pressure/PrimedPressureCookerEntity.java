package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 已点燃的高压锅：爆炸强度 4，引信 60 tick（比 TNT 短 1 秒），
 * 爆炸替换为「不破坏方块 / 掉落物、会把 4 格内生肉变熟」的高压锅爆炸。
 */
public class PrimedPressureCookerEntity extends net.minecraft.world.entity.item.PrimedTnt {
    /** 引信 60 tick（3 秒）。 */
    public static final int FUSE_TICKS = 60;

    /** 投掷者（欧丽叶或玩家），仅用于伤害归属。 */
    @Nullable
    private LivingEntity thrower;

    /** 用弓发射时置 true：撞到方块或生物立刻起爆（引信仍保留作兜底）。 */
    private boolean explodeOnImpact;

    public PrimedPressureCookerEntity(EntityType<? extends PrimedPressureCookerEntity> entityType, Level level) {
        super(entityType, level);
    }

    public PrimedPressureCookerEntity(Level level, double x, double y, double z, @Nullable LivingEntity thrower) {
        this(ModEntities.PRIMED_PRESSURE_COOKER.get(), level);
        this.setPos(x, y, z);
        double angle = level.random.nextDouble() * (float) (Math.PI * 2);
        this.setDeltaMovement(-Math.sin(angle) * 0.02, 0.2F, -Math.cos(angle) * 0.02);
        this.setFuse(FUSE_TICKS);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.thrower = thrower;
    }

    @Nullable
    public LivingEntity getThrower() {
        return this.thrower;
    }

    public void setExplodeOnImpact(boolean explodeOnImpact) {
        this.explodeOnImpact = explodeOnImpact;
    }

    /** 是否由弓发射（撞到即爆）。弓发射的高压锅不会伤到玩家阵营。 */
    public boolean isExplodeOnImpact() {
        return this.explodeOnImpact;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.explodeOnImpact || this.isRemoved() || this.level().isClientSide) {
            return;
        }
        boolean impact = this.onGround() || this.horizontalCollision || this.verticalCollision;
        if (!impact && this.level() instanceof ServerLevel serverLevel) {
            LivingEntity owner = this.thrower;
            List<Entity> hit = serverLevel.getEntities(this, this.getBoundingBox().inflate(0.1),
                    entity -> entity instanceof LivingEntity living && living.isAlive() && living != owner);
            impact = !hit.isEmpty();
        }
        if (impact) {
            // 与 PrimedTnt 引信耗尽时相同的收尾顺序
            this.discard();
            this.explode();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("ExplodeOnImpact", this.explodeOnImpact);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.explodeOnImpact = tag.getBoolean("ExplodeOnImpact");
    }

    @Override
    protected void explode() {
        if (this.level() instanceof ServerLevel serverLevel) {
            PressureCookerExplosion.explode(serverLevel, this, this.getX(), this.getY(0.0625), this.getZ());
        }
    }
}
