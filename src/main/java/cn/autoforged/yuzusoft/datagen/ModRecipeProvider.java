package cn.autoforged.yuzusoft.datagen;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.recipe.DetonatorSmithingRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CYCLONE_SWORD.get())
                .pattern(" B ")
                .pattern(" E ")
                .pattern(" H ")
                .define('E', Items.HEAVY_CORE)
                .define('B', Items.EMERALD_BLOCK)
                .define('H', Items.STICK)
                .unlockedBy("has_heavy_core", has(Items.HEAVY_CORE))
                .save(recipeOutput);
        // 9 个丛雨丸碎片 → 1 把丛雨丸（幽灵丛雨掉落）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, ModItems.CYCLONE_SWORD.get())
                .requires(ModItems.MURASAME_FRAGMENT.get(), 9)
                .unlockedBy("has_murasame_fragment", has(ModItems.MURASAME_FRAGMENT.get()))
                .save(recipeOutput, "yuzusoft:cyclone_sword_from_fragments");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, ModItems.SHADOW_DART.get(), 4)
                .requires(Items.IRON_NUGGET, 3)
                .unlockedBy("has_iron_nugget", has(Items.IRON_NUGGET))
                .save(recipeOutput);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.TAMAGOYAKI.get(), 1)
                .requires(Items.EGG)
                .requires(Items.SUGAR)
                .unlockedBy("has_egg", has(Items.EGG))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.DETONATOR.get(), 3)
                .pattern("AD")
                .pattern("CB")
                .define('A', Items.TNT)
                .define('B', Items.TNT)
                .define('C', Items.REDSTONE)
                .define('D', Items.REDSTONE)
                .unlockedBy("has_tnt", has(Items.TNT))
                .save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.FLOATING_SENTINEL_CHESTPLATE.get())
                .pattern("ABA")
                .pattern("BBB")
                .pattern("CCC")
                .define('A', Items.WIND_CHARGE)
                .define('B', Items.LEATHER)
                .define('C', Items.STRING)
                .unlockedBy("has_wind_charge", has(Items.WIND_CHARGE))
                .save(recipeOutput);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.DUMPLINGS.get(), 2)
                .requires(Items.WHEAT)
                .requires(Tags.Items.FOODS_COOKED_MEAT)
                .unlockedBy("has_cooked_meat", has(Tags.Items.FOODS_COOKED_MEAT))
                .save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.GUITAR_WEAPON.get())
                .pattern("CDC")
                .pattern("ABA")
                .pattern("AAA")
                .define('A', ItemTags.LOGS)
                .define('B', Items.IRON_INGOT)
                .define('C', Items.STRING)
                .define('D', Items.DIAMOND)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.GUITAR_UPGRADE_TEMPLATE.get())
                .pattern("AAA")
                .pattern("ABA")
                .pattern("AAA")
                .define('A', Items.STRING)
                .define('B', Items.IRON_INGOT)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(recipeOutput);
        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(ModItems.GUITAR_UPGRADE_TEMPLATE.get()),
                        Ingredient.of(ModItems.GUITAR_WEAPON.get()),
                        Ingredient.of(Items.DIAMOND),
                        RecipeCategory.COMBAT,
                        ModItems.GUITAR_WEAPON_FIXED.get())
                .unlocks("has_guitar_weapon", has(ModItems.GUITAR_WEAPON.get()))
                .save(recipeOutput, "guitar_weapon_upgrade");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, ModItems.FLASHBANG.get(), 1)
                .requires(Items.FIRE_CHARGE)
                .requires(Items.GLOWSTONE_DUST)
                .unlockedBy("has_fire_charge", has(Items.FIRE_CHARGE))
                .unlockedBy("has_glowstone_dust", has(Items.GLOWSTONE_DUST))
                .save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.STUN_HAMMER.get())
                .pattern(" II")
                .pattern(" SI")
                .pattern("S  ")
                .define('I', Items.IRON_BLOCK)
                .define('S', Items.STICK)
                .unlockedBy("has_iron_ingot", has(Items.IRON_BLOCK))
                .save(recipeOutput);

        // 初级血包 + 锻造模版 + 皮革 = 中级血包
        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(ModItems.BLOOD_PACK_TEMPLATE.get()),
                        Ingredient.of(ModItems.BLOOD_PACK_BASIC.get()),
                        Ingredient.of(Items.LEATHER),
                        RecipeCategory.FOOD,
                        ModItems.BLOOD_PACK_MID.get())
                .unlocks("has_template", has(ModItems.BLOOD_PACK_TEMPLATE.get()))
                .save(recipeOutput, "blood_pack_mid_from_basic");

        // 中级血包 + 锻造模版 + 皮革 = 高级血包
        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(ModItems.BLOOD_PACK_TEMPLATE.get()),
                        Ingredient.of(ModItems.BLOOD_PACK_MID.get()),
                        Ingredient.of(Items.LEATHER),
                        RecipeCategory.FOOD,
                        ModItems.BLOOD_PACK_HIGH.get())
                .unlocks("has_template", has(ModItems.BLOOD_PACK_TEMPLATE.get()))
                .save(recipeOutput, "blood_pack_high_from_mid");

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.DUAL_FORM_MOB_SPAWN_EGG.get())
                .pattern("ADA")
                .pattern("CBC")
                .pattern("ADA")
                .define('A', Items.EMERALD_BLOCK)
                .define('B', Items.EGG)
                .define('C', Items.GOLD_BLOCK)
                .define('D', Items.REDSTONE_BLOCK)
                .unlockedBy("has_emerald_block", has(Items.EMERALD_BLOCK))
                .unlockedBy("has_gold_block", has(Items.GOLD_BLOCK))
                .unlockedBy("has_redstone_block", has(Items.REDSTONE_BLOCK))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HUMANOID_CREATURE_SPAWN_EGG.get())
                .pattern("ABC")
                .pattern("DED")
                .pattern("CBA")
                .define('A', Items.COD)
                .define('B', Items.SALMON)
                .define('C', Items.TROPICAL_FISH)
                .define('D', Items.PUFFERFISH)
                .define('E', Items.EGG)
                .unlockedBy("has_cod", has(Items.COD))
                .unlockedBy("has_salmon", has(Items.SALMON))
                .unlockedBy("has_tropical_fish", has(Items.TROPICAL_FISH))
                .unlockedBy("has_pufferfish", has(Items.PUFFERFISH))
                .save(recipeOutput);

        // ---- 毒鼓手（toxic_drummer 工程并入）：1 蜘蛛眼 + 5 线 + 3 皮革 = 鼓 ----
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.DRUM.get())
                .pattern("SES")
                .pattern("SSS")
                .pattern("LLL")
                .define('S', Items.STRING)
                .define('E', Items.SPIDER_EYE)
                .define('L', Items.LEATHER)
                .unlockedBy("has_string", has(Items.STRING))
                .save(recipeOutput);

        // ---- 生物盔甲编辑器：3 金锭 + 3 红石（金锭位于 3/5/7，红石位于 6/8/9）----
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOB_ARMOR.get())
                .pattern("  G")
                .pattern(" GR")
                .pattern("GRR")
                .define('G', Items.GOLD_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT))
                .unlockedBy("has_redstone", has(Items.REDSTONE))
                .save(recipeOutput);

        // ---- 丛雨信标：与原版信标一致（玻璃 / 星 / 黑曜石），把下界之星换成丛雨之星 ----
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MURASAME_BEACON.get())
                .pattern("GGG")
                .pattern("GSG")
                .pattern("OOO")
                .define('G', Items.GLASS)
                .define('S', ModItems.MURASAME_STAR.get())
                .define('O', Items.OBSIDIAN)
                .unlockedBy("has_murasame_star", has(ModItems.MURASAME_STAR.get()))
                .save(recipeOutput);

        // ---- 火焰法杖：打火石(1,3) + 黑曜石(2) + 火焰弹(5) + 木棍(8)，按九宫格编号摆放 ----
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.FIRE_STAFF.get())
                .pattern("FOF")
                .pattern(" C ")
                .pattern(" S ")
                .define('F', Items.FLINT_AND_STEEL)
                .define('O', Items.OBSIDIAN)
                .define('C', Items.FIRE_CHARGE)
                .define('S', Items.STICK)
                .unlockedBy("has_fire_charge", has(Items.FIRE_CHARGE))
                .save(recipeOutput);

        // ---- 起爆器护甲：钻石护甲 + 起爆器模版 + 起爆器（升级时保留附魔，移除爆炸保护） ----
        detonatorSmithing("detonator_helmet_from_diamond_helmet",
                Items.DIAMOND_HELMET, ModItems.DETONATOR_HELMET.get(), recipeOutput);
        detonatorSmithing("detonator_chestplate_from_diamond_chestplate",
                Items.DIAMOND_CHESTPLATE, ModItems.DETONATOR_CHESTPLATE.get(), recipeOutput);
        detonatorSmithing("detonator_leggings_from_diamond_leggings",
                Items.DIAMOND_LEGGINGS, ModItems.DETONATOR_LEGGINGS.get(), recipeOutput);
        detonatorSmithing("detonator_boots_from_diamond_boots",
                Items.DIAMOND_BOOTS, ModItems.DETONATOR_BOOTS.get(), recipeOutput);

        // ---- 起爆器模版复制：7 钻石 + 1 火药 + 1 模版 = 2 模版（照原版下界合金模版形状） ----
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.DETONATOR_UPGRADE_TEMPLATE.get(), 2)
                .pattern("#S#")
                .pattern("#C#")
                .pattern("###")
                .define('#', Items.DIAMOND)
                .define('S', ModItems.DETONATOR_UPGRADE_TEMPLATE.get())
                .define('C', Items.GUNPOWDER)
                .unlockedBy("has_detonator_upgrade_template", has(ModItems.DETONATOR_UPGRADE_TEMPLATE.get()))
                .save(recipeOutput, "yuzusoft:detonator_upgrade_template_duplication");

        // ---- 水晶冰沙：4 冰(2,4,6,8) + 4 糖(1,3,7,9) + 1 苹果(5) ----
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, ModItems.CRYSTAL_SMOOTHIE.get())
                .pattern("SIS")
                .pattern("IAI")
                .pattern("SIS")
                .define('S', Items.SUGAR)
                .define('I', Items.ICE)
                .define('A', Items.APPLE)
                .unlockedBy("has_ice", has(Items.ICE))
                .save(recipeOutput);

        // ---- 三味线：6 青金石(1,3,4,6,7,9) + 1 下界合金碎片(2) + 1 线(5) + 1 任意原木(8) ----
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.SHAMISEN.get())
                .pattern("LNL")
                .pattern("LSL")
                .pattern("LWL")
                .define('L', Items.LAPIS_LAZULI)
                .define('N', Items.NETHERITE_SCRAP)
                .define('S', Items.STRING)
                .define('W', ItemTags.LOGS)
                .unlockedBy("has_netherite_scrap", has(Items.NETHERITE_SCRAP))
                .save(recipeOutput);
    }

    /** 输出一条自定义类型的起爆器护甲锻造配方。 */
    private static void detonatorSmithing(String name, Item base, Item result, RecipeOutput recipeOutput) {
        recipeOutput.accept(
                ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, name),
                new DetonatorSmithingRecipe(
                        Ingredient.of(ModItems.DETONATOR_UPGRADE_TEMPLATE.get()),
                        Ingredient.of(base),
                        Ingredient.of(ModItems.DETONATOR.get()),
                        new ItemStack(result)),
                null
        );
    }
}
