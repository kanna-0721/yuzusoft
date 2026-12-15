package cn.autoforged.yuzusoft.advancement;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组自定义成就触发器。
 * <p>
 * 这里复用原版 {@link PlayerTrigger}（无额外条件的玩家触发器），只是把它们注册到
 * {@code yuzusoft} 命名空间下，供成就 JSON 用 {@code "trigger": "yuzusoft:xxx"} 引用；
 * 触发时机由 {@link ModAdvancementEvents} 等代码钩子负责。
 */
public final class ModCriteria {
    private ModCriteria() {}

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, CycloneSwordMod.MODID);

    /** 用伞反弹弹射物并击杀原射击者。 */
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> UMBRELLA_REFLECT_KILL =
            TRIGGERS.register("umbrella_reflect_kill", PlayerTrigger::new);
    /** 成功组装一只融合生物。 */
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> FUSION_CREATED =
            TRIGGERS.register("fusion_created", PlayerTrigger::new);
    /** 与莉莉子一起睡觉并在醒来时收到礼物。 */
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> RIRIKO_GIFT =
            TRIGGERS.register("ririko_gift", PlayerTrigger::new);
    /** 借助七海恢复光环累计恢复 50 点生命。 */
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> NANAMI_HEAL =
            TRIGGERS.register("nanami_heal", PlayerTrigger::new);

    public static void register(IEventBus modEventBus) {
        TRIGGERS.register(modEventBus);
    }

    public static void grant(DeferredHolder<CriterionTrigger<?>, PlayerTrigger> trigger, ServerPlayer player) {
        trigger.get().trigger(player);
    }
}
