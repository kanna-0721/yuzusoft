package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.entity.custom.DrumBeats;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 鼓（并入自 toxic_drummer 工程）：玩家手持右键敲鼓，冷却 10 秒，
 * 对 21*21*21 范围内的怪物造成 2 秒中毒效果。
 */
public class DrumItem extends Item {
    public DrumItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide) {
            Vec3 center = player.position().add(0.0, 1.1, 0.0);
            List<LivingEntity> targets = DrumBeats.findTargets(level, center);
            DrumBeats.applyPoison(targets);
            level.playSound((Player) null, player.blockPosition(), ModSounds.DRUM_BEAT.get(),
                SoundSource.PLAYERS, 1.8F, 0.95F + level.random.nextFloat() * 0.1F);
            DrumBeats.spawnBeatRing(level, center);
        }

        player.swing(hand, true);
        player.getCooldowns().addCooldown(this, DrumBeats.ITEM_COOLDOWN_TICKS);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("yuzusoft.tooltip.drum"));
    }
}
