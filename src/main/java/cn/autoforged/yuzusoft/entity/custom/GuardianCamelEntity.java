package cn.autoforged.yuzusoft.entity.custom;

import cn.autoforged.yuzusoft.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 前座芳乃（朝武芳乃）、后座丛雨的骆驼组合。
 *
 * 两个骑手都是普通 Mob，原版 1.21.1 里第一个乘客会被当作 controlling passenger，
 * 骑手的 AI 会通过 Mob#getNavigation() 代理到骆驼身上。但骆驼本身是 Brain AI，
 * updateControlFlags() 只关 goalSelector 关不掉 Brain，RandomStroll/RandomSitting
 * 会不断抢走骑手设置的寻路。因此在被生物骑手驾驶时跳过骆驼自己的 Brain tick。
 */
public class GuardianCamelEntity extends Camel {

    public GuardianCamelEntity(EntityType<? extends Camel> entityType, Level level) {
        super(entityType, level);
    }

    /** 自然生成：沙漠白天、沙地、露天。 */
    public static boolean checkGuardianCamelSpawnRules(EntityType<GuardianCamelEntity> type,
                                                       ServerLevelAccessor level,
                                                       MobSpawnType spawnType,
                                                       BlockPos pos,
                                                       RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND) {
            return true;
        }
        return level.getBlockState(pos.below()).is(BlockTags.SAND)
                && level.getRawBrightness(pos, 0) > 8
                && Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
    }

    /** 生成完整组合（指令等手动生成使用）。 */
    public static GuardianCamelEntity spawn(ServerLevel level, double x, double y, double z, float yRot) {
        GuardianCamelEntity camel = ModEntities.GUARDIAN_CAMEL.get().create(level);
        if (camel == null) {
            return null;
        }
        camel.moveTo(x, y, z, yRot, 0.0F);
        camel.prepareCombo();
        camel.mountRiders(level);
        level.addFreshEntityWithPassengers(camel);
        return camel;
    }

    /** 自然生成时也补齐鞍和两名骑手。 */
    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
        this.prepareCombo();
        this.mountRiders(level.getLevel());
        return data;
    }

    private void prepareCombo() {
        this.setTamed(true);
        this.equipSaddle(new ItemStack(Items.SADDLE), SoundSource.NEUTRAL);
        this.setPersistenceRequired();
    }

    /** 芳乃先上，占前座；丛雨后上，占后座。 */
    private void mountRiders(ServerLevel level) {
        if (!this.getPassengers().isEmpty()) {
            return;
        }
        GuardianTraderEntity yoshino = ModEntities.GUARDIAN_TRADER.get().create(level);
        if (yoshino != null) {
            yoshino.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
            yoshino.setPersistenceRequired();
            yoshino.startRiding(this);
        }
        GuardianEntity murasame = ModEntities.GUARDIAN.get().create(level);
        if (murasame != null) {
            murasame.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
            murasame.setPersistenceRequired();
            murasame.startRiding(this);
        }
    }

    /**
     * 有生物骑手时，由骑手 AI 驾驶：跳过骆驼 Brain，避免随机漫步/随机坐下抢方向；
     * 同时同步头部朝向并让坐着的骆驼站起来（原版只在玩家骑乘时才会 standUp）。
     */
    @Override
    protected void customServerAiStep() {
        if (this.getControllingPassenger() instanceof Mob) {
            this.setYHeadRot(this.getYRot());
            if (this.isCamelSitting() && !this.isInPoseTransition()) {
                this.standUpInstantly();
            }
            return;
        }
        super.customServerAiStep();
    }

    /**
     * 空载时把漫步速度压回「1 倍速」档。
     * <p>
     * 原版骆驼的 Brain 漫步用 2.0 倍速修饰符（{@code RandomStroll.stroll(2.0F)} /
     * {@code SetWalkTargetFromLookTarget.create(2.0F, 3)}），乘上本模组调高的
     * {@code MOVEMENT_SPEED}（0.26，原版骆驼是 0.09）后是 0.52，相当于玩家步行速度的 5 倍，
     * 所以空载的骆驼看着像在飞奔。有骑手时骆驼不跑 Brain，改由骑手 goal 自己的
     * 0.9~1.2 档驱动（见 {@link #customServerAiStep()}），本来就不快，因此只处理空载。
     */
    @Override
    public void travel(Vec3 travelVector) {
        if (!this.isVehicle()) {
            float limit = (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
            if (this.getSpeed() > limit) {
                this.setSpeed(limit);
            }
        }
        super.travel(travelVector);
    }
}
