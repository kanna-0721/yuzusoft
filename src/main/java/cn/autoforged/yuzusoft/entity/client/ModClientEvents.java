package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.block.custom.MobSkullType;
import cn.autoforged.yuzusoft.entity.ModEntities;
import cn.autoforged.yuzusoft.particle.ModParticles;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD, modid = CycloneSwordMod.MODID)
public class ModClientEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GUARDIAN.get(), GuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.GUARDIAN_TRADER.get(), GuardianTraderRenderer::new);
        event.registerEntityRenderer(ModEntities.MANIWA_ROKA.get(), ManiwaRokaRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_ASSASSIN.get(), ShadowAssassinRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_DART.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.DETONATOR_THROWING_MONSTER.get(), DetonatorMonsterRenderer::new);
        event.registerEntityRenderer(ModEntities.DIAO_NING.get(), DiaoNingRenderer::new);
        event.registerEntityRenderer(ModEntities.DIAO_LING.get(), DiaoLingRenderer::new);
        event.registerEntityRenderer(ModEntities.MURASAME_HEAD_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FROST_GUARDIAN.get(), FrostGuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.DETONATOR_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FROST_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FROST_HEAL_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.GUITAR_MONSTER.get(), GuitarMonsterRenderer::new);
        event.registerEntityRenderer(ModEntities.SLEEPY_SPIRIT.get(), SleepySpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.MAGIC_BOLT.get(),
                context -> new ThrownItemRenderer<>(context, 1.0F, true));
        event.registerEntityRenderer(ModEntities.DUAL_FORM_MOB.get(), DualFormMobRenderer::new);
        event.registerEntityRenderer(ModEntities.HUMANOID_CREATURE.get(), HumanoidCreatureRenderer::new);
        event.registerEntityRenderer(ModEntities.WEIZI.get(), HumanoidCreatureRenderer::new);
        event.registerEntityRenderer(ModEntities.SUZUNE.get(), SuzuneRenderer::new);
        event.registerEntityRenderer(ModEntities.CAT_0721.get(), Cat0721Renderer::new);
        event.registerEntityRenderer(ModEntities.DIAMOND_GUARDIAN.get(), DiamondGuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.WATER_SPIRIT.get(), WaterSpiritRenderer::new);
        event.registerEntityRenderer(ModEntities.WATER_ORB.get(), WaterOrbRenderer::new);
        event.registerEntityRenderer(ModEntities.SHIMAGOE_TSUKUMI.get(), ShimagoeTsukumiRenderer::new);
        event.registerEntityRenderer(ModEntities.XIAOXI.get(), XiaoxiRenderer::new);
        event.registerEntityRenderer(ModEntities.TOGAKUSHI_TOUKO.get(), TogakushiToukoRenderer::new);
        event.registerEntityRenderer(ModEntities.DRUMMER.get(), DrummerRenderer::new);
        event.registerEntityRenderer(ModEntities.HOSHIKAWA_KAGUYA.get(), HoshikawaKaguyaRenderer::new);
        event.registerEntityRenderer(ModEntities.KARIYA_WAKANA.get(), KariyaWakanaRenderer::new);
        event.registerEntityRenderer(ModEntities.MOLI_SHADOW_DRAGON.get(), MoliShadowDragonRenderer::new);
        event.registerEntityRenderer(ModEntities.TOMOTAKE_KAZUTO.get(), TomotakeKazutoRenderer::new);
        event.registerEntityRenderer(ModEntities.TAKAMINE_MITSUYU.get(), TakamineMitsuyuRenderer::new);
        // ---- 高楯欧丽叶与已点燃的高压锅 ----
        event.registerEntityRenderer(ModEntities.TAKADATE_ORIE.get(), TakadateOrieRenderer::new);
        event.registerEntityRenderer(ModEntities.PRIMED_PRESSURE_COOKER.get(), PrimedPressureCookerRenderer::new);
        // ---- 鞍马小春 / 鞍马玄十郎 ----
        event.registerEntityRenderer(ModEntities.KURAMA_KOHARU.get(), KuramaKoharuRenderer::new);
        event.registerEntityRenderer(ModEntities.KURAMA_GENJURO.get(), KuramaGenjuroRenderer::new);
        // ---- 茶园那优花 ----
        event.registerEntityRenderer(ModEntities.CHAZONO_NAYUKA.get(), ChazonoNayukaRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FrostGuardianModel.LAYER_LOCATION, FrostGuardianModel::createBodyLayer);
        event.registerLayerDefinition(SleepySpiritModel.LAYER_LOCATION, SleepySpiritModel::createBodyLayer);
        event.registerLayerDefinition(HumanoidCreatureModel.LAYER_LOCATION, HumanoidCreatureModel::createBodyLayer);
        event.registerLayerDefinition(WaterSpiritModel.LAYER, WaterSpiritModel::createBodyLayer);
        event.registerLayerDefinition(XiaoxiRenderer.LAYER, XiaoxiModel::createBodyLayer);
        event.registerLayerDefinition(DrummerRenderer.LAYER, DrummerRenderer::createBodyLayer);
        event.registerLayerDefinition(TogakushiToukoRenderer.LAYER, TogakushiToukoModel::createBodyLayer);
        event.registerLayerDefinition(KuramaKoharuRenderer.LAYER, KuramaKoharuModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSprite(ModParticles.NOTE_RING.get(),
                (options, level, x, y, z, vx, vy, vz) -> new NoteRingParticle(level, x, y, z));
    }

    @SubscribeEvent
    public static void registerSkullModels(EntityRenderersEvent.CreateSkullModels event) {
        for (MobSkullType type : MobSkullType.values()) {
            event.registerSkullModel(type,
                    new SkullModel(event.getEntityModelSet().bakeLayer(ModelLayers.ZOMBIE_HEAD)));
        }
    }
}
