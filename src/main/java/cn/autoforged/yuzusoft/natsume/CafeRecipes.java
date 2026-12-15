package cn.autoforged.yuzusoft.natsume;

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
 * 自定义配方类型与序列化器。
 *
 * <p>烤箱使用专属 {@code yuzusoft:oven} 配方类型，其配方 JSON 中的
 * {@code cookingtime} 直接设定为原版烟熏炉的 1/5，从而在读取阶段就实现 5 倍速烧炼。
 */
public final class CafeRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, CycloneSwordMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CycloneSwordMod.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CafeOvenRecipe>> CAFE_OVEN_TYPE =
            RECIPE_TYPES.register("oven", () -> RecipeType.<CafeOvenRecipe>simple(ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "oven")));

    /** 默认 20 tick = 1s，为原版烟熏炉默认 100 tick 的 1/5。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CafeOvenRecipe>> CAFE_OVEN_SERIALIZER =
            RECIPE_SERIALIZERS.register("oven", () -> new SimpleCookingSerializer<>(CafeOvenRecipe::new, 20));

    public static void register(IEventBus bus) {
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
    }

    /** 烤箱专属烧炼配方。 */
    public static class CafeOvenRecipe extends AbstractCookingRecipe {
        public CafeOvenRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                              ItemStack result, float experience, int cookingTime) {
            super(CAFE_OVEN_TYPE.get(), group, category, ingredient, result, experience, cookingTime);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return CAFE_OVEN_SERIALIZER.get();
        }
    }

    private CafeRecipes() {}
}
