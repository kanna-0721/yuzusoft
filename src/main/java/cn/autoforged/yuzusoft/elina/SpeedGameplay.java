package cn.autoforged.yuzusoft.elina;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 1 对 1 斗地主牌型（一套 54 张，每人发 17 张）：
 * 单张 / 对子 / 三张 / 三带一 / 三带二 / 单顺 / 连对 / 飞机(不带/带单/带对) /
 * 四带二(两单/两对) / 炸单 / 王炸。谁先出完谁赢，玩家押注，赢家得 2×bet。
 */
final class SpeedGameplay {
    // 牌型 type：越小越弱；ROCKET 最大
    private static final int T_SINGLE = 1, T_PAIR = 2, T_TRIPLE = 3, T_TRIPLE1 = 4, T_TRIPLE2 = 5;
    private static final int T_RUN = 6, T_PAIR_RUN = 7, T_FOUR2 = 8;
    private static final int T_PLANE = 9, T_PLANE1 = 10, T_PLANE2 = 11;
    private static final int T_BOMB = 12, T_ROCKET = 13;

    private static final int HAND = 17;

    /** 一手牌的组合概要：type / rank(主 rank) / len(含长度) */
    private record Comb(int type, int rank, int len) {
    }

    private static final class State {
        UUID elinaId;
        int bet;
        List<Integer> pHand, eHand;
        // 台面一手：0 表示空场（自由出）
        int tableType, tableRank, tableLen;
        boolean playerTurn;
        // 桌上是对方自由出的首手（用于描述）
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private SpeedGameplay() {
    }

    /* ============================================================
     * 开局 & 聊天
     * ============================================================ */

    static void begin(ServerPlayer player, ElinaEntity elina, int bet) {
        List<Integer> deck = new ArrayList<>();
        // 点数 3..2（A=14, 2=15 为最大阶 13 个值）各 4 张 + 小王/大王
        for (int v = 3; v <= 15; v++) {
            for (int i = 0; i < 4; i++) {
                deck.add(v);
            }
        }
        deck.add(16); // 小王
        deck.add(17); // 大王
        Collections.shuffle(deck, new java.util.Random(elina.getRandom().nextLong()));

        List<Integer> pH = new ArrayList<>(deck.subList(0, HAND));
        List<Integer> eH = new ArrayList<>(deck.subList(HAND, HAND * 2));
        Collections.sort(pH);
        Collections.sort(eH);

        State s = new State();
        s.elinaId = elina.getUUID();
        s.bet = bet;
        s.pHand = pH;
        s.eHand = eH;
        s.tableType = 0;
        s.playerTurn = true;
        STATES.put(player.getUUID(), s);

        player.sendSystemMessage(Component.literal("斗地主牌型开始！你先出。你的手牌：" + hand(pH)));
        player.sendSystemMessage(Component.literal("每张用空格分隔。单 8 / 对 8 8 / 三 8 8 8 / 三带 8 8 8 5 / 顺 3 4 5 6 7（5张起）"
                + " / 炸 8 8 8 8 / 王炸 小王 大王。或「过」。王直接输 小王/大王。"));
    }

