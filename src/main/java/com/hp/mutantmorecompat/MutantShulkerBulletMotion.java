package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantShulkerBulletMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "IDLE" -> idle(p,age,time,speed);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").rotation( -VisualRig.cos(age, 50.0F, 500.0F, 0.0F), -VisualRig.cos(age, 25.0F, 375.0F, 25.0F), VisualRig.cos(age, 10.0F, 180.0F, 125.0F), true);
        }
        {
            p.bone("transparent").uniformScale(1.25F + VisualRig.cos(age, 250.0F, 0.1F, -50.0F));
        }
    }

}
