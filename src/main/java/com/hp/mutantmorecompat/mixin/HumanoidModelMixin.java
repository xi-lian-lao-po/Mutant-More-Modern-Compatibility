package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.WorldEvents;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightArm;

    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("TAIL"))
    private void mmc$arms(LivingEntity entity,float swing,float stride,float age,float yaw,float pitch,CallbackInfo ci) {
        for(var hand:InteractionHand.values()) {
            boolean right=(hand==InteractionHand.MAIN_HAND)==(entity.getMainArm()==HumanoidArm.RIGHT);
            var arm=right?rightArm:leftArm;
            var other=right?leftArm:rightArm;
            var stack=entity.getItemInHand(hand);
            boolean blower=entity.isUsingItem() && entity.getUsedItemHand()==hand && WorldEvents.holds(stack,"leafblower");
            if(!blower && !WorldEvents.holds(stack,"mutant_jungle_zombie_arm")) continue;
            arm.yRot=head.yRot+(right?-.1f:.1f);
            arm.xRot=head.xRot-(float)Math.PI/(blower?4:2);
            if(blower) {
                other.xRot=arm.xRot;
                other.yRot=head.yRot+(right?1:-1)*(float)Math.PI/4;
                return;
            }
        }
    }
}