    static void handleChat(ServerPlayer player, String raw) {
        State s = STATES.get(player.getUUID());
        if (s == null) {
            return;
        }
        if (!s.playerTurn) {
            player.sendSystemMessage(Component.literal("该艾莉娜出牌了，稍候。"));
            return;
        }
        ElinaEntity elina = findElina(player, s);
        if (elina == null || !elina.isAlive()) {
            STATES.remove(player.getUUID());
            ElinaGameplay.speedEnded(player, null);
            player.sendSystemMessage(Component.literal("艾莉娜：那家伙不见了，这局算你平局退注。"));
            giveBack(player, s.bet);
            return;
        }
        String t = raw.trim();
        if (t.equals("过") || t.equals("pass")) {
            playerPass(player, elina, s);
            return;
        }
        List<Integer> cards = parse(t);
        if (cards == null) {
            player.sendSystemMessage(Component.literal("输入看不懂，例：8 / 8 8 / 3 4 5 6 7。"));
            return;
        }
        Comb comb = classify(cards);
        if (comb == null) {
            player.sendSystemMessage(Component.literal("不是合法牌型（单/对/三带/顺/连对/飞机/四带二/炸/王炸）。"));
            return;
        }
        // 必须全在手
        List<Integer> hand = new ArrayList<>(s.pHand);
        for (int c : cards) {
            if (!hand.remove(Integer.valueOf(c))) {
                player.sendSystemMessage(Component.literal("你手里没有这张牌：" + name(c) + "。"));
                return;
            }
        }
        // 空场自由出，或必须压过台面
        if (s.tableType != 0 && !canBeat(comb, s.tableType, s.tableRank, s.tableLen)) {
            player.sendSystemMessage(Component.literal("出「" + describe(s.tableType, s.tableRank, s.tableLen)
                    + "」才能压过艾莉娜，否则输「过」。"));
            return;
        }
        s.pHand.clear();
        s.pHand.addAll(hand);
        player.sendSystemMessage(Component.literal("你出了「" + playDescribe(comb, cards) + "」。"));
        if (s.pHand.isEmpty()) {
            gameOver(player, elina, s, true);
            return;
        }
        player.sendSystemMessage(Component.literal("剩 " + hand(s.pHand)));
        // 记录玩家这一手为台面，轮到艾莉娜
        s.tableType = comb.type;
        s.tableRank = comb.rank;
        s.tableLen = comb.len;
        STATES.put(player.getUUID(), s);

        List<Integer> ai = aiPick(s.eHand, s.tableType, s.tableRank, s.tableLen, s.pHand.size());
        if (ai == null) {
            // 艾莉娜过：清场，玩家自由出
            s.tableType = 0;
            STATES.put(player.getUUID(), s);
            player.sendSystemMessage(Component.literal("艾莉娜：「过」。又到你自由出：" + hand(s.pHand)));
            return;
        }
        // 艾莉娜管住
        s.eHand = removeCards(s.eHand, ai);
        Comb acomb = classify(ai);
        player.sendSystemMessage(Component.literal("艾莉娜出了「" + playDescribe(acomb, ai) + "」。"));
        if (s.eHand.isEmpty()) {
            gameOver(player, elina, s, false);
            return;
        }
        s.tableType = acomb.type;
        s.tableRank = acomb.rank;
        s.tableLen = acomb.len;
        s.playerTurn = true;
        STATES.put(player.getUUID(), s);
        player.sendSystemMessage(Component.literal("剩 " + s.eHand.size() + " 张。轮到你：" + hand(s.pHand)));
    }

    private static void playerPass(ServerPlayer player, ElinaEntity elina, State s) {
        // 玩家过：艾莉娜自由出
        List<Integer> ai = aiPick(s.eHand, 0, 0, 0, s.pHand.size());
        if (ai == null) {
            // 艾莉娜无牌可自由出（理论不会，至少能单）
            s.tableType = 0;
            s.playerTurn = true;
            STATES.put(player.getUUID(), s);
            player.sendSystemMessage(Component.literal("艾莉娜好像也没牌可出了？轮到你：" + hand(s.pHand)));
            return;
        }
        s.eHand = removeCards(s.eHand, ai);
        Comb acomb = classify(ai);
        player.sendSystemMessage(Component.literal("艾莉娜出了「" + playDescribe(acomb, ai) + "」。"));
        if (s.eHand.isEmpty()) {
            gameOver(player, elina, s, false);
            return;
        }
        s.tableType = acomb.type;
        s.tableRank = acomb.rank;
        s.tableLen = acomb.len;
        s.playerTurn = true;
        STATES.put(player.getUUID(), s);
        player.sendSystemMessage(Component.literal("剩 " + s.eHand.size() + " 张。轮到你：" + hand(s.pHand)));
    }

    private static void gameOver(ServerPlayer player, ElinaEntity elina, State s, boolean playerWon) {
        STATES.remove(player.getUUID());
        if (playerWon) {
            give(player, s.bet * 2);
            player.sendSystemMessage(Component.literal("艾莉娜：你出完了，赢！得 " + (s.bet * 2) + " 个绿宝石。"));
            player.sendSystemMessage(Component.literal("艾莉娜的剩余牌：" + hand(s.eHand)));
        } else {
            player.sendSystemMessage(Component.literal("艾莉娜：我先出完了，嘿嘿。"));
            ElinaGameplay.playLoseSound(player, elina);
        }
        ElinaGameplay.speedEnded(player, elina);
    }

