package cn.autoforged.yuzusoft.entity.ai;

import cn.autoforged.yuzusoft.balance.XiaoxiBalance;
import cn.autoforged.yuzusoft.entity.custom.XiaoxiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

import java.util.EnumSet;

/** 听到唱片机的歌声就走到旁边上台跳舞，唱片放完会自动下台。 */
public final class DanceAtJukeboxGoal extends MoveToBlockGoal {
    private final XiaoxiEntity dancer;

    public DanceAtJukeboxGoal(XiaoxiEntity dancer, double speedModifier) {
        super(dancer, speedModifier, XiaoxiBalance.JUKEBOX_SEARCH_RANGE, XiaoxiBalance.JUKEBOX_VERTICAL_RANGE);
        this.dancer = dancer;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!this.dancer.isTame() || this.dancer.isOrderedToSit() || this.dancer.isDancing()) {
            return false;
        }
        if (this.dancer.getTarget() != null) {
            return false;
        }
        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return this.dancer.isTame() && this.dancer.getTarget() == null && super.canContinueToUse();
    }

    @Override
    public void tick() {
        super.tick();
        boolean onStage = this.isReachedTarget();
        this.dancer.setDancing(onStage);
        // 记录正在为之起舞的唱片机，供舞台光环（恐惧 / 生命恢复）判断当前曲目。
        this.dancer.setDanceStage(onStage ? this.blockPos : null);
        if (onStage) {
            this.dancer.getNavigation().stop();
            this.dancer.getLookControl().setLookAt(
                    this.blockPos.getX() + 0.5D,
                    this.blockPos.getY() + 0.75D,
                    this.blockPos.getZ() + 0.5D,
                    30.0F,
                    30.0F);
        }
    }

    @Override
    public void stop() {
        super.stop();
        this.dancer.setDancing(false);
        this.dancer.setDanceStage(null);
    }

    @Override
    protected int nextStartTick(PathfinderMob mob) {
        return reducedTickDelay(20 + mob.getRandom().nextInt(40));
    }

    @Override
    public double acceptedDistance() {
        return XiaoxiBalance.DANCE_ACCEPTED_DISTANCE;
    }

    /** 目标是唱片机这一格本身，她会自动停在机器旁边。 */
    @Override
    protected BlockPos getMoveToTarget() {
        return this.blockPos;
    }

    @Override
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.JUKEBOX)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox)) {
            return false;
        }
        return !jukebox.getTheItem().isEmpty();
    }
}
