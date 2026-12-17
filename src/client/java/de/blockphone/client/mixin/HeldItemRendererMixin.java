package de.blockphone.client.mixin;

import de.blockphone.client.HeldPhone;
import de.blockphone.client.PhoneConfig;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Ich-Perspektive: Bei offenem Handy wird in der Offhand das Handy gezeichnet (nur die Grafik). */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @ModifyArg(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V", ordinal = 1),
            index = 5)
    private ItemStack blockphone$offhandPhone(ItemStack original) {
        return HeldPhone.localHeld ? HeldPhone.stack(PhoneConfig.get().color) : original;
    }
}
