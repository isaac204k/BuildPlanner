package dev.buildplanner;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ProjectsScreen extends BaseScreen {
    private Store.Project selected = Store.active();
    private int scroll;
    private boolean confirmDelete;
    private Button edit, duplicate, delete, activate;

    public ProjectsScreen() { super("buildplanner.projects", null); }

    private int rows() { return Math.max(1, (height - 90) / 22); }

    @Override
    protected void init() {
        int w = (panelWidth() - 20) / 4, x = left() + 4, y = height - 52, step = w + 4;
        button(tr("create"), x, y, w, () -> {
            Store.Project p = Store.create(tr("default_name", Store.data.projects.size() + 1).getString());
            open(new EditScreen(this, p));
            selected = p;
        });
        edit = button(tr("edit"), x + step, y, w, () -> open(new EditScreen(this, selected)));
        duplicate = button(tr("duplicate"), x + step * 2, y, w, () -> {
            Store.duplicate(selected, tr("copy_name", selected.name).getString());
            rebuildWidgets();
        });
        delete = button(tr(confirmDelete ? "confirm" : "delete"), x + step * 3, y, w, () -> {
            if (confirmDelete) {
                Store.delete(selected);
                selected = null;
            }
            confirmDelete = !confirmDelete;
            rebuildWidgets();
        });
        activate = button(tr("activate"), x, y + 24, w * 2 + 4, () -> {
            Store.data.active = selected.id;
            Tracker.clear();
            Store.changed();
        });
        button(tr("settings"), x + step * 2, y + 24, w, () -> open(new SettingsScreen(this)));
        button(tr("close"), x + step * 3, y + 24, w, this::onClose);
        refresh();
    }

    private void refresh() {
        for (Button b : new Button[] {edit, duplicate, delete, activate}) b.active = selected != null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        frame(g);
        var projects = Store.data.projects;
        if (projects.isEmpty()) g.centeredText(font, tr("no_projects"), width / 2, height / 2 - 20, Ui.MUTED);
        for (int i = 0; i < rows() && i + scroll < projects.size(); i++) {
            Store.Project p = projects.get(i + scroll);
            int y = 28 + i * 22;
            g.fill(left() + 4, y, left() + panelWidth() - 4, y + 20, p == selected ? Ui.SELECTED : Ui.ROW);
            boolean active = p.id.equals(Store.data.active);
            g.text(font, (active ? "★ " : "") + font.plainSubstrByWidth(p.name, panelWidth() - 80),
                    left() + 10, y + 6, active ? Ui.ACCENT : Ui.TEXT);
            g.text(font, Component.literal(Store.percent(p) + " %"), left() + panelWidth() - 40, y + 6, Ui.MUTED);
        }
        super.extractRenderState(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int row = ((int) event.y() - 28) / 22, index = row + scroll;
        if (event.y() < 28 || row >= rows() || index >= Store.data.projects.size()) return false;
        selected = Store.data.projects.get(index);
        confirmDelete = false;
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), Store.data.projects.size() - rows()));
        return true;
    }
}
