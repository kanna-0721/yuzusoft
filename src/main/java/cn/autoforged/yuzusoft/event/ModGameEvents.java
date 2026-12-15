package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.entity.custom.DetonatorProjectileEntity;
import cn.autoforged.yuzusoft.entity.custom.FlashbangProjectile;
import cn.autoforged.yuzusoft.entity.custom.GhostMurasameEntity;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.item.custom.DetonatorItem;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class ModGameEvents {
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.hasEffect(ModEffects.STUN)) {
            event.setCanceled(true);
        }
    }

    /**
     * 眩晕中的生物无法攻击：由它造成的近战、弹射物、爆炸等伤害一律拦下。
     * <p>
     * 玩家左键近战已由 {@link #onAttackEntity} 取消；这里补上生物（以及玩家射出的箭矢等）
     * 的攻击路径，因为生物的 {@code doHurtTarget} 不经过玩家攻击事件。
     */
    @SubscribeEvent
    public static void onStunnedAttack(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && attacker != event.getEntity()
                && living.hasEffect(ModEffects.STUN)) {
            event.setCanceled(true);
        }
    }

    /**
     * 眩晕中的生物不会锁定目标。
     * <p>
     * 只在 {@link #onStunnedAttack} 里取消伤害是不够的：目标选择器（NearestAttackableTargetGoal /
     * HurtByTargetGoal）在效果 tick 之后的同一游戏 tick 内就会重新锁定玩家，骷髅的弓 AI 于是照样拉弓射击。
     * 这里直接拒绝任何目标变更，才能让远程 AI 停手。
     */
    @SubscribeEvent
    public static void onStunnedChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().hasEffect(ModEffects.STUN)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    /**
     * 主动攻击怪物的生物（铁傀儡、芳乃等）忽略幽灵丛雨：
     * 把幽灵丛雨从目标中剔除，幽灵丛雨自己的索敌不受影响。
     */
    @SubscribeEvent
    public static void onIgnoreGhostMurasame(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof GhostMurasameEntity
                && !(event.getEntity() instanceof GhostMurasameEntity)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(ModEffects.STUN)) {
            LivingEntity entity = event.getEntity();
            if (!entity.level().isClientSide()) {
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        ModSounds.STUN_EXPIRE.get(), entity.getSoundSource(), 1.0F, 1.0F);
            }
        }
    }

    /**
     * 起爆器 / 闪光弹作为弓的备用弹药。
     * <p>
     * 只在这两件物品进入弓的弹药槽时生效；背包里只要还有任意箭矢（原版箭 / 光灵箭 / 药箭 /
     * 魅惑箭等 {@link ItemTags#ARROWS}），就完全不介入，保证「各种箭矢优先」。
     */
    @SubscribeEvent
    public static void onGetProjectile(LivingGetProjectileEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!(event.getProjectileWeaponItemStack().getItem() instanceof BowItem)) {
            return;
        }
        if (hasArrowAmmo(player)) {
            return;
        }
        ItemStack ammo = findLauncherAmmo(player);
        if (!ammo.isEmpty()) {
            event.setProjectileItemStack(ammo);
        }
    }

    /**
     * 原版弓对非 {@code ArrowItem} 的弹药会回退成普通箭实体（{@code ProjectileWeaponItem#createProjectile}），
     * 所以这里拦下弓的发射，改由本模组生成对应投掷物；箭矢在场时原版流程不受影响。
     */
    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent event) {
        Player player = event.getEntity();
        ItemStack bow = event.getBow();
        if (!(bow.getItem() instanceof BowItem) || hasArrowAmmo(player)) {
            return;
        }
        ItemStack ammo = findLauncherAmmo(player);
        if (ammo.isEmpty()) {
            return;
        }

        float power = BowItem.getPowerForTime(event.getCharge());
        // -1 让原版跳过发射，避免把起爆器 / 闪光弹当成普通箭射出去；拉弓不足时同样返回。
        event.setCharge(-1);
        if (power < 0.1F) {
            return;
        }

        Level level = event.getLevel();
        if (!level.isClientSide()) {
            launch(level, player, ammo, power);
            // 与投掷一致：创造模式不消耗；带「无限」的起爆器（凋宁掉落）也不消耗。
            if (!player.hasInfiniteMaterials()
                    && !(ammo.is(ModItems.DETONATOR.get()) && DetonatorItem.hasInfinity(level, ammo))) {
                ammo.shrink(1);
            }
            bow.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        player.awardStat(Stats.ITEM_USED.get(bow.getItem()));
    }

    /** 按弓的蓄力强度生成起爆器 / 闪光弹投掷物。 */
    private static void launch(Level level, Player player, ItemStack ammo, float power) {
        ThrowableItemProjectile projectile = ammo.is(ModItems.DETONATOR.get())
                ? new DetonatorProjectileEntity(level, player)
                : new FlashbangProjectile(level, player);
        projectile.setItem(ammo.copyWithCount(1));
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 3.0F, 1.0F);
        level.addFreshEntity(projectile);
    }

    /** 背包（含副手）里是否还有任意箭矢；有则让原版按箭矢发射。 */
    private static boolean hasArrowAmmo(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ItemTags.ARROWS)) {
                return true;
            }
        }
        return false;
    }

    /** 优先副手，其次背包顺序，取第一件起爆器 / 闪光弹。 */
    private static ItemStack findLauncherAmmo(Player player) {
        ItemStack offhand = player.getOffhandItem();
        if (isLauncherAmmo(offhand)) {
            return offhand;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isLauncherAmmo(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isLauncherAmmo(ItemStack stack) {
        return stack.is(ModItems.DETONATOR.get()) || stack.is(ModItems.FLASHBANG.get());
    }
}
