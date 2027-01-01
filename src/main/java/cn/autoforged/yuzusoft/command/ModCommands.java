package cn.autoforged.yuzusoft.command;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.entity.custom.GuardianCamelEntity;
import cn.autoforged.yuzusoft.entity.custom.KariyaWakanaEntity;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * {@code /yuzusoft kariya [favor]} 查询和奏好感度；
 * {@code /yuzusoft camel} 生成骆驼组合；
 * {@code /yuzusoft progress} 查询「资深柚子厨」全生物击败成就的进度与剩余名单。
 */
@EventBusSubscriber(modid = CycloneSwordMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ModCommands {

    private static final double QUERY_RADIUS = 64.0D;

    /** 「资深柚子厨」成就 id（击败全部柚子社生物）。 */
    private static final ResourceLocation SENIOR_FAN_ADVANCEMENT =
            ResourceLocation.fromNamespaceAndPath(CycloneSwordMod.MODID, "senior_yuzusoft_fan");
    /** 该成就的条件名统一为 kill_&lt;实体注册名&gt;，据此反查实体显示名。 */
    private static final String CRITERION_PREFIX = "kill_";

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
                        .executes(context -> spawnCamelCombo(context.getSource())))
                .then(Commands.literal("progress")
                        .executes(context -> showProgress(context.getSource()))));
    }

    /**
     * 输出「资深柚子厨」成就的完成进度：已击败数量 + 尚未击败的生物名单。
     * <p>
     * 直接读玩家自己的成就进度（服务端权威数据，与原版成就界面同源），不另外维护击杀记录。
     */
    private static int showProgress(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.yuzusoft.progress.player_only"));
            return 0;
        }
        AdvancementHolder advancement = source.getServer().getAdvancements().get(SENIOR_FAN_ADVANCEMENT);
        if (advancement == null) {
            source.sendFailure(Component.translatable("command.yuzusoft.progress.not_found"));
            return 0;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);

        List<String> remaining = new ArrayList<>();
        progress.getRemainingCriteria().forEach(remaining::add);
        int done = 0;
        for (String ignored : progress.getCompletedCriteria()) {
            done++;
        }
        int total = done + remaining.size();
        if (remaining.isEmpty()) {
            int all = total;
            source.sendSuccess(() -> Component.translatable(
                    "command.yuzusoft.progress.done", all, all), false);
            return all;
        }
        int doneCount = done;
        int totalCount = total;

        List<Component> names = remaining.stream()
                .map(ModCommands::criterionName)
                .sorted(Comparator.comparing(Component::getString))
                .toList();
        MutableComponent joined = Component.empty();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                joined.append(Component.literal("、"));
            }
            joined.append(names.get(i));
        }
        Component list = joined;
        source.sendSuccess(() -> Component.translatable(
                "command.yuzusoft.progress.summary", doneCount, totalCount), false);
        source.sendSuccess(() -> Component.translatable(
                "command.yuzusoft.progress.remaining", list), false);
        return doneCount;
    }

    /** 把 {@code kill_xxx} 条件名还原成实体显示名；查不到就退化为原始条件名。 */
    private static Component criterionName(String criterion) {
        String path = criterion.startsWith(CRITERION_PREFIX)
                ? criterion.substring(CRITERION_PREFIX.length())
                : criterion;
        ResourceLocation id = ResourceLocation.tryParse(CycloneSwordMod.MODID + ":" + path);
        if (id != null) {
            Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (type.isPresent()) {
                return type.get().getDescription();
            }
        }
        return Component.literal(criterion);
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
