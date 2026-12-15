package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.potion.ModPotions;
import cn.autoforged.yuzusoft.sound.ModSounds;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * 马庭芦花：田心屋的看板娘。
 *
 * <p>固定报价、不升级、不补货，也不会自然消失；右键即可交易。
 * 玩家周围 16 格内每有一只已驯服的小春，所有报价的代价就 -1（最低 1）。
 */
public class ManiwaRokaEntity extends PathfinderMob implements Npc, Merchant {

    /** 计入折扣的小春搜寻半径。 */
    private static final double KOHARU_RANGE = 16.0D;

    @Nullable
    private Player tradingPlayer;
    private final MerchantOffers offers = new MerchantOffers();

    public ManiwaRokaEntity(EntityType<? extends ManiwaRokaEntity> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide) {
            this.refreshOffers(player);
            this.setTradingPlayer(player);
            this.openTradingScreen(player, this.getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        this.tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return this.tradingPlayer;
    }

    public boolean isTrading() {
        return this.tradingPlayer != null;
    }

    @Override
    public MerchantOffers getOffers() {
        if (this.offers.isEmpty()) {
            this.offers.addAll(createOffers());
        }
        return this.offers;
    }

    /**
     * 按交易玩家周围 16 格内已驯服的小春数量刷新折扣：每有一只，代价 -1（最低 1）。
     * <p>
     * 折扣写进原版的 {@code specialPriceDiff}，因此交易界面会像村民降价一样，
     * 把原价用红色划掉、旁边显示折后价。
     */
    public void refreshOffers(@Nullable Player player) {
        int discount = countNearbyTamedKoharu(player);
        for (MerchantOffer offer : this.getOffers()) {
            int base = offer.getItemCostA().count();
            offer.setSpecialPriceDiff(-Math.min(discount, Math.max(0, base - 1)));
        }
    }

    /** 统计玩家周围 16 格内已驯服的小春数量。 */
    private static int countNearbyTamedKoharu(@Nullable Player player) {
        if (player == null || player.level().isClientSide) {
            return 0;
        }
        return player.level().getEntitiesOfClass(KuramaKoharuEntity.class,
                player.getBoundingBox().inflate(KOHARU_RANGE),
                koharu -> koharu.isAlive() && koharu.isTame()
                        && koharu.distanceToSqr(player) <= KOHARU_RANGE * KOHARU_RANGE).size();
    }

    public static MerchantOffers createOffers() {
        MerchantOffers offers = new MerchantOffers();
        offers.add(new MerchantOffer(
                new ItemCost(Items.ICE, 4),
                new ItemStack(Items.EMERALD, 1),
                16, 0, 0.0F));
        offers.add(new MerchantOffer(
                new ItemCost(Items.STRING, 10),
                new ItemStack(Items.EMERALD, 1),
                16, 0, 0.0F));
        offers.add(new MerchantOffer(
                new ItemCost(Items.APPLE, 4),
                new ItemStack(Items.EMERALD, 1),
                16, 0, 0.0F));
        offers.add(new MerchantOffer(
                new ItemCost(Items.EMERALD, 4),
                new ItemStack(ModItems.CRYSTAL_SMOOTHIE.get(), 1),
                16, 0, 0.0F));
        // 1 个普通水瓶 → 1 绿宝石（次数 32）。只收水瓶，其他药水/喷溅/滞留都不算。
        offers.add(new MerchantOffer(
                new ItemCost(Items.POTION.builtInRegistryHolder(), 1,
                        DataComponentPredicate.builder()
                                .expect(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER))
                                .build()),
                new ItemStack(Items.EMERALD, 1),
                32, 0, 0.0F));
        // 4 绿宝石 → 1 低度酒（次数 16）
        offers.add(new MerchantOffer(
                new ItemCost(Items.EMERALD, 4),
                PotionContents.createItemStack(Items.POTION, ModPotions.LOW_WINE),
                16, 0, 0.0F));
        offers.add(new MerchantOffer(
                new ItemCost(Items.EMERALD, 32),
                Optional.of(new ItemCost(Items.DIAMOND_AXE, 1)),
                new ItemStack(ModItems.SHAMISEN.get(), 1),
                1, 0, 0.0F));
        return offers;
    }

    @Override
    public void overrideOffers(@Nullable MerchantOffers offers) {
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return true;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return ModSounds.MANIWA_ROKA_TRADE.get();
    }

    @Override
    public boolean isClientSide() {
        return this.level().isClientSide;
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        this.setTradingPlayer(null);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.MANIWA_ROKA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.MANIWA_ROKA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.MANIWA_ROKA_DEATH.get();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity.yuzusoft.maniwa_roka");
    }
}
