package dev.buildplanner.mixin;

import dev.buildplanner.Tracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    // HEAD: the item entity still exists, before vanilla shrinks or removes it.
    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void buildplanner$onPickup(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        Tracker.onPickup(packet.getItemId(), packet.getPlayerId(), packet.getAmount());
    }
}
