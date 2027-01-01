package cn.autoforged.yuzusoft.transformation.client;

import cn.autoforged.yuzusoft.CycloneSwordMod;
import cn.autoforged.yuzusoft.network.payload.SelectTransformationPayload;
import cn.autoforged.yuzusoft.transformation.TransformationSystem;
import cn.autoforged.yuzusoft.ui.ModTabs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 变身列表界面：列出已解锁的生物，点击即请求变身。
 * <p>
 * 分两页展示——「原版生物」与「柚子社生物」，页内顺序与创造模式物品栏里刷怪蛋的排列顺序一致；
 * 顶部带搜索框，滚轮翻页，当前形态带绿框高亮。
 * 并入自独立模组 {@code mod_92152f0a}（变身法杖）。
 */
public final class TransformationScreen extends Screen {
    /** 原版刷怪蛋 + 本模组创造栏刷怪蛋的展示顺序（作用于每个 {@link EntityType}）。 */
    private static final Map<EntityType<?>, Integer> SPAWN_EGG_ORDER = buildSpawnEggOrder();
    private static final int COLUMNS = 4;
    private static final int BUTTON_WIDTH = 88;
    private static final int BUTTON_HEIGHT = 20;
    private static final int ROW_HEIGHT = 25;
    private static final int GRID_TOP = 66;
    private static final int TAB_HEIGHT = 60;

    private final List<String> vanilla = new ArrayList<>();
    private final List<String> yuzusoft = new ArrayList<>();
    /** 当前页、当前搜索条件下展示出来的按钮（用于高亮当前形态）。 */
    private final List<Shown> shown = new ArrayList<>();
    private int page;
    private int scrollRow;
    private String query = "";
    private EditBox searchBox;
    private boolean rebuilding;

    private record Shown(Button button, String id) {}

    private TransformationScreen(List<String> unlocked) {
        super(Component.translatable("screen.yuzusoft.transformation_list"));
        List<String> sorted = new ArrayList<>(unlocked);
        sorted.removeIf(id -> !TransformationSystem.isTransformable(id));
        sorted.sort(Comparator.comparingInt(TransformationScreen::spawnEggOrder).thenComparing(String::compareTo));
        for (String id : sorted) {
            (id.startsWith(CycloneSwordMod.MODID + ":") ? yuzusoft : vanilla).add(id);
        }
    }

    public static void open(List<String> unlocked) {
        Minecraft.getInstance().setScreen(new TransformationScreen(unlocked));
    }

    @Override
    protected void init() {
        rebuild();
    }

    /** 重建搜索框、按钮与页签（搜索词变化、翻页、滚动时调用）。 */
    private void rebuild() {
        boolean wasSearchFocused = searchBox != null && searchBox.isFocused();
        rebuilding = true;
        clearWidgets();
        shown.clear();

        searchBox = new EditBox(this.font, this.width / 2 - 80, 38, 160, 18,
                Component.translatable("screen.yuzusoft.search"));
        searchBox.setMaxLength(40);
        searchBox.setHint(Component.translatable("screen.yuzusoft.search"));
        searchBox.setValue(query);
        searchBox.setResponder(text -> {
            if (rebuilding) return;
            query = text;
            scrollRow = 0;
            rebuild();
        });
        addRenderableWidget(searchBox);
        if (wasSearchFocused) {
            searchBox.setFocused(true);
            searchBox.setCursorPosition(query.length());
            this.setFocused(searchBox);
        }
        rebuilding = false;

        List<String> entries = filteredEntries();
        int rowsPerPage = rowsPerPage();
        int totalRows = (entries.size() + COLUMNS - 1) / COLUMNS;
        scrollRow = Math.max(0, Math.min(scrollRow, Math.max(0, totalRows - rowsPerPage)));

        int startX = (this.width - COLUMNS * BUTTON_WIDTH) / 2;
        int first = scrollRow * COLUMNS;
        int last = Math.min(entries.size(), first + rowsPerPage * COLUMNS);
        for (int i = first; i < last; i++) {
            String id = entries.get(i);
            int col = (i - first) % COLUMNS;
            int row = (i - first) / COLUMNS;
            EntityType.byString(id).ifPresent(type -> {
                Button button = Button.builder(type.getDescription(), b -> {
                    PacketDistributor.sendToServer(new SelectTransformationPayload(id));
                    onClose();
                }).bounds(startX + col * BUTTON_WIDTH, GRID_TOP + row * ROW_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT).build();
                addRenderableWidget(button);
                shown.add(new Shown(button, id));
            });
        }

        int tabY = this.height - TAB_HEIGHT;
        Button vanillaTab = Button.builder(Component.translatable("screen.yuzusoft.page_vanilla"), button -> switchPage(0))
                .bounds(this.width / 2 - 92, tabY, 88, 20).build();
        vanillaTab.active = page != 0;
        addRenderableWidget(vanillaTab);
        Button yuzusoftTab = Button.builder(Component.translatable("screen.yuzusoft.page_yuzusoft"), button -> switchPage(1))
                .bounds(this.width / 2 + 4, tabY, 88, 20).build();
        yuzusoftTab.active = page != 1;
        addRenderableWidget(yuzusoftTab);
        addRenderableWidget(Button.builder(Component.translatable("screen.yuzusoft.revert"), button -> {
            PacketDistributor.sendToServer(new SelectTransformationPayload("minecraft:player"));
            onClose();
        }).bounds(this.width / 2 - 44, this.height - 35, 88, 20).build());
    }

