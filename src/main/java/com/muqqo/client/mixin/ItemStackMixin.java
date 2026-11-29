package com.muqqo.client.mixin;

import com.muqqo.client.Previews;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    // Only fills in a preview when nobody else has provided one
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void muqqo$preview(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        if (cir.getReturnValue().isEmpty()) {
            Previews.find((ItemStack) (Object) this).ifPresent(p -> cir.setReturnValue(Optional.of(p)));
        }
    }
}
