package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.charm.CharmHelper;
import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * 高压锅爆炸：强度与 TNT 相同（4.0），但
 * <ul>
 *   <li>不破坏任何方块；</li>
 *   <li>不伤害掉落物（{@link ItemEntity} 直接跳过）；</li>
 *   <li>把爆炸中心 4 格内的生肉/生鱼变成对应的熟食。</li>
 * </ul>
 */
public final class PressureCookerExplosion {
    /** 与 TNT 一致的爆炸强度。 */
    public static final float STRENGTH = 4.0F;
    /** 生肉变熟的作用半径。 */
    public static final double COOK_RADIUS = 4.0;

    public static void explode(ServerLevel level, PrimedPressureCookerEntity source, double x, double y, double z) {
        double radius = STRENGTH * 2.0;
        Vec3 center = new Vec3(x, y, z);
        LivingEntity thrower = source.getThrower();
        // 弓发射的高压锅是玩家的武器，只炸敌人
        boolean friendlyOnly = source.isExplodeOnImpact();
        // 注意参数顺序：第一个是 directEntity（高压锅），第二个是 causingEntity（投掷者/点燃者）。
        // 原版 TNT 同样是 explosion(tnt, owner)，LivingDropsEvent 靠 directEntity 识别高压锅。
        DamageSource damageSource = level.damageSources().explosion(
                source, thrower != null ? thrower : source);

        AABB damageBox = new AABB(x - radius - 1.0, y - radius - 1.0, z - radius - 1.0,
                x + radius + 1.0, y + radius + 1.0, z + radius + 1.0);
        List<Entity> entities = level.getEntities(source, damageBox);
        for (Entity entity : entities) {
            // 掉落物绝对不能被爆炸破坏
            if (entity instanceof ItemEntity) {
                continue;
            }
            if (entity == source || !entity.isAlive()) {
                continue;
            }
            // 弓发射的高压锅：玩家、玩家宠物（含魅惑生物）与乃爱直接跳过，不受伤害也不被击退
            if (friendlyOnly && isPlayerSide(entity)) {
                continue;
            }
            double dist = Math.sqrt(entity.distanceToSqr(center)) / radius;
            if (dist > 1.0) {
                continue;
            }
            double dx = entity.getX() - x;
            double dy = (entity instanceof net.minecraft.world.entity.item.PrimedTnt ? entity.getY() : entity.getEyeY()) - y;
            double dz = entity.getZ() - z;
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1.0E-4) {
                continue;
            }
            float seen = Explosion.getSeenPercent(center, entity);
            // 与 TNT 相同的伤害公式（近似原版 ExplosionDamageCalculator）
            float exposure = seen * (float) (1.0 - dist);
            float damage = (exposure * exposure + exposure) / 2.0F * 7.0F * STRENGTH * 2.0F + 1.0F;
            // 被炸到的动物先打标记：之后即便死于击飞摔落，掉落也按"炸死"处理
            if (entity instanceof net.minecraft.world.entity.animal.Animal animal) {
                PressureCookerEvents.markBlastHit(animal);
            }
            entity.hurt(damageSource, damage);

            double knockback = (1.0 - dist) * (double) seen;
            if (entity instanceof LivingEntity living) {
                knockback *= 1.0 - living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.EXPLOSION_KNOCKBACK_RESISTANCE);
            }
            entity.setDeltaMovement(entity.getDeltaMovement().add(
                    dx / length * knockback, dy / length * knockback, dz / length * knockback));
            entity.onExplosionHit(source);
        }

        cookNearbyItems(level, center);

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.SMOKE, x, y + 0.5, z, 24, 1.2, 1.2, 1.2, 0.03);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F,
                (1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F) * 0.7F);
    }

    /**
     * 弓发射的高压锅的「自己人」判定：玩家本人、玩家驯服的宠物/魅惑生物，以及乃爱。
     * 这些目标不会被弓发射的高压锅伤害或击退。
     */
    private static boolean isPlayerSide(Entity entity) {
        if (entity.getType() == ModEntities.DUAL_FORM_MOB.get()) {
            return true;
        }
        return entity instanceof LivingEntity living && CharmHelper.isPlayerSide(living);
    }

    /** 把半径 4 格内的生肉掉落物替换为对应的熟食。 */
    private static void cookNearbyItems(ServerLevel level, Vec3 center) {
        AABB box = new AABB(center.x - COOK_RADIUS, center.y - COOK_RADIUS, center.z - COOK_RADIUS,
                center.x + COOK_RADIUS, center.y + COOK_RADIUS, center.z + COOK_RADIUS);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (item.distanceToSqr(center) > COOK_RADIUS * COOK_RADIUS) {
                continue;
            }
            ItemStack cooked = cookStack(level, item.getItem());
            if (!cooked.isEmpty()) {
                item.setItem(cooked);
            }
        }
    }

    /**
     * 生肉/生鱼 → 熟食。结果必须带食物组件（防止把非食物烧炼产物当成「熟肉」）。
     *
     * @return 熟食堆叠（保留原数量）；不是生肉或没有对应配方时返回空。
     */
    public static ItemStack cookStack(net.minecraft.world.level.Level level, ItemStack stack) {
        if (!isRawMeat(stack)) {
            return ItemStack.EMPTY;
        }
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<RecipeHolder<SmeltingRecipe>> recipe =
                level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
        if (recipe.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
        if (result.isEmpty() || !result.has(DataComponents.FOOD)) {
            return ItemStack.EMPTY;
        }
        return result.copyWithCount(stack.getCount());
    }

    public static boolean isRawMeat(ItemStack stack) {
        return stack.is(Tags.Items.FOODS_RAW_MEAT) || stack.is(Tags.Items.FOODS_RAW_FISH);
    }

    private PressureCookerExplosion() {}
}
