package dev.buildplanner;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class BuildPlannerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Store.load();
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.buildplanner.open", InputConstants.KEY_P, KeyMapping.Category.MISC));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("buildplanner", "hud"),
                graphics -> Hud.render(graphics));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) {
                if (mc.player != null) mc.gui.setScreen(new ProjectsScreen());
            }
            Tracker.tick(mc);
            Store.tick();
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> mc.execute(() -> Store.enterWorld(mc)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
            Tracker.clear();
            Store.save();
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Store.save());
    }
}
