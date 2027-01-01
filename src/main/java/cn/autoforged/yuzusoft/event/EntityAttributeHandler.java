package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.custom.*;
import cn.autoforged.yuzusoft.elina.ElinaEntity;
import cn.autoforged.yuzusoft.elina.ElinaRegistry;
import cn.autoforged.yuzusoft.worldgen.ModSpawnPlacements;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class EntityAttributeHandler {

    @SubscribeEvent
    public static void onAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ModEntities.GUARDIAN.get(), GuardianEntity.createAttributes().build());
        event.put(ModEntities.GHOST_MURASAME.get(), GhostMurasameEntity.createAttributes().build());
        event.put(ModEntities.DIAO_NING.get(), WitherBoss.createAttributes().build());
        event.put(ModEntities.DIAO_LING.get(), WitherBoss.createAttributes().build());
        event.put(ModEntities.GUARDIAN_TRADER.get(), GuardianTraderEntity.createAttributes().build());
        event.put(ModEntities.GUARDIAN_CAMEL.get(),
                net.minecraft.world.entity.animal.camel.Camel.createAttributes()
                        .add(Attributes.MOVEMENT_SPEED, 0.26)
                        .build());
        event.put(ModEntities.MANIWA_ROKA.get(), ManiwaRokaEntity.createAttributes().build());
        event.put(ModEntities.KARIYA_WAKANA.get(), KariyaWakanaEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_ASSASSIN.get(), ShadowAssassinEntity.createAttributes().build());
        event.put(ModEntities.DETONATOR_THROWING_MONSTER.get(),
                DetonatorThrowingMonsterEntity.createAttributes().build());
        event.put(ModEntities.FROST_GUARDIAN.get(),
                FrostGuardianEntity.createAttributes().build());
        event.put(ModEntities.FROST_GUARDIAN_V2.get(),
                FrostGuardianV2Entity.createAttributes().build());
        event.put(ModEntities.FLOATING_SENTINEL.get(), FloatingSentinelEntity.createAttributes().build());
        event.put(ModEntities.VILLAGE_GUARDIAN.get(), VillageGuardianEntity.createAttributes().build());
        event.put(ModEntities.SPRINKLER_CREEP.get(), SprinklerCreepEntity.createAttributes().build());
        event.put(ModEntities.TOMOTAKE_KAZUTO.get(), TomotakeKazutoEntity.createAttributes().build());
        event.put(ModEntities.TAKAMINE_MITSUYU.get(), TakamineMitsuyuEntity.createAttributes().build());
        event.put(ModEntities.GUITAR_MONSTER.get(), GuitarMonsterEntity.createAttributes().build());
        event.put(ModEntities.SLEEPY_SPIRIT.get(), SleepySpiritEntity.createAttributes().build());
        event.put(ModEntities.FLASHBANG_MONSTER.get(), FlashbangMonster.createAttributes().build());
        event.put(ModEntities.HAMMER_WIELDER.get(), HammerWielder.createAttributes().build());
        event.put(ModEntities.BLOOD_SUCKER_ZOMBIE.get(), BloodSuckerZombieEntity.createAttributes().build());
        event.put(ModEntities.EVIL_NANAMI.get(), EvilNanamiEntity.createAttributes().build());
        event.put(ModEntities.CAT_0721.get(), Cat0721Entity.createAttributes().build());
        event.put(ModEntities.DUAL_FORM_MOB.get(), DualFormMobEntity.createAttributes().build());
        event.put(ModEntities.HUMANOID_CREATURE.get(), HumanoidCreatureEntity.createAttributes().build());
        event.put(ModEntities.WEIZI.get(), WeiziEntity.createAttributes().build());
        event.put(ModEntities.SUZUNE.get(), SuzuneEntity.createAttributes().build());
        event.put(ModEntities.HOSHIKAWA_KAGUYA.get(), HoshikawaKaguyaEntity.createAttributes().build());
        event.put(ModEntities.TAKADATE_ORIE.get(), TakadateOrieEntity.createAttributes().build());
        event.put(ModEntities.DIAMOND_GUARDIAN.get(), DiamondGuardianEntity.createAttributes().build());
        event.put(ModEntities.WATER_SPIRIT.get(),
                WaterSpiritEntity.createAttributes()
                        .add(Attributes.MAX_HEALTH, 20.0D)
                        .add(Attributes.MOVEMENT_SPEED, 0.3D)
                        .add(Attributes.FOLLOW_RANGE, 48.0D)
                        .add(Attributes.ATTACK_DAMAGE, 5.0D)
                        .build());
        event.put(ModEntities.SHIMAGOE_TSUKUMI.get(), ShimagoeTsukumi.createAttributes().build());
        event.put(ModEntities.XIAOXI.get(), XiaoxiEntity.createAttributes().build());
        event.put(ModEntities.TOGAKUSHI_TOUKO.get(), TogakushiToukoEntity.createAttributes().build());
        event.put(ElinaRegistry.ELINA.get(), ElinaEntity.createAttributes().build());
        event.put(ModEntities.DRUMMER.get(), DrummerEntity.createAttributes().build());
        event.put(ModEntities.MOLI_SHADOW_DRAGON.get(),
                net.minecraft.world.entity.boss.enderdragon.EnderDragon.createAttributes().build());
        event.put(ModEntities.KURAMA_KOHARU.get(), KuramaKoharuEntity.createAttributes().build());
        event.put(ModEntities.KURAMA_GENJURO.get(), KuramaGenjuroEntity.createAttributes().build());
        event.put(ModEntities.CHAZONO_NAYUKA.get(), ChazonoNayukaEntity.createAttributes().build());
    }
    @SubscribeEvent
    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.GHOST_MURASAME.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                ModEntities.GUARDIAN_TRADER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                ModEntities.GUARDIAN_CAMEL.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                GuardianCamelEntity::checkGuardianCamelSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                ModEntities.MANIWA_ROKA.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SHADOW_ASSASSIN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModSpawnPlacements::checkShadowAssassinSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                ModEntities.DETONATOR_THROWING_MONSTER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.FROST_GUARDIAN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                ModEntities.FROST_GUARDIAN_V2.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR
        );
        event.register(
                ModEntities.FLOATING_SENTINEL.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FloatingSentinelEntity::checkFloatingSentinelSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(
                (net.minecraft.world.entity.EntityType<? extends Animal>) ModEntities.VILLAGE_GUARDIAN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                VillageGuardianEntity::checkVillageGuardianSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(
                (net.minecraft.world.entity.EntityType<? extends Monster>) ModEntities.SPRINKLER_CREEP.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SprinklerCreepEntity::checkSprinklerCreepSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(
                (net.minecraft.world.entity.EntityType<? extends Monster>) ModEntities.GUITAR_MONSTER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.FLASHBANG_MONSTER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FlashbangMonster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(
                ModEntities.SLEEPY_SPIRIT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SleepySpiritEntity::checkSleepySpiritSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.HAMMER_WIELDER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HammerWielder::checkHammerWielderSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.BLOOD_SUCKER_ZOMBIE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BloodSuckerZombieEntity::checkBloodSuckerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(ModEntities.SUZUNE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        // ---- 星河辉耶：主世界 / 下界地面刷怪 ----
        event.register(ModEntities.HOSHIKAWA_KAGUYA.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 来海：主世界像动物一样自然生成（kurumi 工程并入）----
        event.register(ModEntities.DIAMOND_GUARDIAN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR);
        // ---- 水灵（J 工程并入）：水源附近自然生成 ----
        event.register(ModEntities.WATER_SPIRIT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterSpiritEntity::checkSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 岛越月望（PianoNeoForge 工程并入）----
        event.register(ModEntities.SHIMAGOE_TSUKUMI.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 小希（xi 工程并入）----
        event.register(ModEntities.XIAOXI.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 户隐憧子 ----
        event.register(ModEntities.TOGAKUSHI_TOUKO.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 假屋和奏 ----
        event.register(ModEntities.KARIYA_WAKANA.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 艾莉娜（Elina 工程并入）----
        event.register(ElinaRegistry.ELINA.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ElinaEntity::canSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 毒鼓手（toxic_drummer 工程并入）：可生成动物方块 + 亮度 > 8 ----
        event.register(ModEntities.DRUMMER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                DrummerEntity::checkDrummerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 鞍马小春：动物式自然生成（不再因世界里已有驯服的小春而停刷）----
        event.register(ModEntities.KURAMA_KOHARU.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // ---- 高楯欧丽叶：主世界暗处刷怪 ----
        event.register(ModEntities.TAKADATE_ORIE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
