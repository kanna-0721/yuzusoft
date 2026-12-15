package cn.autoforged.yuzusoft.mixin;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 读取阶段实例的 {@code dragon} 字段。
 * 该字段声明在父类 {@link AbstractDragonPhaseInstance}，{@code @Shadow} 无法定位，
 * 因此用访问器接口从父类取。
 */
@Mixin(AbstractDragonPhaseInstance.class)
public interface AbstractDragonPhaseInstanceAccessor {

    @Accessor("dragon")
    EnderDragon yuzusoft$dragon();
}
