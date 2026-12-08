package de.totemfx.mixin;

import de.totemfx.Ghost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posen für die Kill-Animation. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void totemfx$pose(AvatarRenderState state, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(state.id) instanceof Ghost ghost) || ghost.anim == 0) return;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        m.rightArm.xRot = m.rightArm.yRot = m.leftArm.xRot = m.leftArm.yRot = 0;
        switch (ghost.anim) {
            case 1 -> { m.rightArm.zRot = 1.57f; m.leftArm.zRot = -1.57f; m.head.xRot = -0.4f; }
            case 2 -> { m.rightArm.zRot = 2.8f; m.leftArm.zRot = -2.8f; m.head.xRot = -0.7f; }
            case 3 -> { m.rightArm.zRot = 1.0f; m.leftArm.zRot = -1.0f; }
            case 4 -> { m.rightArm.zRot = 0.1f; m.leftArm.zRot = -0.1f; m.head.xRot = 0.7f; }
            case 5 -> {
                m.rightArm.zRot = 2.5f + (float) Math.sin(state.ageInTicks * 0.6f) * 0.4f;
                m.leftArm.zRot = -0.1f;
            }
            default -> { }
        }
    }
}
