package dev.buildplanner;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Counts ground pickups. The server's pickup packet reports the whole stack even on a
 * partial pickup, so a claim is only credited up to what the inventory actually gained
 * in the next few ticks. The inventory is read only while a claim is open.
 */
public final class Tracker {
    private static final class Claim { long left; int last, ttl; }
    private static final Map<Item, Claim> PENDING = new HashMap<>();

    public static void onPickup(int entityId, int collectorId, int amount) {
        Minecraft mc = Minecraft.getInstance();
        // The handler is first called on the network thread; act on the main-thread call only.
        if (!mc.isSameThread() || mc.player == null || mc.level == null || mc.player.getId() != collectorId) return;
        if (!(mc.level.getEntity(entityId) instanceof ItemEntity entity)) return;
        ItemStack stack = entity.getItem();
        Store.Project p = Store.active();
        if (stack.isEmpty() || p == null) return;
        String id = Ui.id(stack.getItem());
        if (p.materials.stream().noneMatch(m -> m.item.equals(id))) return;
        Claim c = PENDING.computeIfAbsent(stack.getItem(), item -> {
            Claim n = new Claim();
            n.last = count(mc, item);
            return n;
        });
        c.left += Math.min(amount, stack.getCount());
        c.ttl = 10;
    }

    public static void tick(Minecraft mc) {
        if (PENDING.isEmpty() || mc.player == null) return;
        Iterator<Map.Entry<Item, Claim>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Item, Claim> e = it.next();
            Claim c = e.getValue();
            int now = count(mc, e.getKey());
            long gained = Math.min(Math.max(0, now - c.last), c.left);
            c.last = now;
            c.left -= gained;
            if (gained > 0) credit(e.getKey(), gained);
            if (c.left <= 0 || --c.ttl <= 0) it.remove();
        }
    }

    public static void clear() { PENDING.clear(); }

    private static int count(Minecraft mc, Item item) {
        int total = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    private static void credit(Item item, long amount) {
        Store.Project p = Store.active();
        if (p == null) return;
        String id = Ui.id(item);
        for (Store.Material m : p.materials) {
            if (!m.item.equals(id)) continue;
            boolean projectWasDone = Store.complete(p);
            long before = Store.collected(p, id);
            Store.setCollected(p, id, before + amount);
            Store.Settings s = Store.data.settings;
            if (s.notifyPickup) Hud.notify(Component.translatable("buildplanner.notify.pickup", Ui.number(amount), Ui.name(id)));
            if (s.notifyMaterial && before < m.required && before + amount >= m.required)
                Hud.notify(Component.translatable("buildplanner.notify.material", Ui.name(id)));
            if (s.notifyProject && !projectWasDone && Store.complete(p))
                Hud.notify(Component.translatable("buildplanner.notify.project"));
        }
    }
}