    private void switchPage(int target) {
        if (page == target) return;
        page = target;
        scrollRow = 0;
        rebuild();
    }

    /** 当前页按搜索词过滤后的条目（匹配显示名或实体 id，不区分大小写）。 */
    private List<String> filteredEntries() {
        List<String> entries = page == 0 ? vanilla : yuzusoft;
        if (query.isBlank()) return entries;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String id : entries) {
            if (id.toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(id);
                continue;
            }
            EntityType<?> type = EntityType.byString(id).orElse(null);
            if (type != null && type.getDescription().getString().toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(id);
            }
        }
        return result;
    }

    private int rowsPerPage() {
        int available = this.height - TAB_HEIGHT - GRID_TOP;
        return Math.max(1, available / ROW_HEIGHT);
    }

    private int maxScrollRow() {
        int totalRows = (filteredEntries().size() + COLUMNS - 1) / COLUMNS;
        return Math.max(0, totalRows - rowsPerPage());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = maxScrollRow();
        if (max <= 0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        int next = Math.max(0, Math.min(max, scrollRow - (int) Math.signum(scrollY)));
        if (next != scrollRow) {
            scrollRow = next;
            rebuild();
            return true;
        }
        return false;
    }

    /** 形态在创造栏刷怪蛋里的顺序；没有对应刷怪蛋的排到最后。 */
    private static int spawnEggOrder(String id) {
        return EntityType.byString(id)
                .map(type -> SPAWN_EGG_ORDER.getOrDefault(type, Integer.MAX_VALUE))
                .orElse(Integer.MAX_VALUE);
    }

    /** 收集原版刷怪蛋标签页与本模组创造栏里的刷怪蛋顺序，首个出现的位置即顺序号。 */
    private static Map<EntityType<?>, Integer> buildSpawnEggOrder() {
        Map<EntityType<?>, Integer> order = new HashMap<>();
        int[] index = {0};
        CreativeModeTab vanilla = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.SPAWN_EGGS);
        if (vanilla != null) collectSpawnEggs(order, vanilla.getDisplayItems(), index);
        collectSpawnEggs(order, ModTabs.CYCLONE_TAB.get().getDisplayItems(), index);
        return order;
    }

    private static void collectSpawnEggs(Map<EntityType<?>, Integer> order, Collection<ItemStack> stacks, int[] index) {
        for (ItemStack stack : stacks) {
            if (stack.getItem() instanceof SpawnEggItem egg) {
                EntityType<?> type = egg.getType(stack);
                if (type != null) order.putIfAbsent(type, index[0]++);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("screen.yuzusoft.hint"), width / 2, 26, 0xA0A0A0);
        super.render(graphics, mouseX, mouseY, partialTick);

        // 当前形态高亮：绿框标出自己正在变身的那一项
        Minecraft mc = Minecraft.getInstance();
        String current = mc.player == null ? null : ClientTransformation.get(mc.player.getUUID());
        if (current != null) {
            for (Shown entry : shown) {
                if (entry.id().equals(current)) {
                    Button button = entry.button();
                    graphics.renderOutline(button.getX() - 1, button.getY() - 1,
                            button.getWidth() + 2, button.getHeight() + 2, 0xFF55FF55);
                }
            }
        }

        int maxScroll = maxScrollRow();
        if (maxScroll > 0) {
            graphics.drawCenteredString(font, Component.literal((scrollRow + 1) + " / " + (maxScroll + 1)),
                    width / 2, 58, 0x808080);
        }
        if (filteredEntries().isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("screen.yuzusoft.empty"),
                    width / 2, GRID_TOP + 8, 0xA0A0A0);
        }
    }

    @Override public boolean isPauseScreen() { return true; }
}
