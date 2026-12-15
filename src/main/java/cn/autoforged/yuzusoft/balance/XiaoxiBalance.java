package cn.autoforged.yuzusoft.balance;

/** 小希（xi 工程并入）固定平衡参数，避免玩法数值散落到各处。 */
public final class XiaoxiBalance {
    public static final double XIAOXI_HEALTH = 40.0D;
    public static final double XIAOXI_SPEED = 0.28D;
    public static final double XIAOXI_FOLLOW_RANGE = 24.0D;
    public static final double XIAOXI_ATTACK_DAMAGE = 5.0D;

    /** 驯服成功率（百分比）；对齐原版狼的 1/3 概率。 */
    public static final int TAMING_CHANCE = 33;
    /** 喂面包的治疗量；对齐原版狼的 2 × 食物营养值（面包营养值 5）。 */
    public static final int BREAD_HEAL = 10;

    public static final int FEAR_DURATION_TICKS = 100;
    public static final double DANCE_AURA_RADIUS = 16.0D;
    public static final int DANCE_AURA_INTERVAL = 20;

    /** 未驯服暴怒时，愤怒音效的重复间隔（tick）；越小吼得越密。 */
    public static final int RAGE_SOUND_INTERVAL = 40;

    /** 播放小希唱片时，舞台光环额外给予的生命恢复 I 持续时间（刷新周期 20 tick）。 */
    public static final int REGEN_DURATION_TICKS = 100;

    public static final int JUKEBOX_SEARCH_RANGE = 12;
    public static final int JUKEBOX_VERTICAL_RANGE = 3;
    public static final double DANCE_ACCEPTED_DISTANCE = 2.5D;

    // ---- 扭腰舞（播放专属唱片时替换默认跳舞动作）调参区 ----
    // 全部为「弧度 / 速度」参数，改这里即可微调；想直接回退到原跳舞动作，
    // 删掉 XiaoxiModel.setupAnim 里的 isThemeDiscPlaying() 分支即可（原 animateDance 原样保留）。
    /** 扭腰节拍速度：越大扭得越快。 */
    public static final float HIP_SWAY_SPEED = 0.22F;
    /** 腰部左右拧转幅度（弧度，约 0.55 ≈ 31°）。 */
    public static final float HIP_SWAY_TWIST = 0.55F;
    /** 身体侧倾幅度（弧度）。 */
    public static final float HIP_SWAY_LEAN = 0.12F;
    /** 身体固定前倾角（弧度，微屈身更像在跳舞）。 */
    public static final float HIP_SWAY_FORWARD = 0.06F;
    /** 身体随节拍的前后起伏幅度（弧度）。 */
    public static final float HIP_SWAY_BOB = 0.08F;

    // ---- 疯狂摇头（同样只在专属唱片播放时出现）调参区 ----
    /** 摇头速度：越大甩得越快（做成「疯狂」感建议偏大）。 */
    public static final float HEAD_SHAKE_SPEED = 0.9F;
    /** 头部左右甩动幅度（弧度，接近 1.2 ≈ 69°，越大越夸张）。 */
    public static final float HEAD_SHAKE_YAW = 1.2F;
    /** 头部侧倾抖动幅度（弧度）。 */
    public static final float HEAD_SHAKE_TILT = 0.35F;
    /** 每个舞步片段持续的 tick 数：扭腰与摇头轮流播放，改小则切换更频繁。 */
    public static final float THEME_DANCE_SEGMENT_TICKS = 80.0F;

    public static final double AMULET_CHANCE = 0.2D;

    private XiaoxiBalance() {
    }
}
