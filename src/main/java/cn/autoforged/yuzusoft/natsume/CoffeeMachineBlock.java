package cn.autoforged.yuzusoft.natsume;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 咖啡机：不再有熔炉/容器界面，只保留「被咖啡馆员工认领为咖啡师工作站」与
 * 「手持水瓶 + 背包有咖啡豆 → 换一杯无糖咖啡」两个功能。
 */
public class CoffeeMachineBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<CoffeeMachineBlock> CODEC = simpleCodec(CoffeeMachineBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public CoffeeMachineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    /** 手持水瓶右键：背包里有咖啡豆时，消耗水瓶与 1 个咖啡豆换一杯无糖咖啡。 */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!isWaterBottle(stack)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!hasCoffeeBeans(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.yuzusoft.coffee_machine.need_coffee_beans"), true);
            }
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            consumeOneCoffeeBean(player);
            stack.consume(1, player);
            ItemStack coffee = new ItemStack(CafeItems.COFFEE_BOTTLE.get());
            if (!player.getInventory().add(coffee)) {
                player.drop(coffee, false);
            }
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 普通水瓶（不是药水、喷溅或滞留药水，也没有自定义药水成分）。 */
    private static boolean isWaterBottle(ItemStack stack) {
        return stack.is(Items.POTION)
                && ItemStack.isSameItemSameComponents(stack, PotionContents.createItemStack(Items.POTION, Potions.WATER));
    }

    /** 玩家背包（含快捷栏与副手）里是否有咖啡豆。 */
    private static boolean hasCoffeeBeans(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(CafeItems.COFFEE_BEANS.get())) {
                return true;
            }
        }
        return false;
    }

    /** 从背包里扣掉 1 个咖啡豆（调用前需先用 {@link #hasCoffeeBeans} 确认存在）。 */
    private static void consumeOneCoffeeBean(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack slot = inventory.getItem(i);
            if (slot.is(CafeItems.COFFEE_BEANS.get())) {
                slot.shrink(1);
                return;
            }
        }
    }
}
