package cn.autoforged.yuzusoft.natsume;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.AABB;

/**
 * 咖啡馆员工实体。继承 {@link AbstractVillager}（已实现 Merchant / Npc / InventoryCarrier，
 * 且是 AgeableMob），而不是村民们——村民自带的 Brain/AI 会在后续 tick 重置交易玩家，
 * 导致交易列表刚打开就被置空（闪现关闭）。AbstractVillager 没有这套 Brain 重置逻辑，
 * 只要不手动 setTradingPlayer(null)，交易界面就会一直保持有效。
 */
public class NatsumeEntity extends AbstractVillager {
    private static final String ROLE = "CafeRole";
    private static final String INTENDED_ROLE = "CafeIntendedRole";
    private static final String HOME_X = "CafeHomeX";
    private static final String HOME_Y = "CafeHomeY";
    private static final String HOME_Z = "CafeHomeZ";
    private static final String CLAIM_X = "CafeClaimX";
    private static final String CLAIM_Y = "CafeClaimY";
    private static final String CLAIM_Z = "CafeClaimZ";
    private static final String HAS_TRADED = "CafeHasTraded";
    private static final String XP = "CafeXp";
    private static final String RESTOCK_DAY = "CafeRestockDay";
    private static final String RESTOCK_COUNT = "CafeRestockCount";
    private static final String NEXT_RESTOCK = "CafeNextRestock";
    private static final String COFFEE_BOND = "CoffeeBondUntil";
    private static final String BREED_COOLDOWN = "CafeBreedCooldown";
    /** 驱逐伤害类型：对应 data/yuzusoft/damage_type/eviction.json，击杀提示"被夏目驱逐出了咖啡馆"。 */
    private static final ResourceKey<DamageType> EVICTION =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath("yuzusoft", "eviction"));
    public static final int BARISTA = 1;
    public static final int BAKER = 2;

    /** 职业角色：走 SynchedEntityData 同步到客户端，保证渲染/图纸随岗位切换（getPersistentData 只在服务端，客户端读不到） */
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(NatsumeEntity.class, EntityDataSerializers.INT);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, 0);
    }

    /** 经验等级（类似村民 1~5 级），升级解锁新上架 */
    private int lastLevel = 1;
    /** 咖啡厅锚点（员工守在家里不愿走远） */
    private BlockPos homePos;
    private double homeRadius = 10.0;
    /** 愤怒状态截止时刻（游戏刻），期间反击玩家/生物且不可交易 */
    private long angryUntil;

    public NatsumeEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
        setCustomName(Component.translatable("entity.yuzusoft.natsume"));
        setCustomNameVisible(false);
        // 确保 offers 恒不为 null（父类 getOffers() 直接返回该字段）
        if (this.offers == null) {
            this.offers = new MerchantOffers();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // 夏目不再上床睡觉：不注册 SleepInBedGoal
        goalSelector.addGoal(2, new ClaimWorkstationGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, false));      // 愤怒时反击
        goalSelector.addGoal(5, new CafeHomeGoal());
        goalSelector.addGoal(7, new TemptGoal(this, 1.0, stack -> stack.is(CafeItems.ESPRESSO.get()), false));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));              // 被攻击后反击攻击者
    }

    public void setCafeRole(int role) {
        int previous = getCafeRole();
        getPersistentData().putInt(ROLE, role); // 持久化分支仍保留，旧存档可读
        entityData.set(DATA_ROLE, role);        // 同步到客户端渲染端
        // 仅在角色真正变化，或已有岗位却缺少交易列表时重建，避免重复认领/失业轮询把 uses 回满
        if (role != previous || (role > 0 && (offers == null || offers.isEmpty()))) {
            updateTrades();
        }
        // 失去岗位（设施被拆 / 被解雇）时释放设备认领并关闭交易界面
        if (role == 0) {
            clearClaimPos();
            Player tp = getTradingPlayer();
            if (tp instanceof ServerPlayer sp) {
                sp.closeContainer();
            }
            setTradingPlayer(null);
        }
    }

    public int getCafeRole() { return entityData.get(DATA_ROLE); }

    /** 交易界面标题，按职业显示（咖啡师 / 烘焙师，无业不开放交易） */
    private Component tradeTitle() {
        return getCafeRole() == BAKER
                ? Component.translatable("entity.yuzusoft.natsume.baker")
                : Component.translatable("entity.yuzusoft.natsume.barista");
    }

    /** 理想职业（出生即定，决定拆掉重放后重新认领哪种设备） */
    public void setIntendedRole(int role) { getPersistentData().putInt(INTENDED_ROLE, role); }
    public int getIntendedRole() { return getPersistentData().getInt(INTENDED_ROLE); }

    /** 是否交易过（交易过一次的员工，工作站被拆后仍保留职业与交易资格，只是无法补货） */
    public boolean hasTraded() { return getPersistentData().getBoolean(HAS_TRADED); }

    // ── 经验与等级（类似村民） ──
    public void setXp(int xp) { getPersistentData().putInt(XP, xp); }
    public int getXp() { return getPersistentData().getInt(XP); }

    /** 由经验推导的等级，越高解锁的上架越多 */
    public int getVillagerLevel() {
        int xp = getXp();
        if (xp >= 250) return 5;
        if (xp >= 150) return 4;
        if (xp >= 70) return 3;
        if (xp >= 10) return 2;
        return 1;
    }

    // ── 每日补货（像村民：需要工作方块，一天最多两次） ──
    private long getRestockDay() { return getPersistentData().getLong(RESTOCK_DAY); }
    private void setRestockDay(long d) { getPersistentData().putLong(RESTOCK_DAY, d); }
    private int getRestockCount() { return getPersistentData().getInt(RESTOCK_COUNT); }
    private void setRestockCount(int c) { getPersistentData().putInt(RESTOCK_COUNT, c); }
    private long getNextRestock() { return getPersistentData().getLong(NEXT_RESTOCK); }
    private void setNextRestock(long t) { getPersistentData().putLong(NEXT_RESTOCK, t); }

    /** 认领的工作站方块是否仍存在（补货前提） */
    private boolean hasClaimedWorkstation() {
        BlockPos claim = getClaimPos();
        if (claim == null) return false;
        int role = getCafeRole();
        Block expect = role == BARISTA ? CafeBlocks.COFFEE_MACHINE.get()
                : role == BAKER ? CafeBlocks.CAFE_OVEN.get() : null;
        return expect != null && level().getBlockState(claim).getBlock() == expect;
    }

    /** 补货：把全部上架的次数重置，仅限当天两次且需在工作站旁 */
    private void restockAll() {
        if (offers == null) return;
        for (MerchantOffer offer : offers) {
            offer.resetUses();
        }
        syncOffersToTrader();
        playClaimEffect();
    }

    /** 如果有玩家正开着交易界面，刷新上架与数量 */
    private void syncOffersToTrader() {
        Player p = getTradingPlayer();
        if (p instanceof ServerPlayer sp && offers != null) {
            sp.sendMerchantOffers(sp.containerMenu.containerId, offers, getVillagerLevel(),
                    getXp(), showProgressBar(), canRestock());
        }
    }

    private void tickRestock() {
        long day = level().getDayTime() / 24000L;
        if (getRestockDay() != day) {
            setRestockDay(day);
            setRestockCount(0);
            setNextRestock(0L);
        }
        if (getRestockCount() < 2 && level().getGameTime() >= getNextRestock()
                && getCafeRole() > 0 && hasClaimedWorkstation()) {
            BlockPos claim = getClaimPos();
            if (claim != null && distanceToSqr(claim.getX() + 0.5, getY(), claim.getZ() + 0.5) < 9.0) {
                restockAll();
                setRestockCount(getRestockCount() + 1);
                setNextRestock(level().getGameTime() + 6000L); // 距离下次补货至少半天
            }
        }
    }

    @Override
    public boolean canRestock() {
        return getCafeRole() > 0 && hasClaimedWorkstation();
    }

    /** 是否处于愤怒状态：只要还在反击（还有复仇目标）就保持愤怒，期间不可交易。
     *  以目标存在为准做主导，时间窗作为兜底（目标被清除前的短暂缓冲），避免"能交易却还在打"。 */
    public boolean isAngry() {
        return getTarget() != null || level().getGameTime() < angryUntil;
    }

    /** 近战攻击：伤害源用"驱逐"类型，触发专属死亡提示（被夏目驱逐出了咖啡馆）。
     *  注意：伤害是加在 target 上（target.hurt），不是 this.hurt——否则变成夏目自残。 */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity living)) return false;
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return living.hurt(this.damageSources().source(EVICTION, this), damage);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        // 只对活体攻击者（玩家或其他生物）产生愤怒，环境伤害（烫伤/窒息等）不触发
        if (hurt && !isDeadOrDying() && source.getEntity() instanceof LivingEntity attacker) {
            // 创造模式 / 旁观玩家不能被当成目标（原版索敌本来也会跳过他们）
            if (attacker instanceof Player p && (p.isCreative() || p.isSpectator())) {
                return hurt;
            }
            angryUntil = level().getGameTime() + 200; // 愤怒持续 10 秒
            setTarget(attacker); // 触发 HurtByTargetGoal 反击
//            playSound(CoffeeSounds.NATSUME_ANGRY.get(), 1.0F, 1.0F); // 愤怒音
            // 愤怒期间强制关闭已打开的交易界面
            Player tp = getTradingPlayer();
            if (tp instanceof ServerPlayer sp) {
                sp.closeContainer();
            }
            setTradingPlayer(null);
        }
        return hurt;
    }

    /** 空闲音效 */
    @Override
    protected SoundEvent getAmbientSound() {
        return isAngry() ? CoffeeSounds.NATSUME_ANGRY.get() : CoffeeSounds.NATSUME_IDLE.get();
    }

    /** 受伤音效 */
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CoffeeSounds.NATSUME_HURT.get();
    }

    /** 死亡音效 */
    @Override
    protected SoundEvent getDeathSound() {
        return CoffeeSounds.NATSUME_DEATH.get();
    }

    /**
     * 取出交易结果时，原版 {@link MerchantMenu#playTradeSound()} 会播发行星村民的确认音（VILLAGER_YES）。
     * 这里换成空音，把成功反馈完全交给 {@link #rewardTradeXp(MerchantOffer)} 里的自定义成功音。
     */
    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.EMPTY;
    }

    /**
     * 交易槽变化时，原版 AbstractVillager 会按结果是否匹配播放 VILLAGER_YES / VILLAGER_NO（上厕所的那种哼声）。
     * 这里不再调用 super，彻底关闭村民的匹配/拒绝音；成功音与失败音均由自定义音效处理。
     * 仍保留原版的环境音静默节流，交易后短时间内不会哼空闲音。
     */
    private long lastFailSoundTick = Long.MIN_VALUE;

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
        if (!this.level().isClientSide && this.ambientSoundTime > -this.getAmbientSoundInterval() + 20) {
            this.ambientSoundTime = -this.getAmbientSoundInterval();
        }
        // 交易失败：物品已放入输入槽，但结果槽仍为空（无匹配配方 / 已售罄）。
        // MerchantContainer.updateSellItem() 仅在输入槽有物品时才回调此方法，
        // 因此 stack 为空即代表本次放入的物品没能换出任何结果。
        if (this.level().isClientSide || !stack.isEmpty()) return;
        // 仅对当前交易玩家发送，且加一个短冷却（约 0.5 秒），避免拖动物品时轰炸音效。
        // 注意：lastFailSoundTick 初始为 MIN_VALUE，不能用差值比较（会溢出为负数），用绝对时间比较。
        if (this.getTradingPlayer() instanceof ServerPlayer sp
                && this.level().getGameTime() >= this.lastFailSoundTick + 10) {
            this.lastFailSoundTick = this.level().getGameTime();
            sp.playNotifySound(CoffeeSounds.NATSUME_TRADE_FAIL.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /** 认领/升级时在头顶散发村民风格的绿色粒子 */
    private void playUpgradeEffect() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    getX(), getEyeY() + 0.8, getZ(), 20, 0.6, 0.8, 0.6, 0.3);
        }
    }

    /** 员工当前认领的设备方块位置（用于避免两台员工抢同一台设备） */
    public BlockPos getClaimPos() {
        var d = getPersistentData();
        return d.contains(CLAIM_X) ? new BlockPos(d.getInt(CLAIM_X), d.getInt(CLAIM_Y), d.getInt(CLAIM_Z)) : null;
    }
    public void setClaimPos(BlockPos pos) {
        var d = getPersistentData();
        d.putInt(CLAIM_X, pos.getX());
        d.putInt(CLAIM_Y, pos.getY());
        d.putInt(CLAIM_Z, pos.getZ());
    }
    public void clearClaimPos() {
        var d = getPersistentData();
        d.remove(CLAIM_X);
        d.remove(CLAIM_Y);
        d.remove(CLAIM_Z);
    }

    /** 该方块是否已被其他员工认领 */
    private boolean claimedByOther(BlockPos pos) {
        // 认领者可能已经走远，不能只在工作台 2 格内查重；同时忽略方块已消失的过期认领
        for (NatsumeEntity other : level().getEntitiesOfClass(NatsumeEntity.class,
                new AABB(pos).inflate(32), e -> e != this)) {
            if (pos.equals(other.getClaimPos()) && other.hasClaimedWorkstation()) return true;
        }
        return false;
    }

    public void setHome(BlockPos home, double radius) {
        this.homePos = home;
        this.homeRadius = radius;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level().isClientSide) return;

        // 夏目不再上床睡觉；旧存档里可能还保存着睡眠状态，加载后直接起身
        if (isSleeping()) {
            stopSleeping();
        }

        // 锚定家（刷怪蛋 / 繁殖生成无家在身时）
        if (homePos == null) homePos = blockPosition();

        // 确保有理想职业（老存档里该字段可能缺失）：
        // 已就职的沿用当前岗位，未就职的随机一个，避免失业后永远无法认领
        if (getIntendedRole() == 0) {
            int current = getCafeRole();
            setIntendedRole(current > 0 ? current : chooseRole(random));
        }

        // 每秒检测一次工作站，像村民一样：自己认领的那台设备被拆则失去岗位与交易资格
        if (tickCount % 20 == 0) {
            int role = getCafeRole();
            if (role > 0) {
                // 已就职：验证自己认领的那台设备是否还在；
                // 交易过的工作站被拆后仍保留职业（如原版村民），只有从未交易过的才会失业
                if (!hasTraded() && !hasClaimedWorkstation()) setCafeRole(0);
            }
            // 失业状态的认领由 ClaimWorkstationGoal 走过去完成（含粒子特效）
        }

        // 每日补货：像村民一样，一天最多两次，且需停留的联系工作站仍存在
        if (tickCount % 100 == 0) tickRestock();

        // 繁殖：两只都在咖啡羁绊期、彼此靠近的成年夏目 → 生崽（每秒检测一次）。
        // AbstractVillager 不像 Animal 有自动配对，这里手动补上配对与生崽。
        if (tickCount % 20 == 0 && !isBaby() && isInLove() && level() instanceof ServerLevel server) {
            for (NatsumeEntity partner : server.getEntitiesOfClass(NatsumeEntity.class,
                    new AABB(blockPosition()).inflate(8.0),
                    other -> other != this && !other.isBaby() && ((NatsumeEntity) other).isInLove())) {
                NatsumeEntity baby = getBreedOffspring(server, partner);
                if (baby != null) {
                    baby.setAge(-24000); // 幼体
                    baby.moveTo((getX() + partner.getX()) / 2.0,
                            (getY() + partner.getY()) / 2.0,
                            (getZ() + partner.getZ()) / 2.0,
                            random.nextFloat() * 360.0F, 0.0F);
                    server.addFreshEntityWithPassengers(baby);
                    resetLove();          // 双方同时退出羁绊，避免重复生崽
                    partner.resetLove();
                    server.sendParticles(ParticleTypes.HEART,
                            getX(), getEyeY() + 0.5, getZ(), 10, 0.8, 0.6, 0.8, 0.0);
                }
                break;
            }
        }
    }

    /** 咖啡羁绊（恋爱）状态：喂增益咖啡后进入，持续 30 秒。 */
    private boolean isInLove() {
        return !inBreedCooldown() && getPersistentData().getLong(COFFEE_BOND) > level().getGameTime();
    }

    private boolean inBreedCooldown() {
        return getPersistentData().getLong(BREED_COOLDOWN) > level().getGameTime();
    }

    /** 尝试进入恋爱（羁绊）状态。已在羁绊期或繁殖冷却中返回 false：不消耗 espresso、不进入恋爱。 */
    private boolean setInLove() {
        if (inBreedCooldown()) return false; // 繁殖冷却中：喂 espresso 无效且不消耗
        if (getPersistentData().getLong(COFFEE_BOND) > level().getGameTime()) return false; // 已羁绊：不重复喂消耗
        getPersistentData().putLong(COFFEE_BOND, level().getGameTime() + 600); // 30 秒羁绊期
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, getX(), getEyeY() + 0.5, getZ(), 6, 0.5, 0.6, 0.5, 0.0);
        }
        return true;
    }

    /** 繁殖成功后调用：退出羁绊，并进入 5 分钟繁殖冷却（与原版动物一致）。 */
    private void resetLove() {
        getPersistentData().putLong(COFFEE_BOND, Long.MIN_VALUE);
        getPersistentData().putLong(BREED_COOLDOWN, level().getGameTime() + 6000);
    }

    /** 认领/就职时在头顶散发村民风格的绿色粒子 */
    private void playClaimEffect() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    getX(), getEyeY() + 0.5, getZ(), 12, 0.6, 0.6, 0.6, 0.0);
        }
    }

    private void addOffer(MerchantOffers offers, ItemCost p1, ItemCost p2, ItemStack result, int maxUses, int xp) {
        offers.add(new MerchantOffer(p1, p2 == null ? Optional.empty() : Optional.of(p2), result, maxUses, xp, 0.05f));
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = new MerchantOffers();
        int lv = getVillagerLevel();
        if (getCafeRole() == BARISTA) {
            addOffer(offers, new ItemCost(Items.EMERALD, 1), null, new ItemStack(Items.GLASS_BOTTLE,3), 12, 2);
            addOffer(offers, new ItemCost(Items.COCOA_BEANS, 1), null, new ItemStack(Items.EMERALD, 1), 16, 1);
            if (lv >= 2) {
                addOffer(offers, new ItemCost(Items.SUGAR, 3), null, new ItemStack(Items.EMERALD, 1), 16, 4);
                addOffer(offers, new ItemCost(Items.EMERALD, 1), null, new ItemStack(Items.MILK_BUCKET, 1), 8, 8);
            }
            if (lv >= 3) {
                addOffer(offers, new ItemCost(Items.EMERALD, 2), null, new ItemStack(CafeItems.COFFEE_BOTTLE.get()), 16, 24);
                addOffer(offers, new ItemCost(Items.EMERALD, 1), null, new ItemStack(Items.HONEY_BOTTLE), 16, 24);
            }
            if (lv >= 4) {
                addOffer(offers, new ItemCost(Items.EMERALD, 3), null, new ItemStack(CafeItems.ESPRESSO.get()), 16, 36);
                addOffer(offers, new ItemCost(Items.LEATHER, 4), null, new ItemStack(Items.EMERALD, 1), 16, 48);
            }
            if (lv >= 5) {
                ItemStack strengthPotion = new ItemStack(Items.POTION);
                strengthPotion.set(DataComponents.POTION_CONTENTS,
                        new PotionContents(Optional.of(Potions.STRENGTH), Optional.empty(), List.of()));
                addOffer(offers, new ItemCost(Items.EMERALD, 6), null, strengthPotion, 6, 12);
                ItemStack strengthIIPotion = new ItemStack(Items.POTION);
                strengthIIPotion.set(DataComponents.POTION_CONTENTS,
                        new PotionContents(Optional.of(Potions.STRONG_STRENGTH), Optional.empty(), List.of()));
                addOffer(offers, new ItemCost(Items.EMERALD, 12), null, strengthIIPotion, 6, 16);
            }
        } else if (getCafeRole() == BAKER) {
            addOffer(offers, new ItemCost(Items.EMERALD, 1), null, new ItemStack(Items.BREAD, 6), 16, 2);
            addOffer(offers, new ItemCost(Items.WHEAT, 6), null, new ItemStack(Items.EMERALD), 16, 4);
            if (lv >= 2) {
                addOffer(offers, new ItemCost(Items.EGG, 1), null, new ItemStack(Items.EMERALD, 1), 16, 16);
                addOffer(offers, new ItemCost(Items.EMERALD, 1), null, new ItemStack(Items.CAKE, 1), 8, 8);
            }
            if (lv >= 3) {
                addOffer(offers, new ItemCost(Items.EMERALD, 4), null, new ItemStack(CafeItems.MUFFIN.get()), 16, 24);
                addOffer(offers, new ItemCost(Items.COAL, 10), null, new ItemStack(Items.EMERALD), 24, 12);
            }
            if (lv >= 4) {
                addOffer(offers, new ItemCost(Items.EMERALD, 6), null, new ItemStack(CafeItems.LOG_CAKE.get()), 16, 24);
                addOffer(offers, new ItemCost(Items.SWEET_BERRIES, 8), null, new ItemStack(Items.EMERALD, 1), 16, 48);
            }
            if (lv >= 5) {
                ItemStack fireResistancePotion = new ItemStack(Items.POTION);
                fireResistancePotion.set(DataComponents.POTION_CONTENTS,
                        new PotionContents(Optional.of(Potions.FIRE_RESISTANCE), Optional.empty(), List.of()));
                addOffer(offers, new ItemCost(Items.EMERALD, 4), null, fireResistancePotion, 6, 12);
                ItemStack regenerationPotion = new ItemStack(Items.POTION);
                regenerationPotion.set(DataComponents.POTION_CONTENTS,
                        new PotionContents(Optional.of(Potions.REGENERATION), Optional.empty(), List.of()));
                addOffer(offers, new ItemCost(Items.EMERALD, 4), null, regenerationPotion, 6, 12);
            }
        }
        this.offers = offers;
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        // 记下交易过，工作站被拆后仍能交易（只是无法补货）
        getPersistentData().putBoolean(HAS_TRADED, true);
        playSound(CoffeeSounds.NATSUME_TRADE_SUCCESS.get(), 1.0F, 1.0F); // 交易成功音
        // 累积经验，升级时解锁更多上架并刷新界面
        setXp(getXp() + offer.getXp());
        int lv = getVillagerLevel();
        if (lv > lastLevel) {
            lastLevel = lv;
            updateTrades();
            playUpgradeEffect();
            syncOffersToTrader();
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // 用 espresso 互动（建立羁绊），不吃广播交易。
        // 只对喂的这一只进入恋爱；已在羁绊期或繁殖冷却中的夏目不进入恋爱、也不消耗 espresso。
        if (stack.is(CafeItems.ESPRESSO.get()) && !isBaby()) {
            if (!level().isClientSide && setInLove() && !player.getAbilities().instabuild) {
                stack.shrink(1); // 仅在成功进入羁绊时扣除物品（服务端权威同步）
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // 愤怒期间不可交易（但返回交互失败避免打开任何界面）
        if (isAngry() && !level().isClientSide) {
            playSound(CoffeeSounds.NATSUME_ANGRY.get(), 1.0F, 1.0F); // 愤怒拒绝交易音
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("entity.yuzusoft.natsume.angry"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // 已就职的员工才允许交易
        if (getCafeRole() > 0) {
            if (!level().isClientSide) {
                setTradingPlayer(player);
                MerchantOffers offers = getOffers();
                if (offers == null || offers.isEmpty()) {
                    updateTrades();
                    offers = getOffers();
                }
                final MerchantOffers finalOffers = offers != null ? offers : new MerchantOffers();
                OptionalInt container = player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new NatsumeMerchantMenu(id, inv, this),
                        tradeTitle()));
                container.ifPresent(id -> {
                    if (!finalOffers.isEmpty() && player instanceof ServerPlayer sp) {
                        // 手动同步交易列表与进度条，避免 default openTradingScreen 内置菜单把交易玩家时序搞乱
                        // 参数：(containerId, offers, level, villagerXp, showProgressBar, canRestock)
                        sp.sendMerchantOffers(id, finalOffers, getVillagerLevel(), getXp(), showProgressBar(), canRestock());
                    }
                });
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public NatsumeEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        NatsumeEntity child = CafeEntities.NATSUME.get().create(level);
        if (child != null) {
            child.setCafeRole(0);
            child.setIntendedRole(chooseRole(random));
            child.setHome(blockPosition(), homeRadius);
        }
        return child;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(ROLE, getCafeRole());
        tag.putInt(INTENDED_ROLE, getIntendedRole());
        tag.putBoolean(HAS_TRADED, hasTraded());
        tag.putInt(XP, getXp());
        tag.putLong(RESTOCK_DAY, getRestockDay());
        tag.putInt(RESTOCK_COUNT, getRestockCount());
        tag.putLong(NEXT_RESTOCK, getNextRestock());
        if (homePos != null) {
            tag.putInt(HOME_X, homePos.getX());
            tag.putInt(HOME_Y, homePos.getY());
            tag.putInt(HOME_Z, homePos.getZ());
        }
        if (getClaimPos() != null) {
            tag.putInt(CLAIM_X, getClaimPos().getX());
            tag.putInt(CLAIM_Y, getClaimPos().getY());
            tag.putInt(CLAIM_Z, getClaimPos().getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        getPersistentData().putInt(ROLE, tag.getInt(ROLE));
        entityData.set(DATA_ROLE, tag.getInt(ROLE)); // 读档后同步角色到客户端渲染端
        getPersistentData().putInt(INTENDED_ROLE, tag.getInt(INTENDED_ROLE));
        getPersistentData().putBoolean(HAS_TRADED, tag.getBoolean(HAS_TRADED));
        getPersistentData().putInt(XP, tag.getInt(XP));
        getPersistentData().putLong(RESTOCK_DAY, tag.getLong(RESTOCK_DAY));
        getPersistentData().putInt(RESTOCK_COUNT, tag.getInt(RESTOCK_COUNT));
        getPersistentData().putLong(NEXT_RESTOCK, tag.getLong(NEXT_RESTOCK));
        if (tag.contains(HOME_X)) homePos = new BlockPos(tag.getInt(HOME_X), tag.getInt(HOME_Y), tag.getInt(HOME_Z));
        if (tag.contains(CLAIM_X)) setClaimPos(new BlockPos(tag.getInt(CLAIM_X), tag.getInt(CLAIM_Y), tag.getInt(CLAIM_Z)));
        lastLevel = getVillagerLevel();
        // 父类已读回存档里的 Offers；只有没有有效上架时才重建，避免读档把 uses 全部刷新
        if (getCafeRole() > 0) {
            if (this.offers == null || this.offers.isEmpty()) {
                updateTrades();
            }
        } else {
            this.offers = new MerchantOffers();
        }
    }

    /** 失业员工，或已交易但认领丢失的员工：走到工作站前，认领并散发绿色粒子（类似村民重新认领工作站） */
    private class ClaimWorkstationGoal extends Goal {
        private BlockPos target;
        private int searchCooldown;

        @Override
        public boolean canUse() {
            // 失业即可认领；或已交易（保留职业）但认领的设备已消失时也可重新认领。
            // 战斗、交易时不要抢导航去认领。
            return !level().isClientSide
                    && !isAngry() && getTarget() == null && getTradingPlayer() == null
                    && (getCafeRole() == 0 || !hasClaimedWorkstation());
        }

        @Override
        public void stop() {
            target = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            int role = getCafeRole();
            if (role > 0 && hasClaimedWorkstation()) return; // 在岗且认领的设备仍在，已完成

            // 已交易且保留职业的，只找同类型设备（不换职业）；失业的认领任意类型
            int requiredType = role > 0 ? role : 0;

            // 限频重建目标（设备可能被移走或被其他员工占用）
            if (target == null || level().getBlockState(target).isAir() || --searchCooldown <= 0) {
                target = findWorkstation(24, requiredType);
                searchCooldown = 10;
            }
            if (target == null) return;

            double hx = target.getX() + 0.5;
            double hz = target.getZ() + 0.5;
            if (distanceToSqr(hx, getY(), hz) < 9.0) {
                if (claimedByOther(target)) { // 已被别人占用则重新找
                    target = null;
                    return;
                }
                // 认领哪台设备就任哪个职业（已交易者因已按同类型过滤，职业不变）
                getNavigation().stop();
                Block b = level().getBlockState(target).getBlock();
                if (b == CafeBlocks.CAFE_OVEN.get()) {
                    setCafeRole(BAKER);
                } else if (b == CafeBlocks.COFFEE_MACHINE.get()) {
                    setCafeRole(BARISTA);
                } else {
                    target = null;
                    return;
                }
                setClaimPos(target);
                playClaimEffect();
            } else if (!getNavigation().isInProgress()) {
                // 让 Tempt/Home 等已有路径先走完，避免每 tick 互相覆盖导航
                getNavigation().moveTo(hx, target.getY(), hz, 1.0);
            }
        }

        /**
         * 在 radius 内找到最近的、未被认领的设备。
         * {@code requiredType} 为 0 时认领任意类型；>0 时只认领对应类型（BARISTA 咖啡机 / BAKER 烤箱）。
         */
        private BlockPos findWorkstation(int radius, int requiredType) {
            BlockPos center = blockPosition();
            Set<BlockPos> claimed = new HashSet<>();
            for (NatsumeEntity other : level().getEntitiesOfClass(NatsumeEntity.class,
                    new AABB(center).inflate(radius + 2), e -> e != NatsumeEntity.this)) {
                BlockPos c = other.getClaimPos();
                if (c != null && other.hasClaimedWorkstation()) claimed.add(c);
            }
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, 0, z);
                    if (claimed.contains(pos)) continue;
                    Block b = level().getBlockState(pos).getBlock();
                    boolean isMachine = b == CafeBlocks.COFFEE_MACHINE.get();
                    boolean isOven = b == CafeBlocks.CAFE_OVEN.get();
                    if (isMachine && (requiredType == 0 || requiredType == BARISTA)
                            || isOven && (requiredType == 0 || requiredType == BAKER)) {
                        double dist = center.distSqr(pos);
                        if (dist < bestDist) { bestDist = dist; best = pos; }
                    }
                }
            }
            return best;
        }
    }

    /** 让员工守在咖啡厅附近：散步被限制在 home 半径内，越界则自动走回家 */
    private class CafeHomeGoal extends Goal {
        private int cooldown;

        @Override
        public boolean canUse() {
            // 战斗、交易时不闲逛/回家，避免把员工从战斗中拖走
            return !isAngry() && getTarget() == null && getTradingPlayer() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() { return false; }

        @Override
        public void start() { cooldown = 0; }

        @Override
        public void tick() {
            if (homePos == null || cooldown-- > 0) return;
            // 已有路径（认领/诱惑/战斗）时不覆盖
            if (getNavigation().isInProgress()) return;
            double hx = homePos.getX() + 0.5;
            double hz = homePos.getZ() + 0.5;
            double dx = getX() - hx;
            double dz = getZ() - hz;
            if (dx * dx + dz * dz > homeRadius * homeRadius) {
                // 越界：走回家
                getNavigation().moveTo(hx, homePos.getY(), hz, 1.1);
                cooldown = 20;
            } else {
                // 界内：小范围随机漫步
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = random.nextDouble() * (homeRadius * 0.5);
                getNavigation().moveTo(hx + Math.cos(angle) * radius, getY(), hz + Math.sin(angle) * radius, 0.5);
                cooldown = 80;
            }
        }
    }

    public static int chooseRole(RandomSource random) { return random.nextBoolean() ? BARISTA : BAKER; }
}
