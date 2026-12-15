package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ArrowNockEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** 被高压锅炸死的动物直接掉落熟肉；弓 + 副手高压锅 = 发射点燃的高压锅。 */
public final class PressureCookerEvents {
    /** 爆炸命中的动物 → 命中时的游戏时间。摔死等"炸后死亡"也按炸死处理。 */
    private static final Map<Animal, Long> BLAST_HIT = new WeakHashMap<>();
    /** 爆炸命中后多久内死亡仍算"炸死"（击飞摔落通常在 2 秒内落地）。 */
    private static final long BLAST_DEATH_WINDOW = 100L;

    /** 记录被爆炸波及的动物（在造成伤害前调用）。 */
    public static void markBlastHit(Animal animal) {
        BLAST_HIT.put(animal, animal.level().getGameTime());
    }

    private static boolean consumeBlastHit(Animal animal) {
        Long hitAt = BLAST_HIT.remove(animal);
        return hitAt != null && animal.level().getGameTime() - hitAt <= BLAST_DEATH_WINDOW;
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Animal animal)) {
            return;
        }
        boolean directKill = event.getSource().getDirectEntity() instanceof PrimedPressureCookerEntity;
        boolean blastTouched = consumeBlastHit(animal);
        if (!directKill && !blastTouched) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack cooked = PressureCookerExplosion.cookStack(event.getEntity().level(), drop.getItem());
            if (!cooked.isEmpty()) {
                drop.setItem(cooked);
            }
        }
    }

    // ---- 弓 + 副手高压锅 ----

    /** 副手没有箭时也允许拉弓：副手的高压锅充当弹药。 */
    @SubscribeEvent
    public static void onArrowNock(ArrowNockEvent event) {
        if (!(event.getBow().getItem() instanceof BowItem)) {
            return;
        }
        Player player = event.getEntity();
        if (!hasCookerInOffhand(player) || event.hasAmmo()) {
            return;
        }
        player.startUsingItem(event.getHand());
        event.setAction(InteractionResultHolder.consume(event.getBow()));
    }

    /** 松手时把原本要射出的箭换成点燃的高压锅。 */
    @SubscribeEvent
    public static void onUseStop(LivingEntityUseItemEvent.Stop event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getItem().getItem() instanceof BowItem)) {
            return;
        }
        if (!hasCookerInOffhand(player)) {
            return;
        }
        // 只要副手是高压锅就不放普通箭；但切换物品导致的被动停止不发射高压锅
        boolean stillHoldingBow = ItemStack.isSameItemSameComponents(
                player.getItemInHand(event.getHand()), event.getItem());
        event.setCanceled(true);
        if (!stillHoldingBow) {
            return;
        }
        int chargeTicks = event.getItem().getUseDuration(player) - event.getDuration();
        float power = BowItem.getPowerForTime(chargeTicks);
        if (power < 0.1F) {
            return;
        }
        launchCooker(player, power, event.getHand());
    }

    private static boolean hasCookerInOffhand(Player player) {
        return player.getOffhandItem().is(ModItems.PRESSURE_COOKER.get());
    }

    private static void launchCooker(ServerPlayer player, float power, InteractionHand hand) {
        Level level = player.level();
        Vec3 look = player.getLookAngle();
        double spawnX = player.getX() + look.x * 0.5;
        double spawnY = player.getEyeY() - 0.1 + look.y * 0.5;
        double spawnZ = player.getZ() + look.z * 0.5;

        PrimedPressureCookerEntity cooker =
                new PrimedPressureCookerEntity(level, spawnX, spawnY, spawnZ, player);
        double speed = Math.max(0.1F, power) * 3.0;
        cooker.setDeltaMovement(look.scale(speed));
        cooker.setFuse(PrimedPressureCookerEntity.FUSE_TICKS);
        cooker.setExplodeOnImpact(true);
        level.addFreshEntity(cooker);

        if (!player.hasInfiniteMaterials()) {
            player.getOffhandItem().shrink(1);
        }
        player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, spawnX, spawnY, spawnZ,
                SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 0.5F, 1.3F);
    }

    private PressureCookerEvents() {}
}
