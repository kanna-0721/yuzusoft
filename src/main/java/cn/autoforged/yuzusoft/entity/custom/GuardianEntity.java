package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class GuardianEntity extends PathfinderMob {
    public GuardianEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        this.setPersistenceRequired();
    }

    /**
     * 玩家技能 / 芳乃召唤出来的丛雨：50% 概率手持丛雨丸。
     * 构造函数已把主手掉率设为 0，因此这把剑不会掉落。
     */
    public void rollSummonedMurasameSword() {
        if (this.getRandom().nextFloat() < 0.5F) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.CYCLONE_SWORD.get()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.ARMOR, 2.0);
    }

    /** 坐在芳乃/丛雨骆驼组合上时，近战攻击距离额外 +1 格。 */
    @Override
    protected AABB getAttackBoundingBox() {
        AABB box = super.getAttackBoundingBox();
        return this.getVehicle() instanceof GuardianCamelEntity
                ? box.inflate(1.0D, 1.0D, 1.0D)
                : box;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return !(this.mob.getLastHurtByMob() instanceof Player) && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ShadowAssassinEntity.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Monster.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Slime.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, MagmaCube.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Hoglin.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Shulker.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Phantom.class, true));
    }

    @Override
    public void checkDespawn() {
    }

    /** 永远不把幼年和人、芳乃当作目标：即使被误伤或被外部逻辑指定。 */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target instanceof TomotakeKazutoEntity || target instanceof GuardianTraderEntity
                || cn.autoforged.yuzusoft.entity.community.GuardianAllianceHelper.areAllied(this, target)
                || (target instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GUARDIAN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.GUARDIAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GUARDIAN_DEATH.get();
    }

    @Override
    protected void playAttackSound() {
        this.playSound(ModSounds.GUARDIAN_ATTACK.get(), 1.0f, 1.0f);
    }

    /** 守卫系（芳乃 / 丛雨 / 乃爱 / 那优花）与「顶着守卫系头颅的融合体」都是自己人，不互殴。 */
    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity entity) {
        return cn.autoforged.yuzusoft.entity.community.GuardianAllianceHelper.areAllied(this, entity)
                || super.isAlliedTo(entity);
    }
}
