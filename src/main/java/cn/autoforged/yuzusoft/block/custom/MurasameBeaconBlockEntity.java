package cn.autoforged.yuzusoft.block.custom;

import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.menu.MurasameBeaconMenu;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * 丛雨信标方块实体：波束 / 底座检测 / 音效 / 界面完全沿用原版信标，
 * 只有「施加效果」这一步不同：
 * <ul>
 *   <li>效果等级 +1：界面里选力量 I → 实际力量 II，满级双效果 II → III；</li>
 *   <li>持续时长翻倍（原版 {@code (9 + 等级*2) * 20} tick → 2 倍）。</li>
 * </ul>
 * 之所以整体重写而不是继承复用：原版 {@code BeaconBlockEntity} 的
 * {@code applyEffects} / 波束段推进 / 底座检测都是 private，等级与效果字段也是包私有，子类拿不到。
 */
public class MurasameBeaconBlockEntity extends BeaconBlockEntity {
    /** 每级效果强度 +1。 */
    private static final int EFFECT_AMPLIFIER_BONUS = 1;
    /** 持续时长翻倍。 */
    private static final int EFFECT_DURATION_MULTIPLIER = 2;
    private static final Set<Holder<MobEffect>> VALID_EFFECTS =
            BEACON_EFFECTS.stream().flatMap(Collection::stream).collect(Collectors.toSet());
    private static final Component DEFAULT_NAME =
            Component.translatable("block.yuzusoft.murasame_beacon");
    private static final String TAG_LEVELS = "MurasameLevels";
    private static final String TAG_PRIMARY = "MurasamePrimary";
    private static final String TAG_SECONDARY = "MurasameSecondary";

    private List<BeaconBlockEntity.BeaconBeamSection> beamSections = Lists.newArrayList();
    private List<BeaconBlockEntity.BeaconBeamSection> checkingBeamSections = Lists.newArrayList();
    /** 金字塔层数（0~4）。 */
    private int levels;
    private int lastCheckY;
    @Nullable
    private Holder<MobEffect> primaryPower;
    @Nullable
    private Holder<MobEffect> secondaryPower;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> MurasameBeaconBlockEntity.this.levels;
                case 1 -> BeaconMenu.encodeEffect(MurasameBeaconBlockEntity.this.primaryPower);
                case 2 -> BeaconMenu.encodeEffect(MurasameBeaconBlockEntity.this.secondaryPower);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> MurasameBeaconBlockEntity.this.levels = value;
                case 1 -> {
                    if (!MurasameBeaconBlockEntity.this.level.isClientSide
                            && !MurasameBeaconBlockEntity.this.beamSections.isEmpty()) {
                        playSound(MurasameBeaconBlockEntity.this.level,
                                MurasameBeaconBlockEntity.this.worldPosition, SoundEvents.BEACON_POWER_SELECT);
                    }
                    MurasameBeaconBlockEntity.this.primaryPower =
                            filterEffect(BeaconMenu.decodeEffect(value));
                }
                case 2 -> MurasameBeaconBlockEntity.this.secondaryPower =
                        filterEffect(BeaconMenu.decodeEffect(value));
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public MurasameBeaconBlockEntity(BlockPos pos, BlockState blockState) {
        super(pos, blockState);
    }

    @Nullable
    private static Holder<MobEffect> filterEffect(@Nullable Holder<MobEffect> effect) {
        return effect != null && VALID_EFFECTS.contains(effect) ? effect : null;
    }

    /**
     * 与原版 {@code BeaconBlockEntity#tick} 同构，只是波束段推进走本地字段、施加效果改为强化版。
     */
    public static void tick(Level level, BlockPos pos, BlockState state, MurasameBeaconBlockEntity beacon) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        BlockPos cursor;
        if (beacon.lastCheckY < y) {
            cursor = pos;
            beacon.checkingBeamSections = Lists.newArrayList();
            beacon.lastCheckY = y - 1;
        } else {
            cursor = new BlockPos(x, beacon.lastCheckY + 1, z);
        }

