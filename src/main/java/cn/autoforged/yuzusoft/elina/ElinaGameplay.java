package cn.autoforged.yuzusoft.elina;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 艾莉娜的聊天互动：右键进入菜单，可选猜数字 / 21 点。
 * 所有小游戏共用一根 60 秒冷却（见 ElinaEntity.startGameCooldown()）。
 */
public final class ElinaGameplay {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private enum GameType { MENU, GUESS, BLACKJACK, SPEED }

    /** 下注倍率档位：1 或 5（个绿宝石 / 局），结算按此缩放 */
    private static final int[] BET_OPTIONS = {1, 5};

    private record Session(UUID elinaId, GameType type,
                           int bet,                          // 本局/菜单档位（1 或 5 绿宝石）
                           int answer, int attempts,         // GUESS
                           int playerSoft, int playerHard,   // BLACKJACK 玩家软/硬点
                           int dealerSoft, int dealerHard,   // BLACKJACK 对手软/硬点
                           boolean stopped, boolean isBlackjack,
                           int handCount, int tableType, int tablePoint, boolean playerTurn,
                           int[] playerCards, int[] dealerCards) {
    }

    private ElinaGameplay() {
    }

    /** 右键艾莉娜：进入游戏选择菜单 */
    public static boolean startGame(ServerPlayer player, ElinaEntity elina) {
        // 每次游戏结束后进入 60 秒冷却，期间拒绝进入
        if (elina.isInGameCooldown()) {
            player.sendSystemMessage(Component.literal("艾莉娜：让我休息一会儿，还剩 "
                    + elina.getGameCooldownRemainingSeconds() + " 秒。"));
            return false;
        }

        Session existing = SESSIONS.get(player.getUUID());
        if (existing != null) {
            if (existing.elinaId().equals(elina.getUUID())) {
                player.sendSystemMessage(Component.literal("艾莉娜：你已经在玩啦，输入「退出」结束当前游戏。"));
            } else {
                player.sendSystemMessage(Component.literal("艾莉娜：先完成手上的游戏吧。"));
            }
            return false;
        }

        SESSIONS.put(player.getUUID(), new Session(elina.getUUID(), GameType.MENU, 1, 0, 0, 0, 0, 0, 0, false, false, 0, 0, 0, true, new int[0], new int[0]));
        sendMenu(player, 1);
        return true;
    }

    private static void sendMenu(ServerPlayer player, int bet) {
        int reward = 5 * bet;
        player.sendSystemMessage(Component.literal("艾莉娜：佑斗君~想玩点什么？当前下注 ×" + bet
                + "（" + bet + " 绿宝石/局，输赢按倍率）。输入数字选择；「4」切换倍率，「退出」结束："));
        player.sendSystemMessage(Component.literal("  1 - 猜数字（每次猜花 " + bet + " 绿宝石，猜对赢 " + reward + "）"));
        player.sendSystemMessage(Component.literal("  2 - 21点（押 " + bet + " 绿宝石，输赢按倍率）"));
        player.sendSystemMessage(Component.literal("  3 - 斗地主（1对1，54张牌每人17张，先出完者赢 " + (2 * bet) + " 绿宝石）"));
        player.sendSystemMessage(Component.literal("  4 - 切换下注倍率（" + bet + " ↔ " + nextBet(bet) + "）"));
    }

    private static int nextBet(int bet) {
        for (int b : BET_OPTIONS) {
            if (b != bet) {
                return b;
            }
        }
        return bet;
    }

    public static boolean isGameActive(UUID playerId) {
        return SESSIONS.containsKey(playerId);
    }

