package cn.autoforged.yuzusoft.natsume;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class CafeStructure extends Structure {
    public static final MapCodec<CafeStructure> CODEC = simpleCodec(CafeStructure::new);

    public CafeStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // 在区块中部地面生成咖啡馆；地面 Y 在此一次性算出传给 piece，
        // 避免在 postProcess 里逐区块调整导致跨区块残缺。
        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
            ChunkPos pos = context.chunkPos();
            int x = pos.getMiddleBlockX();
            int z = pos.getMiddleBlockZ();
            int y = context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            builder.addPiece(new CafeStructurePiece(context.random(), x, y, z));
        });
    }

    @Override
    public StructureType<?> type() {
        return ModStructureTypes.CAFE.get();
    }
}