        BeaconBlockEntity.BeaconBeamSection section = beacon.checkingBeamSections.isEmpty()
                ? null
                : beacon.checkingBeamSections.get(beacon.checkingBeamSections.size() - 1);
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);

        for (int i = 0; i < 10 && cursor.getY() <= surface; i++) {
            BlockState stateAt = level.getBlockState(cursor);
            Integer color = stateAt.getBeaconColorMultiplier(level, cursor, pos);
            if (color != null) {
                if (beacon.checkingBeamSections.size() <= 1) {
                    section = new BeamSection(color);
                    beacon.checkingBeamSections.add(section);
                } else if (section != null) {
                    if (color.intValue() == section.getColor()) {
                        ((BeamSection) section).grow();
                    } else {
                        section = new BeamSection(FastColor.ARGB32.average(section.getColor(), color));
                        beacon.checkingBeamSections.add(section);
                    }
                }
            } else {
                if (section == null
                        || stateAt.getLightBlock(level, cursor) >= 15 && !stateAt.is(Blocks.BEDROCK)) {
                    beacon.checkingBeamSections.clear();
                    beacon.lastCheckY = surface;
                    break;
                }
                ((BeamSection) section).grow();
            }

            cursor = cursor.above();
            beacon.lastCheckY++;
        }

        int previousLevels = beacon.levels;
        if (level.getGameTime() % 80L == 0L) {
            if (!beacon.beamSections.isEmpty()) {
                beacon.levels = updateBase(level, x, y, z);
            }
            if (beacon.levels > 0 && !beacon.beamSections.isEmpty()) {
                applyEffects(level, pos, beacon.levels,
                        beacon.primaryPower, beacon.secondaryPower);
                playSound(level, pos, SoundEvents.BEACON_AMBIENT);
            }
        }

        if (beacon.lastCheckY >= surface) {
            beacon.lastCheckY = level.getMinBuildHeight() - 1;
            boolean hadLevels = previousLevels > 0;
            beacon.beamSections = beacon.checkingBeamSections;
            if (!level.isClientSide) {
                boolean hasLevels = beacon.levels > 0;
                if (!hadLevels && hasLevels) {
                    playSound(level, pos, SoundEvents.BEACON_ACTIVATE);
                    for (ServerPlayer serverPlayer : level.getEntitiesOfClass(ServerPlayer.class,
                            new AABB(x, y, z, x, y - 4, z).inflate(10.0, 5.0, 10.0))) {
                        CriteriaTriggers.CONSTRUCT_BEACON.trigger(serverPlayer, beacon.levels);
                    }
                } else if (hadLevels && !hasLevels) {
                    playSound(level, pos, SoundEvents.BEACON_DEACTIVATE);
                }
            }
        }
    }

    /** 金字塔层数检测（与原版一致：逐层检查 {@code #BEACON_BASE_BLOCKS}）。 */
    private static int updateBase(Level level, int x, int y, int z) {
        int i = 0;
        for (int j = 1; j <= 4; i = j++) {
            int k = y - j;
            if (k < level.getMinBuildHeight()) {
                break;
            }
            boolean flag = true;
            for (int l = x - j; l <= x + j && flag; l++) {
                for (int m = z - j; m <= z + j; m++) {
                    if (!level.getBlockState(new BlockPos(l, k, m)).is(BlockTags.BEACON_BASE_BLOCKS)) {
                        flag = false;
                        break;
                    }
                }
            }
            if (!flag) {
                break;
            }
        }
        return i;
    }

    /**
     * 与原版 {@code BeaconBlockEntity#applyEffects} 相同的作用范围与判定，
     * 但效果等级 +1、持续时长翻倍。
     */
    private static void applyEffects(Level level, BlockPos pos, int beaconLevel,
                                     @Nullable Holder<MobEffect> primaryEffect,
                                     @Nullable Holder<MobEffect> secondaryEffect) {
        if (level.isClientSide || primaryEffect == null) {
            return;
        }
        double range = beaconLevel * 10 + 10;
        int amplifier = 0;
        if (beaconLevel >= 4 && Objects.equals(primaryEffect, secondaryEffect)) {
            amplifier = 1;
        }

        int duration = (9 + beaconLevel * 2) * 20 * EFFECT_DURATION_MULTIPLIER;
        AABB area = new AABB(pos).inflate(range).expandTowards(0.0, level.getHeight(), 0.0);
        List<Player> players = level.getEntitiesOfClass(Player.class, area);

        for (Player player : players) {
            player.addEffect(new MobEffectInstance(primaryEffect, duration,
                    amplifier + EFFECT_AMPLIFIER_BONUS, true, true));
        }

        if (beaconLevel >= 4 && secondaryEffect != null && !Objects.equals(primaryEffect, secondaryEffect)) {
            for (Player player : players) {
                player.addEffect(new MobEffectInstance(secondaryEffect, duration,
                        EFFECT_AMPLIFIER_BONUS, true, true));
            }
        }
    }

    private static void storeEffect(CompoundTag tag, String key, @Nullable Holder<MobEffect> effect) {
        if (effect != null) {
            effect.unwrapKey().ifPresent(k -> tag.putString(key, k.location().toString()));
        }
    }

    @Nullable
    private static Holder<MobEffect> loadEffect(CompoundTag tag, String key) {
        if (!tag.contains(key, 8)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
        return id == null ? null
                : BuiltInRegistries.MOB_EFFECT.getHolder(id)
                        .map(MurasameBeaconBlockEntity::filterEffect).orElse(null);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.levels = tag.getInt(TAG_LEVELS);
        this.primaryPower = loadEffect(tag, TAG_PRIMARY);
        this.secondaryPower = loadEffect(tag, TAG_SECONDARY);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_LEVELS, this.levels);
        storeEffect(tag, TAG_PRIMARY, this.primaryPower);
        storeEffect(tag, TAG_SECONDARY, this.secondaryPower);
    }

    /**
     * 使用自定义方块实体类型，保证区块从 NBT 重载时仍按本类工厂重建
     * （复用原版 {@code BlockEntityType.BEACON} 会退化成普通 {@code BeaconBlockEntity}）。
     */
    @Override
    public BlockEntityType<?> getType() {
        return ModBlocks.MURASAME_BEACON_ENTITY.get();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.lastCheckY = level.getMinBuildHeight() - 1;
    }

    @Override
    public List<BeaconBlockEntity.BeaconBeamSection> getBeamSections() {
        return this.levels == 0 ? ImmutableList.of() : this.beamSections;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MurasameBeaconMenu(containerId, playerInventory, this.dataAccess,
                ContainerLevelAccess.create(this.level, this.getBlockPos()));
    }

    @Override
    public Component getName() {
        Component customName = this.getCustomName();
        return customName != null ? customName : DEFAULT_NAME;
    }

    /**
     * 原版波束段的高度递增方法是 protected，只能在 {@code BeaconBeamSection} 的子类里调用，
     * 因此用一个薄子类转发。
     */
    private static class BeamSection extends BeaconBlockEntity.BeaconBeamSection {
        BeamSection(int color) {
            super(color);
        }

        void grow() {
            this.increaseHeight();
        }
    }
}
