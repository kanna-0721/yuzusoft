package cn.autoforged.yuzusoft.mixin;

import cn.autoforged.yuzusoft.api.FurnaceLitAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 为 {@code AbstractFurnaceBlockEntity} 增加「强制续燃」入口（憧子让 16 格内烟熏炉常燃）。
 * <p>
 * 原版燃烧字段 {@code litTime / litDuration} 是包级私有，服务端每 tick 递减并在归零时熄火；
 * 这里通过 {@link Accessor} 把它们续到指定值，并在方块仍是熄灭状态时补一次 LIT 状态更新，
 * 让客户端播放火焰动画。
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin implements FurnaceLitAccessor {

    @Accessor("litTime")
    public abstract int yuzusoft$getLitTime();

    @Accessor("litTime")
    public abstract void yuzusoft$setLitTime(int litTime);

    @Accessor("litDuration")
    public abstract int yuzusoft$getLitDuration();

    @Accessor("litDuration")
    public abstract void yuzusoft$setLitDuration(int litDuration);

    @Override
    public void yuzusoft$keepLit(int ticks) {
        int litTime = this.yuzusoft$getLitTime();
        if (litTime >= ticks) {
            return;
        }
        this.yuzusoft$setLitTime(ticks);
        this.yuzusoft$setLitDuration(Math.max(this.yuzusoft$getLitDuration(), ticks));

        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockPos pos = self.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(AbstractFurnaceBlock.LIT) && !state.getValue(AbstractFurnaceBlock.LIT)) {
            level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, true), 3);
        }
    }
}
