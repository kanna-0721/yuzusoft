package cn.autoforged.yuzusoft.worldgen;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.custom.ShadowAssassinEntity;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;

public class ModBiomeModifiers {
    public static final ResourceKey<BiomeModifier> ADD_SHADOW_ASSASSIN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_hitachi_mako"));
    public static final ResourceKey<BiomeModifier> ADD_GUARDIAN_TRADER_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_tomotake_yoshino_spawn"));
    // ---- 马庭芦花：和芳乃一样主世界自然生成，权重更低 ----
    public static final ResourceKey<BiomeModifier> ADD_MANIWA_ROKA_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_maniwa_roka_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_FLOATING_SENTINEL_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_mitsukasa_ayase_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_VILLAGE_GUARDIAN_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_arihara_nanami_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_SPRINKLER_CREEP_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_akizuki_kanna_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_SLEEPY_SPIRIT_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_futamihara_ririko_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_GUITAR_MONSTER_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_harumi_ena_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_FLASHBANG_MONSTER_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_nabari_anju_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_HAMMER_WIELDER_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_shiiba_tsumugi_spawn"));
    public static final ResourceKey<BiomeModifier> ADD_BLOOD_SUCKER_ZOMBIE =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_yarai_miu"));
    public static final ResourceKey<BiomeModifier> ADD_SUZUNE =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_shioyama_suzune"));
    public static final ResourceKey<BiomeModifier> ADD_DRUMMER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_drummer"));
    // ---- 幽灵丛雨（luminous_wraith 工程并入）：主世界自然生成 ----
    public static final ResourceKey<BiomeModifier> ADD_GHOST_MURASAME =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_ghost_murasame"));
    // ---- 星河辉耶：主世界 + 下界自然生成 ----
    public static final ResourceKey<BiomeModifier> ADD_HOSHIKAWA_KAGUYA =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_hoshikawa_kaguya"));
    public static final ResourceKey<BiomeModifier> ADD_HOSHIKAWA_KAGUYA_NETHER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_hoshikawa_kaguya_nether"));
    // ---- 假屋和奏：主世界自然生成 ----
    public static final ResourceKey<BiomeModifier> ADD_KARIYA_WAKANA =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_kariya_wakana"));
    // ---- 芳乃 + 丛雨的骆驼组合：沙漠白天自然生成 ----
    public static final ResourceKey<BiomeModifier> ADD_GUARDIAN_CAMEL_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_guardian_camel_spawn"));
    // ---- 鞍马小春：主世界自然生成（世界里已有驯服小春时由刷怪判定拦截）----
    public static final ResourceKey<BiomeModifier> ADD_KURAMA_KOHARU_SPAWN =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "add_kurama_koharu_spawn"));
    public static void bootstrap(BootstrapContext<BiomeModifier> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        context.register(ADD_SHADOW_ASSASSIN,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.SHADOW_ASSASSIN.get(), 70, 1, 3)));
        context.register(ADD_GUARDIAN_TRADER_SPAWN,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.GUARDIAN_TRADER.get(), 9, 1, 1)));
        // ---- 马庭芦花：和芳乃一样在主世界自然生成，但权重更低 ----
        context.register(ADD_MANIWA_ROKA_SPAWN,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.MANIWA_ROKA.get(), 3, 1, 1)));
        context.register(ADD_FLOATING_SENTINEL_SPAWN, new BiomeModifiers.AddSpawnsBiomeModifier(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                List.of(new MobSpawnSettings.SpawnerData(ModEntities.FLOATING_SENTINEL.get(), 30, 1, 2))));
        context.register(ADD_VILLAGE_GUARDIAN_SPAWN, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                new MobSpawnSettings.SpawnerData(
                        ModEntities.VILLAGE_GUARDIAN.get(), 4, 1, 1)));
        context.register(ADD_SPRINKLER_CREEP_SPAWN, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                new MobSpawnSettings.SpawnerData(
                        ModEntities.SPRINKLER_CREEP.get(), 15, 1, 1)));
        context.register(ADD_SLEEPY_SPIRIT_SPAWN, new BiomeModifiers.AddSpawnsBiomeModifier(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                List.of(new MobSpawnSettings.SpawnerData(ModEntities.SLEEPY_SPIRIT.get(), 8, 1, 2))));
        context.register(ADD_GUITAR_MONSTER_SPAWN, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                new MobSpawnSettings.SpawnerData(ModEntities.GUITAR_MONSTER.get(), 30, 1, 3)));
        context.register(ADD_FLASHBANG_MONSTER_SPAWN, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                new MobSpawnSettings.SpawnerData(ModEntities.FLASHBANG_MONSTER.get(), 40, 1, 3)));
        context.register(ADD_HAMMER_WIELDER_SPAWN,
                new BiomeModifiers.AddSpawnsBiomeModifier(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        List.of(new MobSpawnSettings.SpawnerData(ModEntities.HAMMER_WIELDER.get(), 40, 1, 1))));
        context.register(ADD_BLOOD_SUCKER_ZOMBIE,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.BLOOD_SUCKER_ZOMBIE.get(), 30, 1, 3)));
        context.register(ADD_SUZUNE,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.SUZUNE.get(), 30, 1, 2)));
        context.register(ADD_DRUMMER,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.DRUMMER.get(), 3, 1, 1)));
        context.register(ADD_GHOST_MURASAME,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.GHOST_MURASAME.get(), 15, 1, 3)));
        context.register(ADD_HOSHIKAWA_KAGUYA,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.HOSHIKAWA_KAGUYA.get(), 10, 1, 2)));
        context.register(ADD_HOSHIKAWA_KAGUYA_NETHER,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_NETHER),
                        new MobSpawnSettings.SpawnerData(ModEntities.HOSHIKAWA_KAGUYA.get(), 10, 1, 2)));
        context.register(ADD_KARIYA_WAKANA,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.KARIYA_WAKANA.get(), 5, 1, 1)));
        context.register(ADD_GUARDIAN_CAMEL_SPAWN,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        HolderSet.direct(biomes.getOrThrow(Biomes.DESERT)),
                        new MobSpawnSettings.SpawnerData(ModEntities.GUARDIAN_CAMEL.get(), 4, 1, 1)));
        context.register(ADD_KURAMA_KOHARU_SPAWN,
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                        new MobSpawnSettings.SpawnerData(ModEntities.KURAMA_KOHARU.get(), 5, 1, 1)));
    }
}

