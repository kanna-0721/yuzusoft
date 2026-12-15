package cn.autoforged.yuzusoft.mixin;

import cn.autoforged.yuzusoft.entity.custom.MoliShadowDragon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingFlamingPhase;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 茉影龙不喷龙息：
 * <ul>
 *   <li>服务端拦截 {@code doServerTick} 里创建龙息云（AreaEffectCloud）的 addFreshEntity；</li>
 *   <li>客户端取消 {@code doClientTick}，不再生成龙息粒子。</li>
 * </ul>
 * 20 发苦无的发射逻辑在 {@link MoliShadowDragon#aiStep()} 中，不依赖本 Mixin。
 */
@Mixin(DragonSittingFlamingPhase.class)
public class DragonSittingFlamingPhaseMixin {

    /** {@code dragon} 字段声明在父类，用访问器接口读取。 */
    private EnderDragon yuzusoft$dragon() {
        return ((AbstractDragonPhaseInstanceAccessor) this).yuzusoft$dragon();
    }

    @Redirect(
            method = "doServerTick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean yuzusoft$skipDragonBreath(Level level, Entity entity) {
        if (this.yuzusoft$dragon() instanceof MoliShadowDragon) {
            return false;
        }
        return level.addFreshEntity(entity);
    }

    @Inject(method = "doClientTick", at = @At("HEAD"), cancellable = true)
    private void yuzusoft$skipDragonBreathParticles(CallbackInfo ci) {
        if (this.yuzusoft$dragon() instanceof MoliShadowDragon) {
            ci.cancel();
        }
    }
}
