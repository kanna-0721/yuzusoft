package cn.autoforged.yuzusoft.effect.custom;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 「失忆」：憧子短暂驯服结束后的负面状态。
 * <p>
 * 状态本身只负责加速（移动速度 +60%）；「失去所有目标、无法再次驯服」由
 * {@code TogakushiToukoEntity} 在 AI 与交互逻辑里判定。加速后仍是漫无目的的游荡，
 * 因此可能自己走进岩浆、悬崖等危险区域。
 */
public class MemoryLossEffect extends MobEffect {

    public MemoryLossEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A7FB0);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "memory_loss_speed"),
                0.6D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
