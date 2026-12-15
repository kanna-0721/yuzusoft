package cn.autoforged.yuzusoft.api;

/**
 * 访问 {@code AbstractFurnaceBlockEntityMixin} 注入到 {@code AbstractFurnaceBlockEntity} 上的
 * 「强制续燃」能力（憧子让烟熏炉常燃）。
 *
 * <p>与 {@link RaidAccessor} 一样，本接口必须放在 mixin 包之外，否则 sponge-mixin 会拒绝普通代码引用；
 * 它本身不注册进 mixins.json。
 */
public interface FurnaceLitAccessor {

    /** 把剩余燃烧时间至少续到 {@code ticks}，并同步方块状态的 LIT（火焰动画）。 */
    void yuzusoft$keepLit(int ticks);
}
