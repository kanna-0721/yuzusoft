package cn.autoforged.yuzusoft.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 茉地相关的全局存档（挂在主世界的 {@code DimensionDataStorage} 上，跨维度共享）：
 * <ul>
 *   <li>{@link #getFrameHeads()}：末地传送门框上放置了「茉子的头」的坐标集合；</li>
 *   <li>{@link #getDragonUUID()}：已生成的茉影龙 UUID（首次进入茉地生成一次）；</li>
 *   <li>{@link #isBossDefeated()}：茉影龙是否已被击杀（击杀后放置中央祭坛，不再刷新）。</li>
 * </ul>
 */
public class MoliSavedData extends SavedData {

    public static final String NAME = "yuzusoft_moli";
    private static final String TAG_HEADS = "FrameHeads";
    private static final String TAG_BOSS = "BossSpawned";
    private static final String TAG_DRAGON_UUID = "DragonUUID";
    private static final String TAG_DEFEATED = "BossDefeated";
    private static final String TAG_X = "x";
    private static final String TAG_Y = "y";
    private static final String TAG_Z = "z";

    private final Set<BlockPos> frameHeads = new HashSet<>();
    private boolean bossSpawned;
    private boolean bossDefeated;
    private UUID dragonUUID;

    public static MoliSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(MoliSavedData::new, MoliSavedData::load), NAME);
    }

    public static MoliSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        MoliSavedData data = new MoliSavedData();
        ListTag list = tag.getList(TAG_HEADS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            data.frameHeads.add(new BlockPos(entry.getInt(TAG_X), entry.getInt(TAG_Y), entry.getInt(TAG_Z)));
        }
        data.bossSpawned = tag.getBoolean(TAG_BOSS);
        data.bossDefeated = tag.getBoolean(TAG_DEFEATED);
        data.dragonUUID = tag.hasUUID(TAG_DRAGON_UUID) ? tag.getUUID(TAG_DRAGON_UUID) : null;
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (BlockPos pos : this.frameHeads) {
            CompoundTag entry = new CompoundTag();
            entry.putInt(TAG_X, pos.getX());
            entry.putInt(TAG_Y, pos.getY());
            entry.putInt(TAG_Z, pos.getZ());
            list.add(entry);
        }
        tag.put(TAG_HEADS, list);
        tag.putBoolean(TAG_BOSS, this.bossSpawned);
        tag.putBoolean(TAG_DEFEATED, this.bossDefeated);
        if (this.dragonUUID != null) {
            tag.putUUID(TAG_DRAGON_UUID, this.dragonUUID);
        }
        return tag;
    }

    public Set<BlockPos> getFrameHeads() {
        return this.frameHeads;
    }

    public boolean hasFrameHead(BlockPos pos) {
        return this.frameHeads.contains(pos);
    }

    public void addFrameHead(BlockPos pos) {
        if (this.frameHeads.add(pos)) {
            setDirty();
        }
    }

    public void removeFrameHead(BlockPos pos) {
        if (this.frameHeads.remove(pos)) {
            setDirty();
        }
    }

    public boolean isBossSpawned() {
        return this.bossSpawned;
    }

    public void setBossSpawned(boolean bossSpawned) {
        if (this.bossSpawned != bossSpawned) {
            this.bossSpawned = bossSpawned;
            setDirty();
        }
    }

    /** 茉影龙是否已被击杀（击杀后不再生成，并已放置中央祭坛）。 */
    public boolean isBossDefeated() {
        return this.bossDefeated;
    }

    public void setBossDefeated(boolean bossDefeated) {
        if (this.bossDefeated != bossDefeated) {
            this.bossDefeated = bossDefeated;
            setDirty();
        }
    }

    /**
     * 已生成茉影龙的 UUID；{@code null} 表示尚未成功生成。
     * 用它而不是「附近有没有实体」判断，避免龙所在区块未加载时重复生成。
     */
    public UUID getDragonUUID() {
        return this.dragonUUID;
    }

    public void setDragonUUID(UUID dragonUUID) {
        if (!Objects.equals(this.dragonUUID, dragonUUID)) {
            this.dragonUUID = dragonUUID;
            setDirty();
        }
    }
}
