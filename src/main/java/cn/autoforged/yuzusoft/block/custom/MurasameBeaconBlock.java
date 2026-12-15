package cn.autoforged.yuzusoft.block.custom;

import cn.autoforged.yuzusoft.block.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 丛雨信标：外观 / 波束 / 底座检测 / 界面等一切行为照搬原版信标，
 * 只是方块实体换成 {@link MurasameBeaconBlockEntity}（效果等级 +1、持续时长翻倍）。
 */
public class MurasameBeaconBlock extends BeaconBlock {
    public MurasameBeaconBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MurasameBeaconBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return createTickerHelper(blockEntityType, ModBlocks.MURASAME_BEACON_ENTITY.get(),
                MurasameBeaconBlockEntity::tick);
    }
}
