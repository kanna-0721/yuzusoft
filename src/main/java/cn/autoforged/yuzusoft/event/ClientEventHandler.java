package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.ModBlocks;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.entity.client.*;
import cn.autoforged.yuzusoft.menu.ModMenus;
import cn.autoforged.yuzusoft.menu.client.MobArmorScreen;
import cn.autoforged.yuzusoft.potion.ModPotions;
import cn.autoforged.yuzusoft.pressure.PressureCookerScreen;
import cn.autoforged.yuzusoft.pressure.PressureMenus;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.CamelRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = CycloneSwordMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientEventHandler {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GUARDIAN.get(), GuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.GHOST_MURASAME.get(), GhostMurasameRenderer::new);
        event.registerEntityRenderer(ModEntities.GUARDIAN_TRADER.get(), GuardianTraderRenderer::new);
        // 芳乃 + 丛雨的骆驼组合：复用原版骆驼渲染器
        event.registerEntityRenderer(ModEntities.GUARDIAN_CAMEL.get(),
                context -> new CamelRenderer(context, ModelLayers.CAMEL));
        event.registerEntityRenderer(ModEntities.FLOATING_SENTINEL.get(), FloatingSentinelRenderer::new);
        event.registerEntityRenderer(ModEntities.LEVITATION_BULLET.get(), LevitationBulletRenderer::new);
        event.registerEntityRenderer(ModEntities.VILLAGE_GUARDIAN.get(), VillageGuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.SPRINKLER_CREEP.get(), SprinklerCreepRenderer::new);
        event.registerEntityRenderer(ModEntities.WATER_BALL.get(), WaterBallRenderer::new);
        event.registerEntityRenderer(ModEntities.FLASHBANG_PROJECTILE.get(),
                context -> new ThrownItemRenderer<>(context, 1.5F, true));
        event.registerEntityRenderer(ModEntities.FLASHBANG_MONSTER.get(),
                FlashbangMonsterRenderer::new);
        event.registerEntityRenderer(ModEntities.HAMMER_WIELDER.get(), HammerWielderRenderer::new);
        event.registerEntityRenderer(ModEntities.BLOOD_SUCKER_ZOMBIE.get(), BloodSuckerZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.EVIL_NANAMI.get(), EvilNanamiRenderer::new);
        event.registerEntityRenderer(ModEntities.FROST_GUARDIAN_V2.get(), FrostGuardianV2Renderer::new);
        event.registerEntityRenderer(ModEntities.FROST_BOLT_V2.get(), ThrownItemRenderer::new);
        // 丛雨信标复用原版信标的波束渲染器
        event.registerBlockEntityRenderer(ModBlocks.MURASAME_BEACON_ENTITY.get(), BeaconRenderer::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MOB_ARMOR.get(), MobArmorScreen::new);
        event.register(PressureMenus.PRESSURE_COOKER_MENU.get(), PressureCookerScreen::new);
    }

    /**
     * 酒类药水使用我们自绘的整瓶贴图（模型 override 由 yuzusoft:wine 谓词切换），
     * 因此普通/喷溅/滞留酒不参与原版药水染色；非酒的药水仍沿用原版按效果平均色染色。
     * 药箭没有独立模型，继续用酒的颜色给箭头染色。
     */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        ItemColor potionColor = (stack, tintIndex) -> {
            if (tintIndex > 0) {
                return -1;
            }
            PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (contents.is(ModPotions.LOW_WINE) || contents.is(ModPotions.STRONG_WINE)) {
                // 酒瓶贴图已经自带颜色，不再叠加染色
                return -1;
            }
            return FastColor.ARGB32.opaque(contents.getColor());
        };
        event.register(potionColor, Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);

        event.register((stack, tintIndex) -> {
            if (tintIndex > 0) {
                return -1;
            }
            PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (contents.is(ModPotions.LOW_WINE)) {
                return ModPotions.LOW_WINE_COLOR;
            }
            if (contents.is(ModPotions.STRONG_WINE)) {
                return ModPotions.STRONG_WINE_COLOR;
            }
            return FastColor.ARGB32.opaque(contents.getColor());
        }, Items.TIPPED_ARROW);
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GuardianModel.LAYER_LOCATION, GuardianModel::createBodyLayer);
        event.registerLayerDefinition(guardiansModel.LAYER_LOCATION, guardiansModel::createBodyLayer);
        event.registerLayerDefinition(FloatingSentinelModel.LAYER_LOCATION, FloatingSentinelModel::createBodyLayer);
        event.registerLayerDefinition(VillageGuardianModel.LAYER_LOCATION, VillageGuardianModel::createBodyLayer);
        event.registerLayerDefinition(SprinklerCreepModel.LAYER_LOCATION, SprinklerCreepModel::createBodyLayer);
        event.registerLayerDefinition(FlashbangMonsterRenderer.ModelLayers.FLASHBANG_MONSTER,
                () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64));
        event.registerLayerDefinition(HammerWielderModel.LAYER_LOCATION, HammerWielderModel::createBodyLayer);
        event.registerLayerDefinition(FrostGuardianV2Model.LAYER_LOCATION, FrostGuardianV2Model::createBodyLayer);
    }
}
