package cn.autoforged.yuzusoft.perfume;

import cn.autoforged.yuzusoft.api.KissEvent;
import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.charm.CharmRegistry;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.custom.DualFormMobEntity;
import cn.autoforged.yuzusoft.entity.custom.DrummerEntity;
import cn.autoforged.yuzusoft.entity.custom.TakamineMitsuyuEntity;
import cn.autoforged.yuzusoft.entity.custom.TomotakeKazutoEntity;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.network.payload.KissCinematicPayload;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * 亲吻交互核心（服务端侧，并入自 kiss 工程）：
 * 手持香水对准生物右键 -> 目标转身面对玩家并定身 3 秒 + 魅惑 45 秒 + 爱心粒子 + 啵声 +
 * 扣 1 耐久 + 通知客户端镜头演出。
 */
public final class PerfumeKissEvents {
    /** 同一玩家两次亲吻之间的最小间隔（tick），防止连点刷屏。 */
    private static final long KISS_COOLDOWN_TICKS = 6L;
    /** 亲吻期间目标保持面对玩家、停止移动的时长（3 秒），与客户端镜头演出同步。 */
    private static final int KISS_FACE_TICKS = 60;
    /** 亲吻白雪乃爱时召唤一只卫哉（毒鼓手）的概率。 */
    private static final float DRUMMER_SPAWN_CHANCE = 0.20F;
    /** 同一只芳乃/栞那两次生成幼年形态之间的冷却（5 分钟）。 */
    private static final long CHILD_SPAWN_COOLDOWN_TICKS = 5L * 60L * 20L;

    /** 被亲吻中的生物：保持面向玩家并停止移动，直到到期。 */
    private record KissLock(ResourceKey<Level> dimension, int entityId, UUID playerId, long endGameTime) {
    }

    private static final Map<UUID, Long> LAST_KISS = new HashMap<>();
    private static final Map<UUID, KissLock> LOCKS = new HashMap<>();
    /** 被亲吻角色个体 UUID -> 上次生成其幼年形态的 gameTime。 */
    private static final Map<UUID, Long> LAST_CHILD_SPAWN = new HashMap<>();

