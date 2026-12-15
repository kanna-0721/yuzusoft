package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.component.ModDataComponents;
import cn.autoforged.yuzusoft.effect.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * "0721不祥之瓶"（1-5 级，等级存于数据组件 {@link ModDataComponents#BOTTLE_0721_LEVEL}）。
 * 与原版不祥之瓶一致：右键后进入 32 tick 的饮用过程（DRINK 动画），饮完才生效——
 * 施加 0721 不祥之兆（8 分钟，放大器 = 等级-1，对应袭击等级 1-5），
 * 生存模式消耗 1 瓶且不返还玻璃瓶（与原版不祥之瓶一致）；仍可堆叠 64。
 */
public class OmensBottle0721Item extends Item {

    public OmensBottle0721Item(Properties properties) {
        super(properties);
    }

    /**
     * 按瓶内等级返回翻译键：item.yuzusoft.omen_0721_bottle_level_1 ~ _5，
     * 使所有瓶子（创造栏 / 巡逻队长掉落）都显示"… I ~ V"等级后缀。
     */
    @Override
    public String getDescriptionId(ItemStack stack) {
        int bottleLevel = Mth.clamp(stack.getOrDefault(ModDataComponents.BOTTLE_0721_LEVEL, 1), 1, 5);
        return super.getDescriptionId() + "_level_" + bottleLevel;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        // 开始饮用（与饮原版药水一致），不立即生效
        return ItemUtils.startUsingInstantly(level, player, usedHand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            // 等级 1-5 → 0721 不祥之兆放大器 0-4 → Effect0721BadOmen 触发袭击等级 1-5
            int bottleLevel = Mth.clamp(stack.getOrDefault(ModDataComponents.BOTTLE_0721_LEVEL, 1), 1, 5);
            // 与原版兆头互斥：不祥之兆 / 试炼之兆 / 袭击之兆 都不能与 0721 不祥之兆共存；
            // 残留的 RAID_OMEN 倒计时结束后还会再触发一次 createOrExtendRaid，必须一并清掉
            entity.removeEffect(MobEffects.BAD_OMEN);
            entity.removeEffect(MobEffects.TRIAL_OMEN);
            entity.removeEffect(MobEffects.RAID_OMEN);
            if (entity instanceof ServerPlayer serverPlayer) {
                serverPlayer.clearRaidOmenPosition();
            }
            entity.addEffect(new MobEffectInstance(ModEffects.EFFECT_0721_BAD_OMEN, 4800, bottleLevel - 1));
        }
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            // 与原版不祥之瓶一致：喝完直接消耗，不返还玻璃瓶
            if (stack.getCount() == 1) {
                return ItemStack.EMPTY;
            }
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
