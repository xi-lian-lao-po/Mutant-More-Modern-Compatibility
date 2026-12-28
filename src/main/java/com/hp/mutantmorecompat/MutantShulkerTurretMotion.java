package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantShulkerTurretMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "IDLE" -> idle(p,age,time,speed);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("head").position(0.0F, -1.5F + VisualRig.cos(age, 200.0F, 0.1F, 25.0F), 0.0F);
            p.bone("head").rotation( -VisualRig.cos(age, 200.0F, 1.0F, 75.0F), -VisualRig.cos(age, 200.0F, -1.0F, 125.0F), VisualRig.cos(age, 200.0F, 1.0F, 25.0F), true);
        }
        {
            p.bone("head2").position(0.0F, -1.5F + VisualRig.cos(age, 200.0F, 0.5F, 50.0F), 0.0F);
            p.bone("head2").rotation( -VisualRig.cos(age, 100.0F, 2.5F, 125.0F), -VisualRig.cos(age, 100.0F, -2.5F, 25.0F), VisualRig.cos(age, 100.0F, 2.5F, 75.0F), true);
        }
        {
            p.bone("head3").position(0.0F, -1.5F + VisualRig.cos(age, 100.0F, 0.5F, 50.0F), 0.0F);
            p.bone("head3").rotation( -VisualRig.cos(age, 100.0F, 2.5F, 75.0F), -VisualRig.cos(age, 100.0F, -2.5F, 125.0F), VisualRig.cos(age, 100.0F, 2.5F, 25.0F), true);
        }
        {
            p.bone("upperShell1").position(0.0F, 3.0F, 0.0F);
        }
        {
            p.bone("upperShell2").position(0.0F, 3.0F, 0.0F);
        }
        {
            p.bone("upperShell3").position(0.0F, 3.0F, 0.0F);
        }
    }

}
