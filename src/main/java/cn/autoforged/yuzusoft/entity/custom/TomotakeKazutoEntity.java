package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * 朝武和人：朝武芳乃的幼年形态。
 * <p>
 * 玩家用香水亲吻芳乃时生成；友好、不具攻击能力，受伤时半径 36 格内的芳乃与丛雨
 * 会把攻击者设为目标前来支援。生成 20 分钟后成长为成年芳乃。
 */
public class TomotakeKazutoEntity extends PathfinderMob {
    /** 成长所需时间：20 分钟（只在该实体被加载时计时）。 */
    private static final int GROW_TICKS = 20 * 60 * 20;
    /** 受伤时向芳乃/丛雨求援的半径。 */
    private static final double SUPPORT_RADIUS = 36.0D;

    private int ageTicks;

    public TomotakeKazutoEntity(EntityType<? extends TomotakeKazutoEntity> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.refreshDimensions();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** 与芳乃、丛雨永不为敌：任何逻辑把她们设为攻击目标都会被清空。 */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof GuardianTraderEntity || target instanceof GuardianEntity) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    /** 幼年形态：碰撞箱随 getAgeScale() 自动减半，渲染器另外把模型缩到 0.5。 */
    @Override
    public boolean isBaby() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            if (++this.ageTicks >= GROW_TICKS) {
                this.growUp();
            }
        }
    }

    /** 成长为成年芳乃：原地替换成芳乃实体，保留自定义名称。 */
    private void growUp() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        GuardianTraderEntity adult = ModEntities.GUARDIAN_TRADER.get().create(level);
        if (adult != null) {
            adult.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            adult.setPersistenceRequired();
            if (this.hasCustomName()) {
                adult.setCustomName(this.getCustomName());
            }
            this.playSound(ModSounds.GUARDIANS_IDLE.get(), 1.0F, 1.1F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 0.5D, this.getZ(), 16, 0.3D, 0.5D, 0.3D, 0.02D);
            level.addFreshEntity(adult);
        }
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && source.getEntity() instanceof LivingEntity attacker
                && attacker != this
                && !(attacker instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            // 半径 36 格内的芳乃与丛雨前来支援：直接把攻击者设为目标
            for (GuardianTraderEntity yoshino : this.level().getEntitiesOfClass(
                    GuardianTraderEntity.class, this.getBoundingBox().inflate(SUPPORT_RADIUS))) {
                yoshino.setTarget(attacker);
            }
            for (GuardianEntity murasame : this.level().getEntitiesOfClass(
                    GuardianEntity.class, this.getBoundingBox().inflate(SUPPORT_RADIUS))) {
                murasame.setTarget(attacker);
            }
        }
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("AgeTicks", this.ageTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.ageTicks = compound.getInt("AgeTicks");
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public float getVoicePitch() {
        // 幼年变细的音效：直接复用芳乃的语音，只把音调调高
        return 1.6F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GUARDIANS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.GUARDIANS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GUARDIANS_DEATH.get();
    }
}
