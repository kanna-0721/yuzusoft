package cn.autoforged.yuzusoft.natsume;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.EitherHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CafeItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CycloneSwordMod.MODID);

    public static final DeferredItem<Item> COFFEE_BEANS = ITEMS.register("coffee_beans", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> COFFEE_BOTTLE = ITEMS.register("coffee_bottle", () -> new CoffeeDrinkItem(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(2).saturationModifier(0.2f).alwaysEdible()
                    .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 10, 0), 1.0f).build())));
    public static final DeferredItem<Item> ESPRESSO = ITEMS.register("espresso", () -> new CoffeeDrinkItem(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).alwaysEdible()
                    .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 10, 1), 1.0f).build())));
    public static final DeferredItem<Item> MUFFIN = ITEMS.register("muffin", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(9).saturationModifier(1.2f).alwaysEdible()
                    .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 10, 0), 1.0f).build())));
    public static final DeferredItem<Item> LOG_CAKE = ITEMS.register("log_cake", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(12).saturationModifier(1.6f).alwaysEdible()
                    .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 20, 0), 1.0f).build())));
    public static final DeferredItem<BlockItem> COFFEE_MACHINE = ITEMS.register("coffee_machine", () -> new BlockItem(CafeBlocks.COFFEE_MACHINE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CAFE_OVEN = ITEMS.register("cafe_oven", () -> new BlockItem(CafeBlocks.CAFE_OVEN.get(), new Item.Properties()));

    /** 唱片歌曲的注册表键：对应 datapack JSON data/yuzusoft/jukebox_song/cafe_record.json */
    public static final ResourceKey<JukeboxSong> CAFE_RECORD_SONG =
            ResourceKey.create(Registries.JUKEBOX_SONG,
                    ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "cafe_record"));

    /** 音乐唱片：靠 jukebox_playable 数据组件接入唱片机（本版本已无 MusicDiscItem） */
    public static final DeferredItem<Item> CAFE_RECORD = ITEMS.register("cafe_record", () ->
            new Item(new Item.Properties().stacksTo(1)
                    .component(DataComponents.JUKEBOX_PLAYABLE,
                            new JukeboxPlayable(new EitherHolder<>(CAFE_RECORD_SONG), true))));

    /** 夏目刷怪蛋。EntityType 直接传实例（本版 SpawnEggItem 构造不再接收 Supplier）。 */
    public static final DeferredItem<SpawnEggItem> NATSUME_SPAWN_EGG = ITEMS.registerItem(
            "natsume_spawn_egg",
            (props) -> new SpawnEggItem(CafeEntities.NATSUME.get(), 0x362E35, 0xD1C188, props));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ITEMS.register(bus);
    }

    /** 可饮用的咖啡瓶：喝完（使用 32 刻饮水动画）后返还一个空玻璃瓶（同蜂蜜瓶）。 */
    private static class CoffeeDrinkItem extends Item {
        CoffeeDrinkItem(Properties properties) {
            super(properties);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity entity) {
            return 32;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            super.finishUsingItem(stack, level, entity);
            // 喝完返还空玻璃瓶；整组喝空时直接作为手持物返回，否则补进背包（同原版蜂蜜瓶）
            if (stack.isEmpty()) {
                return new ItemStack(Items.GLASS_BOTTLE);
            }
            if (entity instanceof Player player && !player.hasInfiniteMaterials()) {
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!player.getInventory().add(bottle)) {
                    player.drop(bottle, false);
                }
            }
            return stack;
        }
    }

    private CafeItems() {}
}
