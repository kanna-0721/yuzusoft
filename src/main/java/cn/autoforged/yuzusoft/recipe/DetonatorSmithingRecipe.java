package cn.autoforged.yuzusoft.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * 起爆器护甲锻造配方。
 * <p>
 * 沿用原版锻造转换的全部行为（保留附魔、耐久、名称等），
 * 但在成品上额外移除「爆炸保护」附魔。
 */
public class DetonatorSmithingRecipe extends SmithingTransformRecipe {
    private final Ingredient template;
    private final Ingredient base;
    private final Ingredient addition;
    private final ItemStack result;

    public DetonatorSmithingRecipe(Ingredient template, Ingredient base, Ingredient addition, ItemStack result) {
        super(template, base, addition, result);
        this.template = template;
        this.base = base;
        this.addition = addition;
        this.result = result;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        ItemStack stack = super.assemble(input, registries);
        ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null && !enchantments.isEmpty()) {
            Holder<Enchantment> blastProtection = registries.lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.BLAST_PROTECTION);
            if (enchantments.getLevel(blastProtection) > 0) {
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
                mutable.set(blastProtection, 0);
                stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
            }
        }
        return stack;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.DETONATOR_SMITHING.get();
    }

    public Ingredient template() {
        return template;
    }

    public Ingredient base() {
        return base;
    }

    public Ingredient addition() {
        return addition;
    }

    public ItemStack result() {
        return result;
    }

    public static class Serializer implements RecipeSerializer<DetonatorSmithingRecipe> {
        private static final MapCodec<DetonatorSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                        Ingredient.CODEC.fieldOf("template").forGetter(DetonatorSmithingRecipe::template),
                        Ingredient.CODEC.fieldOf("base").forGetter(DetonatorSmithingRecipe::base),
                        Ingredient.CODEC.fieldOf("addition").forGetter(DetonatorSmithingRecipe::addition),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(DetonatorSmithingRecipe::result)
                )
                .apply(instance, DetonatorSmithingRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, DetonatorSmithingRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<DetonatorSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DetonatorSmithingRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static DetonatorSmithingRecipe fromNetwork(RegistryFriendlyByteBuf buf) {
            Ingredient template = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            Ingredient base = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            Ingredient addition = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
            return new DetonatorSmithingRecipe(template, base, addition, result);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buf, DetonatorSmithingRecipe recipe) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.template);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.base);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.addition);
            ItemStack.STREAM_CODEC.encode(buf, recipe.result);
        }
    }
}
