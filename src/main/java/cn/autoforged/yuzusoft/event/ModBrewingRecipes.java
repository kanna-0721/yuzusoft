package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.item.ModItems;
import cn.autoforged.yuzusoft.potion.ModPotions;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public class ModBrewingRecipes {

    @SubscribeEvent
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder builder = event.getBuilder();

        builder.addMix(
                Potions.AWKWARD,
                Items.POINTED_DRIPSTONE,
                ModPotions.VULNERABILITY_POTION
        );

        builder.addMix(
                ModPotions.VULNERABILITY_POTION,
                Items.REDSTONE,
                ModPotions.LONG_VULNERABILITY_POTION
        );

        builder.addMix(
                ModPotions.VULNERABILITY_POTION,
                Items.GLOWSTONE_DUST,
                ModPotions.STRONG_VULNERABILITY_POTION
        );

        // 防爆药水：粗制药水 + 起爆器
        builder.addMix(
                Potions.AWKWARD,
                ModItems.DETONATOR.get(),
                ModPotions.BLAST_PROTECTION_POTION
        );

        // 延长型防爆药水：防爆药水 + 红石
        builder.addMix(
                ModPotions.BLAST_PROTECTION_POTION,
                Items.REDSTONE,
                ModPotions.LONG_BLAST_PROTECTION_POTION
        );

        // 同位转化 I：粗制 + 青金石
        builder.addMix(
                Potions.AWKWARD,
                Items.LAPIS_LAZULI,
                ModPotions.ISOTOPE_TRANSFORMATION_POTION
        );

        // 同位转化 II：同位转化 I + 红石
        builder.addMix(
                ModPotions.ISOTOPE_TRANSFORMATION_POTION,
                Items.REDSTONE,
                ModPotions.ISOTOPE_TRANSFORMATION_II_POTION
        );

        // 低度酒：普通水瓶 + 小麦（不需要粗制的药水）
        builder.addMix(
                Potions.WATER,
                Items.WHEAT,
                ModPotions.LOW_WINE
        );

        // 高度酒：低度酒 + 萤石粉
        builder.addMix(
                ModPotions.LOW_WINE,
                Items.GLOWSTONE_DUST,
                ModPotions.STRONG_WINE
        );
    }
}