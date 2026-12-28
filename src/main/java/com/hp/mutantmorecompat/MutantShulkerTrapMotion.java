package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantShulkerTrapMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "AIRBORNE" -> airborne(p,age,time,speed);
            case "IDLE" -> idle(p,age,time,speed);
        }
    }

    private static void airborne(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").rotation(-age * 500.0F, -age * 300.0F, 0.0F, true);
        }
        {
            p.bone("side1").rotation(-40.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("side2").rotation(40.0F, 0.0F, 0.0F, true);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("head").position(0.0F, VisualRig.cos(time, 100.0F, 0.5F, 50.0F), 0.0F);
            p.bone("head").rotation(0.0F, -time * 100.0F, 0.0F, true);
        }
    }

}
