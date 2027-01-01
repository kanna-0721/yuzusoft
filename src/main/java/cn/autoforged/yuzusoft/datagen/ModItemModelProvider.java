package cn.autoforged.yuzusoft.datagen;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {

    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, CycloneSwordMod.MODID, existingFileHelper);
    }


    @Override
    protected void registerModels() {
        handheldItem(ModItems.CYCLONE_SWORD.get());
        withExistingParent(ModItems.GUARDIAN_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        getBuilder("murasame_spawn_egg")
                .parent(new ModelFile.UncheckedModelFile("item/template_spawn_egg"))
                .texture("layer0", modLoc("item/murasame_spawn_egg"))
                .texture("layer1", modLoc("item/murasame_spawn_egg_overlay"));
        basicItem(ModItems.SHADOW_DART.get());
        basicItem(ModItems.MOB_ARMOR.get());
        withExistingParent(ModItems.SHADOW_ASSASSIN_SPAWN_EGG.getId().getPath(), mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.TAMAGOYAKI.get());
        basicItem(ModItems.FLOATING_SENTINEL_CHESTPLATE.get());
        withExistingParent(ModItems.FLOATING_SENTINEL_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.DETONATOR.get());
        basicItem(ModItems.DETONATOR_HELMET.get());
        basicItem(ModItems.DETONATOR_CHESTPLATE.get());
        basicItem(ModItems.DETONATOR_LEGGINGS.get());
        basicItem(ModItems.DETONATOR_BOOTS.get());
        basicItem(ModItems.DETONATOR_UPGRADE_TEMPLATE.get());
        withExistingParent(ModItems.DETONATOR_MONSTER_SPAWN_EGG.getId().getPath(), mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.FROST_GUARDIAN_SPAWN_EGG.getId().getPath(), mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.DUMPLINGS.get());
        withExistingParent(ModItems.VILLAGE_GUARDIAN_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.EVIL_NANAMI_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        handheldItem(ModItems.SPRINKLER.get());
        withExistingParent(ModItems.SPRINKLER_CREEP_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.TOMOTAKE_KAZUTO_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.TAKAMINE_MITSUYU_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        handheldItem(ModItems.GUITAR_WEAPON.get());
        handheldItem(ModItems.GUITAR_WEAPON_FIXED.get());
        basicItem(ModItems.GUITAR_UPGRADE_TEMPLATE.get());
        withExistingParent(ModItems.GUITAR_MONSTER_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.SLEEPY_SPIRIT_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.FLASHBANG.get());
        handheldItem(ModItems.STUN_HAMMER.get());
        withExistingParent(ModItems.HAMMER_WIELDER_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.TOGAKUSHI_TOUKO_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.BLOOD_PACK_BASIC.get());
        basicItem(ModItems.BLOOD_PACK_MID.get());
        basicItem(ModItems.BLOOD_PACK_HIGH.get());
        basicItem(ModItems.BLOOD_PACK_TEMPLATE.get());
        withExistingParent(ModItems.BLOOD_SUCKER_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.DUAL_FORM_MOB_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.HUMANOID_CREATURE_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.SUZUNE_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.SUZUNE_ALARM_ITEM.getId().getPath(),
                modLoc("block/suzune_alarm"));
        // 头颅物品需用 template_skull（builtin/entity），交由原版 BlockEntityWithoutLevelRenderer 做 3D 渲染
        ModItems.HEAD_ITEMS.values().forEach(head ->
                withExistingParent(head.getId().getPath(), mcLoc("item/template_skull")));
        withExistingParent(ModItems.FLASHBANG_MONSTER_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.FROST_GUARDIAN_V2_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.DIAMOND_GUARDIAN_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.CAT_0721_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.WATER_SPIRIT_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.OMENS_BOTTLE_0721.get());
        // ---- 毒鼓手（toxic_drummer 工程并入）----
        basicItem(ModItems.DRUM.get());
        withExistingParent(ModItems.DRUMMER_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        // ---- 幽灵丛雨刷怪蛋（复用丛雨系列）----
        withExistingParent(ModItems.GHOST_MURASAME_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        basicItem(ModItems.MURASAME_FRAGMENT.get());
        basicItem(ModItems.MURASAME_STAR.get());
        withExistingParent(ModItems.MURASAME_BEACON.getId().getPath(),
                modLoc("block/murasame_beacon"));
        // ---- 星河辉耶与火焰法杖 ----
        handheldItem(ModItems.FIRE_STAFF.get());
        withExistingParent(ModItems.HOSHIKAWA_KAGUYA_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        // ---- 马庭芦花 ----
        basicItem(ModItems.CRYSTAL_SMOOTHIE.get());
        handheldItem(ModItems.SHAMISEN.get());
        withExistingParent(ModItems.MANIWA_ROKA_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        // ---- 假屋和奏 ----
        withExistingParent(ModItems.KARIYA_WAKANA_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        // ---- 高楯欧丽叶 ----
        withExistingParent(ModItems.TAKADATE_ORIE_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        // ---- 鞍马小春 / 鞍马玄十郎 ----
        basicItem(ModItems.SENBEI.get());
        withExistingParent(ModItems.KURAMA_KOHARU_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        withExistingParent(ModItems.KURAMA_GENJURO_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
        // ---- 茶园那优花 ----
        withExistingParent(ModItems.CHAZONO_NAYUKA_SPAWN_EGG.getId().getPath(),
                mcLoc("item/template_spawn_egg"));
    }
    @Override
    public ItemModelBuilder handheldItem(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return withExistingParent(id.getPath(), mcLoc("item/handheld"))
                .texture("layer0", modLoc("item/" + id.getPath()));
    }
}
