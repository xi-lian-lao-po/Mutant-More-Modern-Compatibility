package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class ConcoctionWMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "IDLE" -> idle(p,age,time,speed);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("body").position(0.0F, VisualRig.cos(age, 600.0F, 0.25F, 0.0F), 0.0F);
            p.bone("body").rotation(-VisualRig.cos(age, 500.0F, 5.0F, 0.0F), -VisualRig.cos(age, 250.0F, 5.0F, 0.0F), 0.0F, true);
        }
        {
            p.bone("bodyLiquidTop").scale(0.0F, 0.75F + VisualRig.cos(age, 600.0F, 0.05F, 50.0F), 0.0F);
        }
        {
            p.bone("rightEye").position(0.0F, VisualRig.cos(age, 600.0F, 0.1F, -50.0F), 0.0F);
        }
        {
            p.bone("leftEye").position(0.0F, VisualRig.cos(age, 600.0F, 0.15F, 0.0F), 0.0F);
        }
        {
            p.bone("mouth").position(0.0F, VisualRig.cos(age, 600.0F, 0.15F, 0.0F), 0.0F);
        }
        {
            p.bone("rightArm").rotation(0.0F, 0.0F, VisualRig.cos(age, 500.0F, -7.0F, 75.0F), true);
        }
        {
            p.bone("leftArm").rotation(0.0F, 0.0F, VisualRig.cos(age, 500.0F, 7.0F, 75.0F), true);
        }
        {
            p.bone("rightLeg").rotation(-0.3290232F, -7.4928207F, 2.5215447F, true);
        }
        {
            p.bone("leftLeg").rotation(-0.3290232F, 7.4928F, -2.5215F, true);
        }
    }

}
