package dev.buildplanner;

import java.util.Collections;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

public class EditScreen extends BaseScreen {
    private final Store.Project project;
    private Store.Material selected;
    private int scroll;
    private boolean confirmReset;

    public EditScreen(Screen parent, Store.Project project) {
        super("buildplanner.edit_title", parent);
        this.project = project;
    }

    private int rows() { return Math.max(1, (height - 154) / 22); }

    private EditBox box(String key, int x, int y, int w, String value) {
        EditBox b = new EditBox(font, x, y, w, 18, tr(key));
        b.setMaxLength(64);
        b.setValue(value);
        return addRenderableWidget(b);
    }

    @Override
    protected void init() {
        int x = left() + 4, inner = panelWidth() - 8, w = (inner - 12) / 4, step = w + 4, y = height - 100;
        box("name", x, 24, inner, project.name).setResponder(v -> {
            if (!v.isBlank()) { project.name = v.strip(); Store.changed(); }
        });
        if (selected != null) {
            Store.Material m = selected;
            box("required", x + 70, y, inner / 2 - 74, Long.toString(m.required)).setResponder(v -> {
                m.required = Math.max(1, Ui.parse(v, m.required));
                Store.changed();
            });
            box("collected", x + inner / 2 + 70, y, inner / 2 - 70, Long.toString(Store.collected(project, m.item)))
                    .setResponder(v -> Store.setCollected(project, m.item, Ui.parse(v, 0)));
            button(tr("up"), x, y + 24, w, () -> move(-1));
            button(tr("down"), x + step, y + 24, w, () -> move(1));
            button(tr("reset_one"), x + step * 2, y + 24, w, () -> {
                Store.setCollected(project, m.item, 0);
                rebuildWidgets();
            });
            button(tr("remove"), x + step * 3, y + 24, w, () -> {
                project.materials.remove(m);
                selected = null;
                Store.changed();
                rebuildWidgets();
            });
        }
        button(tr("add_material"), x, y + 48, w * 2 + 4, () -> open(new CatalogScreen(this, project)));
        button(tr(confirmReset ? "confirm" : "reset_all"), x + step * 2, y + 48, w * 2 + 4, () -> {
            if (confirmReset) Store.resetProject(project);
            confirmReset = !confirmReset;
            rebuildWidgets();
        });
        button(tr("back"), x, y + 72, inner, this::onClose);
    }

    private void move(int by) {
        int from = project.materials.indexOf(selected), to = from + by;
        if (to < 0 || to >= project.materials.size()) return;
        Collections.swap(project.materials, from, to);
        Store.changed();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        frame(g);
        var list = project.materials;
        if (list.isEmpty()) g.centeredText(font, tr("no_materials"), width / 2, 70, Ui.MUTED);
        for (int i = 0; i < rows() && i + scroll < list.size(); i++) {
            Store.Material m = list.get(i + scroll);
            int y = 48 + i * 22;
            g.fill(left() + 4, y, left() + panelWidth() - 4, y + 20, m == selected ? Ui.SELECTED : Ui.ROW);
            g.item(Ui.stack(m.item), left() + 8, y + 2);
            g.text(font, font.plainSubstrByWidth(Ui.name(m.item), panelWidth() - 150), left() + 30, y + 6, Ui.TEXT);
            String amount = Ui.number(Store.collected(project, m.item)) + " / " + Ui.number(m.required);
            g.text(font, amount, left() + panelWidth() - 10 - font.width(amount), y + 6, Ui.MUTED);
        }
        if (selected != null) {
            g.text(font, tr("required"), left() + 4, height - 95, Ui.MUTED);
            g.text(font, tr("collected"), left() + 4 + (panelWidth() - 8) / 2, height - 95, Ui.MUTED);
        }
        super.extractRenderState(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int row = ((int) event.y() - 48) / 22, index = row + scroll;
        if (event.y() < 48 || row >= rows() || index >= project.materials.size()) return false;
        selected = project.materials.get(index);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), project.materials.size() - rows()));
        return true;
    }
}
