package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.balance.XiaoxiBalance;
import cn.autoforged.yuzusoft.effect.FearLogic;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 恐惧与护符的事件层：负责触发恐惧，并让恐惧中的生物打不出伤害。 */
public final class FearEvents {
    private FearEvents() {
    }

    /** 近战攻击：背包里有护符时，20% 概率给目标挂上 5 秒恐惧。 */
    public static void onPlayerAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        // 火焰法杖：取消近战伤害，左键只通过挥臂动作发射火焰弹
        if (player.getMainHandItem().is(ModItems.FIRE_STAFF.get())) {
            event.setCanceled(true);
            return;
        }
        tryAmulet(player, event.getTarget());
    }

    /** 主手或副手持有火焰法杖时持续获得抗火；收起法杖后 2 秒内自然消退。 */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        if (player.getMainHandItem().is(ModItems.FIRE_STAFF.get())
                || player.getOffhandItem().is(ModItems.FIRE_STAFF.get())) {
            MobEffectInstance active = player.getEffect(MobEffects.FIRE_RESISTANCE);
            if (active == null || active.getDuration() < 30) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false, true));
            }
        }
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();

        // 恐惧中的生物无法攻击：近战、弓箭、法术伤害都在这里拦截。
        if (attacker instanceof Mob && attacker != event.getEntity()
                && ((Mob) attacker).hasEffect(ModEffects.FEAR)) {
            event.setCanceled(true);
            return;
        }

        // 投射物造成的伤害走这里，判定箭或三叉戟的主人是否带着护符。
        if (source.getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof Player player) {
            tryAmulet(player, event.getEntity());
        }
    }

    /** 恐惧中的怪物不会锁定任何目标。 */
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.hasEffect(ModEffects.FEAR)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    private static void tryAmulet(Player player, Entity target) {
        if (!(target instanceof Mob mob) || !FearLogic.canBeScared(mob)) {
            return;
        }
        if (!FearLogic.hasAmulet(player)) {
            return;
        }
        if (mob.hasEffect(ModEffects.FEAR)) {
            return;
        }
        if (player.getRandom().nextFloat() >= XiaoxiBalance.AMULET_CHANCE) {
            return;
        }
        FearLogic.applyFear(mob, player);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SOUL,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.7D, mob.getZ(),
                    3, 0.3D, 0.3D, 0.3D, 0.05D);
        }
    }
}
