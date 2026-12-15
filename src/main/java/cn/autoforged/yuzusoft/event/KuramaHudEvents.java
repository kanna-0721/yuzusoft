package cn.autoforged.yuzusoft.event;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.component.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * 在屏幕左侧显示玩家当前的基础攻击力（不带武器时的 ATTACK_DAMAGE，含仙贝永久加成）。
 * <p>
 * 仙贝层数通过实体附件同步到客户端（{@code ModAttachments.SENBEI_ATTACK_TENTHS}），
 * 这里直接读同步值计算，而不是读属性修饰符——属性修饰符服务端加上后不会立即同步，
 * 用它会导致 HUD 数字迟迟不刷新。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID, value = Dist.CLIENT)
public class KuramaHudEvents {

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) {
            return;
        }
        int tenths = player.getData(ModAttachments.SENBEI_ATTACK_TENTHS);
        double base = attack.getBaseValue() + tenths * 0.1D;
        Component text = Component.translatable("hud.yuzusoft.base_attack", String.format("%.1f", base));
        int y = minecraft.getWindow().getGuiScaledHeight() / 2 - 6;
        event.getGuiGraphics().drawString(minecraft.font, text, 4, y, 0xFFFFFF, true);
    }
}
