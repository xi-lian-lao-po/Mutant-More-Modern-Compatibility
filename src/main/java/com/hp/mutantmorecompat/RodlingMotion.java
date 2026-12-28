package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class RodlingMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "IDLE" -> idle(p,age,time,speed);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("head").position(0.0F, speed * 0.5F + VisualRig.cos(age, 250.0F, 1.0F, 100.0F), -speed * 0.5F);
            p.bone("head").rotation( -VisualRig.cos(age, 250.0F, -3.5F, -50.0F), 0.0F, VisualRig.cos(age, 250.0F, -3.5F, 50.0F), true);
        }
        {
            p.bone("coreParts").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 0.0F), speed * 0.5F);
        }
        {
            p.bone("core").rotation(-age * 200.0F, -age * 250.0F, 0.0F, true);
        }
        {
            p.bone("coreRing").rotation(0.0F, age * 350.0F, VisualRig.cos(age, 250.0F, -25.0F, -50.0F), true);
        }
        {
            p.bone("rods").position(0.0F, VisualRig.cos(age, 250.0F, 1.0F, 50.0F), speed * 0.5F);
            p.bone("rods").rotation(0.0F, -age * 300.0F, VisualRig.cos(age, 250.0F, -5.0F, 0.0F), true);
        }
        {
            p.bone("rodRemainsLower").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 0.0F), speed * 2.5F);
            p.bone("rodRemainsLower").rotation( -speed * 40.0F - VisualRig.cos(age, 250.0F, -3.5F, -50.0F), 0.0F, VisualRig.cos(age, 250.0F, 3.5F, 50.0F), true);
        }
        {
            p.bone("rodRemainsUpper").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 75.0F), speed * 2.5F);
            p.bone("rodRemainsUpper").rotation( -speed * 10.0F - VisualRig.cos(age, 250.0F, 3.5F, -50.0F), 0.0F, VisualRig.cos(age, 250.0F, -3.5F, 50.0F), true);
        }
    }

}
