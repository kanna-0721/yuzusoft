package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.community.Group0721Helper;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/**
 * 凋宁：原版凋零（WitherBoss）的柚子社变种 BOSS。
 * <p>
 * 直接继承 {@link WitherBoss}，因此血量 / 攻击 / 护甲 / 飞行 / 拆方块 / BOSS 血条 /
 * 不死期（{@code makeInvulnerable}）等行为与原版凋零完全一致。
 * 差异：
 * <ul>
 *   <li>音效：空闲 / 受伤 / 死亡换成宁宁的音效，并按 {@link #SOUND_VOLUME} 放大音量；</li>
 *   <li>投掷物：三个头射出的凋零头颅被 {@link DiaoNingEvents} 替换成起爆器；</li>
 *   <li>掉落：把原版固定掉落的下界之星换成附魔「无限」的起爆器；</li>
 *   <li>索敌：完全不把 0721 族群当作攻击目标；对亡灵生物则主动索敌
 *       （原版凋零本会忽略亡灵）。</li>
 * </ul>
 * 生成方式为 4 个 TNT + 3 个宁宁的头，见 {@link DiaoNingSummoner}。
 */
public class DiaoNingEntity extends WitherBoss {
    /** 音效音量倍数：原版凋零是 1.0，这里放大到 2.0。 */
    private static final float SOUND_VOLUME = 2.0F;

    public DiaoNingEntity(EntityType<? extends DiaoNingEntity> entityType, Level level) {
        super(entityType, level);
        // 原版凋零把亡灵列入 wither_friends 标签，因而永不主动索敌；
        // 这里补一条只针对亡灵的目标 goal（优先级排在原版目标之后）。
        // 主头会随 getTarget() 开火；两侧头仍沿用原版硬编码的索敌条件，不会自动锁亡灵。
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 0, false, false,
                target -> target.getType().is(EntityTypeTags.UNDEAD)));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.DETONATOR_MONSTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.DETONATOR_MONSTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DETONATOR_MONSTER_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return SOUND_VOLUME;
    }

    /**
     * 0721 族群不是敌人：原版凋零的索敌（NearestAttackableTargetGoal）、被激怒（HurtByTargetGoal）
     * 与两侧头的自动锁敌都会经 {@code TargetingConditions.test} 调用本方法，因此这里一处即可全部挡掉。
     */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !Group0721Helper.isGroup0721(target) && super.canAttack(target);
    }

    /**
     * 死亡战利品：替换原版凋零固定掉落的下界之星，改为 1 个附魔「无限」的起爆器
     * （有「无限」的起爆器投掷时不消耗本体，见 {@code DetonatorItem}）。
     */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        ItemStack stack = new ItemStack(ModItems.DETONATOR.get());
        stack.enchant(level.registryAccess().holderOrThrow(Enchantments.INFINITY), 1);
        ItemEntity itemEntity = this.spawnAtLocation(stack);
        if (itemEntity != null) {
            itemEntity.setExtendedLifetime();
        }
    }
}
