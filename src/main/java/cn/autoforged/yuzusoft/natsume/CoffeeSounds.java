package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 咖啡馆员工实体音效。文件放在 assets/yuzusoft/sounds/ 目录（.ogg）。 */
public final class CoffeeSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, CycloneSwordMod.MODID);

    /** 空闲（随机发出） */
    public static final DeferredHolder<SoundEvent, SoundEvent> NATSUME_IDLE = sound("natsume.idle");
    /** 受伤 */
    public static final DeferredHolder<SoundEvent, SoundEvent> NATSUME_HURT = sound("natsume.hurt");
    /** 死亡 */
    public static final DeferredHolder<SoundEvent, SoundEvent> NATSUME_DEATH = sound("natsume.death");
    /** 愤怒（进入反击时） */
    public static final DeferredHolder<SoundEvent, SoundEvent> NATSUME_ANGRY = sound("natsume.angry");
    /** 交易成功 */
    public static final DeferredHolder<SoundEvent, SoundEvent> NATSUME_TRADE_SUCCESS = sound("natsume.trade_success");
    /** 交易失败 / 拒绝 */
    public static final DeferredHolder<SoundEvent, SoundEvent> NATSUME_TRADE_FAIL = sound("natsume.trade_fail");
    /** 唱片音乐 */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_CAFE = sound("music_disc.cafe");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, name);
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    private CoffeeSounds() {}
}
