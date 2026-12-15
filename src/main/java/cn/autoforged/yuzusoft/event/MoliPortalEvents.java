package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.worldgen.MoliSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/**
 * 茉地传送门的搭建与拆除：
 * <ul>
 *   <li>手持茉子的头右键末地传送门框：框亮起（HAS_EYE=true），坐标记入 {@link MoliSavedData}；
 *       12 个框全部是茉子头时，内部 3×3 变为 {@link ModBlocks#MOLI_PORTAL}。</li>
 *   <li>手持茉子的头左键有眼睛的框：敲落。是茉子头则掉回茉子头并关闭传送门；是原版末影之眼则掉回末影之眼，
 *       恢复普通末地传送门框。</li>
 * </ul>
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class MoliPortalEvents {

    private static final int RING_SPAN = 4;

    @SubscribeEvent
    public static void onUseItemOnBlock(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.headItem(MobSkullType.HITACHI_MAKO).get())) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.END_PORTAL_FRAME) || state.getValue(EndPortalFrameBlock.HAS_EYE)) {
            return;
        }

        // 双端取消：阻止 BlockItem#useOn 把头颅方块放到别处，并让手臂摆动。
        event.cancelWithResult(ItemInteractionResult.SUCCESS);
        if (level.isClientSide || !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }

        MoliSavedData data = MoliSavedData.get(serverLevel.getServer());
        if (data.hasFrameHead(pos)) {
            return;
        }
        serverLevel.setBlock(pos, state.setValue(EndPortalFrameBlock.HAS_EYE, true), 3);
        data.addFrameHead(pos);
        serverLevel.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        tryActivate(serverLevel, pos, data);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.headItem(MobSkullType.HITACHI_MAKO).get())) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.END_PORTAL_FRAME) || !state.getValue(EndPortalFrameBlock.HAS_EYE)) {
            return;
        }

        // 双端取消：创造模式下 setUseBlock 无效，必须靠取消事件阻止客户端直接挖掉框。
        event.setCanceled(true);
        if (level.isClientSide || !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }

        MoliSavedData data = MoliSavedData.get(serverLevel.getServer());
        serverLevel.setBlock(pos, state.setValue(EndPortalFrameBlock.HAS_EYE, false), 3);
        if (data.hasFrameHead(pos)) {
            data.removeFrameHead(pos);
            net.minecraft.world.level.block.Block.popResource(serverLevel, pos,
                    new ItemStack(ModItems.headItem(MobSkullType.HITACHI_MAKO).get()));
            removeActivePortal(serverLevel, pos, data);
        } else {
            net.minecraft.world.level.block.Block.popResource(serverLevel, pos, new ItemStack(Items.ENDER_EYE));
        }
    }

    /** 12 框环（5×5 去 4 角）是否全部放上了茉子头，是则填充内部 3×3。 */
    private static void tryActivate(net.minecraft.server.level.ServerLevel level, BlockPos clicked, MoliSavedData data) {
        int y = clicked.getY();
        for (int dx = 0; dx <= RING_SPAN; dx++) {
            for (int dz = 0; dz <= RING_SPAN; dz++) {
                int x0 = clicked.getX() - dx;
                int z0 = clicked.getZ() - dz;
                if (!isRingPosition(clicked.getX(), clicked.getZ(), x0, z0)) {
                    continue;
                }
                if (isCompleteHeadRing(level, data, x0, z0, y)) {
                    fillInner(level, x0, z0, y);
                    return;
                }
            }
        }
    }

    /** 敲掉一个框后，若能找到包含该框的环，则清掉内部 3×3 的茉地传送门。 */
    private static void removeActivePortal(net.minecraft.server.level.ServerLevel level, BlockPos clicked, MoliSavedData data) {
        int y = clicked.getY();
        for (int dx = 0; dx <= RING_SPAN; dx++) {
            for (int dz = 0; dz <= RING_SPAN; dz++) {
                int x0 = clicked.getX() - dx;
                int z0 = clicked.getZ() - dz;
                if (!isRingPosition(clicked.getX(), clicked.getZ(), x0, z0)) {
                    continue;
                }
                if (hasPortalInterior(level, x0, z0, y)) {
                    clearInner(level, x0, z0, y);
                    return;
                }
            }
        }
    }

    /** (x,z) 是否为以 (x0,z0) 为左上角、边长 5 的框环上的 12 个位置之一（去掉 4 角与内部 3×3）。 */
    private static boolean isRingPosition(int x, int z, int x0, int z0) {
        boolean innerX = x >= x0 + 1 && x <= x0 + 3;
        boolean innerZ = z >= z0 + 1 && z <= z0 + 3;
        return (innerX && (z == z0 || z == z0 + RING_SPAN))
                || (innerZ && (x == x0 || x == x0 + RING_SPAN));
    }

    private static boolean isCompleteHeadRing(net.minecraft.server.level.ServerLevel level,
                                              MoliSavedData data, int x0, int z0, int y) {
        for (int x = x0; x <= x0 + RING_SPAN; x++) {
            for (int z = z0; z <= z0 + RING_SPAN; z++) {
                if (!isRingPosition(x, z, x0, z0)) {
                    continue;
                }
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (!state.is(Blocks.END_PORTAL_FRAME)
                        || !state.getValue(EndPortalFrameBlock.HAS_EYE)
                        || !data.hasFrameHead(pos)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean hasPortalInterior(net.minecraft.server.level.ServerLevel level, int x0, int z0, int y) {
        for (int x = x0 + 1; x <= x0 + 3; x++) {
            for (int z = z0 + 1; z <= z0 + 3; z++) {
                if (level.getBlockState(new BlockPos(x, y, z)).is(ModBlocks.MOLI_PORTAL.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void fillInner(net.minecraft.server.level.ServerLevel level, int x0, int z0, int y) {
        BlockState portal = ModBlocks.MOLI_PORTAL.get().defaultBlockState();
        for (int x = x0 + 1; x <= x0 + 3; x++) {
            for (int z = z0 + 1; z <= z0 + 3; z++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, portal, 3);
                }
            }
        }
    }

    private static void clearInner(net.minecraft.server.level.ServerLevel level, int x0, int z0, int y) {
        for (int x = x0 + 1; x <= x0 + 3; x++) {
            for (int z = z0 + 1; z <= z0 + 3; z++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (level.getBlockState(pos).is(ModBlocks.MOLI_PORTAL.get())) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }
}
