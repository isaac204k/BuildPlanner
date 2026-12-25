package dev.buildplanner;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class BaseScreen extends Screen {
    protected final Screen parent;

    protected BaseScreen(String titleKey, Screen parent) {
        super(Component.translatable(titleKey));
        this.parent = parent;
    }

    protected static Component tr(String key, Object... args) {
        return Component.translatable("buildplanner." + key, args);
    }
    protected Button button(Component label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(label, b -> action.run()).bounds(x, y, w, 20).build());
    }
    protected void open(Screen screen) { minecraft.gui.setScreen(screen); }
    protected int left() { return Math.max(4, width / 2 - 190); }
    protected int panelWidth() { return Math.min(380, width - 8); }

    protected void frame(GuiGraphicsExtractor g) {
        g.fill(left(), 4, left() + panelWidth(), height - 4, Ui.PANEL);
        g.centeredText(font, title, width / 2, 10, Ui.ACCENT);
    }

    @Override
    public void onClose() {
        Store.save();
        if (parent == null) super.onClose();
        else open(parent);
    }
    @Override
    public boolean isPauseScreen() { return false; }
}
