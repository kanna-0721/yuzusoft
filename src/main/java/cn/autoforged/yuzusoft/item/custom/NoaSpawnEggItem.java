package cn.autoforged.yuzusoft.item.custom;

import cn.autoforged.yuzusoft.entity.custom.DualFormMobEntity;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;

import java.util.function.Supplier;

/**
 * 乃爱刷怪蛋：成功召唤后补发原版 {@code minecraft:summoned_entity} 成就触发器。
 * <p>
 * 原版只有 {@code /summon} 会触发该判据，刷怪蛋不会；这里在刷怪蛋生成成功后，
 * 在落点附近找回刚生成的乃爱并手动触发，从而兼容成就「破廉耻!」。
 */
public class NoaSpawnEggItem extends DeferredSpawnEggItem {
    public NoaSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type,
                           int backgroundColor, int highlightColor, Item.Properties properties) {
        super(type, backgroundColor, highlightColor, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult result = super.useOn(context);
        if (result.consumesAction()
                && context.getPlayer() instanceof ServerPlayer player
                && !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof Spawner)) {
            DualFormMobEntity noa = findSpawned(context.getLevel(),
                    context.getClickedPos().getX() + 0.5D,
                    context.getClickedPos().getY(),
                    context.getClickedPos().getZ() + 0.5D, 2.0D);
            if (noa != null) {
                CriteriaTriggers.SUMMONED_ENTITY.trigger(player, noa);
            }
        }
        return result;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
        if (result.getResult().consumesAction() && player instanceof ServerPlayer serverPlayer) {
            DualFormMobEntity noa = findSpawned(level, player.getX(), player.getY(), player.getZ(), 6.0D);
            if (noa != null) {
                CriteriaTriggers.SUMMONED_ENTITY.trigger(serverPlayer, noa);
            }
        }
        return result;
    }

    /** 在落点附近找刚生成（尚未 tick）的乃爱，避免把附近的旧个体算进去。 */
    private static DualFormMobEntity findSpawned(Level level, double x, double y, double z, double radius) {
        return level.getEntitiesOfClass(DualFormMobEntity.class,
                        new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius),
                        entity -> entity.isAlive() && entity.tickCount <= 1)
                .stream()
                .findFirst()
                .orElse(null);
    }
}
