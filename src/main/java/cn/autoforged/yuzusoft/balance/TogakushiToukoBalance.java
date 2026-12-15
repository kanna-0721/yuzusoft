package cn.autoforged.yuzusoft.balance;

/** 户隐憧子（宠物）固定平衡参数。 */
public final class TogakushiToukoBalance {
    /** 未驯服血量。 */
    public static final double HEALTH_WILD = 20.0D;
    /** 驯服后血量上限。 */
    public static final double HEALTH_TAMED = 40.0D;
    public static final double MOVEMENT_SPEED = 0.3D;
    public static final double FOLLOW_RANGE = 24.0D;
    public static final double ATTACK_DAMAGE = 5.0D;

    /** 面包喂食的治疗量（2 颗心）。 */
    public static final float BREAD_HEAL = 4.0F;

    /** 面包短暂驯服的时长：3 分钟。 */
    public static final int SHORT_TAME_TICKS = 3 * 60 * 20;
    /** 短暂驯服结束后进入的失忆状态时长：30 秒。 */
    public static final int MEMORY_LOSS_TICKS = 30 * 20;

    /** 给主人回复饱食度的间隔：10 秒。 */
    public static final int OWNER_FEED_INTERVAL = 10 * 20;
    /** 每次回复的饱食度（2 点 = 1 个鸡腿）。 */
    public static final int OWNER_FEED_AMOUNT = 2;

    /** 主动治疗巡的间隔：15 秒。 */
    public static final int HEAL_MEGURU_INTERVAL = 15 * 20;
    /** 每次给巡回复的血量。 */
    public static final float HEAL_MEGURU_AMOUNT = 2.0F;

    /** 光环半径：饱食度回复、治疗巡、烟熏炉常燃、宁宁/紬避让都用 16 格。 */
    public static final double AURA_RADIUS = 16.0D;

    /** 烟熏炉扫描间隔（tick）；扫描本身按区块遍历，成本很低。 */
    public static final int FURNACE_SCAN_INTERVAL = 20;
    /** 每次为烟熏炉续上的燃烧时间（tick），远大于扫描间隔即可保持常亮。 */
    public static final int FURNACE_LIT_TICKS = 60;

    private TogakushiToukoBalance() {
    }
}
