package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.ClientViews;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightArm;

    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",at=@At("TAIL"))
    private void mmc$arms(HumanoidRenderState state,CallbackInfo ci) {
        int arms=state.getRenderDataOrDefault(ClientViews.ARMS,0);
        for(int i=0;i<2;i++) {
            boolean right=i==0;
            boolean blower=(arms&(4<<i))!=0;
            if(!blower && (arms&(1<<i))==0)continue;
            var arm=right?rightArm:leftArm;
            var other=right?leftArm:rightArm;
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
