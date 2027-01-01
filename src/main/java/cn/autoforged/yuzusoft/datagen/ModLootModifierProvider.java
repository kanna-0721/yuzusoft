package cn.autoforged.yuzusoft.datagen;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.AddTableLootModifier;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;

import java.util.concurrent.CompletableFuture;

public class ModLootModifierProvider extends GlobalLootModifierProvider {
    public ModLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, CycloneSwordMod.MODID);
    }

    @Override
    protected void start() {
        add("blood_template_dungeon_chest",
                new AddTableLootModifier(
                        new LootItemCondition[] {
                                LootTableIdCondition.builder(
                                        ResourceLocation.withDefaultNamespace("chests/simple_dungeon")
                                ).build(),
                                LootItemRandomChanceCondition.randomChance(1.0f).build()

                        },
                        ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "inject/blood_template"))
                )
        );
        add("blood_template_mineshaft_chest",
                new AddTableLootModifier(
                        new LootItemCondition[] {
                                LootTableIdCondition.builder(
                                        ResourceLocation.withDefaultNamespace("chests/abandoned_mineshaft")
                                ).build(),
                                LootItemRandomChanceCondition.randomChance(1.0f).build()
                        },
                        ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "inject/blood_template"))
                )
        );

        // ---- 起爆器模版：废弃矿井 / 地牢 / 试炼密室宝库奖励各 5% ----
        addDetonatorTemplate("detonator_template_mineshaft_chest", "chests/abandoned_mineshaft");
        addDetonatorTemplate("detonator_template_dungeon_chest", "chests/simple_dungeon");
        addDetonatorTemplate("detonator_template_trial_reward", "chests/trial_chambers/reward");
        addDetonatorTemplate("detonator_template_trial_reward_ominous", "chests/trial_chambers/reward_ominous");

        // ---- 茶园那优花刷怪蛋：普通（非不祥）试炼宝库奖励箱 10% ----
        add("nayuka_spawn_egg_trial_reward",
                new AddTableLootModifier(
                        new LootItemCondition[] {
                                LootTableIdCondition.builder(
                                        ResourceLocation.withDefaultNamespace("chests/trial_chambers/reward")
                                ).build(),
                                LootItemRandomChanceCondition.randomChance(0.1f).build()
                        },
                        ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "inject/nayuka_spawn_egg"))
                )
        );

        // ---- 村庄宝箱：音乐唱片（原为手写 JSON，现统一由数据生成维护，避免 global_loot_modifiers.json 出现两份互相覆盖）----
        add("village_disc",
                new AddTableLootModifier(
                        new LootItemCondition[] {
                                AnyOfCondition.anyOf(
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_armorer")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_butcher")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_cartographer")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_desert_house")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_fisher")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_fletcher")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_mason")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_plains_house")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_savanna_house")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_shepherd")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_snowy_house")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_taiga_house")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_tannery")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_temple")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_toolsmith")),
                                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("chests/village/village_weaponsmith"))
                                ).build()
                        },
                        ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "chests/village_disc"))
                )
        );
    }

    /** 向指定原版箱子表注入起爆器模版，独立 5% 概率。 */
    private void addDetonatorTemplate(String name, String chestLootTable) {
        add(name,
                new AddTableLootModifier(
                        new LootItemCondition[] {
                                LootTableIdCondition.builder(
                                        ResourceLocation.withDefaultNamespace(chestLootTable)
                                ).build(),
                                LootItemRandomChanceCondition.randomChance(0.05f).build()
                        },
                        ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "inject/detonator_template"))
                )
        );
    }
}
