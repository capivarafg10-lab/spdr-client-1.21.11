package spdr.mixin;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import spdr.Binds;

@Mixin(Camera.class)
public class CameraMixin {
    @ModifyArg(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"), index = 0)
    private float spdr$yaw(float original) { return Binds.freeLook ? Binds.yaw : original; }

    @ModifyArg(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"), index = 1)
    private float spdr$pitch(float original) { return Binds.freeLook ? Binds.pitch : original; }
}
