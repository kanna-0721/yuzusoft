package cn.autoforged.yuzusoft.elina;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ElinaSounds {
    private ElinaSounds() {
    }

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, CycloneSwordMod.MODID);

    /** 空闲音效，sounds.json 中 listeners 指向 entity/elina/ambient1-4.ogg */
    public static final DeferredHolder<SoundEvent, SoundEvent> ELINA_AMBIENT =
            SOUND_EVENTS.register("entity.elina.ambient", () -> sound("entity.elina.ambient"));

    /** 受伤音效，sounds.json 中指向 entity/elina/hurt1-3.ogg */
    public static final DeferredHolder<SoundEvent, SoundEvent> ELINA_HURT =
            SOUND_EVENTS.register("entity.elina.hurt", () -> sound("entity.elina.hurt"));

    /** 死亡音效，sounds.json 中指向 entity/elina/death.ogg */
    public static final DeferredHolder<SoundEvent, SoundEvent> ELINA_DEATH =
            SOUND_EVENTS.register("entity.elina.death", () -> sound("entity.elina.death"));

    /** 嘲笑/得意音效，玩家输掉小游戏时播放，sounds.json 中指向 entity/elina/laugh.ogg */
    public static final DeferredHolder<SoundEvent, SoundEvent> ELINA_LAUGH =
            SOUND_EVENTS.register("entity.elina.laugh", () -> sound("entity.elina.laugh"));

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, id));
    }
}
