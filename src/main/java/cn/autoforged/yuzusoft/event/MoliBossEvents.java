package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.custom.MoliShadowDragon;
import cn.autoforged.yuzusoft.worldgen.MoliDimension;
import cn.autoforged.yuzusoft.worldgen.MoliSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 茉影龙相关的战斗规则：
 * <ul>
 *   <li>被茉影龙撞击（其 {@code mobAttack} 直接伤害）→ 附加 {@code 0721 II}；</li>
 *   <li>茉影龙死亡经验 ×2；</li>
 *   <li>玩家首次进入茉地 → 在中央岛生成一次茉影龙（{@link MoliSavedData} 去重）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class MoliBossEvents {

    /** 0721 效果持续时间（10 秒）。 */
    private static final int EFFECT_0721_DURATION = 200;

    /** 本次运行是否已把旧存档祭坛里的原版传送门换成茉地传送门。 */
    private static boolean legacyExitPortalConverted;

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target instanceof MoliShadowDragon) {
            return;
        }
        if (event.getSource().getEntity() instanceof MoliShadowDragon dragon
                && target.level() == dragon.level()) {
            target.addEffect(new MobEffectInstance(ModEffects.EFFECT_0721, EFFECT_0721_DURATION, 1));
        }
    }

    @SubscribeEvent
    public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof MoliShadowDragon) {
            event.setDroppedExperience(event.getOriginalExperience() * 2);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(MoliDimension.LEVEL)) {
            return;
        }
        MoliSavedData data = MoliSavedData.get(player.getServer());
        if (data.isBossDefeated()) {
            // 旧存档里祭坛可能还是原版传送门方块，进茉地时一次性换成茉地传送门。
            if (!legacyExitPortalConverted) {
                legacyExitPortalConverted = true;
                BlockPos portalLocation = exitPortalLocation(level);
                level.getChunkAt(portalLocation);
                replaceVanillaEndPortal(level, portalLocation);
            }
            return;
        }
        // 用存档中的 UUID 判断是否已生成，而不是扫描实体：
        // 龙所在区块未加载时实体扫描会返回空，导致重复生成。
        if (data.getDragonUUID() != null) {
            return;
        }
        BlockPos spawnPos = BlockPos.containing(MoliDimension.BOSS_SPAWN);
        level.getChunkAt(spawnPos);
        MoliShadowDragon dragon = ModEntities.MOLI_SHADOW_DRAGON.get().create(level);
        if (dragon == null) {
            return;
        }
        dragon.setFightOrigin(BlockPos.ZERO);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        dragon.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0.0F, 0.0F);
        if (!level.addFreshEntity(dragon)) {
            return;
        }
        // 只有真正放进世界后才落盘，避免生成失败把「已生成」标记永久卡住。
        data.setBossSpawned(true);
        data.setDragonUUID(dragon.getUUID());
    }

    /**
     * 茉影龙被击败后，在中央岛生成原版风格的基岩祭坛（含激活的返回传送门）。
     * 茉地没有 {@code EndDragonFight}，所以由这里代劳原本
     * {@code EndDragonFight#spawnExitPortal(true)} 的工作。
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof MoliShadowDragon dragon)) {
            return;
        }
        if (!(dragon.level() instanceof ServerLevel level) || !level.dimension().equals(MoliDimension.LEVEL)) {
            return;
        }
        MoliSavedData data = MoliSavedData.get(level.getServer());
        if (data.isBossDefeated()) {
            return;
        }
        spawnExitPodium(level);
        data.setBossDefeated(true);
    }

    private static void spawnExitPodium(ServerLevel level) {
        BlockPos portalLocation = exitPortalLocation(level);
        if (!new EndPodiumFeature(true).place(FeatureConfiguration.NONE, level,
                level.getChunkSource().getGenerator(), RandomSource.create(), portalLocation)) {
            return;
        }
        replaceVanillaEndPortal(level, portalLocation);
    }

    /** 与原版 {@code EndDragonFight#spawnExitPortal} 一致：祭坛建在中央高度图下方。 */
    private static BlockPos exitPortalLocation(ServerLevel level) {
        BlockPos pos = level.getHeightmapPos(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.ZERO).below();
        while (level.getBlockState(pos).is(Blocks.BEDROCK) && pos.getY() > level.getSeaLevel()) {
            pos = pos.below();
        }
        return pos;
    }

    /**
     * {@link EndPodiumFeature} 放的是原版 {@code END_PORTAL}，而原版传送门只认
     * 「the_end ↔ 主世界」：站在茉地进原版传送门会被送去原版末地。
     * 这里把祭坛范围内的原版传送门方块换成 {@code yuzusoft:moli_portal}，
     * 使其按 {@code MoliPortalBlock#getPortalDestination} 返回主世界。
     */
    private static void replaceVanillaEndPortal(ServerLevel level, BlockPos portalLocation) {
        BlockState moliPortal = ModBlocks.MOLI_PORTAL.get().defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(
                portalLocation.offset(-4, -1, -4), portalLocation.offset(4, 3, 4))) {
            if (level.getBlockState(pos).is(Blocks.END_PORTAL)) {
                level.setBlock(pos, moliPortal, 3);
            }
        }
    }
}
