package cn.autoforged.yuzusoft.effect;

import cn.autoforged.yuzusoft.balance.XiaoxiBalance;
import cn.autoforged.yuzusoft.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;

/** 恐惧玩法的共用判定，避免实体、状态效果和事件各写一套规则。 */
public final class FearLogic {
    /** 免疫恐惧的生物标签（如末影龙、凋灵、监守者）；数据文件见 data/yuzusoft/tags/entity_type/fear_immune.json。 */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> FEAR_IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath("yuzusoft", "fear_immune"));

    private FearLogic() {
    }

    /** 只有会咬人的生物会被吓跑；家畜、宠物、小希、村民与守卫傀儡保持稳定。 */
    public static boolean canBeScared(Mob mob) {
        if (!mob.isAlive() || mob.isNoAi()) {
            return false;
        }
        if (mob instanceof Animal || mob instanceof AbstractVillager || mob instanceof AbstractGolem) {
            return false;
        }
        return !mob.getType().is(FEAR_IMMUNE);
    }

    /** 护符只要在背包（含快捷栏与盔甲栏）里就生效，不需要拿在手上。 */
    public static boolean hasAmulet(Player player) {
        return player.getInventory().contains(stack -> stack.is(ModItems.FEAR_AMULET));
    }

    public static void applyFear(Mob mob, Entity source) {
        mob.addEffect(new MobEffectInstance(ModEffects.FEAR, XiaoxiBalance.FEAR_DURATION_TICKS, 0, false, true), source);
    }
}
