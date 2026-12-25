package dev.buildplanner;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends BaseScreen {
    private int slot;

    public SettingsScreen(Screen parent) { super("buildplanner.settings_title", parent); }

    private void add(Component label, Runnable action) {
        int w = (panelWidth() - 12) / 2;
        button(label, left() + 4 + (slot % 2) * (w + 4), 26 + (slot / 2) * 22, w, () -> {
            action.run();
            Store.changed();
            rebuildWidgets();
        });
        slot++;
    }
    private void toggle(String key, BooleanSupplier value, Runnable flip) {
        add(tr("setting." + key).copy().append(": ").append(tr(value.getAsBoolean() ? "yes" : "no")), flip);
    }

    @Override
    protected void init() {
        slot = 0;
        Store.Settings s = Store.data.settings;
        toggle("hud", () -> s.hud, () -> s.hud = !s.hud);
        toggle("icons", () -> s.icons, () -> s.icons = !s.icons);
        toggle("bars", () -> s.bars, () -> s.bars = !s.bars);
        toggle("hide_done", () -> s.hideDone, () -> s.hideDone = !s.hideDone);
        toggle("percent", () -> s.percent, () -> s.percent = !s.percent);
        add(tr("setting.sort." + s.sort), () -> s.sort = (s.sort + 1) % 3);
        add(tr("setting.scale", Math.round(s.scale * 100)), () -> s.scale = s.scale >= 1.45f ? 0.5f : s.scale + 0.25f);
        add(tr("setting.opacity", Math.round(s.opacity * 100)), () -> s.opacity = s.opacity >= 0.95f ? 0.2f : s.opacity + 0.2f);
        toggle("notify_pickup", () -> s.notifyPickup, () -> s.notifyPickup = !s.notifyPickup);
        toggle("notify_material", () -> s.notifyMaterial, () -> s.notifyMaterial = !s.notifyMaterial);
        toggle("notify_project", () -> s.notifyProject, () -> s.notifyProject = !s.notifyProject);
        int w = (panelWidth() - 12) / 2;
        button(tr("setting.move"), left() + 8 + w, 26 + 5 * 22, w, () -> open(new MoveHudScreen(this)));
        button(tr("back"), left() + 4, height - 30, panelWidth() - 8, this::onClose);
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g) {
        frame(g);
        super.extractRenderState(g);
    }
}