    private static void give(ServerPlayer player, int emeralds) {
        player.getInventory().add(new ItemStack(Items.EMERALD, emeralds));
    }

    private static void giveBack(ServerPlayer player, int emeralds) {
        player.getInventory().add(new ItemStack(Items.EMERALD, emeralds));
    }

    /* ============================================================
     * 牌型判定 classify / 大小 canBeat
     * ============================================================ */

    /** 判定一手牌的牌型；不合法返回 null */
    static Comb classify(List<Integer> cards) {
        int n = cards.size();
        List<Integer> s = new ArrayList<>(cards);
        Collections.sort(s);
        int[] f = new int[18]; // 值 3..17 计数
        for (int v : s) {
            f[v]++;
        }
        // 王炸
        if (n == 2 && contains(s, 16) && contains(s, 17)) {
            return new Comb(T_ROCKET, 17, 2);
        }
        // 单 / 对 / 三裸
        if (n == 1) {
            return new Comb(T_SINGLE, s.get(0), 1);
        }
        if (n == 2 && s.get(0).equals(s.get(1))) {
            return new Comb(T_PAIR, s.get(0), 2);
        }
        if (n == 3 && s.get(0).equals(s.get(2))) {
            return new Comb(T_TRIPLE, s.get(0), 3);
        }
        // 炸（4 张）
        Integer bomb = oneFour(f);
        if (bomb != null && n == 4) {
            return new Comb(T_BOMB, bomb, 4);
        }
        // 三带一 / 三带二
        Integer trio = oneThree(f);
        if (trio != null) {
            if (n == 4) {
                return new Comb(T_TRIPLE1, trio, 4);
            }
            if (n == 5 && hasPair(f, -1, trio)) {
                return new Comb(T_TRIPLE2, trio, 5);
            }
        }
        if (bomb != null && (n == 6 || n == 8)) {
            // 四带二：6=两单 或 两对；8=两对（不含王当对）
            if (n == 6 && usableFourTwoSingles(f, bomb)) {
                return new Comb(T_FOUR2, bomb, 6);
            }
            if (n == 8 && usableFourTwoPairs(f, bomb)) {
                return new Comb(T_FOUR2, bomb, 8);
            }
        }
        // 单顺（≥5，3..A，不含 2 王）
        if (n >= 5 && isRun(f, 3, 14, n)) {
            return new Comb(T_RUN, s.get(0), n);
        }
        // 连对（≥3 对，3..A）
        if (n >= 6 && n % 2 == 0 && isPairs(f, 3, 14, n / 2)) {
            return new Comb(T_PAIR_RUN, s.get(0), n / 2);
        }
        // 飞机：≥2 连续三张机身，带 0/机身数单 / 机身数对
        List<List<Integer>> bodies = planeBodies(f);
        for (List<Integer> body : bodies) {
            int cnt = body.size();
            int min = body.get(0);
            int extra = n - 3 * cnt;
            if (extra == 0) {
                return new Comb(T_PLANE, min, cnt);
            }
            if (extra == cnt && hasSingles(f, cnt, body)) {
                return new Comb(T_PLANE1, min, cnt);
            }
            if (extra == 2 * cnt && hasPairs(f, cnt, body)) {
                return new Comb(T_PLANE2, min, cnt);
            }
        }
        return null;
    }

    private static boolean contains(List<Integer> s, int v) {
        for (int x : s) {
            if (x == v) {
                return true;
            }
        }
        return false;
    }

    private static Integer oneFour(int[] f) {
        for (int v = 3; v <= 17; v++) {
            if (f[v] == 4) {
                return v;
            }
        }
        return null;
    }

    private static Integer oneThree(int[] f) {
        for (int v = 3; v <= 15; v++) {
            if (f[v] == 3) {
                return v;
            }
        }
        return null;
    }

    private static boolean hasPair(int[] f, int except, int must) {
        int pairs = 0;
        for (int v = 3; v <= 17; v++) {
            if (v == except || v == must) {
                continue;
            }
            if (f[v] == 2) {
                pairs++;
            }
        }
        return pairs >= 1;
    }

    private static boolean usableFourTwoSingles(int[] f, int bomb) {
        int singles = 0;
        for (int v = 3; v <= 17; v++) {
            if (v == bomb) {
                continue;
            }
            singles += f[v];
        }
        return singles == 2;
    }

