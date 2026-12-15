package cn.autoforged.yuzusoft.pressure;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 高压锅专属烧炼配方：{@code yuzusoft:pressure_cooking}。
 *
 * <p>原版熔炉默认 200 tick，高压锅为 4 倍速，因此序列化器默认 {@code cookingtime} 设为 50 tick。
 * 只有该配方类型下登记过的食物才会被烧炼，从数据层保证「只能烧制食物」。
 */
public final class PressureRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, CycloneSwordMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CycloneSwordMod.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<PressureCookingRecipe>> PRESSURE_COOKING_TYPE =
            RECIPE_TYPES.register("pressure_cooking", () -> RecipeType.<PressureCookingRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "pressure_cooking")));

    /** 默认 50 tick = 原版熔炉 200 tick 的 1/4。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PressureCookingRecipe>> PRESSURE_COOKING_SERIALIZER =
            RECIPE_SERIALIZERS.register("pressure_cooking", () -> new SimpleCookingSerializer<>(PressureCookingRecipe::new, 50));

    public static void register(IEventBus bus) {
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
    }

    /** 高压锅专属烧炼配方。 */
    public static class PressureCookingRecipe extends AbstractCookingRecipe {
        public PressureCookingRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                                     ItemStack result, float experience, int cookingTime) {
            super(PRESSURE_COOKING_TYPE.get(), group, category, ingredient, result, experience, cookingTime);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return PRESSURE_COOKING_SERIALIZER.get();
        }
    }

    private PressureRecipes() {}
}
