package spdr.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spdr.Binds;

@Mixin(Entity.class)
public class EntityMixin {
    // no Free Look o mouse gira só a câmera, o personagem continua olhando para o mesmo lado
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void spdr$freeLook(double dx, double dy, CallbackInfo ci) {
        if (!Binds.freeLook || (Object) this != MinecraftClient.getInstance().player) return;
        Binds.yaw += (float) dx * 0.15f;
        Binds.pitch = Math.max(-90f, Math.min(90f, Binds.pitch + (float) dy * 0.15f));
        ci.cancel();
    }
}
