package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.TogakushiToukoEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.Map;

/**
 * 憧子的「击败动物直接掉熟肉」：憧子击杀动物时，把战利品里的生肉原地替换成熟肉
 * （不额外增加掉落数量，也不影响皮革、羽毛等非肉类掉落）。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID)
public final class ToukoDropEvents {

    private static final Map<Item, Item> COOKED_MEAT = Map.of(
            Items.BEEF, Items.COOKED_BEEF,
            Items.PORKCHOP, Items.COOKED_PORKCHOP,
            Items.CHICKEN, Items.COOKED_CHICKEN,
            Items.MUTTON, Items.COOKED_MUTTON,
            Items.RABBIT, Items.COOKED_RABBIT,
            Items.COD, Items.COOKED_COD,
            Items.SALMON, Items.COOKED_SALMON);

    private ToukoDropEvents() {
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof TogakushiToukoEntity)) {
            return;
        }
        if (!(event.getEntity() instanceof Animal)) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            Item cooked = COOKED_MEAT.get(stack.getItem());
            if (cooked != null) {
                drop.setItem(new ItemStack(cooked, stack.getCount()));
            }
        }
    }
}
