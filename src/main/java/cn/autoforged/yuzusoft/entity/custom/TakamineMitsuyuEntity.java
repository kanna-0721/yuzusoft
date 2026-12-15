package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * 高岭充优：明月栞那的幼年形态。
 * <p>
 * 玩家用香水亲吻栞那时生成，并成为该玩家的宠物；永远保持幼年，不会长大。
 * 近战攻击力 8；无论主人是否攻击栞那/御帝、或主人被栞那/御帝攻击，都绝不攻击她们；
 * 栞那的攻击对充优完全无效。
 */
public class TakamineMitsuyuEntity extends TamableAnimal {

    public TakamineMitsuyuEntity(EntityType<? extends TakamineMitsuyuEntity> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.refreshDimensions();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.ARMOR, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    /** 永远保持幼年（碰撞箱自动减半；渲染器另外把模型缩到 0.5），不会长大。 */
    @Override
    public boolean isBaby() {
        return true;
    }

    /**
     * 绝不攻击栞那与御帝：即使主人主动攻击她们、或被她们攻击，也不将其设为目标。
     */
    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof SprinklerCreepEntity || target instanceof Cat0721Entity) {
            return false;
        }
        return super.wantsToAttack(target, owner);
    }

    /** 兜底：任何外部逻辑试图把栞那/御帝/主人设为目标时直接清空。 */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof SprinklerCreepEntity || target instanceof Cat0721Entity || this.isOwnedBy(target)) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    /** 栞那的攻击（近战或水球）对充优无效。 */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (isKanna(source.getEntity()) || isKanna(source.getDirectEntity())) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    private static boolean isKanna(@Nullable Entity entity) {
        return entity instanceof SprinklerCreepEntity;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return this.isOwnedBy(player) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (this.isOwnedBy(player)) {
            // 主人右键：坐下 / 起身
            this.setOrderedToSit(!this.isOrderedToSit());
            this.jumping = false;
            this.navigation.stop();
            this.setTarget(null);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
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
        // 幼年变细的音效：直接复用栞那的语音，只把音调调高
        return 1.6F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SPRINKLER_CREEP_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.SPRINKLER_CREEP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SPRINKLER_CREEP_DEATH.get();
    }
}
