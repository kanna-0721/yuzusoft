package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 高压锅：外观/交互仿熔炉的烹饪方块。
 *
 * <p>点燃方式与原版 TNT 一致——打火石右键或火焰弹命中后转为「已点燃」的高压锅实体，
 * 60 tick 后爆炸；爆炸不破坏方块与掉落物，只伤害生物，并把 4 格内的生肉变成熟肉。
 * {@link #PRIMED} 只用于渲染已点燃状态的通体红色模型（实体版高压锅渲染器读取该状态）。
 */
public class PressureCookerBlock extends BaseEntityBlock {
    public static final MapCodec<PressureCookerBlock> CODEC = simpleCodec(PressureCookerBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** 已点燃（渲染红色模型用；实际引爆由 {@link PrimedPressureCookerEntity} 负责）。 */
    public static final BooleanProperty PRIMED = BooleanProperty.create("primed");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public PressureCookerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, Boolean.FALSE)
                .setValue(PRIMED, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, PRIMED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PressureCookerBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MenuProvider provider) {
            player.openMenu(provider, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.FLINT_AND_STEEL)) {
            if (!level.isClientSide) {
                prime(level, pos, player);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** 火焰弹（烈焰人小火球 / 恶魂大火球 / 末影龙火球）命中时点燃。 */
    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (projectile instanceof Fireball || projectile instanceof DragonFireball) {
            prime(level, hit.getBlockPos(), null);
        }
    }

    /** 移除高压锅方块并在原位置生成 {@link PrimedPressureCookerEntity#FUSE_TICKS} tick 后爆炸的高压锅实体。 */
    public static void prime(Level level, BlockPos pos, @Nullable LivingEntity igniter) {
        if (level.isClientSide || !(level.getBlockState(pos).getBlock() instanceof PressureCookerBlock)) {
            return;
        }
        // removeBlock 会触发 onRemove，把锅里的东西原样掉出（爆炸不会破坏这些掉落物）
        level.removeBlock(pos, false);
        PrimedPressureCookerEntity cooker = new PrimedPressureCookerEntity(level,
                pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, igniter);
        level.addFreshEntity(cooker);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) {
                net.minecraft.world.Containers.dropContents(level, pos, container);
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.PRESSURE_COOKER_ENTITY.get(),
                PressureCookerBlockEntity::serverTick);
    }
}
