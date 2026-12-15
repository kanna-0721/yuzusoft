package cn.autoforged.yuzusoft.block.custom;

import cn.autoforged.yuzusoft.entity.custom.DiaoLingSummoner;
import cn.autoforged.yuzusoft.entity.custom.DiaoNingSummoner;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 通用生物头颅方块：完全复刻原版骷髅头（{@link SkullBlock}）管线。
 * 继承原版 SkullBlock → 支持 16 向旋转（ROTATION）、可放入头盔槽装备
 * （AbstractSkullBlock implements Equipable，Equipable.get() 自动识别 BlockItem 的方块）。
 * 方块实体复用原版 SkullBlockEntity（type=BlockEntityType.SKULL），由原版 SkullBlockRenderer 渲染；
 * 各 {@link MobSkullType} 的模型与贴图通过 CreateSkullModels 事件与 SKIN_BY_TYPE 注入。
 * 由对应生物死亡时概率掉落（见 HeadDropHandler）。
 */
public class MobHeadBlock extends SkullBlock {
    /**
     * 与原版 SkullBlock 一致：把 {@link MobSkullType} 的 serializedName 写入 "kind" 字段。
     * 注意不能用原版 SkullBlock.CODEC——它的 CODEC 只认 SkullBlock.Types 注册表里的原版类型。
     */
    public static final MapCodec<MobHeadBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StringRepresentable.fromEnum(MobSkullType::values).fieldOf("kind").forGetter(MobHeadBlock::getSkullType),
            propertiesCodec()
    ).apply(instance, MobHeadBlock::new));

    private final MobSkullType skullType;

    public MobHeadBlock(MobSkullType skullType, BlockBehaviour.Properties properties) {
        super(skullType, properties);
        this.skullType = skullType;
    }

    public MobSkullType getSkullType() {
        return this.skullType;
    }

    @Override
    public MapCodec<? extends SkullBlock> codec() {
        return CODEC;
    }

    /**
     * 头颅放置后检查对应的 BOSS 召唤结构（形状与原版凋零一致）：
     * 宁宁的头 + TNT 召唤凋宁，丛雨的头 + 绿宝石块召唤凋绫。
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (this.skullType == MobSkullType.NENE) {
            DiaoNingSummoner.checkSpawn(level, pos);
        } else if (this.skullType == MobSkullType.MURASAME) {
            DiaoLingSummoner.checkSpawn(level, pos);
        }
    }
}
