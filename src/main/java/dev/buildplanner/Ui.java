package dev.buildplanner;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Ui {
    public static final int PANEL = 0xD0181C22, ROW = 0x30FFFFFF, SELECTED = 0x804C9A5F,
            TEXT = 0xFFF2F2F2, MUTED = 0xFFA8B0BA, ACCENT = 0xFFFFD166, GREEN = 0xFF66D17A;

    public static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }

    /** Empty stack if the item's mod is no longer installed. */
    public static ItemStack stack(String id) {
        Identifier key = Identifier.tryParse(id);
        Item item = key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
    public static String name(String id) {
        ItemStack s = stack(id);
        return s.isEmpty() ? id : s.getHoverName().getString();
    }
    public static String number(long n) {
        boolean spanish = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("es");
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(spanish ? '.' : ',');
        return new DecimalFormat("#,###", symbols).format(n);
    }
    public static long parse(String text, long fallback) {
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 12) return fallback;
        return Long.parseLong(digits);
    }
}