    public static void handleChat(ServerPlayer player, String rawText) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }

        String t = rawText.trim().toLowerCase();
        if (t.equals("退出") || t.equals("quit") || t.equals("cancel") || t.equals("exit")) {
            SESSIONS.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("艾莉娜：好，那先这样。想玩再右键我。"));
            return;
        }

        switch (session.type()) {
            case MENU -> handleMenu(player, session, t);
            case GUESS -> handleGuess(player, session, rawText);
            case BLACKJACK -> handleBlackjack(player, session, t);
            case SPEED -> handleSpeed(player, session, t);
        }
    }

    /** 菜单选择进入具体游戏 */
    private static void handleMenu(ServerPlayer player, Session session, String t) {
        ElinaEntity elina = findElina(player, session);
        if (elina == null) {
            SESSIONS.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("艾莉娜：佑斗好像离开了，下次再玩吧。"));
            return;
        }

        switch (t) {
            case "1" -> {
                if (hasEmeraldCount(player, session.bet())) {
                    if (!player.isCreative()) {
                        consumeEmerald(player, session.bet());
                    }
                    SESSIONS.put(player.getUUID(), new Session(elina.getUUID(), GameType.GUESS, session.bet(),
                            1 + elina.getRandom().nextInt(100), 0, 0, 0, 0, 0, false, false, 0, 0, 0, true, new int[0], new int[0]));
                    player.sendSystemMessage(Component.literal("艾莉娜：猜猜这是什么数（1-100）？每次猜测都要消耗 "
                            + session.bet() + " 个绿宝石。"));
                } else {
                    player.sendSystemMessage(Component.literal("艾莉娜：杂鱼杂鱼~绿宝石不够啦，先攒点再来。"));
                }
            }
            case "2" -> startBlackjack(player, elina, session);
            case "3" -> startSpeed(player, elina, session);
            case "4" -> {
                Session toggled = new Session(session.elinaId(), GameType.MENU, nextBet(session.bet()),
                        0, 0, 0, 0, 0, 0, false, false, 0, 0, 0, true, new int[0], new int[0]);
                SESSIONS.put(player.getUUID(), toggled);
                sendMenu(player, toggled.bet());
            }
            default -> sendMenu(player, session.bet());
        }
    }

    /** 开局一局 21 点，押 bet 个绿宝石 */
    private static void startBlackjack(ServerPlayer player, ElinaEntity elina, Session menuSession) {
        int bet = menuSession.bet();
        if (hasEmeraldCount(player, bet)) {
            if (!player.isCreative()) {
                consumeEmerald(player, bet);
            }
        } else {
            player.sendSystemMessage(Component.literal("艾莉娜：杂鱼杂鱼~绿宝石不够啦，连 " + bet + " 个下注都不够。"));
            return;
        }
        int[] pc = new int[2];
        int[] dc = new int[2];
        for (int i = 0; i < 2; i++) {
            pc[i] = drawRank(elina);
            dc[i] = drawRank(elina);
        }
        int[] p = softHard(pc);
        int[] d = softHard(dc);
        int pS = p[0], pH = p[1], dS = d[0], dH = d[1];
        int playerPoint = point(pS, pH);
        // 开局黑杰克直接结算（3 倍下注）
        if (playerPoint == 21) {
            SESSIONS.remove(player.getUUID());
            elina.startGameCooldown();
            player.getInventory().add(new ItemStack(Items.EMERALD, 3 * bet));
            player.sendSystemMessage(Component.literal("艾莉娜：黑杰克！开局 21 点，奖励你 " + (3 * bet) + " 个绿宝石！"));
            gameEndedNotify(player, elina);
            return;
        }
        SESSIONS.put(player.getUUID(), new Session(elina.getUUID(), GameType.BLACKJACK, bet,
                0, 0, pS, pH, dS, dH, false, false, 0, 0, 0, true, pc, dc));
        player.sendSystemMessage(Component.literal("你摸到：" + describeCards(pc)
                + "，当前点数 " + playerPoint + "。艾莉娜有一手牌。输入「要牌」或「停牌」。"));
    }

    private static void handleBlackjack(ServerPlayer player, Session session, String t) {
        ElinaEntity elina = findElina(player, session);
        if (elina == null) {
            SESSIONS.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("艾莉娜：佑斗好像离开了，下次再玩吧。"));
            return;
        }

        if (session.stopped()) {
            player.sendSystemMessage(Component.literal("这局已经结束，输入「退出」或重新右键艾莉娜。"));
            return;
        }

        if (t.equals("要牌") || t.equals("hit") || t.equals("1")) {
            int[] pc = appendCard(session.playerCards(), drawRank(elina));
            int[] p = softHard(pc);
            int pp = point(p[0], p[1]);
            if (pp > 21) {
                SESSIONS.remove(player.getUUID());
                elina.startGameCooldown();
                player.sendSystemMessage(Component.literal("爆了，你的牌 " + describeCards(pc)
                        + " 点数 " + pp + "。艾莉娜赢下这局。"));
                playLoseSound(player, elina);
                gameEndedNotify(player, elina);
            } else {
                int dS = session.dealerSoft(), dH = session.dealerHard();
                SESSIONS.put(player.getUUID(), new Session(session.elinaId(), GameType.BLACKJACK, session.bet(),
                        0, 0, p[0], p[1], dS, dH, false, false, 0, 0, 0, true, pc, session.dealerCards()));
                player.sendSystemMessage(Component.literal("你摸了一张：" + describeCards(pc)
                        + "，当前点数 " + pp + "。继续「要牌」或「停牌」。"));
            }
            return;
        }

        if (t.equals("停牌") || t.equals("stand") || t.equals("2")) {
            // 对手补到 17
            int[] dc = session.dealerCards();
            while (true) {
                int[] d0 = softHard(dc);
                if (point(d0[0], d0[1]) >= 17) {
                    break;
                }
                dc = appendCard(dc, drawRank(elina));
            }
            int[] d = softHard(dc);
            int dS = d[0], dH = d[1];
            int[] p = softHard(session.playerCards());
            int pp = point(p[0], p[1]);
            int dp = point(dS, dH);
            int bet = session.bet();
            player.sendSystemMessage(Component.literal("你的牌 " + describeCards(session.playerCards()) + "（" + pp + "）"
                    + "，艾莉娜的牌 " + describeCards(dc) + "（" + dp + "）。"));
            SESSIONS.remove(player.getUUID());
            elina.startGameCooldown();
            if (dp > 21) {
                player.getInventory().add(new ItemStack(Items.EMERALD, 2 * bet));
                player.sendSystemMessage(Component.literal("艾莉娜爆了，你赢了！奖励 " + (2 * bet) + " 个绿宝石。"));
            } else if (pp > dp) {
                player.getInventory().add(new ItemStack(Items.EMERALD, 2 * bet));
                player.sendSystemMessage(Component.literal("艾莉娜：你更接近 21，赢下这局，奖励 " + (2 * bet) + " 个绿宝石。"));
            } else if (pp == dp) {
                player.getInventory().add(new ItemStack(Items.EMERALD, bet));
                player.sendSystemMessage(Component.literal("平局，退你 " + bet + " 个绿宝石。"));
            } else {
                player.sendSystemMessage(Component.literal("艾莉娜：杂鱼杂鱼~我赢啦，运气不错。"));
                playLoseSound(player, elina);
            }
            gameEndedNotify(player, elina);
            return;
        }

        player.sendSystemMessage(Component.literal("输入「要牌」或「停牌」。"));
    }

    private static void handleGuess(ServerPlayer player, Session session, String rawText) {
        ElinaEntity elina = findElina(player, session);
        if (elina == null) {
            SESSIONS.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("艾莉娜：那家伙好像离开了，这局作废。"));
            return;
        }

        final int guess;
        try {
            guess = Integer.parseInt(rawText.trim());
        } catch (NumberFormatException ignored) {
            player.sendSystemMessage(Component.literal("艾莉娜：请输入 1-100 的整数，这次不消耗绿宝石。"));
            return;
        }
        if (guess < 1 || guess > 100) {
            player.sendSystemMessage(Component.literal("艾莉娜：杂鱼佑斗~数字要在 1-100 之间，这次不消耗绿宝石。"));
            return;
        }
        if (!consumeEmeraldNonCreative(player, session.bet())) {
            player.sendSystemMessage(Component.literal("艾莉娜：杂鱼杂鱼!你的绿宝石不够啦，这局先暂停。"));
            SESSIONS.remove(player.getUUID());
            elina.startGameCooldown();
            return;
        }

        // 把玩家本次的猜测回显给自己，保留在聊天历史里（不对外广播）
        player.sendSystemMessage(Component.literal("你说：猜 " + guess));

        if (guess < session.answer()) {
            SESSIONS.put(player.getUUID(), new Session(session.elinaId(), GameType.GUESS, session.bet(),
                    session.answer(), session.attempts() + 1, 0, 0, 0, 0, false, false, 0, 0, 0, true, new int[0], new int[0]));
            player.sendSystemMessage(Component.literal("艾莉娜：杂鱼杂鱼~比这个数大，再猜一次！"));
        } else if (guess > session.answer()) {
            SESSIONS.put(player.getUUID(), new Session(session.elinaId(), GameType.GUESS, session.bet(),
                    session.answer(), session.attempts() + 1, 0, 0, 0, 0, false, false, 0, 0, 0, true, new int[0], new int[0]));
            player.sendSystemMessage(Component.literal("艾莉娜：杂鱼杂鱼~比这个数小，再猜一次！"));
        } else {
            int reward = 5 * session.bet();
            SESSIONS.remove(player.getUUID());
            elina.startGameCooldown();
            player.getInventory().add(new ItemStack(Items.EMERALD, reward));
            player.sendSystemMessage(Component.literal("艾莉娜：恭喜你猜对啦！奖励你 " + reward + " 个绿宝石。"));
            ServerLevel level = player.serverLevel();
            level.playSound(null, elina.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.15F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, elina.getX(), elina.getY() + 1.1D, elina.getZ(), 24, 0.7D, 0.9D, 0.7D, 0.08D);
            level.sendParticles(ParticleTypes.GLOW, elina.getX(), elina.getY() + 1.0D, elina.getZ(), 12, 0.5D, 0.7D, 0.5D, 0.04D);
            gameEndedNotify(player, elina);
        }
    }

    /** 开局一局跑得快：押 bet 个绿宝石，每人发 8 张，玩家先手 */
    private static void startSpeed(ServerPlayer player, ElinaEntity elina, Session menuSession) {
        int bet = menuSession.bet();
        if (!hasEmeraldCount(player, bet)) {
            player.sendSystemMessage(Component.literal("艾莉娜：杂鱼~连 " + bet + " 个绿宝石下注都不够。"));
            return;
        }
        if (!player.isCreative()) {
            consumeEmerald(player, bet);
        }
        // 标记本局进行中（防止重复开局），具体牌局交给 SpeedGameplay
        SESSIONS.put(player.getUUID(), new Session(elina.getUUID(), GameType.SPEED, bet,
                0, 0, 0, 0, 0, 0, false, false, 0, 0, 0, true, new int[0], new int[0]));
        SpeedGameplay.begin(player, elina, bet);
    }

    /** 跑得快结算收尾：移除会话并进入 60 秒冷却 */
    static void speedEnded(ServerPlayer player, ElinaEntity elina) {
        SESSIONS.remove(player.getUUID());
        if (elina != null) {
            elina.startGameCooldown();
        }
    }

    /** 玩家输掉小游戏时，播放艾莉娜的专属嘲笑音效 */
    static void playLoseSound(ServerPlayer player, ElinaEntity elina) {
        if (elina == null || !elina.isAlive()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, elina.blockPosition(), ElinaSounds.ELINA_LAUGH.get(),
                SoundSource.PLAYERS, 1.0F, 1.15F);
    }

    private static void handleSpeed(ServerPlayer player, Session session, String t) {
        // 牌局逻辑在 SpeedGameplay 中
        SpeedGameplay.handleChat(player, t);
    }

    private static void gameEndedNotify(ServerPlayer player, ElinaEntity elina) {
        player.sendSystemMessage(Component.literal("艾莉娜：想再玩一局的话，右键我进入菜单（60秒后才能开始）。"));
    }

    public static void clearForEntity(UUID elinaId) {
        SESSIONS.entrySet().removeIf(entry -> entry.getValue().elinaId().equals(elinaId));
    }

    public static void clearForPlayer(UUID playerId) {
        SESSIONS.remove(playerId);
    }

    public static void retaliate(ServerLevel level, ElinaEntity elina, Entity attacker) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(attacker.getX(), attacker.getY(), attacker.getZ());
            if (attacker instanceof ServerPlayer serverPlayer) {
                bolt.setCause(serverPlayer);
            }
            level.addFreshEntity(bolt);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, attacker.getX(), attacker.getY() + 1.0D, attacker.getZ(), 32, 0.8D, 1.0D, 0.8D, 0.15D);
            level.playSound(null, attacker.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8F, 1.1F);
        }
    }

    /** 抽一张牌的牌面（1=A，2-10，11=J，12=Q，13=K），不改变软/硬点 */
    private static int drawRank(ElinaEntity elina) {
        return elina.getRandom().nextInt(13) + 1;
    }

    /** 追加一张牌到现有手牌数组 */
    private static int[] appendCard(int[] cards, int rank) {
        int[] out = new int[cards.length + 1];
        System.arraycopy(cards, 0, out, 0, cards.length);
        out[cards.length] = rank;
        return out;
    }

    /** 由手牌牌面重算 {soft, hard}：A 记 11 / 1，J/Q/K 记 10 */
    private static int[] softHard(int[] cards) {
        int soft = 0, hard = 0;
        for (int v : cards) {
            if (v == 1) {
                soft += 11;
                hard += 1;
            } else if (v <= 9) {
                soft += v;
                hard += v;
            } else {
                soft += 10;
                hard += 10;
            }
        }
        return new int[]{soft, hard};
    }

    /** 牌面单张显示名 */
    private static String cardName(int v) {
        return switch (v) {
            case 1 -> "A";
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            default -> String.valueOf(v);
        };
    }

    /** 手牌显示为用空格分隔的牌面 */
    private static String describeCards(int[] cards) {
        StringBuilder sb = new StringBuilder();
        for (int v : cards) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(cardName(v));
        }
        return sb.toString();
    }

    /**
     * 取当前最优点数。
     * softHard 里每张 A 都记 soft+=11、hard+=1，故 (soft-hard)/10 恰为手里 A 的数量。
     * 升级到 11 的 A 张数受 21 上限约束：只把尽量多的 A 从 1 升到 11，但不爆牌。
     */
    private static int point(int soft, int hard) {
        int aces = (soft - hard) / 10;
        int upgrades = Math.min(aces, Math.max(0, (21 - hard) / 10));
        return hard + 10 * upgrades;
    }

    private static boolean hasEmeraldCount(ServerPlayer player, int count) {
        if (player.isCreative()) {
            return true;
        }
        int total = player.getInventory().items.stream()
                .filter(stack -> stack.is(Items.EMERALD))
                .mapToInt(ItemStack::getCount)
                .sum();
        return total >= count;
    }

    private static boolean consumeEmeraldNonCreative(ServerPlayer player, int count) {
        if (player.isCreative()) {
            return true;
        }
        return consumeEmerald(player, count);
    }

    /** 从背包消耗 count 个绿宝石，不足则返回 false 且不扣 */
    private static boolean consumeEmerald(ServerPlayer player, int count) {
        if (!hasEmeraldCount(player, count)) {
            return false;
        }
        int remaining = count;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining <= 0) {
                break;
            }
            if (stack.is(Items.EMERALD) && !stack.isEmpty()) {
                int take = Math.min(stack.getCount(), remaining);
                stack.shrink(take);
                remaining -= take;
            }
        }
        if (remaining <= 0) {
            player.getInventory().setChanged();
            return true;
        }
        return false;
    }

    private static ElinaEntity findElina(ServerPlayer player, Session session) {
        for (ServerLevel level : player.server.getAllLevels()) {
            Entity entity = level.getEntity(session.elinaId());
            if (entity instanceof ElinaEntity elina && elina.isAlive()) {
                return elina;
            }
        }
        return null;
    }
}
