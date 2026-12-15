package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * 凋绫投掷的「丛雨之首」。
 * <p>
 * 与原版凋零头颅（{@code WitherSkull}）一致的部分：命中后产生半径 1.0 的爆炸。
 * 差异：不施加任何 debuff（原版头颅会附加凋零效果），
 * 直接命中实体时只结算 8.0 点投掷伤害（与原版凋零头颅的直接命中数值相同）。
 * 由 {@link cn.autoforged.yuzusoft.event.DiaoNingEvents} 把凋绫发射的凋零头颅替换成本实体。
 */
public class MurasameHeadProjectileEntity extends ThrowableItemProjectile {
    /** 与原版凋零头颅一致的爆炸半径。 */
    private static final float EXPLOSION_RADIUS = 1.0F;
    /** 直接命中的投掷伤害。 */
    private static final float DIRECT_HIT_DAMAGE = 8.0F;

    public MurasameHeadProjectileEntity(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public MurasameHeadProjectileEntity(Level level, LivingEntity shooter) {
        super(ModEntities.MURASAME_HEAD_PROJECTILE.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.headItem(MobSkullType.MURASAME).get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level().isClientSide()) {
            return;
        }

        if (result instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            if (target != this.getOwner()) {
                target.hurt(this.damageSources().thrown(this, this.getOwner()), DIRECT_HIT_DAMAGE);
            }
        }

        // 爆炸强度与原版凋零头颅一致；只让投掷者（凋绫）免疫自己的爆炸。
        LivingEntity owner = this.getOwner() instanceof LivingEntity living ? living : null;
        this.level().explode(
                this,
                null,
                new ExplosionDamageCalculator() {
                    @Override
                    public float getEntityDamageAmount(Explosion explosion, Entity entity) {
                        if (owner != null && entity == owner) {
                            return 0.0F;
                        }
                        return super.getEntityDamageAmount(explosion, entity);
                    }
                },
                this.getX(), this.getY(), this.getZ(),
                EXPLOSION_RADIUS,
                false,
                Level.ExplosionInteraction.MOB
        );
        this.discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
    }
}
