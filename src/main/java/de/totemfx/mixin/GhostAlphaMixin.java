package de.totemfx.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Macht durchsichtige Figuren kräftiger (Vanilla: 15 %, hier: 50 %). */
@Mixin(LivingEntityRenderer.class)
public class GhostAlphaMixin {
    @ModifyConstant(method = "submit", constant = @Constant(intValue = 654311423), require = 0)
    private int totemfx$alpha(int original) {
        return 0x80FFFFFF;
    }
}
