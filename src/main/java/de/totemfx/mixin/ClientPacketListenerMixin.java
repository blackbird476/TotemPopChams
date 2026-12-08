package de.totemfx.mixin;

import de.totemfx.TotemFx;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void totemfx$event(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        TotemFx.onEntityEvent(packet);
    }

    /** Lässt den normalen Totem-Sound weg, wenn die Mod ihren eigenen spielt. */
    @Redirect(method = "handleEntityEvent", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private void totemfx$sound(ClientLevel level, double x, double y, double z, SoundEvent sound,
            SoundSource source, float volume, float pitch, boolean delay, ClientboundEntityEventPacket packet) {
        if (!TotemFx.replacesTotemSound(packet)) {
            level.playLocalSound(x, y, z, sound, source, volume, pitch, delay);
        }
    }
}
