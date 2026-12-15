package cn.autoforged.yuzusoft.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.Event;

/**
 * 亲吻事件：玩家用香水成功亲吻一只生物后触发（服务端，{@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS}）。
 * <p>
 * 主模组已处理完定身、魅惑、音效与耐久消耗，附属模组可在此为角色追加奖励
 * （例如 {@code yuzusoftcg} 的 CG 掉落）。不可取消。
 */
public class KissEvent extends Event {
    private final ServerLevel level;
    private final ServerPlayer player;
    private final Mob target;

    public KissEvent(ServerLevel level, ServerPlayer player, Mob target) {
        this.level = level;
        this.player = player;
        this.target = target;
    }

    /** 发生亲吻的维度。 */
    public ServerLevel getLevel() {
        return level;
    }

    /** 发起亲吻的玩家。 */
    public ServerPlayer getPlayer() {
        return player;
    }

    /** 被亲吻的生物。 */
    public Mob getTarget() {
        return target;
    }
}
