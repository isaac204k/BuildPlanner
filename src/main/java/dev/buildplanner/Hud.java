package dev.buildplanner;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class Hud {
    public static final int WIDTH = 160;
    private record Toast(Component text, long until) {}
    private static final List<Toast> TOASTS = new ArrayList<>();

    public static void notify(Component text) {
        if (TOASTS.size() >= 4) TOASTS.remove(0);
        TOASTS.add(new Toast(text, System.currentTimeMillis() + 3000));
    }

    public static void render(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        long now = System.currentTimeMillis();
        TOASTS.removeIf(t -> t.until < now);
        int y = 8;
        for (Toast t : TOASTS) {
            int w = font.width(t.text) + 12;
            int x = (g.guiWidth() - w) / 2;
            g.fill(x, y, x + w, y + 14, Ui.PANEL);
            g.text(font, t.text, x + 6, y + 3, Ui.ACCENT);
            y += 16;
        }
        if (Store.data.settings.hud) panel(g);
    }

    /** Also used as the preview on the "move HUD" screen. */
    public static void panel(GuiGraphicsExtractor g) {
        Store.Project p = Store.active();
        if (p == null) return;
        Store.Settings s = Store.data.settings;
        Font font = Minecraft.getInstance().font;

        List<Store.Material> list = new ArrayList<>(p.materials);
        if (s.hideDone) list.removeIf(m -> Store.collected(p, m.item) >= m.required);
        if (s.sort == 1) list.sort(Comparator.comparing(m -> Ui.name(m.item)));
        if (s.sort == 2) list.sort(Comparator.comparingDouble(m -> (double) Store.collected(p, m.item) / m.required));

        int rowHeight = s.bars ? 24 : 20;
        int room = (int) ((g.guiHeight() - s.top - 40) / s.scale) - 36;
        int rows = Math.max(0, Math.min(list.size(), room / rowHeight));
        int height = 18 + rows * rowHeight + (rows < list.size() ? 10 : 0) + (s.percent ? 14 : 0);
        int x = Math.max(0, g.guiWidth() - (int) (WIDTH * s.scale) - s.right);

        g.pose().pushMatrix();
        g.pose().translate(x, s.top);
        g.pose().scale(s.scale, s.scale);
        g.fill(0, 0, WIDTH, height, fade(Ui.PANEL, s.opacity));
        g.text(font, font.plainSubstrByWidth(p.name, WIDTH - 10), 5, 5, fade(Ui.ACCENT, s.opacity));
        int y = 18;
        for (Store.Material m : list.subList(0, rows)) {
            long have = Store.collected(p, m.item);
            boolean done = have >= m.required;
            int left = s.icons ? 24 : 5;
            if (s.icons) g.item(Ui.stack(m.item), 4, y + 1);
            g.text(font, font.plainSubstrByWidth(Ui.name(m.item), WIDTH - left - 4), left, y, fade(Ui.TEXT, s.opacity));
            g.text(font, Ui.number(have) + " / " + Ui.number(m.required), left, y + 9,
                    fade(done ? Ui.GREEN : Ui.MUTED, s.opacity));
            if (s.bars) {
                int full = WIDTH - left - 5;
                int filled = (int) (full * Math.min(1.0, (double) have / m.required));
                g.fill(left, y + 19, left + full, y + 21, fade(Ui.ROW, s.opacity));
                g.fill(left, y + 19, left + filled, y + 21, fade(done ? Ui.GREEN : Ui.ACCENT, s.opacity));
            }
            y += rowHeight;
        }
        if (rows < list.size()) {
            g.text(font, Component.translatable("buildplanner.hud.more", list.size() - rows), 5, y, fade(Ui.MUTED, s.opacity));
            y += 10;
        }
        if (s.percent) g.text(font, Component.translatable("buildplanner.hud.progress", Store.percent(p)), 5, y + 3, fade(Ui.TEXT, s.opacity));
        g.pose().popMatrix();
    }

    private static int fade(int argb, float opacity) {
        int alpha = Math.max(8, (int) ((argb >>> 24) * opacity));
        return (argb & 0x00FFFFFF) | (alpha << 24);
    }
}
