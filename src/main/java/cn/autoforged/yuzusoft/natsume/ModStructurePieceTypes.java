package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructurePieceTypes {
    public static final DeferredRegister<StructurePieceType> PIECE_TYPES =
        DeferredRegister.create(Registries.STRUCTURE_PIECE, CycloneSwordMod.MODID);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAFE_PIECE =
        PIECE_TYPES.register("cafe_piece", () -> (StructurePieceType.ContextlessType) CafeStructurePiece::new);

    public static void register(IEventBus bus) {
        PIECE_TYPES.register(bus);
    }

    private ModStructurePieceTypes() {}
}
