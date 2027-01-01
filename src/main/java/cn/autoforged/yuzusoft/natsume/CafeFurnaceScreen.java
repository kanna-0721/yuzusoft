package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.SmokingRecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 咖啡馆烤箱的 GUI：沿用原版烟熏炉背景与进度条贴图。 */
@OnlyIn(Dist.CLIENT)
public class CafeFurnaceScreen extends AbstractFurnaceScreen<CafeFurnaceMenu> {
    private static final ResourceLocation SMOKER_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/smoker.png");
    private static final ResourceLocation LIT_PROGRESS_SPRITE =
            ResourceLocation.withDefaultNamespace("container/smoker/lit_progress");
    private static final ResourceLocation BURN_PROGRESS_SPRITE =
            ResourceLocation.withDefaultNamespace("container/smoker/burn_progress");

    public CafeFurnaceScreen(CafeFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, new SmokingRecipeBookComponent(), inventory, title,
                SMOKER_TEXTURE, LIT_PROGRESS_SPRITE, BURN_PROGRESS_SPRITE);
    }
}
