package cn.autoforged.yuzusoft.transformation;

import cn.autoforged.yuzusoft.effect.ModEffects;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.custom.DetonatorProjectileEntity;
import cn.autoforged.yuzusoft.entity.custom.DrumBeats;
import cn.autoforged.yuzusoft.entity.custom.FlashbangProjectile;
import cn.autoforged.yuzusoft.entity.custom.FrostBoltV2Projectile;
import cn.autoforged.yuzusoft.entity.custom.FrostProjectileEntity;
import cn.autoforged.yuzusoft.entity.custom.GuardianEntity;
import cn.autoforged.yuzusoft.entity.custom.LevitationBulletEntity;
import cn.autoforged.yuzusoft.entity.custom.ShadowDartEntity;
import cn.autoforged.yuzusoft.entity.custom.WaterBallEntity;
import cn.autoforged.yuzusoft.entity.custom.WaterOrbEntity;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.pressure.PrimedPressureCookerEntity;
import cn.autoforged.yuzusoft.sound.ModSounds;
import cn.autoforged.yuzusoft.util.NoteUtil;
import cn.autoforged.yuzusoft.util.SummonPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * yuzusoft 生物的专属「变身法杖」技能。
 * <p>
 * 玩家击败某只 yuzusoft 生物解锁其形态后，手持变身法杖左键即可释放该生物的招牌能力：
 * 复刻它自身的近战武器、专属弹射物或光环效果（参数取自对应实体/弹射物的源码）。
 * 与原版技能共用同一套冷却存储（{@link SkillSystem#cooldownKey}），互不冲突。
 */
public final class YuzusoftSkills {

    /** yuzusoft 生物各自的招牌技能。 */
    public enum YuzusoftSkill {
        /** 芳乃（tomotake_yoshino）：召唤护卫。 */
        YOSHINO,
        /** 茉子（hitachi_mako）：暗影飞镖。 */
        MAKO,
        /** 宁宁（ayachi_nene）：引爆器投掷。 */
        NENE,
        /** 巡（inaba_meguru）：冰霜弹。 */
        MEGURU,
        /** 麻由（shikibe_mayu）：寒冰矢。 */
        MAYU,
        /** 绫濑（mitsukasa_ayase）：飘浮弹。 */
        AYASE,
        /** 七海（arihara_nanami）：治愈光环。 */
        NANAMI,
        /** 栞那（akizuki_kanna）：水球。 */
        KANNA,
        /** 绘奈（harumi_ena）：夺命声波。 */
        ENA,
        /** 里子（futamihara_ririko）：催眠曲。 */
        RIRIKO,
        /** 杏珠（nabari_anju）：闪光弹。 */
        ANJU,
        /** 纺（shiiba_tsumugi）：重锤震荡。 */
        TSUMUGI,
        /** 美羽（yarai_miu）：吸血斩。 */
        MIU,
        /** 孝宪（mikado_takanori，猫）：猛扑。 */
        TAKANORI,
        /** 铃音（shioyama_suzune）：自爆。 */
        SUZUNE,
        /** 来海（kohibari_kurumi）：矿物探测。 */
        KURUMI,
        /** 邪恶七海（evil_nanami）：邪恶光环。 */
        EVIL_NANAMI,
        /** 叶月（nijouin_hazuki）：水弹。 */
        HAZUKI,
        /** 月望（shimagoe_tsukumi）：琴声领域。 */
        TSUKUMI,
        /** 丛雨 / 幽灵丛雨（murasame）：丛雨丸斩击。 */
        MURASAME,
        /** 丛雨骆驼（guardian_camel）：冲撞。 */
        CAMEL,
        /** 马庭芦花（maniwa_roka）：看板娘的招待。 */
        ROKA,
        /** 朝武和人（tomotake_kazuto）：呼叫护卫。 */
        KAZUTO,
        /** 白雪乃爱（shirayuki_noa）：引雷。 */
        NOA,
        /** 谷风天音（tanikaze_amane）：战吼。 */
        AMANE,
        /** 维滋（weizi）：维滋爆发。 */
        WEIZI,
        /** 墨染希（xiaoxi）：舞台光环。 */
        XIAOXI,
        /** 户隐憧子（togakushi_touko）：憧子的点心。 */
        TOUKO,
        /** 不二卫哉（drummer）：敲鼓。 */
        DRUMMER,
        /** 星河辉耶（hoshikawa_kaguya）：火球与铺火。 */
        KAGUYA,
        /** 假屋和奏（kariya_wakana）：吉他音波。 */
        WAKANA,
        /** 高楯欧丽叶（takadate_orie）：高压锅。 */
        ORIE,
        /** 鞍马小春（kurama_koharu）：递仙贝。 */
        KOHARU,
        /** 鞍马玄十郎（kurama_genjuro）：气功。 */
        GENJURO,
        /** 茶园那优花（chazono_nayuka）：音乐模式。 */
        NAYUKA
    }

    /** 各技能冷却（游戏刻）。 */
    private static final Map<YuzusoftSkill, Integer> COOLDOWN = Map.ofEntries(
            Map.entry(YuzusoftSkill.YOSHINO, 100),
            Map.entry(YuzusoftSkill.MAKO, 20),
            Map.entry(YuzusoftSkill.NENE, 20),
            Map.entry(YuzusoftSkill.MEGURU, 20),
            Map.entry(YuzusoftSkill.MAYU, 20),
            Map.entry(YuzusoftSkill.AYASE, 20),
            Map.entry(YuzusoftSkill.NANAMI, 200),
            Map.entry(YuzusoftSkill.KANNA, 20),
            Map.entry(YuzusoftSkill.ENA, 20),
            Map.entry(YuzusoftSkill.RIRIKO, 20),
            Map.entry(YuzusoftSkill.ANJU, 20),
            Map.entry(YuzusoftSkill.TSUMUGI, 20),
            Map.entry(YuzusoftSkill.MIU, 20),
            Map.entry(YuzusoftSkill.TAKANORI, 60),
            Map.entry(YuzusoftSkill.SUZUNE, 300),
            Map.entry(YuzusoftSkill.KURUMI, 200),
            Map.entry(YuzusoftSkill.EVIL_NANAMI, 200),
            Map.entry(YuzusoftSkill.HAZUKI, 20),
            Map.entry(YuzusoftSkill.TSUKUMI, 40),
            Map.entry(YuzusoftSkill.MURASAME, 20),
            Map.entry(YuzusoftSkill.CAMEL, 60),
            Map.entry(YuzusoftSkill.ROKA, 100),
            Map.entry(YuzusoftSkill.KAZUTO, 200),
            Map.entry(YuzusoftSkill.NOA, 100),
            Map.entry(YuzusoftSkill.AMANE, 200),
            Map.entry(YuzusoftSkill.WEIZI, 300),
            Map.entry(YuzusoftSkill.XIAOXI, 200),
            Map.entry(YuzusoftSkill.TOUKO, 200),
            Map.entry(YuzusoftSkill.DRUMMER, 100),
            Map.entry(YuzusoftSkill.KAGUYA, 60),
            Map.entry(YuzusoftSkill.WAKANA, 60),
            Map.entry(YuzusoftSkill.ORIE, 80),
            Map.entry(YuzusoftSkill.KOHARU, 200),
            Map.entry(YuzusoftSkill.GENJURO, 60),
            Map.entry(YuzusoftSkill.NAYUKA, 100));

    /** 各技能释放一次额外消耗的法杖耐久（按技能强度与收益区分）。 */
    private static final Map<YuzusoftSkill, Integer> COST = Map.ofEntries(
            Map.entry(YuzusoftSkill.YOSHINO, 100),
            Map.entry(YuzusoftSkill.MAKO, 5),
            Map.entry(YuzusoftSkill.NENE, 20),
            Map.entry(YuzusoftSkill.MEGURU, 5),
            Map.entry(YuzusoftSkill.MAYU, 5),
            Map.entry(YuzusoftSkill.AYASE, 5),
            Map.entry(YuzusoftSkill.NANAMI, 0),
            Map.entry(YuzusoftSkill.KANNA, 10),
            Map.entry(YuzusoftSkill.ENA, 20),
            Map.entry(YuzusoftSkill.RIRIKO, 0),
            Map.entry(YuzusoftSkill.ANJU, 5),
            Map.entry(YuzusoftSkill.TSUMUGI, 10),
            Map.entry(YuzusoftSkill.MIU, 10),
            Map.entry(YuzusoftSkill.TAKANORI, 0),
            Map.entry(YuzusoftSkill.SUZUNE, 50),
            Map.entry(YuzusoftSkill.KURUMI, 0),
            Map.entry(YuzusoftSkill.EVIL_NANAMI, 0),
            Map.entry(YuzusoftSkill.HAZUKI, 5),
            Map.entry(YuzusoftSkill.TSUKUMI, 10),
            Map.entry(YuzusoftSkill.MURASAME, 5),
            Map.entry(YuzusoftSkill.CAMEL, 5),
            Map.entry(YuzusoftSkill.ROKA, 0),
            Map.entry(YuzusoftSkill.KAZUTO, 20),
            Map.entry(YuzusoftSkill.NOA, 20),
            Map.entry(YuzusoftSkill.AMANE, 10),
            Map.entry(YuzusoftSkill.WEIZI, 15),
            Map.entry(YuzusoftSkill.XIAOXI, 10),
            Map.entry(YuzusoftSkill.TOUKO, 0),
            Map.entry(YuzusoftSkill.DRUMMER, 10),
            Map.entry(YuzusoftSkill.KAGUYA, 10),
            Map.entry(YuzusoftSkill.WAKANA, 10),
            Map.entry(YuzusoftSkill.ORIE, 10),
            Map.entry(YuzusoftSkill.KOHARU, 0),
            Map.entry(YuzusoftSkill.GENJURO, 10),
            Map.entry(YuzusoftSkill.NAYUKA, 10));

    /** 探测半径（格，按坐标轴取切比雪夫距离），与来海本体一致。 */
    private static final int SCAN_RADIUS = 6;

    /** 月望琴声领域：内圈/外圈半径（切比雪夫，格）与各自伤害，与月望本体一致。 */
    private static final int INNER_RADIUS = 6;
    private static final int OUTER_RADIUS = 12;
    private static final float INNER_DAMAGE = 6.0F;
    private static final float OUTER_DAMAGE = 4.0F;

    /** 月望琴声领域附加的眩晕时长：1 秒，与月望本体、钢琴方块一致。 */
    private static final int STUN_TICKS = 20;

    private YuzusoftSkills() {}

    /** 该生物形态对应的 yuzusoft 技能；没有则返回 null。 */
    public static YuzusoftSkill skillFor(EntityType<?> type) {
        return type == null ? null : table().get(type);
    }

    /**
     * 懒绑定：实体类型 DeferredHolder 在注册表填充前 {@code get()} 会抛异常，
     * 故每次调用时重建映射（18 条，开销可忽略），只收录已绑定的项。
     */
    private static Map<EntityType<?>, YuzusoftSkill> table() {
        Map<EntityType<?>, YuzusoftSkill> map = new HashMap<>();
        bind(map, ModEntities.GUARDIAN_TRADER, YuzusoftSkill.YOSHINO);
        bind(map, ModEntities.SHADOW_ASSASSIN, YuzusoftSkill.MAKO);
        bind(map, ModEntities.DETONATOR_THROWING_MONSTER, YuzusoftSkill.NENE);
        bind(map, ModEntities.FROST_GUARDIAN, YuzusoftSkill.MEGURU);
        bind(map, ModEntities.FROST_GUARDIAN_V2, YuzusoftSkill.MAYU);
        bind(map, ModEntities.FLOATING_SENTINEL, YuzusoftSkill.AYASE);
        bind(map, ModEntities.VILLAGE_GUARDIAN, YuzusoftSkill.NANAMI);
        bind(map, ModEntities.SPRINKLER_CREEP, YuzusoftSkill.KANNA);
        bind(map, ModEntities.GUITAR_MONSTER, YuzusoftSkill.ENA);
        bind(map, ModEntities.SLEEPY_SPIRIT, YuzusoftSkill.RIRIKO);
        bind(map, ModEntities.FLASHBANG_MONSTER, YuzusoftSkill.ANJU);
        bind(map, ModEntities.HAMMER_WIELDER, YuzusoftSkill.TSUMUGI);
        bind(map, ModEntities.BLOOD_SUCKER_ZOMBIE, YuzusoftSkill.MIU);
        bind(map, ModEntities.CAT_0721, YuzusoftSkill.TAKANORI);
        bind(map, ModEntities.SUZUNE, YuzusoftSkill.SUZUNE);
        bind(map, ModEntities.DIAMOND_GUARDIAN, YuzusoftSkill.KURUMI);
        bind(map, ModEntities.EVIL_NANAMI, YuzusoftSkill.EVIL_NANAMI);
        bind(map, ModEntities.WATER_SPIRIT, YuzusoftSkill.HAZUKI);
        bind(map, ModEntities.SHIMAGOE_TSUKUMI, YuzusoftSkill.TSUKUMI);
        bind(map, ModEntities.GUARDIAN, YuzusoftSkill.MURASAME);
        bind(map, ModEntities.GHOST_MURASAME, YuzusoftSkill.MURASAME);
        bind(map, ModEntities.GUARDIAN_CAMEL, YuzusoftSkill.CAMEL);
        bind(map, ModEntities.MANIWA_ROKA, YuzusoftSkill.ROKA);
        bind(map, ModEntities.TOMOTAKE_KAZUTO, YuzusoftSkill.KAZUTO);
        bind(map, ModEntities.TAKAMINE_MITSUYU, YuzusoftSkill.KANNA);
        bind(map, ModEntities.DUAL_FORM_MOB, YuzusoftSkill.NOA);
        bind(map, ModEntities.HUMANOID_CREATURE, YuzusoftSkill.AMANE);
        bind(map, ModEntities.WEIZI, YuzusoftSkill.WEIZI);
        bind(map, ModEntities.XIAOXI, YuzusoftSkill.XIAOXI);
        bind(map, ModEntities.TOGAKUSHI_TOUKO, YuzusoftSkill.TOUKO);
        bind(map, ModEntities.DRUMMER, YuzusoftSkill.DRUMMER);
        bind(map, ModEntities.HOSHIKAWA_KAGUYA, YuzusoftSkill.KAGUYA);
        bind(map, ModEntities.KARIYA_WAKANA, YuzusoftSkill.WAKANA);
        bind(map, ModEntities.TAKADATE_ORIE, YuzusoftSkill.ORIE);
        bind(map, ModEntities.KURAMA_KOHARU, YuzusoftSkill.KOHARU);
        bind(map, ModEntities.KURAMA_GENJURO, YuzusoftSkill.GENJURO);
        bind(map, ModEntities.CHAZONO_NAYUKA, YuzusoftSkill.NAYUKA);
        return map;
    }

    private static void bind(Map<EntityType<?>, YuzusoftSkill> map,
                             DeferredHolder<EntityType<?>, ?> holder, YuzusoftSkill skill) {
        if (holder != null && holder.isBound()) map.put(holder.get(), skill);
    }

    /** 服务端处理一次 yuzusoft 技能释放（自带冷却校验；手持法杖由 {@link SkillSystem} 校验）。 */
    public static void cast(ServerPlayer player, EntityType<?> type) {
        YuzusoftSkill skill = skillFor(type);
        if (skill == null) return;
        long now = player.level().getGameTime();
        String key = SkillSystem.cooldownKey("yz_" + skill.name());
        if (now < player.getPersistentData().getLong(key)) return;
        player.getPersistentData().putLong(key, now + COOLDOWN.get(skill));
        player.getCooldowns().addCooldown(ModItems.TRANSFORMATION_WAND.get(), COOLDOWN.get(skill));
        SkillSystem.consumeWand(player, COST.get(skill));
        switch (skill) {
            case YOSHINO -> yoshino(player);
            case MAKO -> mako(player);
            case NENE -> nene(player);
            case MEGURU -> meguru(player);
            case MAYU -> mayu(player);
            case AYASE -> ayase(player);
            case NANAMI -> nanami(player);
            case KANNA -> kanna(player);
            case ENA -> ena(player);
            case RIRIKO -> ririko(player);
            case ANJU -> anju(player);
            case TSUMUGI -> tsumugi(player);
            case MIU -> miu(player);
            case TAKANORI -> takanori(player);
            case SUZUNE -> suzune(player);
            case KURUMI -> kurumi(player);
            case EVIL_NANAMI -> evilNanami(player);
            case HAZUKI -> hazuki(player);
            case TSUKUMI -> tsukumi(player);
            case MURASAME -> murasame(player);
            case CAMEL -> camel(player);
            case ROKA -> roka(player);
            case KAZUTO -> kazuto(player);
            case NOA -> noa(player);
            case AMANE -> amane(player);
            case WEIZI -> weizi(player);
            case XIAOXI -> xiaoxi(player);
            case TOUKO -> touko(player);
            case DRUMMER -> drummer(player);
            case KAGUYA -> kaguya(player);
            case WAKANA -> wakana(player);
            case ORIE -> orie(player);
            case KOHARU -> koharu(player);
            case GENJURO -> genjuro(player);
            case NAYUKA -> nayuka(player);
        }
    }

    // ===== 各技能实现 =====

    /** 芳乃：召唤一名护卫（丛雨形态）随行，生命值满、不会消失。 */
    private static void yoshino(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        GuardianEntity guardian = ModEntities.GUARDIAN.get().create(level);
        if (guardian == null) return;
        // 玩家坐在矿车/船里时 getY() 是骑乘挂点，先找安全落点
        if (!SummonPlacement.placeNear(level, player, guardian, 1.0D, 2.0D)) {
            guardian.moveTo(player.getX() + 1.0D, player.getY(), player.getZ() + 1.0D,
                    player.getYRot(), 0.0F);
        }
        guardian.setPersistenceRequired();
        guardian.rollSummonedMurasameSword();
        level.addFreshEntity(guardian);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0D, player.getZ(),
                24, 0.6D, 0.8D, 0.6D, 0.05D);
        play(player, SoundEvents.EVOKER_CAST_SPELL, 1.0F);
    }

    /** 茉子：暗影飞镖——射出命中后造成伤害并附加 0721 效果的飞镖。 */
    private static void mako(ServerPlayer player) {
        launch(player, new ShadowDartEntity(player.serverLevel(), player), 2.0F, 1.0F);
        play(player, SoundEvents.ARROW_SHOOT, 1.0F);
    }

    /** 宁宁：引爆器投掷——投出命中即爆炸（半径 2，投掷者免伤）并附加 0721 的引爆器。 */
    private static void nene(ServerPlayer player) {
        launch(player, new DetonatorProjectileEntity(player.serverLevel(), player), 1.2F, 2.0F);
        play(player, SoundEvents.SNOWBALL_THROW, 0.8F);
    }

    /** 巡：冰霜弹——射出命中造成 8 点伤害并减速的冰霜弹。 */
    private static void meguru(ServerPlayer player) {
        launch(player, new FrostProjectileEntity(player.serverLevel(), player), 1.4F, 1.0F);
        play(player, SoundEvents.SNOWBALL_THROW, 1.0F);
    }

    /** 麻由：寒冰矢——射出命中造成伤害、减速、附加 0721 并击退的寒冰矢。 */
    private static void mayu(ServerPlayer player) {
        launch(player, new FrostBoltV2Projectile(player.serverLevel(), player), 1.2F, 0.0F);
        play(player, SoundEvents.SNOWBALL_THROW, 0.9F);
    }

    /** 绫濑：飘浮弹——射出命中造成伤害并附加飘浮的子弹。 */
    private static void ayase(ServerPlayer player) {
        launch(player, new LevitationBulletEntity(player.serverLevel(), player), 1.0F, 0.2F);
        play(player, SoundEvents.SHULKER_SHOOT, 1.0F);
    }

    /** 七海：治愈光环——8 格内所有生物获得生命恢复，4 格内提升一级。 */
    private static void nanami(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(8.0D);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            int amplifier = entity.distanceTo(player) <= 4.0D ? 1 : 0;
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, amplifier));
        }
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0D, player.getZ(),
                12, 0.8D, 0.6D, 0.8D, 0.02D);
        play(player, SoundEvents.PLAYER_LEVELUP, 1.2F);
    }

    /** 栞那：水球——射出命中造成伤害并附加凋零与 0721、落地生成水源的水球。 */
    private static void kanna(ServerPlayer player) {
        launch(player, new WaterBallEntity(player.serverLevel(), player), 1.5F, 0.0F);
        play(player, SoundEvents.SNOWBALL_THROW, 0.7F);
    }

    /** 绘奈：夺命声波——沿视线发射音爆，命中造成伤害并按击退抗性击退。 */
    private static void ena(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 dir = player.getViewVector(1.0F).normalize();
        double range = 15.0D;
        Vec3 to = from.add(dir.scale(range));

        LivingEntity target = SkillSystem.rayTarget(player, from, to);
        for (int i = 1; i <= (int) range; i++) {
            Vec3 point = from.add(dir.scale(i));
            level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        play(player, SoundEvents.WARDEN_SONIC_BOOM, 1.0F);
        if (target != null) {
            float damage = switch (level.getDifficulty()) {
                case EASY -> 3.0F;
                case HARD -> 6.0F;
                default -> 4.0F;
            };
            if (target.hurt(player.damageSources().sonicBoom(player), damage)) {
                double resistance = target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                double horizontal = 2.5D * (1.0D - resistance);
                double vertical = 0.5D * (1.0D - resistance);
                target.push(dir.x * horizontal, dir.y * vertical, dir.z * horizontal);
            }
        }
    }

    /** 里子：催眠曲——6 格内的生物陷入迟缓与虚弱。 */
    private static void ririko(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(6.0D);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive())) {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
        }
        level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.0D, player.getZ(),
                16, 0.8D, 0.6D, 0.8D, 0.02D);
        play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
    }

    /** 杏珠：闪光弹——射出命中造成伤害并施加失明的闪光弹。 */
    private static void anju(ServerPlayer player) {
        launch(player, new FlashbangProjectile(player.serverLevel(), player), 1.5F, 0.0F);
        play(player, SoundEvents.SNOWBALL_THROW, 1.1F);
    }

    /** 纺：重锤震荡——对身前 3.5 格内的生物造成 8 点伤害并施加眩晕。 */
    private static void tsumugi(ServerPlayer player) {
        for (LivingEntity target : frontTargets(player, 3.5D, 0.25D)) {
            if (target.hurt(player.damageSources().playerAttack(player), 8.0F)) {
                target.addEffect(new MobEffectInstance(ModEffects.STUN, 40, 0));
            }
        }
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                player.getX(), player.getY() + 1.0D, player.getZ(), 16, 1.0D, 0.4D, 1.0D, 0.2D);
        play(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.9F);
    }

    /** 美羽：吸血斩——对身前 3.0 格内的生物造成 6 点伤害，吸血一半并附加 0721。 */
    private static void miu(ServerPlayer player) {
        float damage = 6.0F;
        for (LivingEntity target : frontTargets(player, 3.0D, 0.35D)) {
            if (target.hurt(player.damageSources().playerAttack(player), damage)) {
                player.heal(damage * 0.5F);
                target.addEffect(new MobEffectInstance(ModEffects.EFFECT_0721, 100, 0));
            }
        }
        play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F);
    }

    /** 孝宪（猫）：猛扑——向视线方向跃出，落地周围 3 格内生物受击并击退。 */
    private static void takanori(ServerPlayer player) {
        Vec3 look = player.getViewVector(1.0F);
        player.setDeltaMovement(look.x * 1.2D, 0.45D, look.z * 1.2D);
        player.hurtMarked = true;
        for (LivingEntity target : frontTargets(player, 3.0D, 0.1D)) {
            target.hurt(player.damageSources().playerAttack(player), 5.0F);
            target.push(look.x * 0.8D, 0.3D, look.z * 0.8D);
            target.hurtMarked = true;
        }
        play(player, SoundEvents.CAT_HISS, 1.0F);
    }

    /** 铃音：自爆——以玩家为爆心的 8 格爆炸（爆炸源为玩家自身，故玩家免疫）。 */
    private static void suzune(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.explode(player, player.getX(), player.getY() + player.getEyeHeight() / 2.0D, player.getZ(),
                8.0F, false, Level.ExplosionInteraction.MOB);
    }

    /** 来海：矿物探测——扫描 6 格内的钻石/深层钻石矿石并播报方位。 */
    private static void kurumi(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -SCAN_RADIUS; dy <= SCAN_RADIUS; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    cursor.setWithOffset(center, dx, dy, dz);
                    if (!level.isLoaded(cursor)) continue;
                    var state = level.getBlockState(cursor);
                    if (!state.is(Blocks.DIAMOND_ORE) && !state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) continue;
                    double distSq = cursor.distSqr(center);
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq;
                        best = cursor.immutable();
                    }
                }
            }
        }
        if (best == null) {
            player.displayClientMessage(Component.translatable(
                    "message.yuzusoft.kohibari_kurumi.no_diamond"), false);
        } else {
            String directionKey = directionKeyOf(Vec3.atCenterOf(best).subtract(player.position()));
            player.displayClientMessage(Component.translatable(
                    "message.yuzusoft.kohibari_kurumi.diamond_nearby", Component.translatable(directionKey)), false);
        }
        play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F);
    }

    /** 邪恶七海：邪恶光环——为自身、附近玩家与已驯服宠物提供高级生命恢复。 */
    private static void evilNanami(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(8.0D);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            boolean ally = entity == player || entity instanceof Player
                    || (entity instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame());
            if (ally) entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        }
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0D, player.getZ(),
                12, 0.8D, 0.6D, 0.8D, 0.02D);
        play(player, SoundEvents.PLAYER_LEVELUP, 1.0F);
    }

    /** 叶月：水弹——射出无重力直线水弹，命中造成伤害并击退。 */
    private static void hazuki(ServerPlayer player) {
        launch(player, new WaterOrbEntity(player.serverLevel(), player), 1.5F, 0.0F);
        play(player, SoundEvents.SNOWBALL_THROW, 0.9F);
    }

    /** 月望：琴声领域——以自身为心，6 格内（切比雪夫）造成 6 点伤害，7–12 格造成 4 点。 */
    private static void tsukumi(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        AABB area = player.getBoundingBox().inflate(OUTER_RADIUS + 1.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            int distance = chebyshev(center, target.blockPosition());
            if (distance <= INNER_RADIUS) {
                target.hurt(player.damageSources().playerAttack(player), INNER_DAMAGE);
            } else if (distance <= OUTER_RADIUS) {
                target.hurt(player.damageSources().playerAttack(player), OUTER_DAMAGE);
            } else {
                continue;
            }
            // 琴声领域附带 1 秒眩晕
            target.addEffect(new MobEffectInstance(ModEffects.STUN, STUN_TICKS, 0));
        }
        level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.0D, player.getZ(),
                24, 1.2D, 0.8D, 1.2D, 0.02D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 2.0F,
                NoteUtil.pitchFromId(player.getRandom().nextInt(NoteUtil.KEY_COUNT)));
    }

    /** 丛雨 / 幽灵丛雨：丛雨丸斩击——身前 3.5 格内生物受 8 点伤害并被击退。 */
    private static void murasame(ServerPlayer player) {
        Vec3 look = player.getViewVector(1.0F);
        for (LivingEntity target : frontTargets(player, 3.5D, 0.25D)) {
            if (target.hurt(player.damageSources().playerAttack(player), 8.0F)) {
                target.push(look.x * 0.6D, 0.25D, look.z * 0.6D);
                target.hurtMarked = true;
            }
        }
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK,
                player.getX() + look.x * 2.0D, player.getY() + 1.0D, player.getZ() + look.z * 2.0D,
                4, 0.4D, 0.3D, 0.4D, 0.0D);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.GUARDIAN_ATTACK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 丛雨骆驼：冲撞——撞飞身前 4 格内生物并给自己一段加速。 */
    private static void camel(ServerPlayer player) {
        Vec3 look = player.getViewVector(1.0F);
        for (LivingEntity target : frontTargets(player, 4.0D, 0.35D)) {
            if (target.hurt(player.damageSources().playerAttack(player), 6.0F)) {
                target.push(look.x * 1.2D, 0.35D, look.z * 1.2D);
                target.hurtMarked = true;
            }
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
        play(player, SoundEvents.CAMEL_HURT, 0.8F);
    }

    /** 马庭芦花：看板娘的招待——8 格内玩家与已驯服宠物回复 4 点生命并短暂饱和。 */
    private static void roka(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(8.0D);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            boolean ally = entity == player || entity instanceof Player
                    || (entity instanceof TamableAnimal pet && pet.isTame());
            if (!ally) continue;
            entity.heal(4.0F);
            entity.addEffect(new MobEffectInstance(MobEffects.SATURATION, 60, 0));
        }
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0D, player.getZ(),
                12, 0.8D, 0.6D, 0.8D, 0.02D);
        play(player, ModSounds.MANIWA_ROKA_AMBIENT.get(), 1.0F);
    }

    /** 朝武和人：呼叫护卫——召来一只丛雨（同芳乃技能）。 */
    private static void kazuto(ServerPlayer player) {
        yoshino(player);
    }

    /** 白雪乃爱：引雷——对 16 格内最近的生物（无目标则向前 6 格）落下一道雷击。 */
    private static void noa(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        LivingEntity target = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(16.0D),
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player))) {
            double distance = candidate.distanceToSqr(player);
            if (distance < nearest) {
                nearest = distance;
                target = candidate;
            }
        }
        Vec3 pos = target != null ? target.position()
                : player.getEyePosition().add(player.getViewVector(1.0F).scale(6.0D));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            // 只做视觉：原版闪电的范围伤害无法区分阵营，改为下方手动结算
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0D, pos.z,
                40, 1.2D, 1.8D, 1.2D, 0.2D);
        AABB area = new AABB(pos, pos).inflate(3.0D);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            victim.hurt(player.damageSources().lightningBolt(), 6.0F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** 谷风天音：战吼——自身获得力量与抗性提升 10 秒。 */
    private static void amane(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
        player.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT,
                player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.6D, 0.8D, 0.6D, 0.1D);
        play(player, ModSounds.HUMANOID_CREATURE_AMBIENT.get(), 1.0F);
    }

    /** 维滋：维滋爆发——获得力量 II 与速度 II 8 秒。 */
    private static void weizi(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
        player.serverLevel().sendParticles(ParticleTypes.CRIMSON_SPORE,
                player.getX(), player.getY() + 1.0D, player.getZ(), 24, 0.5D, 0.8D, 0.5D, 0.05D);
        play(player, ModSounds.HUMANOID_CREATURE_AMBIENT.get(), 0.8F);
    }

    /** 墨染希：舞台光环——16 格内敌对生物陷入恐惧，玩家获得生命恢复 5 秒。 */
    private static void xiaoxi(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double radiusSqr = 16.0D * 16.0D;
        AABB area = player.getBoundingBox().inflate(16.0D);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area,
                e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(player) <= radiusSqr)) {
            mob.addEffect(new MobEffectInstance(ModEffects.FEAR, 100, 0, false, true), player);
        }
        for (Player ally : level.getEntitiesOfClass(Player.class, area,
                e -> e.distanceToSqr(player) <= radiusSqr)) {
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, false, true));
        }
        level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.0D, player.getZ(),
                24, 1.2D, 0.8D, 1.2D, 0.02D);
        play(player, ModSounds.XIAOXI_IDLE.get(), 1.0F);
    }

    /** 户隐憧子：憧子的点心——16 格内玩家与已驯服宠物回复饱食度与 2 点生命。 */
    private static void touko(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(16.0D);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (entity instanceof Player p) {
                p.getFoodData().eat(2, 1.0F);
                p.heal(2.0F);
            } else if (entity instanceof TamableAnimal pet && pet.isTame()) {
                pet.heal(2.0F);
            }
        }
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0D, player.getZ(),
                8, 0.6D, 0.5D, 0.6D, 0.02D);
        play(player, ModSounds.TOUKO_HEAL.get(), 1.0F);
    }

    /** 不二卫哉：敲鼓——10.5 格内敌对生物中毒 2 秒，并放出音符环。 */
    private static void drummer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position().add(0.0D, 1.1D, 0.0D);
        DrumBeats.applyPoison(DrumBeats.findTargets(level, center));
        DrumBeats.spawnBeatRing(level, center);
        level.playSound(null, player.blockPosition(), ModSounds.DRUM_BEAT.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 星河辉耶：火球与铺火——射出小火球，并在身前 3 格处点燃 3×3 火焰。 */
    private static void kaguya(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        SmallFireball fireball = new SmallFireball(level, player, look);
        fireball.setPos(eye.x + look.x * 1.2D, eye.y - 0.2D, eye.z + look.z * 1.2D);
        level.addFreshEntity(fireball);
        BlockPos base = BlockPos.containing(
                player.getX() + look.x * 3.0D, player.getY(), player.getZ() + look.z * 3.0D);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = base.offset(dx, 0, dz);
                if (level.getBlockState(pos).isAir()
                        && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                    level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                }
            }
        }
        play(player, SoundEvents.BLAZE_SHOOT, 1.0F);
    }

    /** 假屋和奏：吉他音波——沿视线打出一道音波，命中造成伤害并击退。 */
    private static void wakana(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition();
        Vec3 dir = player.getViewVector(1.0F).normalize();
        double range = 15.0D;
        Vec3 to = from.add(dir.scale(range));
        for (int i = 1; i <= (int) range; i++) {
            Vec3 point = from.add(dir.scale(i));
            level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        LivingEntity target = SkillSystem.rayTarget(player, from, to);
        if (target != null && target.hurt(player.damageSources().sonicBoom(player), 5.0F)) {
            target.push(dir.x * 0.8D, 0.3D, dir.z * 0.8D);
            target.hurtMarked = true;
        }
        play(player, ModSounds.GUITAR_WEAPON_RANGED.get(), 1.0F);
    }

    /** 高楯欧丽叶：高压锅——朝视线方向抛出一口延时引爆的高压锅。 */
    private static void orie(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        PrimedPressureCookerEntity cooker = new PrimedPressureCookerEntity(level,
                eye.x + look.x * 0.8D, eye.y - 0.2D, eye.z + look.z * 0.8D, player);
        cooker.setDeltaMovement(look.x * 1.1D, look.y * 1.1D + 0.15D, look.z * 1.1D);
        cooker.setFuse(PrimedPressureCookerEntity.FUSE_TICKS);
        level.addFreshEntity(cooker);
        play(player, SoundEvents.SNOWBALL_THROW, 0.8F);
    }

    /** 鞍马小春：递仙贝——回复自身 2 点饱食与 2 点生命，并治疗 8 格内已驯服宠物。 */
    private static void koharu(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.getFoodData().eat(2, 1.0F);
        player.heal(2.0F);
        AABB area = player.getBoundingBox().inflate(8.0D);
        for (TamableAnimal pet : level.getEntitiesOfClass(TamableAnimal.class, area, TamableAnimal::isTame)) {
            pet.heal(2.0F);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(),
                12, 0.6D, 0.5D, 0.6D, 0.02D);
        play(player, SoundEvents.ITEM_PICKUP, 1.3F);
    }

    /** 鞍马玄十郎：气功——把身前 12 格内最近的生物拉向自身并造成 4 点伤害。 */
    private static void genjuro(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        LivingEntity target = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity candidate : frontTargets(player, 12.0D, 0.5D)) {
            double distance = candidate.distanceToSqr(player);
            if (distance < nearest) {
                nearest = distance;
                target = candidate;
            }
        }
        if (target == null) return;
        target.hurt(player.damageSources().playerAttack(player), 4.0F);
        Vec3 pull = player.position().subtract(target.position());
        double horizontal = Math.sqrt(pull.x * pull.x + pull.z * pull.z);
        if (horizontal > 0.01D) {
            target.setDeltaMovement(pull.x / horizontal * 1.15D, 0.42D, pull.z / horizontal * 1.15D);
            target.hurtMarked = true;
        }
        for (int i = 1; i <= 8; i++) {
            double t = i / 8.0D;
            double x = target.getX() + (player.getX() - target.getX()) * t;
            double y = target.getY() + 0.9D + (player.getY() + 1.2D - target.getY() - 0.9D) * t;
            double z = target.getZ() + (player.getZ() - target.getZ()) * t;
            level.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        play(player, SoundEvents.SHULKER_SHOOT, 0.6F);
    }

    /** 茶园那优花：音乐模式——16 格内敌对生物陷入困惑 5 秒。 */
    private static void nayuka(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double radiusSqr = 16.0D * 16.0D;
        AABB area = player.getBoundingBox().inflate(16.0D);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area,
                e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(player) <= radiusSqr)) {
            mob.addEffect(new MobEffectInstance(ModEffects.CONFUSION, 100, 0, false, true), player);
        }
        level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.0D, player.getZ(),
                16, 1.0D, 0.6D, 1.0D, 0.02D);
        play(player, ModSounds.CHAZONO_NAYUKA_AMBIENT.get(), 1.0F);
    }

    // ===== 通用工具 =====

    /** 在视线前方生成一枚弹射物并沿视线方向射出，避免落在自身碰撞箱内。 */
    private static void launch(ServerPlayer player, Projectile projectile, float speed, float inaccuracy) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        projectile.setPos(eye.x + look.x * 1.3D, eye.y - 0.15D, eye.z + look.z * 1.3D);
        projectile.shoot(look.x, look.y, look.z, speed, inaccuracy);
        player.serverLevel().addFreshEntity(projectile);
    }

    /** 身前范围内的生物（以视线方向点积过滤，minDot 越大越要求正对）。 */
    private static List<LivingEntity> frontTargets(ServerPlayer player, double range, double minDot) {
        Vec3 look = player.getViewVector(1.0F);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && e.position().subtract(player.position()).normalize().dot(look) >= minDot);
    }

    /** 把相对位置向量换算成方位翻译 key（取绝对值最大的坐标轴），与来海本体一致。 */
    private static String directionKeyOf(Vec3 diff) {
        double ax = Math.abs(diff.x);
        double ay = Math.abs(diff.y);
        double az = Math.abs(diff.z);
        if (ax >= ay && ax >= az) {
            return diff.x >= 0 ? "direction.yuzusoft.east" : "direction.yuzusoft.west";
        } else if (az >= ax && az >= ay) {
            return diff.z >= 0 ? "direction.yuzusoft.south" : "direction.yuzusoft.north";
        } else {
            return diff.y >= 0 ? "direction.yuzusoft.up" : "direction.yuzusoft.down";
        }
    }

    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    /** 方块整数距离（切比雪夫），与月望本体一致。 */
    private static int chebyshev(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()),
                Math.max(Math.abs(a.getY() - b.getY()), Math.abs(a.getZ() - b.getZ())));
    }
}