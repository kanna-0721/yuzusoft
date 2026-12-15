package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 维滋：谷风天音的强化形态。
 * <p>
 * 由玩家潜行右键站立的谷风天音切换而来，60 秒后自动变回天音。
 * 贴图与音效全部沿用天音（直接继承 {@link HumanoidCreatureEntity}），
 * 仅通过持续散发的红色粒子区分形态。
 * </p>
 */
public class WeiziEntity extends HumanoidCreatureEntity {

    /** 形态持续时间：60 秒（20 tick/秒）。 */
    public static final int WEIZI_DURATION_TICKS = 60 * 20;

    /** 形态剩余 tick 数，服务端递减，随存档持久化。 */
    private int weiziTicks = WEIZI_DURATION_TICKS;

    public WeiziEntity(EntityType<? extends WeiziEntity> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    /** 相较天音：攻击力翻倍、护甲归零，其余属性保持不变。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.ATTACK_DAMAGE, HumanoidCreatureEntity.BASE_ATTACK_DAMAGE * 2.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                .add(Attributes.ARMOR, 0.0D);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide()) {
            return;
        }

        if (this.weiziTicks > 0) {
            this.weiziTicks--;
        }
        if (this.weiziTicks <= 0) {
            // 到时间自动切回天音
            this.revertToAmane();
            return;
        }

        // 周期性广播给客户端，由 handleEntityEvent 生成红色粒子
        if (this.tickCount % 4 == 0) {
            this.level().broadcastEntityEvent(this, (byte) 9);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        // 单向切换：维滋形态不再响应潜行右键，等待倒计时结束自动变回天音
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 9) {
            this.spawnWeiziParticles();
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** 维滋形态的红色粒子。 */
    private void spawnWeiziParticles() {
        for (int i = 0; i < 3; i++) {
            this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
                    this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D),
                    0.0D, 0.02D, 0.0D);
        }
    }

    /** 变回天音：保留位置、朝向、主人、驯服状态、血量与自定义名称。 */
    private void revertToAmane() {
        if (this.level().isClientSide()) {
            return;
        }
        HumanoidCreatureEntity amane = ModEntities.HUMANOID_CREATURE.get().create(this.level());
        if (amane != null) {
            amane.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            amane.setOwnerUUID(this.getOwnerUUID());
            amane.setTame(this.isTame(), true);
            amane.setHealth(Math.min(this.getHealth(), amane.getMaxHealth()));
            if (this.hasCustomName()) {
                amane.setCustomName(this.getCustomName());
            }
            copyEquipmentTo(amane);
            amane.setPersistenceRequired();
            this.level().addFreshEntity(amane);
        }
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("WeiziFormTicks", this.weiziTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("WeiziFormTicks")) {
            this.weiziTicks = compound.getInt("WeiziFormTicks");
        }
    }
}
