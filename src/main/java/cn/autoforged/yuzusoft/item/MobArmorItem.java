package cn.autoforged.yuzusoft.item;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.menu.MobArmorMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 生物盔甲编辑器：右键已驯服的生物，或芳乃 / 丛雨 / 乃爱，打开其装备栏 GUI。
 */
public class MobArmorItem extends Item {
    public MobArmorItem(Properties properties) {
        super(properties);
    }

    /** 可编辑目标：原版已驯服生物，或芳乃 / 丛雨 / 乃爱。 */
    public static boolean canEdit(Mob mob) {
        if (CharmHelper.isPlayerTamed(mob)) {
            return true;
        }
        EntityType<?> type = mob.getType();
        return type == ModEntities.GUARDIAN_TRADER.get()
                || type == ModEntities.GUARDIAN.get()
                || type == ModEntities.DUAL_FORM_MOB.get();
    }

    /** 手持时左键不误伤生物，只保留右键编辑装备的功能。 */
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Mob mob)) {
            return InteractionResult.PASS;
        }
        if (!canEdit(mob)) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.mob_armor.invalid"), true);
            }
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (id, playerInventory, p) -> new MobArmorMenu(id, playerInventory, mob),
                            mob.getDisplayName()),
                    buffer -> buffer.writeVarInt(mob.getId()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.yuzusoft.mob_armor.tooltip"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
