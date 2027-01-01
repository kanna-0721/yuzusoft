package cn.autoforged.yuzusoft.transformation;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.network.payload.SyncTransformationPayload;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Set;

/**
 * 变身系统的服务端核心：应用 / 撤销变身形态，并把形态同步给客户端。
 * <p>
 * 并入自独立模组 {@code mod_92152f0a}（变身法杖），仅包名与模组 id 改为 yuzusoft。
 */
public final class TransformationSystem {
    private static final String CURRENT = "transformation_current";
    /** 下线时暂存的当前血量（重登后重套属性时恢复）。 */
    private static final String SAVED_HEALTH = "transformation_saved_health";
    /**
     * 不参与变身系统的 BOSS 形态（凋宁 / 凋绫 / 茉影龙）：不会被击杀解锁、
     * 列表里不展示、服务端拒绝切换，旧存档里已解锁或正处于该形态的玩家也会变回玩家。
     */
    private static final Set<String> NOT_TRANSFORMABLE = Set.of(
            CycloneSwordMod.MODID + ":diaoning",
            CycloneSwordMod.MODID + ":diaoling",
            CycloneSwordMod.MODID + ":moli_shadow_dragon");
    private static final ResourceLocation HEALTH = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "health");
    private static final ResourceLocation SPEED = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "speed");
    private static final ResourceLocation ARMOR = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "armor");
    private static final ResourceLocation KNOCKBACK = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "knockback");
    private static final ResourceLocation ATTACK = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "attack");
    private static final ResourceLocation SCALE = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "scale");
    /** 提供护甲值的四个槽位。 */
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private TransformationSystem() {}

    public static boolean hasTransformation(Player player) { return player.getPersistentData().contains(CURRENT); }
    public static String current(Player player) { return player.getPersistentData().getString(CURRENT); }

    /** 当前变身生物类型；未变身或 id 无效时返回 null。 */
    public static EntityType<?> currentType(Player player) {
        String id = current(player);
        return id.isEmpty() ? null : EntityType.byString(id).orElse(null);
    }

    /** 该形态 id 是否属于可变身范围（排除已删除变身逻辑的 BOSS）。 */
    public static boolean isTransformable(String id) {
        return id != null && !id.isEmpty() && !NOT_TRANSFORMABLE.contains(id);
    }

    public static boolean transform(ServerLevel level, Player player, String id) {
        if (id.equals("minecraft:player")) {
            revert(player);
            return true;
        }
        if (!isTransformable(id)) return false;
        EntityType.byString(id).ifPresent(type -> apply(level, player, type, id));
        return id.equals(current(player));
    }

    public static void revert(Player player) {
        revertInternal(player);
        sync(player);
    }

    /** 向玩家本人及跟踪他的其他玩家同步当前变身形态（用于客户端渲染）。 */
    public static void sync(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        String id = current(serverPlayer);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(serverPlayer,
                new SyncTransformationPayload(serverPlayer.getUUID(), id.isEmpty() ? "minecraft:player" : id));
    }

    private static void revertInternal(Player player) {
        // 保留血量比例：从高血量形态（如凋灵 300 血）变回玩家时不能白拿一次回满
        float healthRatio = healthRatio(player);
        if (player instanceof ServerPlayer serverPlayer) TransformationCombat.reclaimWeapon(serverPlayer);
        removeFormModifiers(player);
        player.getPersistentData().remove(CURRENT);
        player.refreshDimensions();
        player.setHealth(healthFromRatio(player, healthRatio));
    }

    /** 当前血量占比（0~1），供切形态 / 变回玩家时按比例换算新血量上限。 */
    private static float healthRatio(Player player) {
        float max = player.getMaxHealth();
        return max > 0.0F ? Math.min(1.0F, Math.max(0.0F, player.getHealth() / max)) : 1.0F;
    }

    /** 按比例换算血量：至少 1 点（不变死），不超过新上限。 */
    private static float healthFromRatio(Player player, float ratio) {
        return Math.max(1.0F, Math.min(player.getMaxHealth(), ratio * player.getMaxHealth()));
    }

    /**
     * 下线时记下当前血量：重登后形态属性要重套，但重套前最大血量已被压回 20，
     * 不记下的话重登会直接变成 20/300。
     */
    public static void rememberHealth(Player player) {
        if (hasTransformation(player)) {
            player.getPersistentData().putFloat(SAVED_HEALTH, player.getHealth());
        } else {
            player.getPersistentData().remove(SAVED_HEALTH);
        }
    }

    /** 移除变身形态带来的全部属性修饰符（不含形态标记与背包）。 */
    private static void removeFormModifiers(Player player) {
        remove(player, Attributes.MAX_HEALTH, HEALTH);
        remove(player, Attributes.MOVEMENT_SPEED, SPEED);
        remove(player, Attributes.ARMOR, ARMOR);
        remove(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK);
        remove(player, Attributes.ATTACK_DAMAGE, ATTACK);
        remove(player, Attributes.SCALE, SCALE);
    }

    /**
     * 重新套用当前形态的属性。
     * <p>
     * 形态属性用的是 transient 修饰符，原版 {@code AttributeInstance.save()} 只保存 permanent 修饰符，
     * 所以重新登录后修饰符会丢；而形态标记 {@link #CURRENT} 存在持久化数据里还在。
     * 登录时调用本方法把属性补回去，不改形态、不动背包、不回血。
     */
    public static void reapply(Player player) {
        EntityType<?> type = currentType(player);
        if (type == null || !(player.level() instanceof ServerLevel level)) return;
        Entity entity = type.create(level);
        if (!(entity instanceof LivingEntity target)) return;
        removeFormModifiers(player);
        player.refreshDimensions();
        applyFormAttributes(player, target);
        player.refreshDimensions();
        float saved = player.getPersistentData().getFloat(SAVED_HEALTH);
        player.getPersistentData().remove(SAVED_HEALTH);
        player.setHealth(saved > 0.0F
                ? Math.min(saved, player.getMaxHealth())
                : Math.min(player.getHealth(), player.getMaxHealth()));
    }

    private static void apply(ServerLevel level, Player player, EntityType<?> type, String id) {
        Entity entity = type.create(level);
        if (!(entity instanceof LivingEntity target)) return;
        // 保留当前血量比例：切换形态不再回满血，否则残血时反复切形态等于无限回血
        float healthRatio = healthRatio(player);
        revertInternal(player);
        applyFormAttributes(player, target);
        player.getPersistentData().putString(CURRENT, id);
        if (player instanceof ServerPlayer serverPlayer) TransformationCombat.grantWeapon(serverPlayer, type);
        player.refreshDimensions();
        player.setHealth(healthFromRatio(player, healthRatio));
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(), 32, .5, 1, .5, .1);
        player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2f);
        sync(player);
        clearStaleTargets(player, type);
    }

    /** 把形态的属性差异套到玩家身上（血量 / 移速 / 护甲 / 击退抗性 / 攻击力 / 体型缩放）。 */
    private static void applyFormAttributes(Player player, LivingEntity target) {
        addDifference(player, target, Attributes.MAX_HEALTH, HEALTH);
        addDifference(player, target, Attributes.MOVEMENT_SPEED, SPEED);
        addArmorDifference(player, target);
        addDifference(player, target, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK);
        addAttackDifference(player, target);
        AttributeInstance sourceScale = player.getAttribute(Attributes.SCALE);
        if (sourceScale != null) {
            // 缩放以「视高比」为准，保证矮小生物（蜘蛛、蝙蝠等）视角真的降低；
            // 调用前玩家属性已复位并 refreshDimensions 过，故 getEyeHeight() 是未变身的 1.62。
            double baseEye = Math.max(0.1D, player.getEyeHeight());
            double targetEye = target.getDimensions(target.getPose()).eyeHeight();
            double scale = Math.max(0.35D, Math.min(3.0D, targetEye / baseEye));
            sourceScale.addOrUpdateTransientModifier(new AttributeModifier(SCALE, scale - 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** 变身后，清理周围怪物对该玩家已存在的锁定（新形态本不该被它们攻击时）。 */
    private static void clearStaleTargets(Player player, EntityType<?> disguised) {
        if (!(player.level() instanceof ServerLevel level)) return;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0D))) {
            if (mob.getTarget() == player && !TransformationTargeting.wouldTarget(mob, disguised, level)) {
                mob.setTarget(null);
            }
        }
    }

    private static void addDifference(Player player, LivingEntity target, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance source = player.getAttribute(attribute);
        AttributeInstance wanted = target.getAttribute(attribute);
        if (source == null || wanted == null) return;
        double difference = wanted.getValue() - source.getValue();
        if (Math.abs(difference) > .0001) source.addOrUpdateTransientModifier(new AttributeModifier(id, difference, AttributeModifier.Operation.ADD_VALUE));
    }

    /**
     * 攻击力：变身后取形态攻击力，但不低于原版空手 1 点。
     * <p>
     * 否则变身成攻击力为 0 的生物（如乃爱）后，空手攻击伤害会变成 0，导致完全打不动。
     */
    private static void addAttackDifference(Player player, LivingEntity target) {
        AttributeInstance source = player.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance wanted = target.getAttribute(Attributes.ATTACK_DAMAGE);
        if (source == null || wanted == null) return;
        double value = Math.max(wanted.getValue(), 1.0D);
        double difference = value - source.getValue();
        if (Math.abs(difference) > .0001) {
            source.addOrUpdateTransientModifier(new AttributeModifier(ATTACK, difference, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void remove(Player player, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.removeModifier(id);
    }

    /**
     * 护甲：最终护甲 = 变身形态护甲 + 玩家穿戴装备提供的护甲。
     * <p>
     * 不能用 {@link #addDifference}——玩家的 ARMOR 总值里**已经包含**装备护甲，
     * 直接取差值会把装备贡献整个减掉（原 bug：变身后穿甲不算护甲值）。
     * 这里先把装备贡献从总值里剔除得到玩家自身护甲，再让差值只补上"形态护甲 - 玩家自身护甲"，
     * 于是穿在身上的护甲会与形态护甲叠加；装备之后增减也是实时的（装备修正始终生效）。
     */
    private static void addArmorDifference(Player player, LivingEntity target) {
        AttributeInstance source = player.getAttribute(Attributes.ARMOR);
        AttributeInstance wanted = target.getAttribute(Attributes.ARMOR);
        if (source == null || wanted == null) return;
        double equipment = equipmentArmor(player);
        double difference = wanted.getValue() - (source.getValue() - equipment);
        if (Math.abs(difference) > .0001) {
            source.addOrUpdateTransientModifier(new AttributeModifier(ARMOR, difference, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** 汇总玩家四个护甲槽位上装备（含其附魔属性效果）提供的 ARMOR 值。 */
    private static double equipmentArmor(Player player) {
        double[] sum = {0.0D};
        Holder<Attribute> armor = Attributes.ARMOR;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            stack.forEachModifier(slot, (attribute, modifier) -> {
                if (attribute.value() == armor.value()
                        && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                    sum[0] += modifier.amount();
                }
            });
        }
        return sum[0];
    }
}