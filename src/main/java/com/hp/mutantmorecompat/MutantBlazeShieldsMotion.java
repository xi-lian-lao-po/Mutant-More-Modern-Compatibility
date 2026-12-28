package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantBlazeShieldsMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "IDLE" -> idle(p,age,time,speed);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, VisualRig.cos(age, 250.0F, 1.5F, -50.0F), 0.0F);
            p.bone("everything").rotation(VisualRig.cos(age, 100.0F, 5.0F, 100.0F), -age * 250.0F, 0.0F, true);
        }
    }

}
