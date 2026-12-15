package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerBossEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 茉影龙：末影龙的茉地 BOSS 变种。
 * <ul>
 *   <li>行为大体继承原版末影龙（飞行 / 停靠 / 冲锋），但不喷龙息；</li>
 *   <li>停靠吐息阶段改为向最近玩家连续发射 20 个苦无（0.4s 一发）；</li>
 *   <li>撞击伤害附加 0721 II（由 {@code MoliBossEvents} 处理）；</li>
 *   <li>音效复用茉子的环境音 / 受伤音 / 死亡音；</li>
 *   <li>死亡掉落末影龙蛋，经验 2 倍（由 {@code MoliBossEvents} 处理）；</li>
 *   <li>自行管理紫色 BOSS 血条（茉地没有原版 EndDragonFight）。</li>
 * </ul>
 */
public class MoliShadowDragon extends EnderDragon {

    /** 每次吐息阶段发射的苦无数。 */
    private static final int KUNAI_PER_VOLLEY = 20;
    /** 苦无间隔：0.4s = 8 tick。 */
    private static final int KUNAI_INTERVAL_TICKS = 8;
    /** BOSS 血条可见范围（格）。 */
    private static final double BOSS_BAR_RANGE = 100.0;

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.yuzusoft.moli_shadow_dragon"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private boolean firingVolley;
    private int kunaiTicks;
    private int kunaiRemaining;

    public MoliShadowDragon(EntityType<? extends EnderDragon> entityType, Level level) {
        super(entityType, level);
        this.bossEvent.setDarkenScreen(true);
    }

    /**
     * 父类构造函数内部把实体类型硬编码成 {@code EntityType.ENDER_DRAGON}，
     * 必须覆写才能让存档保存/重载时保持茉影龙身份。
     */
    @Override
    public EntityType<?> getType() {
        return ModEntities.MOLI_SHADOW_DRAGON.get();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.updateBossBar();
        this.updateKunaiVolley();
    }

    private void updateBossBar() {
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(this) <= BOSS_BAR_RANGE * BOSS_BAR_RANGE) {
                if (!this.bossEvent.getPlayers().contains(player)) {
                    this.bossEvent.addPlayer(player);
                }
            } else {
                this.bossEvent.removePlayer(player);
            }
        }
    }

    private void updateKunaiVolley() {
        EnderDragonPhase<?> phase = this.getPhaseManager().getCurrentPhase().getPhase();
        if (phase != EnderDragonPhase.SITTING_FLAMING) {
            this.firingVolley = false;
            this.kunaiRemaining = 0;
            this.kunaiTicks = 0;
            return;
        }
        if (!this.firingVolley) {
            this.firingVolley = true;
            this.kunaiTicks = 0;
            this.kunaiRemaining = KUNAI_PER_VOLLEY;
        }
        if (this.kunaiTicks > 0) {
            this.kunaiTicks--;
            return;
        }
        if (this.kunaiRemaining > 0) {
            this.fireKunai();
            this.kunaiRemaining--;
            this.kunaiTicks = KUNAI_INTERVAL_TICKS;
        }
    }

    private void fireKunai() {
        @Nullable Player target = this.level().getNearestPlayer(this, 64.0);
        if (target == null) {
            return;
        }
        Vec3 from = new Vec3(this.head.getX(), this.head.getY(0.5), this.head.getZ());
        Vec3 to = target.getEyePosition();
        ShadowDartEntity dart = new ShadowDartEntity(this.level(), this);
        dart.setPos(from.x, from.y, from.z);
        dart.shoot(to.x - from.x, to.y - from.y, to.z - from.z, 1.6F, 1.0F);
        this.level().addFreshEntity(dart);
        this.playSound(ModSounds.SHADOW_DART_THROW.get(), 2.0F, 1.0F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SHADOW_ASSASSIN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.SHADOW_ASSASSIN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHADOW_ASSASSIN_DEATH.get();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean hitByPlayer) {
        super.dropCustomDeathLoot(level, damageSource, hitByPlayer);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            Block.popResource(level, this.blockPosition(), new ItemStack(Blocks.DRAGON_EGG));
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }
}
