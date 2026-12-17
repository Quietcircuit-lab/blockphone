package de.blockphone.client.mixin;

import de.blockphone.client.HeldPhone;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hebt den Arm mit dem Handy etwas an (nur die Grafik). */
@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "getArmPose(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/util/Arm;)Lnet/minecraft/client/render/entity/model/BipedEntityModel$ArmPose;",
            at = @At("RETURN"), cancellable = true)
    private static void blockphone$phoneArm(PlayerLikeEntity player, Arm arm, CallbackInfoReturnable<BipedEntityModel.ArmPose> cir) {
        if (arm == player.getMainArm().getOpposite() && HeldPhone.colorOf((Entity) player) >= 0 && !cir.getReturnValue().isTwoHanded())
            cir.setReturnValue(BipedEntityModel.ArmPose.ITEM);
    }
}
