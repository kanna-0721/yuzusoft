package cn.autoforged.yuzusoft.advancement;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.component.ModAttachments;
import cn.autoforged.yuzusoft.entity.custom.VillageGuardianEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

import java.util.UUID;

/**
 * 成就的服务端触发逻辑：
 * <ul>
 *   <li>伞反弹击杀 —— 弹射物命中死亡时读取反弹标记，击杀原射击者才发成就；</li>
 *   <li>治愈之风 —— 在七海光环范围内因生命恢复实际回血累计 50 点；</li>
 * </ul>
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public final class ModAdvancementEvents {
    private ModAdvancementEvents() {}

    /** 反弹弹射物上的持久数据键：反弹者 UUID。 */
    public static final String REFLECTED_BY_TAG = "YuzusoftReflectedBy";
    /** 反弹弹射物上的持久数据键：反弹前的原射击者 UUID。 */
    public static final String REFLECTED_TARGET_TAG = "YuzusoftReflectedTarget";

    private static final float NANAMI_HEAL_GOAL = 50.0F;
    private static final double NANAMI_AURA_RANGE = 8.5D;

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getSource().getDirectEntity() instanceof Projectile projectile)) {
            return;
        }
        CompoundTag tag = projectile.getPersistentData();
        if (!tag.hasUUID(REFLECTED_BY_TAG)) {
            return;
        }
        // 只认「反弹后击杀原射击者」，避免随便打中别的生物也算
        if (tag.hasUUID(REFLECTED_TARGET_TAG)
                && !tag.getUUID(REFLECTED_TARGET_TAG).equals(event.getEntity().getUUID())) {
            return;
        }
        UUID reflectorId = tag.getUUID(REFLECTED_BY_TAG);
        ServerPlayer reflector = level.getServer().getPlayerList().getPlayer(reflectorId);
        if (reflector != null) {
            ModCriteria.grant(ModCriteria.UMBRELLA_REFLECT_KILL, reflector);
        }
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.hasEffect(MobEffects.REGENERATION)) {
            return;
        }
        float missing = player.getMaxHealth() - player.getHealth();
        if (missing <= 0.0F) {
            return;
        }
        boolean nearNanami = !player.serverLevel()
                .getEntitiesOfClass(VillageGuardianEntity.class,
                        player.getBoundingBox().inflate(NANAMI_AURA_RANGE), VillageGuardianEntity::isAlive)
                .isEmpty();
        if (!nearNanami) {
            return;
        }
        // 事件发生在回血之前，实际治疗量不会超过当前缺失的生命值
        float healed = Math.min(event.getAmount(), missing);
        if (healed <= 0.0F) {
            return;
        }
        float total = player.getData(ModAttachments.NANAMI_HEAL_TOTAL) + healed;
        player.setData(ModAttachments.NANAMI_HEAL_TOTAL, total);
        if (total >= NANAMI_HEAL_GOAL) {
            ModCriteria.grant(ModCriteria.NANAMI_HEAL, player);
        }
    }
}
