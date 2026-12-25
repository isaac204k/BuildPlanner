package dev.buildplanner;

import java.text.Normalizer;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CatalogScreen extends BaseScreen {
    private record Entry(Item item, ItemStack stack, String id, String path, String name, String search) {}
    private record Category(String key, Predicate<Entry> test) {}

    private static Predicate<Entry> match(String regex) {
        Pattern p = Pattern.compile(regex);
        return e -> p.matcher(e.path).find();
    }
    private static final List<Category> CATEGORIES = List.of(
            new Category("all", e -> true),
            new Category("blocks", e -> e.item instanceof BlockItem),
            new Category("building", e -> e.item instanceof BlockItem && match(
                    "stone|brick|plank|log$|wood$|stem$|hyphae|stairs|slab|wall$|glass|concrete|terracotta|deepslate|tuff|copper|quartz|prismarine|purpur|wool|andesite|diorite|granite|basalt|sand|dirt|mud|ice$|block$").test(e)),
            new Category("decoration", match("lantern|torch|candle|carpet|banner|painting|frame|pot$|_bed$|sign|chain|pane|flower|leaves|sapling|head$|skull|armor_stand|campfire|bookshelf|tulip|orchid|poppy|dandelion")),
            new Category("ores", match("_ore$|_ingot$|^raw_|_nugget$|^diamond$|^emerald$|coal$|lapis_lazuli|^quartz$|amethyst_shard|^redstone$|ancient_debris|netherite_scrap")),
            new Category("tools", match("_pickaxe$|_axe$|_shovel$|_hoe$|shears|flint_and_steel|fishing_rod|brush$|compass|^clock$|spyglass|bucket|^lead$")),
            new Category("combat", match("_sword$|_spear$|^bow$|crossbow|trident|mace|_helmet$|_chestplate$|_leggings$|_boots$|shield|arrow|horse_armor")),
            new Category("food", e -> e.stack.has(DataComponents.FOOD)),
            new Category("redstone", match("redstone|piston|repeater|comparator|hopper|dropper|dispenser|observer|lever|_button$|pressure_plate|tripwire|target|daylight|crafter|note_block|sculk_sensor")),
            new Category("transport", match("minecart|_boat$|_raft$|rail$|saddle|elytra|harness|_on_a_stick")),
            new Category("misc", e -> !(e.item instanceof BlockItem) && !e.stack.has(DataComponents.FOOD)));

    private final Store.Project project;
    private final List<Entry> all = new ArrayList<>();
    private final List<Entry> shown = new ArrayList<>();
    /** selected item id -> quantity */
    private final Map<String, Long> selected = new LinkedHashMap<>();
    private String query = "";
    private long quantity = 64;
    private int category, scroll;
    private boolean inventoryOnly;
    private Button addSelected;

    public CatalogScreen(Screen parent, Store.Project project) {
        super("buildplanner.catalog", parent);
        this.project = project;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            ItemStack stack = new ItemStack(item);
            String id = Ui.id(item), name = stack.getHoverName().getString();
            all.add(new Entry(item, stack, id, id.substring(id.indexOf(':') + 1), name, normalize(name)));
        }
        all.sort(Comparator.comparing(Entry::search));
    }

    private static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
    private int rows() { return Math.max(1, (height - 104) / 20); }
    private int right() { return left() + panelWidth() - 4; }

    private void filter() {
        String q = normalize(query.strip());
        shown.clear();
        for (Entry e : all) {
            if (!e.search.contains(q) || !CATEGORIES.get(category).test.test(e)) continue;
            if (inventoryOnly && !minecraft.player.getInventory().contains(s -> s.is(e.item))) continue;
            shown.add(e);
        }
        scroll = 0;
    }

    @Override
    protected void init() {
        int x = left() + 4, inner = panelWidth() - 8;
        EditBox search = new EditBox(font, x, 24, inner, 18, tr("search"));
        search.setHint(tr("search"));
        search.setValue(query);
        search.setResponder(v -> { query = v; filter(); });
        addRenderableWidget(search);
        setInitialFocus(search);
        button(tr("category." + CATEGORIES.get(category).key), x, 46, inner / 2 - 2, () -> {
            category = (category + 1) % CATEGORIES.size();
            rebuildWidgets();
        });
        button(tr(inventoryOnly ? "source.inventory" : "source.all"), x + inner / 2 + 2, 46, inner / 2 - 2, () -> {
            inventoryOnly = !inventoryOnly;
            rebuildWidgets();
        });
        EditBox amount = new EditBox(font, x + 60, height - 28, 60, 18, tr("quantity"));
        amount.setMaxLength(9);
        amount.setValue(Long.toString(quantity));
        amount.setResponder(v -> quantity = Math.max(1, Ui.parse(v, 64)));
        addRenderableWidget(amount);
        addSelected = button(tr("add_selected", selected.size()), x + 126, height - 29, inner - 202, () -> {
            selected.forEach((id, q) -> Store.put(project, id, q));
            onClose();
        });
        addSelected.active = !selected.isEmpty();
        button(tr("back"), x + inner - 72, height - 29, 72, this::onClose);
        filter();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        frame(g);
        if (shown.isEmpty()) g.centeredText(font, tr("no_results"), width / 2, 100, Ui.MUTED);
        for (int i = 0; i < rows() && i + scroll < shown.size(); i++) {
            Entry e = shown.get(i + scroll);
            int y = 70 + i * 20;
            Long q = selected.get(e.id);
            g.fill(left() + 4, y, right(), y + 18, q != null ? Ui.SELECTED : Ui.ROW);
            g.item(e.stack, left() + 6, y + 1);
            g.text(font, font.plainSubstrByWidth(e.name, panelWidth() - 175), left() + 27, y + 5, Ui.TEXT);
            g.text(font, "[-]", right() - 130, y + 5, Ui.MUTED);
            g.centeredText(font, Ui.number(q != null ? q : quantity), right() - 88, y + 5, Ui.TEXT);
            g.text(font, "[+]", right() - 62, y + 5, Ui.MUTED);
            g.text(font, tr("add"), right() - 40, y + 5, Ui.GREEN);
        }
        g.text(font, tr("quantity"), left() + 6, height - 23, Ui.MUTED);
        super.extractRenderState(g);
    }

    /** Row click selects; [-]/[+] change that row's quantity by 1, or by 64 with right click. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int row = ((int) event.y() - 70) / 20, index = row + scroll;
        if (event.y() < 70 || row >= rows() || index >= shown.size()
                || event.x() < left() + 4 || event.x() > right()) return false;
        String id = shown.get(index).id;
        long q = selected.getOrDefault(id, quantity), step = event.button() == 1 ? 64 : 1;
        if (event.x() >= right() - 44) {
            Store.put(project, id, q);
            selected.remove(id);
            Hud.notify(tr("notify.added", Ui.name(id)));
        } else if (event.x() >= right() - 134) {
            if (event.x() < right() - 108) selected.put(id, Math.max(1, q - step));
            else if (event.x() >= right() - 66) selected.put(id, q + step);
            else selected.put(id, q);
        } else if (selected.remove(id) == null) {
            selected.put(id, q);
        }
        addSelected.setMessage(tr("add_selected", selected.size()));
        addSelected.active = !selected.isEmpty();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy) * 3, shown.size() - rows()));
        return true;
    }
}