    private PerfumeKissEvents() {
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Level level = event.getLevel();
        if (level.isClientSide || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.PERFUME.get())) {
            return;
        }
        if (!(event.getTarget() instanceof Mob mob) || mob.isRemoved()) {
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        long now = serverLevel.getGameTime();
        Long last = LAST_KISS.get(player.getUUID());
        if (last != null && now - last < KISS_COOLDOWN_TICKS) {
            return;
        }
        LAST_KISS.put(player.getUUID(), now);

        doKiss(serverLevel, player, mob, stack);
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    private static void doKiss(ServerLevel level, ServerPlayer player, Mob mob, ItemStack stack) {
        // 1) 目标立刻转身面对玩家并停止移动，之后 3 秒内每 tick 维持（见 tickLocks）
        faceAndStop(mob, player);
        LOCKS.put(mob.getUUID(), new KissLock(level.dimension(), mob.getId(), player.getUUID(),
                level.getGameTime() + KISS_FACE_TICKS));

        // 2) 魅惑 45 秒（与魅惑瓶同款时长；免疫目标跳过，避免 Boss 被魅惑）
        //    白雪乃爱（双形态体）亲吻不魅惑：只保留亲吻演出与掉落/召唤，形态保持不变
        if (!(mob instanceof DualFormMobEntity) && !CharmHelper.isCharmImmune(mob)) {
            CharmHelper.applyCharm(mob, player, CharmRegistry.CHARM_DURATION);
            // 亲吻期间先把魅惑的爱心粒子藏起来，亲吻结束再恢复（见 tickLocks）
            setCharmParticles(mob, false);
        }

        // 3) 啵声落在“嘴”的位置附近（此时生物已面向玩家）；爱心粒子留到亲吻结束后再飘
        Vec3 mouth = mouthPos(mob);
        float pitch = 0.95F + level.random.nextFloat() * 0.12F;
        level.playSound(null, mouth.x, mouth.y, mouth.z,
                ModSounds.KISS_POP.get(), SoundSource.PLAYERS, 1.0F, pitch);

        // 4) 挥手持握动作广播给周围玩家
        player.swing(InteractionHand.MAIN_HAND, true);

        // 5) 扣 1 点耐久；用尽时留下一个玻璃瓶
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        if (stack.isEmpty()) {
            Inventory inventory = player.getInventory();
            inventory.add(new ItemStack(Items.GLASS_BOTTLE));
        }

        // 6) 通知亲吻者播放特写镜头
        PacketDistributor.sendToPlayer(player, new KissCinematicPayload(mob.getId()));

        // 7) 对外广播亲吻事件：附属模组（如 yuzusoftcg）在此为角色追加 CG 等奖励
        NeoForge.EVENT_BUS.post(new KissEvent(level, player, mob));

        // 8) 亲吻白雪乃爱：20% 召唤一只卫哉（毒鼓手），血量取玩家与她生命上限的平均值
        maybeSpawnDrummer(level, player, mob);

        // 9) 亲吻芳乃/栞那：生成对应的幼年形态（同一只角色 5 分钟冷却）
        maybeSpawnChild(level, player, mob);
    }

    /**
     * 亲吻朝武芳乃生成朝武和人、亲吻明月栞那生成高岭充优。
     * 冷却按「被亲吻的角色个体」计算：同一只芳乃/栞那 5 分钟内不会再次生成，
     * 但亲吻本身（魅惑、CG、音效）不受影响。
     */
    private static void maybeSpawnChild(ServerLevel level, ServerPlayer player, Mob mob) {
        boolean yoshino = mob.getType() == ModEntities.GUARDIAN_TRADER.get();
        boolean kanna = mob.getType() == ModEntities.SPRINKLER_CREEP.get();
        if (!yoshino && !kanna) {
            return;
        }
        long now = level.getGameTime();
        Long last = LAST_CHILD_SPAWN.get(mob.getUUID());
        if (last != null && now - last < CHILD_SPAWN_COOLDOWN_TICKS) {
            return;
        }

        Mob child;
        if (yoshino) {
            child = ModEntities.TOMOTAKE_KAZUTO.get().create(level);
        } else {
            child = ModEntities.TAKAMINE_MITSUYU.get().create(level);
        }
        if (child == null) {
            return;
        }

        if (!tryPlaceSummon(level, mob, child)) {
            // 兜底：实在找不到空位就生成在芳乃/栞那所在位置，靠实体碰撞自然挤开
            child.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0.0F);
        }
        child.finalizeSpawn(level,
                level.getCurrentDifficultyAt(child.blockPosition()),
                MobSpawnType.MOB_SUMMONED, null);

        // 高岭充优是亲吻她的玩家的宠物：生成即认主、永久保留
        if (child instanceof TakamineMitsuyuEntity mitsuyu) {
            mitsuyu.setOwnerUUID(player.getUUID());
            mitsuyu.setTame(true, false);
        }
        child.setPersistenceRequired();

        level.addFreshEntity(child);
        LAST_CHILD_SPAWN.put(mob.getUUID(), now);
        level.sendParticles(ParticleTypes.HEART, child.getX(), child.getEyeY(), child.getZ(),
                8, 0.3D, 0.3D, 0.3D, 0.02D);
    }

