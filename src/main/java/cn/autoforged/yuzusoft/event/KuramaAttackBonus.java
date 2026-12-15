package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.component.ModAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * 仙贝提供的永久近战攻击力加成。
 * <p>
 * 每吃一个仙贝在玩家身上累加 0.1 点攻击力（内部以「十分之一」整数记在实体附件里，
 * 避免浮点反复加减产生 0.30000000000000004 这类显示误差）。加成上限 +9.0 攻击力，
 * 到达上限后再吃仙贝不再增加；加成通过 {@code ATTACK_DAMAGE} 的瞬时修饰符实现，
 * 永久保留（跨死亡，附件已 copyOnDeath）。
 */
public final class KuramaAttackBonus {

    /** 加成上限：+9.0 攻击力，内部按 90 个十分之一记。 */
    public static final int MAX_TENTHS = 90;

    public static final ResourceLocation MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "senbei_attack_bonus");

    private KuramaAttackBonus() {
    }

    /** 每 tick 调用：只在数值确实变化时写修饰符，避免每 tick 触发属性同步包。 */
    public static void apply(Player player) {
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) {
            return;
        }
        int stored = player.getData(ModAttachments.SENBEI_ATTACK_TENTHS);
        int tenths = Math.min(stored, MAX_TENTHS);
        if (tenths != stored) {
            // 旧存档可能带着超过上限的数值，顺手夹到上限。
            player.setData(ModAttachments.SENBEI_ATTACK_TENTHS, tenths);
        }
        AttributeModifier current = attack.getModifier(MODIFIER_ID);
        if (tenths <= 0) {
            if (current != null) {
                attack.removeModifier(MODIFIER_ID);
            }
            return;
        }
        double amount = tenths * 0.1D;
        if (current == null || Math.abs(current.amount() - amount) > 1.0E-6D) {
            attack.addOrUpdateTransientModifier(new AttributeModifier(
                    MODIFIER_ID, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
