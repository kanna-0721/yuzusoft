package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.component.ModDataComponents;
import cn.autoforged.yuzusoft.effect.IsotopeTransformations;
import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.extensions.IItemExtension;

/**
 * 三味线：钻石斧级别的近战武器，右键可演奏。
 *
 * <p>演奏期间每秒消耗 5 点耐久，为玩家与 16 格内驯服宠物提供生命恢复 I；
 * 同时给 16 格内柚子社怪物挂上「同位转化 I」。再次右键停止演奏并立刻移除转化效果。
 */
public class ShamisenItem extends Item implements IItemExtension {

    private static final double EFFECT_RADIUS = 16.0D;
    private static final int EFFECT_INTERVAL = 20;
    private static final int DURABILITY_PER_SECOND = 5;
    private static final int ISOTOPE_DURATION = 200;
    /** 背景音乐时长约 3:57，播完自动结束演奏。 */
    private static final int MUSIC_TICKS = 237 * 20;

    public static final Tier TIER = new Tier() {
        @Override
        public int getUses() {
            return 721;
        }

        @Override
        public float getSpeed() {
            return 8.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 0.0F;
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
        }

        @Override
        public int getEnchantmentValue() {
            return 10;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.DIAMOND);
        }
    };

    public ShamisenItem(Properties properties) {
        super(properties.attributes(SwordItem.createAttributes(TIER, 9.0F, -3.0F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isPlaying(stack)) {
            if (!level.isClientSide) {
                stopPlaying(level, player, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!level.isClientSide) {
            setPlaying(stack, true);
            setPlayTicks(stack, 0);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.SHAMISEN_PLAY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player) || !isPlaying(stack)) {
            return;
        }
        boolean held = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
        if (!held) {
            stopPlaying(level, player, stack);
            return;
        }
        if (player.tickCount % EFFECT_INTERVAL != 0) {
            return;
        }
        int played = getPlayTicks(stack) + EFFECT_INTERVAL;
        if (played >= MUSIC_TICKS) {
            // 音乐播放完毕，自动收尾
            stopPlaying(level, player, stack);
            return;
        }
        setPlayTicks(stack, played);
        applyPlayingEffects(level, player);
        EquipmentSlot equipmentSlot = player.getMainHandItem() == stack
                ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(DURABILITY_PER_SECOND, player, equipmentSlot);
        if (stack.isEmpty()) {
            stopMusic(level, player);
            clearIsotopeEffects(level, player);
        }
    }

    private static void applyPlayingEffects(Level level, Player player) {
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, true, false), player);
        AABB area = player.getBoundingBox().inflate(EFFECT_RADIUS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
            if (isTamedPet(mob)) {
                mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, true, false), player);
            }
            if (mob.getType().getCategory() == MobCategory.MONSTER
                    && IsotopeTransformations.isMapped(mob.getType())
                    && !mob.hasEffect(ModEffects.ISOTOPE_TRANSFORMATION)
                    && !IsotopeTransformations.isImmune(mob, 0)) {
                // 只挂一次 10 秒，不刷新，否则效果永远不会到期
                mob.addEffect(new MobEffectInstance(
                        ModEffects.ISOTOPE_TRANSFORMATION, ISOTOPE_DURATION, 0), player);
            }
        }
    }

    private static boolean isTamedPet(Mob mob) {
        if (mob instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        return CharmHelper.isCharmActive(mob);
    }

    private static void stopPlaying(Level level, Player player, ItemStack stack) {
        setPlaying(stack, false);
        setPlayTicks(stack, 0);
        clearIsotopeEffects(level, player);
        stopMusic(level, player);
    }

    /** 通知附近客户端停止播放三味线音乐。 */
    private static void stopMusic(Level level, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(
                ModSounds.SHAMISEN_PLAY.get().getLocation(), SoundSource.PLAYERS);
        for (ServerPlayer listener : serverLevel.players()) {
            if (listener.distanceToSqr(player) <= 64.0D * 64.0D) {
                listener.connection.send(packet);
            }
        }
    }

    private static void clearIsotopeEffects(Level level, Player player) {
        AABB area = player.getBoundingBox().inflate(EFFECT_RADIUS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
            if (IsotopeTransformations.isMapped(mob.getType())) {
                mob.removeEffect(ModEffects.ISOTOPE_TRANSFORMATION);
            }
        }
    }

    private static boolean isPlaying(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.SHAMISEN_PLAYING.get()));
    }

    private static void setPlaying(ItemStack stack, boolean playing) {
        stack.set(ModDataComponents.SHAMISEN_PLAYING.get(), playing);
    }

    private static int getPlayTicks(ItemStack stack) {
        Integer ticks = stack.get(ModDataComponents.SHAMISEN_PLAY_TICKS.get());
        return ticks == null ? 0 : ticks;
    }

    private static void setPlayTicks(ItemStack stack, int ticks) {
        stack.set(ModDataComponents.SHAMISEN_PLAY_TICKS.get(), ticks);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    public int getEnchantmentValue(ItemStack stack) {
        return 10;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return stack.getCount() == 1;
    }

    public boolean canApplyAtEnchantingTable(ItemStack stack, Holder<Enchantment> enchantment) {
        if (enchantment.is(Enchantments.UNBREAKING)
                || enchantment.is(Enchantments.MENDING)
                || enchantment.is(Enchantments.VANISHING_CURSE)) {
            return true;
        }
        // 与钻石斧一致的附魔范围
        return enchantment.is(Enchantments.SHARPNESS)
                || enchantment.is(Enchantments.SMITE)
                || enchantment.is(Enchantments.BANE_OF_ARTHROPODS)
                || enchantment.is(Enchantments.KNOCKBACK)
                || enchantment.is(Enchantments.FIRE_ASPECT)
                || enchantment.is(Enchantments.LOOTING)
                || enchantment.is(Enchantments.EFFICIENCY)
                || enchantment.is(Enchantments.SILK_TOUCH)
                || enchantment.is(Enchantments.FORTUNE);
    }
}