    /**
     * 在芳乃/栞那周围找一个能容纳幼年体的位置：随机方向 + 1~3 格距离，
     * 并在源高度 ±1 格内检查碰撞与地面支撑，避免生成在墙体或方块内部。
     *
     * @return 是否找到安全位置（找到时 child 已被移动到该位置）
     */
    private static boolean tryPlaceSummon(ServerLevel level, Mob source, Mob child) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double radius = 1.0D + level.random.nextDouble() * 2.0D;
            double x = source.getX() + Mth.cos((float) angle) * radius;
            double z = source.getZ() + Mth.sin((float) angle) * radius;
            for (int dy = 1; dy >= -1; dy--) {
                double y = source.getY() + dy;
                child.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                boolean hasGround = level.getBlockState(BlockPos.containing(x, y - 0.05D, z)).blocksMotion();
                if (hasGround && level.noCollision(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 亲吻白雪乃爱时按概率召唤一只卫哉（毒鼓手）：
     * 生命上限 = (玩家生命上限 + 白雪乃爱生命上限) / 2，并认白雪乃爱为跟随对象，
     * 后续跟随她移动、索敌与她的当前目标保持一致。
     */
    private static void maybeSpawnDrummer(ServerLevel level, ServerPlayer player, Mob mob) {
        if (mob.getType() != ModEntities.DUAL_FORM_MOB.get()) {
            return;
        }
        if (level.random.nextFloat() >= DRUMMER_SPAWN_CHANCE) {
            return;
        }
        DrummerEntity drummer = ModEntities.DRUMMER.get().create(level);
        if (drummer == null) {
            return;
        }
        float maxHealth = (player.getMaxHealth() + mob.getMaxHealth()) * 0.5F;
        if (!tryPlaceSummon(level, mob, drummer)) {
            // 兜底：实在找不到空位就生成在白雪乃爱所在位置，靠实体碰撞自然挤开
            drummer.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0.0F);
        }
        drummer.finalizeSpawn(level,
                level.getCurrentDifficultyAt(drummer.blockPosition()),
                MobSpawnType.MOB_SUMMONED, null);
        AttributeInstance maxHealthAttribute = drummer.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttribute != null) {
            maxHealthAttribute.setBaseValue(maxHealth);
        }
        drummer.setHealth(maxHealth);
        drummer.setLeader(mob);
        level.addFreshEntity(drummer);
        level.sendParticles(ParticleTypes.NOTE, drummer.getX(), drummer.getEyeY(), drummer.getZ(),
                6, 0.3D, 0.2D, 0.3D, 0.02D);
    }

    /**
     * 临时隐藏/恢复魅惑效果的爱心粒子。
     * 用同参数的新实例与原实例合并，只翻转 visible 标记，时长、等级、图标都不受影响；
     * 客户端（原版效果粒子与 {@code CharmClient} 的自定义爱心）都以该标记为准。
     */
    private static void setCharmParticles(Mob mob, boolean visible) {
        MobEffectInstance instance = mob.getEffect(CharmRegistry.CHARM_EFFECT);
        if (instance == null || instance.isVisible() == visible) {
            return;
        }
        mob.addEffect(new MobEffectInstance(CharmRegistry.CHARM_EFFECT, instance.getDuration(),
                instance.getAmplifier(), instance.isAmbient(), visible, instance.showIcon()));
    }

    /** 该生物是否正处在被亲吻定身的 3 秒里（供魅惑庆祝粒子判断，避免亲吻期间冒爱心）。 */
    public static boolean isKissing(Mob mob) {
        return LOCKS.containsKey(mob.getUUID());
    }

    /** 让目标停下当前寻路/水平位移，并把身体与头部朝向直接对准玩家。 */
    private static void faceAndStop(Mob mob, Player player) {
        mob.getNavigation().stop();
        Vec3 motion = mob.getDeltaMovement();
        mob.setDeltaMovement(0.0D, motion.y, 0.0D);
        mob.setTarget(null);

        double dx = player.getX() - mob.getX();
        double dz = player.getZ() - mob.getZ();
        double dy = player.getEyeY() - mob.getEyeY();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horizontal) * (180.0D / Math.PI)));
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
        mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        tickLocks(event.getServer());
    }

    /** 维持亲吻期间的定身与对视，直到到期或玩家/生物失效。 */
    private static void tickLocks(MinecraftServer server) {
        if (LOCKS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, KissLock>> it = LOCKS.entrySet().iterator();
        while (it.hasNext()) {
            KissLock lock = it.next().getValue();
            ServerLevel level = server.getLevel(lock.dimension());
            if (level == null) {
                it.remove();
                continue;
            }
            if (!(level.getEntity(lock.entityId()) instanceof Mob mob) || mob.isRemoved()) {
                it.remove();
                continue;
            }
            // 亲吻结束：爱心粒子重新出现，并从目标脸上飘出一小簇
            if (level.getGameTime() >= lock.endGameTime()) {
                setCharmParticles(mob, true);
                Vec3 mouth = mouthPos(mob);
                level.sendParticles(ParticleTypes.HEART, mouth.x, mouth.y, mouth.z, 8, 0.22D, 0.16D, 0.22D, 0.015D);
                it.remove();
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(lock.playerId());
            if (player == null) {
                // 亲吻者离线：提前结束，注意把爱心粒子恢复，别让目标一直不出爱心
                setCharmParticles(mob, true);
                it.remove();
                continue;
            }
            faceAndStop(mob, player);
        }
    }

    /** 目标生物脸部/嘴部附近的世界坐标，用于摆放爱心与音效。 */
    private static Vec3 mouthPos(Mob mob) {
        Vec3 look = mob.getLookAngle();
        double w = mob.getBbWidth();
        return new Vec3(
                mob.getX() + look.x * w * 0.8D,
                mob.getEyeY() - mob.getBbHeight() * 0.28D,
                mob.getZ() + look.z * w * 0.8D);
    }
}
