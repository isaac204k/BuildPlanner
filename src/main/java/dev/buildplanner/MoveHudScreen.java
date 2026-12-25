package dev.buildplanner;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

public class MoveHudScreen extends BaseScreen {
    public MoveHudScreen(Screen parent) { super("buildplanner.move_title", parent); }

    @Override
    protected void init() {
        button(tr("setting.reset_position"), width / 2 - 102, height - 60, 100, () -> {
            Store.data.settings.right = 4;
            Store.data.settings.top = 56;
            Store.changed();
        });
        button(tr("back"), width / 2 + 2, height - 60, 100, this::onClose);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        g.centeredText(font, tr("move_help"), width / 2, height / 2, Ui.TEXT);
        // With the HUD enabled the registered element is already visible behind this screen.
        if (!Store.data.settings.hud) Hud.panel(g);
        super.extractRenderState(g);
    }

    private void place(double x, double y) {
        Store.Settings s = Store.data.settings;
        int w = (int) (Hud.WIDTH * s.scale);
        s.right = Math.max(0, Math.min(width - w, width - (int) x - w / 2));
        s.top = Math.max(0, Math.min(height - 80, (int) y - 8));
        Store.changed();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        place(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        place(event.x(), event.y());
        return true;
    }
}
