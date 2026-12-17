package de.blockphone.client.mixin;

import de.blockphone.client.HeldPhone;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dritte Person: Spieler mit offenem Handy zeigen es in der Offhand-Hand. */
@Mixin(ArmedEntityRenderState.class)
public class ArmedEntityRenderStateMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private static void blockphone$phone(LivingEntity entity, ArmedEntityRenderState state, ItemModelManager models, float tickProgress, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity)) return;
        int color = HeldPhone.colorOf(entity);
        if (color < 0) return;
        Arm off = entity.getMainArm().getOpposite();
        var stack = HeldPhone.stack(color);
        if (off == Arm.LEFT) {
            models.updateForLivingEntity(state.leftHandItemState, stack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, entity);
            state.leftHandItem = stack.copy();
        } else {
            models.updateForLivingEntity(state.rightHandItemState, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
            state.rightHandItem = stack.copy();
        }
    }
}
