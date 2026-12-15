package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.ScatteredFeaturePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class CafeStructurePiece extends ScatteredFeaturePiece {
    private static final int WIDTH = 19;
    private static final int HEIGHT = 16;
    private static final int DEPTH = 19;
    /** 结构模板 id：data/yuzusoft/structure/cafe.nbt（由 /structure save 导出）。方块与朝向由引擎按模板放置。 */
    private static final ResourceLocation TEMPLATE_ID =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "cafe");

    /** 地面高度由 findGenerationPoint 一次性算出并传入，包围盒从此固定；
     *  不再在 postProcess 里调 updateAverageGroundHeight（它每区块都会移动包围盒，
     *  导致跨区块的 19×19 结构各区块在不同 Y 铺放，互相清空 → 区块边界残缺）。 */
    public CafeStructurePiece(RandomSource random, int x, int y, int z) {
        super(ModStructurePieceTypes.CAFE_PIECE.get(), x, y, z, WIDTH, HEIGHT, DEPTH, getRandomHorizontalDirection(random));
    }

    public CafeStructurePiece(CompoundTag tag) {
        super(ModStructurePieceTypes.CAFE_PIECE.get(), tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
    }

    @Override
    public void postProcess(
        WorldGenLevel level,
        StructureManager manager,
        ChunkGenerator generator,
        RandomSource random,
        BoundingBox box,
        ChunkPos chunkPos,
        BlockPos anchor
    ) {
        placeTemplate(level, manager, random, box);
        spawnEntities(level, box);
    }

    /** 把结构模板铺到世界。方块状态、楼梯/活板门朝向与随机旋转全部交给引擎处理，与 getWorldPos 对齐。 */
    private void placeTemplate(WorldGenLevel level, StructureManager manager, RandomSource random, BoundingBox box) {
        // 只清空结构自身 19×16×19 占用盒内的方块（树/地物/山丘，及重叠的其它结构如村庄），
        // 再铺模板，保证盒内只剩咖啡馆自身方块。
        // 注意：入参 box 是「当前生成 chunk」的全高柱体（y 含基岩），绝不能用它整格清空，
        // 否则会挖穿整个区块直达基岩。改为按本地坐标遍历结构盒，并仅处理与当前 chunk 相交部分，
        // 各 chunk 各自清空自己那一片，拼接起来仍是完整结构盒。
        for (int h = 0; h < HEIGHT; h++) {
            for (int i = 0; i < WIDTH; i++) {
                for (int j = 0; j < DEPTH; j++) {
                    BlockPos w = new BlockPos(getWorldPos(i, h, j));
                    if (!box.isInside(w)) continue;
                    level.setBlock(w, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        level.getServer().getStructureManager().get(TEMPLATE_ID).ifPresent(template -> {
            StructurePlaceSettings settings = new StructurePlaceSettings()
                    .setIgnoreEntities(true)
                    .setBoundingBox(box);
            // 关键修复：placeInWorld 用 mirror+rotation 把模板本地坐标映射到世界，
            // 必须与 getWorldPos（ScatteredFeaturePiece 的本地坐标映射）完全一致，否则
            // 清空盒/实体位置会与铺放位置错位 → 朝 NORTH/EAST 的咖啡馆被铺进未清空的地形
            // （树/山丘直接穿进建筑，且部分落到 piece 包围盒外被截断）。
            // 注意：getRotation()/getMirror() 是给方块朝向用的（基于 getWorldPos 约定），
            // 与 StructureTemplate 的位置变换语义不同，不能直接套用。
            switch (getOrientation()) {
                case SOUTH -> { /* NONE + NONE */ }
                case WEST -> settings.setRotation(Rotation.CLOCKWISE_90); // NONE + CW90
                case EAST -> settings.setRotation(Rotation.COUNTERCLOCKWISE_90).setMirror(Mirror.FRONT_BACK); // FRONT_BACK + CCW90
                case NORTH -> settings.setMirror(Mirror.LEFT_RIGHT); // LEFT_RIGHT + NONE
                default -> { /* 无朝向（不应出现）：与 getWorldPos 的 identity 分支一致 */ }
            }
            template.placeInWorld(level, new BlockPos(getWorldPos(0, 0, 0)), BlockPos.ZERO, settings, random, 2);
        });
    }

    /** 生成结构实体。模板只铺方块（setIgnoreEntities(true)），实体手动生成。
     *  每个实体只用 box.isInside 判定「当前正在生成的 chunk 是否包含它的挂载位置」，
     *  即该 chunk 的墙已由 placeTemplate 铺好 → 挂墙实体（画/展示框）不掉落；
     *  不同 chunk 各生成自己那一份，也不会重复。 */
    private void spawnEntities(WorldGenLevel level, BoundingBox box) {
        // 员工（barista，需 role/home/persistence 逻辑）
        spawnNatsume(level, box, this.getWorldPos(12, 1, 9));
        // 装饰实体：朝向与物品取自 cafe.nbt（本地朝向，经 rotateDir 转到世界朝向）
        spawnGlowFrame(level, box, 3, 2, 13, Direction.EAST, new ItemStack(CafeItems.CAFE_RECORD.get()));
        spawnGlowFrame(level, box, 3, 2, 11, Direction.EAST, new ItemStack(Items.BREAD));
        spawnGlowFrame(level, box, 13, 4, 3, Direction.NORTH, new ItemStack(Items.CAKE));
        spawnPainting(level, box, 6, 3, 15, Direction.NORTH);
        spawnPainting(level, box, 10, 3, 15, Direction.NORTH);
    }

    /** 把本地朝向旋转到世界朝向（与 getWorldPos 的旋转一致）。 */
    private Direction rotateDir(int ox, int oy, int oz, Direction dir) {
        BlockPos a = this.getWorldPos(ox, oy, oz);
        BlockPos b = this.getWorldPos(ox + dir.getStepX(), oy + dir.getStepY(), oz + dir.getStepZ());
        return Direction.fromDelta(b.getX() - a.getX(), b.getY() - a.getY(), b.getZ() - a.getZ());
    }

    private void spawnNatsume(WorldGenLevel level, BoundingBox box, BlockPos pos) {
        if (!box.isInside(pos)) return;
        NatsumeEntity natsume = CafeEntities.NATSUME.get().create(level.getLevel());
        if (natsume == null) return;
        natsume.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        natsume.setCafeRole(NatsumeEntity.BARISTA);
        natsume.setIntendedRole(NatsumeEntity.BARISTA);
        BlockPos home = this.getWorldPos(WIDTH / 2, 1, DEPTH / 2);
        natsume.setHome(home, Math.max(WIDTH, DEPTH) * 0.7);
        natsume.setPersistenceRequired();
        natsume.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level.addFreshEntityWithPassengers(natsume);
    }

    private void spawnPainting(WorldGenLevel level, BoundingBox box, int ox, int oy, int oz, Direction localFace) {
        BlockPos w = this.getWorldPos(ox, oy, oz);
        if (!box.isInside(w)) return;
        var holder = level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT)
                .getHolderOrThrow(ResourceKey.create(Registries.PAINTING_VARIANT, ResourceLocation.withDefaultNamespace("graham")));
        Painting p = new Painting(level.getLevel(), w, rotateDir(ox, oy, oz, localFace), holder);
        level.addFreshEntity(p);
    }

    private void spawnGlowFrame(WorldGenLevel level, BoundingBox box, int ox, int oy, int oz, Direction localFace, ItemStack stack) {
        BlockPos w = this.getWorldPos(ox, oy, oz);
        if (!box.isInside(w)) return;
        GlowItemFrame f = new GlowItemFrame(level.getLevel(), w, rotateDir(ox, oy, oz, localFace));
        f.setItem(stack, false);
        level.addFreshEntity(f);
    }
}
