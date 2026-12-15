package cn.autoforged.yuzusoft.entity.ai;

import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * 和奏的「捡吉他」目标：主手为空时，走向附近掉落的吉他并捡起装备。
 * 只有好感度 ≥ 300（可参战）时才会启用。
 */
public class KariyaGuitarPickupGoal extends Goal {

    private static final double SEARCH_RADIUS = 12.0D;
    private static final double PICKUP_DISTANCE_SQR = 2.25D;

    private final KariyaWakanaEntity mob;
    @Nullable
    private ItemEntity targetItem;
    private int cooldown;

    public KariyaGuitarPickupGoal(KariyaWakanaEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.mob.getFavor() < KariyaWakanaEntity.COMBAT_THRESHOLD) {
            return false;
        }
        if (!this.mob.getMainHandItem().isEmpty()) {
            return false;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        this.targetItem = this.findGuitar();
        return this.targetItem != null;
    }

    @Override
    public void start() {
        if (this.targetItem != null) {
            this.mob.getNavigation().moveTo(this.targetItem, 1.15D);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.targetItem != null
                && !this.targetItem.isRemoved()
                && this.mob.getMainHandItem().isEmpty()
                && this.mob.getFavor() >= KariyaWakanaEntity.COMBAT_THRESHOLD;
    }

    @Override
    public void tick() {
        if (this.targetItem == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(this.targetItem, 30.0F, 30.0F);
        if (this.mob.distanceToSqr(this.targetItem) > PICKUP_DISTANCE_SQR) {
            this.mob.getNavigation().moveTo(this.targetItem, 1.15D);
            return;
        }
        this.pickUp();
    }

    @Override
    public void stop() {
        this.targetItem = null;
        this.mob.getNavigation().stop();
        this.cooldown = 20;
    }

    private void pickUp() {
        if (this.targetItem == null) {
            return;
        }
        ItemStack source = this.targetItem.getItem();
        ItemStack picked = source.copyWithCount(1);
        source.shrink(1);
        if (source.isEmpty()) {
            this.targetItem.discard();
        }
        this.mob.setItemSlot(EquipmentSlot.MAINHAND, picked);
        this.mob.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
        this.targetItem = null;
    }

    @Nullable
    private ItemEntity findGuitar() {
        List<ItemEntity> items = this.mob.level().getEntitiesOfClass(
                ItemEntity.class,
                this.mob.getBoundingBox().inflate(SEARCH_RADIUS),
                entity -> isGuitar(entity.getItem()));
        return items.stream()
                .min(Comparator.comparingDouble(this.mob::distanceToSqr))
                .orElse(null);
    }

    private static boolean isGuitar(ItemStack stack) {
        return stack.is(ModItems.GUITAR_WEAPON.get())
                || stack.is(ModItems.GUITAR_WEAPON_FIXED.get());
    }
}
