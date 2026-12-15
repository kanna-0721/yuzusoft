package cn.autoforged.yuzusoft.command;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.GuardianCamelEntity;
import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;

/**
 * {@code /yuzusoft kariya [favor]} 查询和奏好感度；
 * {@code /yuzusoft camel} 生成骆驼组合。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ModCommands {

    private static final double QUERY_RADIUS = 64.0D;

    private ModCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("yuzusoft")
                .then(Commands.literal("kariya")
                        .executes(context -> queryFavor(context.getSource()))
                        .then(Commands.literal("favor")
                                .executes(context -> queryFavor(context.getSource()))))
                .then(Commands.literal("camel")
                        .executes(context -> spawnCamelCombo(context.getSource()))));
    }

    /** 在指令执行位置生成前座芳乃、后座丛雨的骆驼组合。 */
    private static int spawnCamelCombo(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();
        GuardianCamelEntity camel = GuardianCamelEntity.spawn(
                level, pos.x, pos.y, pos.z, source.getRotation().y);
        if (camel == null) {
            source.sendFailure(Component.translatable("command.yuzusoft.camel.failed"));
            return 0;
        }
        source.sendSuccess(
                () -> Component.translatable("command.yuzusoft.camel.success", camel.getName()), true);
        return 1;
    }

    private static int queryFavor(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.yuzusoft.kariya.player_only"));
            return 0;
        }
        KariyaWakanaEntity wakana = source.getLevel()
                .getEntitiesOfClass(KariyaWakanaEntity.class,
                        player.getBoundingBox().inflate(QUERY_RADIUS),
                        KariyaWakanaEntity::isAlive)
                .stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
        if (wakana == null) {
            source.sendFailure(Component.translatable("command.yuzusoft.kariya.not_found"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(
                "command.yuzusoft.kariya.favor",
                wakana.getName(),
                wakana.getFavor(),
                KariyaWakanaEntity.MAX_FAVOR,
                Component.translatable(wakana.isNightForm()
                        ? "command.yuzusoft.kariya.form.black"
                        : "command.yuzusoft.kariya.form.normal"),
                stage(wakana.getFavor())), false);
        return wakana.getFavor();
    }

    private static Component stage(int favor) {
        String key;
        if (favor >= KariyaWakanaEntity.FOLLOW_THRESHOLD) {
            key = "command.yuzusoft.kariya.stage.follow";
        } else if (favor >= KariyaWakanaEntity.COMBAT_THRESHOLD) {
            key = "command.yuzusoft.kariya.stage.combat";
        } else {
            key = "command.yuzusoft.kariya.stage.neutral";
        }
        return Component.translatable(key);
    }
}