    private static boolean usableFourTwoPairs(int[] f, int bomb) {
        int pairs = 0;
        for (int v = 3; v <= 17; v++) {
            if (v == bomb) {
                continue;
            }
            if (f[v] == 2) {
                pairs++;
            } else if (f[v] == 4) {
                pairs += 2;
            } else if (f[v] == 1) {
                return false;
            } else if (f[v] == 3) {
                return false;
            }
        }
        return pairs == 2;
    }

    private static boolean isRun(int[] f, int lo, int hi, int len) {
        // 连续 len 张，值范围 lo..len
        for (int start = lo; start + len - 1 <= hi; start++) {
            boolean ok = true;
            for (int i = 0; i < len; i++) {
                if (f[start + i] < 1) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPairs(int[] f, int lo, int hi, int len) {
        for (int start = lo; start + len - 1 <= hi; start++) {
            boolean ok = true;
            for (int i = 0; i < len; i++) {
                if (f[start + i] < 2) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                return true;
            }
        }
        return false;
    }

    /** 找出所有连续的"三张段"（值范围 3..14），返回每组（从小到大）。 */
    private static List<List<Integer>> planeBodies(int[] f) {
        List<List<Integer>> out = new ArrayList<>();
        int i = 3;
        while (i <= 14) {
            if (f[i] >= 3) {
                int j = i;
                while (j + 1 <= 14 && f[j + 1] >= 3) {
                    j++;
                }
                if (j - i + 1 >= 2) {
                    List<Integer> seg = new ArrayList<>();
                    for (int k = i; k <= j; k++) {
                        seg.add(k);
                    }
                    out.add(seg);
                }
                i = j + 1;
            } else {
                i++;
            }
        }
        return out;
    }

    private static boolean hasSingles(int[] f, int cnt, List<Integer> body) {
        List<Integer> rest = new ArrayList<>();
        for (int v = 3; v <= 17; v++) {
            if (body.contains(v)) {
                continue;
            }
            int need = 1;
            if (f[v] >= need) {
                rest.add(v);
            }
            if (rest.size() >= cnt) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasPairs(int[] f, int cnt, List<Integer> body) {
        List<Integer> rest = new ArrayList<>();
        for (int v = 3; v <= 17; v++) {
            if (body.contains(v)) {
                continue;
            }
            int have = 0;
            if (f[v] >= 2) {
                have = 2;
            } else if (f[v] == 4) {
                have = 4;
            }
            while (have >= 2) {
                rest.add(v);
                have -= 2;
            }
            if (rest.size() >= cnt) {
                return true;
            }
        }
        return false;
    }

    /** 新牌是否压过旧牌。 */
    private static boolean canBeat(Comb neo, int oType, int oRank, int oLen) {
        if (oType == T_ROCKET) {
            return false; // 王炸无更大
        }
        if (neo.type == T_ROCKET) {
            return true;
        }
        if (neo.type == T_BOMB) {
            return oType == T_BOMB ? neo.rank > oRank : true;
        }
        if (oType == T_BOMB) {
            return false; // 普通牌压不过炸
        }
        // 同类型内比较，rank 更大；顺系还需长度相同
        if (neo.type != oType) {
            return false;
        }
        if (isLengthType(neo.type) && neo.len != oLen) {
            return false;
        }
        return neo.rank > oRank;
    }

    private static boolean isLengthType(int type) {
        return type == T_RUN || type == T_PAIR_RUN || type == T_PLANE || type == T_PLANE1 || type == T_PLANE2;
    }

    /* ============================================================
     * AI 选牌
     * ============================================================ */

    /** 由台面构造一手可打出的牌；空场(type0)=自由出。返回 null 表示过。oppCount=玩家剩余牌数。 */
    private static List<Integer> aiPick(List<Integer> hand, int beatType, int beatRank, int beatLen, int oppCount) {
        if (beatType == 0) {
            return aiLead(hand, oppCount);
        }
        List<Integer> s = new ArrayList<>(hand);
        Collections.sort(s);
        // 炸弹/王炸兜底（但单/对/三/顺接不上的时候才用）
        List<Integer> res = constructFor(s, beatType, beatRank, beatLen);
        if (res != null) {
            return res;
        }
        // 用炸弹压
        int bomb = bombValue(s);
        if (bomb > 0) {
            List<Integer> b = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                b.add(bomb);
            }
            return b;
        }
        return null;
    }

    /**
     * 自由出牌策略：
     * 优先级（不拆已有长牌型）：
     *  1) 连对 / 单顺 / 飞机 整体甩出（避免拆散）；
     *  2) 三带一（用一手选出的三张+最小杂牌）；
     *  3) 裸三（破对局面尽量先走）；
     *  4) 对子；
     *  5) 单张 —— 若玩家只剩 1 张，绝不先出小单（防被 2/王/顺接跑），出最小单前先压一手大牌。
     */
    private static List<Integer> aiLead(List<Integer> hand, int oppCount) {
        List<Integer> s = new ArrayList<>(hand);
        Collections.sort(s);
        int[] f = freq(s);

        // 1) 连对/顺子整体甩出：优先长度最长的
        List<Integer> block = longestSequence(s, 5);      // 五张连张顺子
        if (block != null) {
            return block;
        }
        block = longestPairRun(s, 3);                     // 三连对及以上
        if (block != null) {
            return block;
        }
        block = longestPlane(s, 2);                       // 至少两连的三张飞机
        if (block != null) {
            return block;
        }

        int bomb = bombValue(s);

        // 玩家只剩 1 张且正轮到自己自由出：优先甩大牌抢先手，
        // 绝不出小单送人被 2/王/大牌接走获胜。
        if (oppCount <= 1) {
            List<Integer> cover = coverLead(s, bomb);
            if (cover != null) {
                return cover;
            }
            return largestSingle(s);
        }

        // 3) 三带一：裸三 + 最小杂牌（不拆炸）
        List<Integer> trio = highestTrio(s, bomb);
        if (trio != null) {
            int kick = smallestValueKick(s, trio);
            if (kick >= 0) {
                List<Integer> out = new ArrayList<>(trio);
                out.add(kick);
                return out;
            }
        }

        // 4) 裸三
        if (trio != null) {
            return trio;
        }

        // 5) 对子
        for (int v = 15; v >= 3; v--) {
            if (f[v] >= 2 && v != bomb) {
                return new ArrayList<>(List.of(v, v));
            }
        }

        // 6) 单张（正常局面出最小单，避免先丢大牌）
        for (int v = 3; v <= 17; v++) {
            if (f[v] >= 1) {
                return new ArrayList<>(List.of(v));
            }
        }
        return new ArrayList<>(List.of(s.get(0)));
    }

    /** 最长连续单张顺子段（长度>=minLen），整体返回这些牌；无则 null。 */
    private static List<Integer> longestSequence(List<Integer> s, int minLen) {
        int[] f = freq(s);
        int bestStart = -1, bestLen = 0;
        for (int start = 3; start <= 14; start++) {
            int len = 0;
            while (start + len <= 14 && f[start + len] >= 1) {
                len++;
            }
            if (len >= minLen && len > bestLen) {
                bestLen = len;
                bestStart = start;
            }
            start += len; // 跳到段末；循环自增再加 1
        }
        if (bestStart < 0) {
            return null;
        }
        List<Integer> out = new ArrayList<>();
        for (int v = bestStart; v < bestStart + bestLen; v++) {
            out.add(v);
        }
        return out;
    }

    /** 最长连续三张段（长度>=3 对），整体返回（每个点数两张）；无则 null。 */
    private static List<Integer> longestPairRun(List<Integer> s, int minPairs) {
        int[] f = freq(s);
        int bestStart = -1, bestLen = 0;
        for (int start = 3; start <= 14; start++) {
            int len = 0;
            while (start + len <= 14 && f[start + len] >= 2) {
                len++;
            }
            if (len >= minPairs && len > bestLen) {
                bestLen = len;
                bestStart = start;
            }
            start += len;
        }
        if (bestStart < 0) {
            return null;
        }
        List<Integer> out = new ArrayList<>();
        for (int v = bestStart; v < bestStart + bestLen; v++) {
            out.add(v);
            out.add(v);
        }
        return out;
    }

    /** 最长连续三张飞机（长度>=minLen 个三张，共 3*len 张）整体返回；无则 null。 */
    private static List<Integer> longestPlane(List<Integer> s, int minLen) {
        int[] f = freq(s);
        int bestStart = -1, bestLen = 0;
        for (int start = 3; start <= 14; start++) {
            int len = 0;
            while (start + len <= 14 && f[start + len] >= 3) {
                len++;
            }
            if (len >= minLen && len > bestLen) {
                bestLen = len;
                bestStart = start;
            }
            start += len;
        }
        if (bestStart < 0) {
            return null;
        }
        List<Integer> out = new ArrayList<>();
        for (int v = bestStart; v < bestStart + bestLen; v++) {
            out.add(v);
            out.add(v);
            out.add(v);
        }
        return out;
    }

    /** 手中最高的裸三（非炸），返回 3 张；无则 null。 */
    private static List<Integer> highestTrio(List<Integer> s, int bomb) {
        int[] f = freq(s);
        for (int v = 15; v >= 3; v--) {
            if (f[v] >= 3 && v != bomb) {
                return new ArrayList<>(List.of(v, v, v));
            }
        }
        return null;
    }

    /** 比一手中的最小值（非已选三张），用于三带一；无可用返回 -1。 */
    private static int smallestValueKick(List<Integer> s, List<Integer> trio) {
        int[] f = freq(s);
        for (int v = 3; v <= 17; v++) {
            if (trio.contains(v)) {
                continue;
            }
            if (f[v] >= 1) {
                return v;
            }
        }
        return -1;
    }

    /** 玩家只剩 1 张时，出一手尽量大的牌抢回主动（优先大单 2/王，其次大对子）；无则 null。 */
    private static List<Integer> coverLead(List<Integer> s, int bomb) {
        int[] f = freq(s);
        // 优先大单：2 / 大王 / 小王（不拆炸）
        if (f[15] >= 1 && bomb != 15) {
            return new ArrayList<>(List.of(15));
        }
        if (f[17] >= 1) {
            return new ArrayList<>(List.of(17));
        }
        if (f[16] >= 1) {
            return new ArrayList<>(List.of(16));
        }
        // 其次大对
        for (int v = 15; v >= 3; v--) {
            if (f[v] >= 2 && v != bomb) {
                return new ArrayList<>(List.of(v, v));
            }
        }
        return null;
    }

    /** 返回手中最大的一张单牌（做最后兜底抢先手），至少一张。 */
    private static List<Integer> largestSingle(List<Integer> s) {
        int[] f = freq(s);
        for (int v = 17; v >= 3; v--) {
            if (f[v] >= 1) {
                return new ArrayList<>(List.of(v));
            }
        }
        return new ArrayList<>(List.of(s.get(0)));
    }

    private static int[] freq(List<Integer> s) {
        int[] f = new int[18];
        for (int v : s) {
            f[v]++;
        }
        return f;
    }

    private static int bombValue(List<Integer> s) {
        int[] f = freq(s);
        for (int v = 3; v <= 17; v++) {
            if (f[v] == 4) {
                return v;
            }
        }
        return -1;
    }

    /** 按台面类型，从最小构造能压的一手；构造不出返回 null。 */
    private static List<Integer> constructFor(List<Integer> s, int type, int oRank, int oLen) {
        switch (type) {
            case T_SINGLE:
                return smallestValue(s, oRank + 1);
            case T_PAIR: {
                int v = smallestValuePow(s, oRank + 1, 2);
                return v < 0 ? null : new ArrayList<>(List.of(v, v));
            }
            case T_TRIPLE: {
                int v = smallestValuePow(s, oRank + 1, 3);
                return v < 0 ? null : new ArrayList<>(List.of(v, v, v));
            }
            case T_TRIPLE1: {
                int trio = smallestValuePow(s, oRank + 1, 3);
                if (trio < 0) {
                    return null;
                }
                List<Integer> out = takeThree(s, trio);
                int kick = smallestValuePowKick(s, trio);
                if (out != null && kick > 0) {
                    out.add(kick);
                    return out;
                }
                return null;
            }
            case T_TRIPLE2: {
                int trio = smallestValuePow(s, oRank + 1, 3);
                List<Integer> out = takeThree(s, trio);
                int pair = smallestPairValue(s, -1, trio);
                if (out != null && pair > 0) {
                    out.add(pair);
                    out.add(pair);
                    return out;
                }
                return null;
            }
            case T_FOUR2: {
                int four = smallestValuePow(s, oRank + 1, 4);
                if (four < 0) {
                    return null;
                }
                List<Integer> out = takeN(s, four, 4);
                // 带最小两个杂牌
                List<Integer> rest = new ArrayList<>(s);
                for (int x : out) {
                    rest.remove(Integer.valueOf(x));
                }
                if (rest.size() < 2) {
                    return null;
                }
                out.add(rest.get(0));
                out.add(rest.get(1));
                return out;
            }
            case T_RUN: {
                List<Integer> run = smallestRun(s, oRank + 1, oLen);
                return run;
            }
            case T_PAIR_RUN: {
                List<Integer> pr = smallestPairRun(s, oRank + 1, oLen);
                return pr;
            }
            case T_PLANE:
            case T_PLANE1:
            case T_PLANE2:
                return smallestPlane(s, type, oRank + 1, oLen);
            default:
                return null;
        }
    }

    private static List<Integer> smallestRun(List<Integer> s, int startMin, int len) {
        int[] f = freq(s);
        for (int start = startMin; start + len - 1 <= 14; start++) {
            boolean ok = true;
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < len; i++) {
                if (f[start + i] < 1) {
                    ok = false;
                    break;
                }
                out.add(start + i);
            }
            if (ok) {
                return out;
            }
        }
        return null;
    }

    private static List<Integer> smallestPairRun(List<Integer> s, int startMin, int len) {
        int[] f = freq(s);
        for (int start = startMin; start + len - 1 <= 14; start++) {
            boolean ok = true;
            for (int i = 0; i < len; i++) {
                if (f[start + i] < 2) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                List<Integer> out = new ArrayList<>();
                for (int i = 0; i < len; i++) {
                    out.add(start + i);
                    out.add(start + i);
                }
                return out;
            }
        }
        return null;
    }

    private static List<Integer> smallestPlane(List<Integer> s, int type, int startMin, int cnt) {
        int[] f = freq(s);
        for (int start = startMin; start + cnt - 1 <= 14; start++) {
            boolean ok = true;
            for (int i = 0; i < cnt; i++) {
                if (f[start + i] < 3) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                List<Integer> body = new ArrayList<>();
                for (int i = 0; i < cnt; i++) {
                    body.add(start + i);
                    body.add(start + i);
                    body.add(start + i);
                }
                List<Integer> rest = removeCards(s, body);
                if (type == T_PLANE) {
                    return body;
                }
                if (type == T_PLANE1 && rest.size() >= cnt) {
                    List<Integer> out = new ArrayList<>(body);
                    out.addAll(rest.subList(0, cnt));
                    return out;
                }
                if (type == T_PLANE2) {
                    List<Integer> pairStr = smallestPairsList(rest, cnt);
                    if (pairStr != null) {
                        List<Integer> out = new ArrayList<>(body);
                        out.addAll(pairStr);
                        return out;
                    }
                }
            }
        }
        return null;
    }

    private static List<Integer> smallestPairsList(List<Integer> rest, int cnt) {
        int[] f = freq(rest);
        List<Integer> out = new ArrayList<>();
        for (int v = 3; v <= 17 && out.size() < cnt * 2; v++) {
            if (f[v] == 1) {
                continue;
            }
            if (f[v] == 3) {
                continue;
            }
            int take = f[v] / 2;
            for (int i = 0; i < take && out.size() < cnt * 2; i++) {
                out.add(v);
                out.add(v);
            }
        }
        return out.size() >= cnt * 2 ? out : null;
    }

    private static List<Integer> smallestValue(List<Integer> s, int minV) {
        int[] f = freq(s);
        for (int v = minV; v <= 17; v++) {
            if (f[v] >= 1) {
                return new ArrayList<>(List.of(v));
            }
        }
        return null;
    }

    private static int smallestValuePow(List<Integer> s, int minV, int pow) {
        int[] f = freq(s);
        for (int v = minV; v <= 17; v++) {
            if (f[v] >= pow) {
                return v;
            }
        }
        return -1;
    }

    private static List<Integer> takeThree(List<Integer> s, int v) {
        List<Integer> out = new ArrayList<>();
        int c = 0;
        for (int x : s) {
            if (x == v && c < 3) {
                out.add(x);
                c++;
            }
        }
        return out.size() == 3 ? out : null;
    }

    private static List<Integer> takeN(List<Integer> s, int v, int n) {
        List<Integer> out = new ArrayList<>();
        int c = 0;
        for (int x : s) {
            if (x == v && c < n) {
                out.add(x);
                c++;
            }
        }
        return out;
    }

    private static int smallestValuePowKick(List<Integer> s, int exclude) {
        int[] f = freq(s);
        for (int v = 3; v <= 17; v++) {
            if (v == exclude) {
                continue;
            }
            if (f[v] >= 1) {
                return v;
            }
        }
        return -1;
    }

    private static int smallestPairValue(List<Integer> s, int ignore, int exclude) {
        int[] f = freq(s);
        for (int v = 3; v <= 17; v++) {
            if (v == exclude) {
                continue;
            }
            if (f[v] >= 2) {
                return v;
            }
        }
        return -1;
    }

    /* ============================================================
     * 输入 / 显示 / 工具
     * ============================================================ */

    private static List<Integer> parse(String t) {
        String[] tokens = t.trim().split("[\\s,，]+");
        List<Integer> out = new ArrayList<>();
        for (String tok : tokens) {
            if (tok.isEmpty()) {
                continue;
            }
            Integer v = token(tok);
            if (v == null) {
                return null;
            }
            out.add(v);
        }
        return out.isEmpty() ? null : out;
    }

    private static Integer token(String tok) {
        if (tok.equals("小王")) {
            return 16;
        }
        if (tok.equals("大王")) {
            return 17;
        }
        if (tok.equalsIgnoreCase("A")) {
            return 14;
        }
        if (tok.length() == 1) {
            char c = Character.toUpperCase(tok.charAt(0));
            if (c == 'J') {
                return 11;
            }
            if (c == 'Q') {
                return 12;
            }
            if (c == 'K') {
                return 13;
            }
            if (c >= '3' && c <= '9') {
                return tok.charAt(0) - '0';
            }
            if (c == '2') {
                return 15;
            }
        }
        if (tok.equals("10")) {
            return 10;
        }
        return null;
    }

    static String name(int v) {
        return switch (v) {
            case 14 -> "A";
            case 15 -> "2";
            case 16 -> "小王";
            case 17 -> "大王";
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            default -> String.valueOf(v);
        };
    }

    private static String hand(List<Integer> hand) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hand.size(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(name(hand.get(i)));
        }
        return sb.toString();
    }

    private static String describe(int type, int rank, int len) {
        return switch (type) {
            case T_SINGLE -> "单张 " + name(rank);
            case T_PAIR -> "对" + name(rank);
            case T_TRIPLE -> "三张 " + name(rank);
            case T_TRIPLE1 -> "三带一 " + name(rank);
            case T_TRIPLE2 -> "三带二 " + name(rank);
            case T_RUN -> "顺子 " + name(rank) + "~" + name(rank + len - 1);
            case T_PAIR_RUN -> "连对 " + name(rank) + "~" + name(rank + len - 1) + " ×" + len;
            case T_PLANE -> "飞机";
            case T_PLANE1 -> "飞机带单";
            case T_PLANE2 -> "飞机带对";
            case T_FOUR2 -> "四带二 " + name(rank);
            case T_BOMB -> "炸 " + name(rank);
            case T_ROCKET -> "王炸";
            default -> "?";
        };
    }

    /** 描述一手实际打出的牌，格式：牌型，后附具体牌面（含三带带的牌）。 */
    private static String playDescribe(Comb c, List<Integer> cards) {
        return describe(c.type, c.rank, c.len) + "（" + hand(cards) + "）";
    }

    private static List<Integer> removeCards(List<Integer> hand, List<Integer> drop) {
        List<Integer> out = new ArrayList<>(hand);
        for (int c : drop) {
            out.remove(Integer.valueOf(c));
        }
        return out;
    }

    private static ElinaEntity findElina(ServerPlayer player, State s) {
        if (player.level() instanceof ServerLevel sl) {
            for (Entity e : sl.getAllEntities()) {
                if (e instanceof ElinaEntity el && el.getUUID().equals(s.elinaId)) {
                    return el;
                }
            }
        }
        return null;
    }
}
