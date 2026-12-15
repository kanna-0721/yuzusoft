package cn.autoforged.yuzusoft.perfume.client;

import cn.autoforged.yuzusoft.network.payload.KissCinematicPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * 客户端表现（并入自 kiss 工程）：接收亲吻镜头指令、驱动镜头状态机并改写 FOV。
 * 由 {@code CycloneSwordModClient} 在客户端启动时调用 {@link #register()} 挂到游戏总线。
 */
public final class PerfumeKissClient {
    private PerfumeKissClient() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PerfumeKissClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(PerfumeKissClient::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(PerfumeKissClient::onComputeFov);
    }

    /** 由 S2C payload 回调（已在主线程的 enqueueWork 中调用）。 */
    public static void handleKiss(KissCinematicPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            KissCinematic.start(payload.entityId());
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        KissCinematic.tick(Minecraft.getInstance());
    }

    /** 不切换视角模式，只把渲染相机平滑偏向目标脸部。 */
    private static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        KissCinematic.applyCameraAngles(event);
    }

    private static void onComputeFov(ComputeFovModifierEvent event) {
        float scale = KissCinematic.fovScale();
        if (scale > 0.0F) {
            event.setNewFovModifier(event.getNewFovModifier() * scale);
        }
    }
}
