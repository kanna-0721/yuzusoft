package cn.autoforged.yuzusoft.effect;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.community.Group0721Helper;
import cn.autoforged.yuzusoft.natsume.CafeEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * 「同位转化」的转化表与执行逻辑。
 *
 * <p>四条循环链：
 * <pre>
 * 宁宁 → 芳乃 → 绫濑 → 栞那 → 乃爱 → 惠凪 → 宁宁
 * 巡 → 茉子 → 七海 → 夏目 → 天音 → 杏珠 → 巡
 * 紬 → 丛雨 → 茉优 → 希 → 来海 → 月望 → 紬
 * 憧子 → 羽月 → 辉耶 → 莉莉子 → 憧子
 * </pre>
 */
public final class IsotopeTransformations {

    private static final String IMMUNE_UNTIL_TAG = "yuzusoft:isotope_immune_until";
    private static final long IMMUNE_TICKS = 600L;

    /** 延迟构建：避免在注册表尚未填充时调用 DeferredHolder#get()。 */
    @Nullable
    private static Map<EntityType<?>, EntityType<?>> next;

    private IsotopeTransformations() {
    }

    private static Map<EntityType<?>, EntityType<?>> nextTable() {
        if (next == null) {
            next = build();
        }
        return next;
    }

    private static Map<EntityType<?>, EntityType<?>> build() {
        Map<EntityType<?>, EntityType<?>> map = new HashMap<>();
        chain(map,
                ModEntities.DETONATOR_THROWING_MONSTER.get(), // 宁宁
                ModEntities.GUARDIAN_TRADER.get(),            // 芳乃
                ModEntities.FLOATING_SENTINEL.get(),          // 绫濑
                ModEntities.SPRINKLER_CREEP.get(),            // 栞那
                ModEntities.DUAL_FORM_MOB.get(),              // 乃爱
                ModEntities.GUITAR_MONSTER.get());            // 惠凪
        chain(map,
                ModEntities.FROST_GUARDIAN.get(),             // 巡
                ModEntities.SHADOW_ASSASSIN.get(),            // 茉子
                ModEntities.VILLAGE_GUARDIAN.get(),           // 七海
                CafeEntities.NATSUME.get(),                   // 夏目
                ModEntities.HUMANOID_CREATURE.get(),          // 天音
                ModEntities.FLASHBANG_MONSTER.get());         // 杏珠
        chain(map,
                ModEntities.HAMMER_WIELDER.get(),             // 紬
                ModEntities.GUARDIAN.get(),                   // 丛雨
                ModEntities.FROST_GUARDIAN_V2.get(),          // 茉优
                ModEntities.XIAOXI.get(),                     // 希
                ModEntities.DIAMOND_GUARDIAN.get(),           // 来海
                ModEntities.SHIMAGOE_TSUKUMI.get());          // 月望
        chain(map,
                ModEntities.TOGAKUSHI_TOUKO.get(),            // 憧子
                ModEntities.WATER_SPIRIT.get(),               // 羽月
                ModEntities.HOSHIKAWA_KAGUYA.get(),           // 辉耶
                ModEntities.SLEEPY_SPIRIT.get());             // 莉莉子
        return Map.copyOf(map);
    }

    private static void chain(Map<EntityType<?>, EntityType<?>> map, EntityType<?>... types) {
        for (int i = 0; i < types.length; i++) {
            map.put(types[i], types[(i + 1) % types.length]);
        }
    }

    @Nullable
    public static EntityType<?> next(EntityType<?> type) {
        return nextTable().get(type);
    }

    public static boolean isMapped(EntityType<?> type) {
        return nextTable().containsKey(type);
    }

    /**
     * @param amplifier 0 = 同位转化 I，1 = 同位转化 II
     */
    public static boolean isImmune(Mob mob, int amplifier) {
        // 仅 0721 袭击 / 0721 试炼刷出的生物免疫；自然生成的不免疫
        if (Group0721Helper.isSpawnedBy0721(mob)) {
            return true;
        }
        // 刚转化完的 30 秒免疫
        if (mob.getPersistentData().getLong(IMMUNE_UNTIL_TAG) > mob.level().getGameTime()) {
            return true;
        }
        if (amplifier <= 0) {
            // I 级只对怪物生效，友好生物免疫
            return mob.getType().getCategory() != MobCategory.MONSTER;
        }
        // II 级额外排除乃爱与驯服宠物
        if (mob.getType() == ModEntities.DUAL_FORM_MOB.get()) {
            return true;
        }
        if (mob instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        return CharmHelper.isCharmActive(mob) || CharmHelper.isPlayerTamed(mob);
    }

    public static boolean transform(Mob mob, int amplifier) {
        if (mob.level().isClientSide() || isImmune(mob, amplifier)) {
            return false;
        }
        EntityType<?> nextType = nextTable().get(mob.getType());
        if (nextType == null) {
            return false;
        }
        Entity created = nextType.create(mob.level());
        if (!(created instanceof Mob transformed)) {
            return false;
        }
        transformed.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
        transformed.setYHeadRot(mob.getYHeadRot());
        transformed.setHealth(transformed.getMaxHealth());
        // 只继承玩家真正起过的名字：夏目等实体在构造时会写入与类型默认名相同的自定义名称，
        // 若原样复制，转化后的新实体会一直显示旧名字（如天音仍叫“四季夏目”）。
        Component customName = mob.getCustomName();
        if (customName != null && !mob.getType().getDescription().equals(customName)) {
            transformed.setCustomName(customName);
            transformed.setCustomNameVisible(mob.isCustomNameVisible());
        }
        transformed.setPersistenceRequired();
        transformed.getPersistentData().putLong(IMMUNE_UNTIL_TAG, mob.level().getGameTime() + IMMUNE_TICKS);
        mob.level().addFreshEntity(transformed);
        mob.discard();
        return true;
    }
}
