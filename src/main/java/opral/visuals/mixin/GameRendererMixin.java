package opral.visuals.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import opral.visuals.OpralVisuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void opral$zoom(Camera camera, float delta, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (changing) cir.setReturnValue(cir.getReturnValueF() * OpralVisuals.zoomFactor());
    }
}
