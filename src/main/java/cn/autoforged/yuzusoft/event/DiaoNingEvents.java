package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.DetonatorProjectileEntity;
import cn.autoforged.yuzusoft.entity.custom.DiaoLingEntity;
import cn.autoforged.yuzusoft.entity.custom.DiaoNingEntity;
import cn.autoforged.yuzusoft.entity.custom.MurasameHeadProjectileEntity;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * 把凋宁 / 凋绫发射的凋零头颅替换成各自的投掷物。
 * <p>
 * {@link net.minecraft.world.entity.boss.wither.WitherBoss#performRangedAttack(int, double, double, double, boolean)}
 * 是私有方法，三个头（主头 + 两个侧头）都直接在里面 {@code new WitherSkull}，
 * 无法通过覆写拦截；因此改在实体加入世界时拦截：owner 是凋宁的凋零头颅换成
 * {@link DetonatorProjectileEntity}，owner 是凋绫的换成 {@link MurasameHeadProjectileEntity}。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class DiaoNingEvents {
    /** 投掷物的初速度（格/tick）。原版凋零头颅终速约 2.0，这里取值相当。 */
    private static final float PROJECTILE_POWER = 2.0F;

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof WitherSkull skull)) {
            return;
        }
        if (skull.getOwner() instanceof DiaoNingEntity diaoNing) {
            event.setCanceled(true);
            launch(event.getLevel(), skull, new DetonatorProjectileEntity(event.getLevel(), diaoNing));
        } else if (skull.getOwner() instanceof DiaoLingEntity diaoLing) {
            event.setCanceled(true);
            launch(event.getLevel(), skull, new MurasameHeadProjectileEntity(event.getLevel(), diaoLing));
        }
    }

    /** 用原凋零头颅的位置与飞行方向发射替换后的投掷物。 */
    private static void launch(Level level, WitherSkull skull, Projectile projectile) {
        Vec3 direction = skull.getDeltaMovement();
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = skull.getOwner() instanceof LivingEntity living
                    ? living.getViewVector(1.0F)
                    : skull.getLookAngle();
        }
        projectile.setPos(skull.getX(), skull.getY(), skull.getZ());
        projectile.shoot(direction.x, direction.y, direction.z, PROJECTILE_POWER, 0.0F);
        level.addFreshEntity(projectile);
    }

    /**
     * 起爆器的「无限」只能击败凋宁获得：禁止在铁砧上给它附魔。
     * <p>
     * 生存模式下原版本就不会出结果（{@code 无限} 的 supported_items 只含弓类，起爆器不匹配），
     * 但创造模式的原版铁砧会强制放行附魔，所以要一并挡掉；取消后原版逻辑跳过、输出槽清空。
     */
    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        if (!event.getLeft().is(ModItems.DETONATOR.get())) {
            return;
        }
        ItemStack sacrifice = event.getRight();
        if (sacrifice.has(DataComponents.STORED_ENCHANTMENTS) || sacrifice.has(DataComponents.ENCHANTMENTS)) {
            event.setCanceled(true);
        }
    }
}
