package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantBlazeMotion {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "INTRO" -> intro(p,age,time,speed);
            case "IDLE" -> idle(p,age,time,speed);
            case "ROD_SHOT_MATH" -> rod_shot_math(p,age,time,speed);
            case "STUNNED" -> stunned(p,age,time,speed);
            case "DEATH_MATH" -> death_math(p,age,time,speed);
        }
    }

    private static void intro(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, speed * 2.0F + VisualRig.cos(age, 250.0F, 0.5F, 125.0F), -speed * 2.0F);
            float fade = time >= 1.0F ? Math.min((time - 1.0F) / 0.25F, 1.0F) : 0.0F;
            p.bone("everything").rotation(0.0F, 0.0F, Mth.lerp(fade, VisualRig.cos(age, 6000.0F, -0.5F, 0.0F), 0.0F), true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, 50.0F);
            float baseRotX = -VisualRig.cos(age, 250.0F, -3.5F, -50.0F);
            float baseRotZ = VisualRig.cos(age, 250.0F, -3.5F, 50.0F);
            float shakeZ = VisualRig.cos(age, 6000.0F, -1.5F, 0.0F);
            float animPosY;
            if (time < 0.5F) {
                animPosY = Mth.lerp(time / 0.5F, 0.0F, 8.0F);
            } else if (time < 0.75F) {
                animPosY = 8.0F;
            } else if (time < 1.125F) {
                animPosY = Mth.lerp((time - 0.75F) / 0.375F, 8.0F, -2.0F);
            } else if (time < 1.25F) {
                animPosY = Mth.lerp((time - 1.125F) / 0.125F, -2.0F, 0.0F);
            } else {
                animPosY = 0.0F;
            } float animRotX;
            if (time < 0.5F) {
                animRotX = Mth.lerp(time / 0.5F, 0.0F, -22.5F);
            } else if (time < 0.75F) {
                animRotX = -22.5F;
            } else if (time < 1.125F) {
                animRotX = Mth.lerp((time - 0.75F) / 0.375F, -22.5F, 0.0F);
            } else {
                animRotX = 0.0F;
            } float animRotZ;
            if (time < 0.5F) {
                animRotZ = baseRotZ;
            } else if (time < 1.125F) {
                animRotZ = shakeZ;
            } else {
                animRotZ = baseRotZ;
            } p.bone("head").position(0.0F, basePosY + animPosY, 0.0F);
            p.bone("head").rotation(baseRotX + animRotX, 0.0F, animRotZ, true);
        }
        {
            p.bone("rodLayer1Rot").rotation(-speed * 5.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("rodLayer1").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 75.0F), 0.0F);
            float yRotSpeed;
            if (time < 1.0F) {
                yRotSpeed = 300.0F;
            } else if (time < 1.25F) {
                float progress = (time - 1.0F) / 0.25F;
            yRotSpeed = Mth.lerp(progress, 300.0F, 150.0F);
            } else {
                yRotSpeed = 150.0F;
            } p.bone("rodLayer1").rotation(0.0F, -age * yRotSpeed, VisualRig.cos(age, 250.0F, -5.0F, 0.0F), true);
        }
        {
            p.bone("rodLayer2Rot").position(0.0F, 0.0F, speed * 2.0F);
            p.bone("rodLayer2Rot").rotation(-speed * 7.5F, 0.0F, 0.0F, true);
        }
        {
            p.bone("rodLayer2").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, -25.0F), 0.0F);
            float yRotSpeed;
            if (time < 1.0F) {
                yRotSpeed = 250.0F;
            } else if (time < 1.25F) {
                float progress = (time - 1.0F) / 0.25F;
            yRotSpeed = Mth.lerp(progress, 250.0F, 125.0F);
            } else {
                yRotSpeed = 125.0F;
            } p.bone("rodLayer2").rotation(0.0F, age * yRotSpeed, VisualRig.cos(age, 250.0F, -5.0F, 100.0F), true);
        }
        {
            p.bone("rodLayer3Rot").position(0.0F, 0.0F, speed * 5.0F);
            p.bone("rodLayer3Rot").rotation(-speed * 10.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("rodLayer3").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, -75.0F), 0.0F);
            float yRotSpeed;
            if (time < 0.875F) {
                yRotSpeed = 200.0F;
            } else if (time < 1.25F) {
                float progress = (time - 0.875F) / 0.375F;
            yRotSpeed = Mth.lerp(progress, 200.0F, 100.0F);
            } else {
                yRotSpeed = 100.0F;
            } p.bone("rodLayer3").rotation(0.0F, age * yRotSpeed, VisualRig.cos(age, 250.0F, 7.5F, 75.0F), true);
        }
        {
            p.bone("shieldLayer1Rot").position(0.0F, 0.0F, speed * 4.0F);
            p.bone("shieldLayer1Rot").rotation(-speed * 8.75F, 0.0F, 0.0F, true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, -50.0F);
            float animPosY;
            if (time < 0.5F) {
                animPosY = Mth.lerp(time / 0.5F, 0.0F, 21.0F);
            } else if (time < 1.0F) {
                animPosY = Mth.lerp((time - 0.5F) / 0.5F, 21.0F, 0.0F);
            } else {
                animPosY = 0.0F;
            } p.bone("shieldLayer1").position(0.0F, basePosY + animPosY, 0.0F);
            p.bone("shieldLayer1").rotation(-VisualRig.cos(age, 250.0F, 15.0F, 50.0F), -age * 250.0F, 0.0F, true);
        }
        {
            p.bone("shieldLayer2Rot").position(0.0F, 0.0F, speed);
            p.bone("shieldLayer2Rot").rotation(-speed * 6.25F, 0.0F, 0.0F, true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, 25.0F);
            float animPosY;
            if (time < 0.25F) {
                animPosY = Mth.lerp(time / 0.25F, 0.0F, -19.0F);
            } else if (time < 0.625F) {
                animPosY = -19.0F;
            } else if (time < 1.0F) {
                animPosY = Mth.lerp((time - 0.625F) / 0.375F, -19.0F, 6.0F);
            } else if (time < 1.25F) {
                animPosY = Mth.lerp((time - 1.0F) / 0.25F, 6.0F, 0.0F);
            } else {
                animPosY = 0.0F;
            } float rotProgress;
            if (time < 0.5F) {
                rotProgress = 0.0F;
            } else if (time < 1.0F) {
                rotProgress = (time - 0.5F) / 0.5F;
            } else {
                rotProgress = 1.0F;
            } p.bone("shieldLayer2").position(0.0F, basePosY + animPosY, 0.0F);
            p.bone("shieldLayer2").rotation( -VisualRig.cos(age, 250.0F, -10.0F, 25.0F) * rotProgress, age * 250.0F * rotProgress, 0.0F, true);
        }
        {
            p.bone("coreParts").position(0.0F, 0.0F, speed * 1.5F);
        }
        {
            float pulsing = 1.0F + VisualRig.cos(age, 1000.0F, 0.25F, 0.0F);
            float scale;
            if (time < 1.125F) {
                scale = pulsing;
            } else if (time < 1.25F) {
                scale = Mth.lerp((time - 1.125F) / 0.125F, pulsing, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("core").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 0.0F), 0.0F);
            p.bone("core").rotation(-age * 200.0F, -age * 250.0F, 0.0F, true);
            p.bone("core").uniformScale(scale);
        }
        {
            p.bone("coreExterior").rotation(0.0F, age * 100.0F, age * 100.0F, true);
        }
        {
            p.bone("coreRings").rotation(0.0F, age * 200.0F, VisualRig.cos(age, 250.0F, -25.0F, -50.0F), true);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position( 0.0F, speed * 2.0F + VisualRig.cos(age, 250.0F, 0.5F, 125.0F), -speed * 2.0F);
        }
        {
            p.bone("head").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 50.0F), 0.0F);
            p.bone("head").rotation( -VisualRig.cos(age, 250.0F, -3.5F, -50.0F), 0.0F, VisualRig.cos(age, 250.0F, -3.5F, 50.0F), true);
        }
        {
            p.bone("rodLayer1").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 75.0F), 0.0F);
            p.bone("rodLayer1").rotation( 0.0F, !p.dying && !p.firing ? -age * 150.0F : 0.0F, VisualRig.cos(age, 250.0F, -5.0F, 0.0F), true);
        }
        {
            p.bone("rodLayer2").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, -25.0F), 0.0F);
            p.bone("rodLayer2").rotation( 0.0F, p.dying ? 0.0F : age * 125.0F, VisualRig.cos(age, 250.0F, -5.0F, 100.0F), true);
        }
        {
            p.bone("rodLayer3").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, -75.0F), 0.0F);
            p.bone("rodLayer3").rotation( 0.0F, p.dying ? 0.0F : age * 100.0F, VisualRig.cos(age, 250.0F, 7.5F, 75.0F), true);
        }
        {
            p.bone("shieldLayer1").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, -50.0F), 0.0F);
            p.bone("shieldLayer1").rotation(-VisualRig.cos(age, 250.0F, 15.0F, 50.0F), -age * 250.0F, 0.0F, true);
        }
        {
            p.bone("shieldLayer2").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 25.0F), 0.0F);
            p.bone("shieldLayer2").rotation(-VisualRig.cos(age, 250.0F, -10.0F, 25.0F), age * 250.0F, 0.0F, true);
        }
        {
            p.bone("core").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 0.0F), 0.0F);
            p.bone("core").rotation(-age * 200.0F, -age * 250.0F, 0.0F, true);
        }
        {
            p.bone("coreExterior").rotation(0.0F, age * 100.0F, age * 100.0F, true);
        }
        {
            p.bone("coreRings").rotation(0.0F, age * 200.0F, VisualRig.cos(age, 250.0F, -25.0F, -50.0F), true);
        }
        {
            p.bone("rodLayer3Rot").position(0.0F, 0.0F, speed * 5.0F);
            p.bone("rodLayer3Rot").rotation(-speed * 10.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("coreParts").position(0.0F, 0.0F, speed * 1.5F);
        }
        {
            p.bone("rodLayer2Rot").position(0.0F, 0.0F, speed * 2.0F);
            p.bone("rodLayer2Rot").rotation(-speed * 7.5F, 0.0F, 0.0F, true);
        }
        {
            p.bone("rodLayer1Rot").rotation(-speed * 5.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("shieldLayer2Rot").position(0.0F, 0.0F, speed * 1.0F);
            p.bone("shieldLayer2Rot").rotation(-speed * 6.25F, 0.0F, 0.0F, true);
        }
        {
            p.bone("shieldLayer1Rot").position(0.0F, 0.0F, speed * 4.0F);
            p.bone("shieldLayer1Rot").rotation(-speed * 8.75F, 0.0F, 0.0F, true);
        }
    }

    private static void rod_shot_math(VisualRig p,float age,float time,float speed) {
        {
            float rotSpeed;
            if (time < 1.5F) {
                rotSpeed = 150.0F;
            } else if (time < 3.5F) {
                rotSpeed = Mth.lerp((time - 1.5F) / 2.0F, 300.0F, 600.0F);
            } else if (time < 4.5F) {
                rotSpeed = 300.0F;
            } else {
                rotSpeed = 150.0F;
            } p.bone("rodLayer1").rotation(0.0F, -age * rotSpeed, 0.0F, true);
        }
        {
            shotRodRotation(p.bone("rodRotation"), time, 250.0F, 10.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation2"), time, 100.0F, 15.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation3"), time, 20.0F, 100.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation4"), time, 5.0F, 50.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation5"), time, 50.0F, 100.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation6"), time, 500.0F, 15.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation7"), time, 1000.0F, 10.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation8"), time, 10.0F, 10.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation9"), time, 400.0F, 15.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation10"), time, 300.0F, 150.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation11"), time, 500.0F, 50.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation12"), time, 50.0F, 250.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation13"), time, 200.0F, 5.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation14"), time, 300.0F, 50.0F);
        }
        {
            shotRodRotation(p.bone("rodRotation15"), time, 400.0F, 100.0F);
        }
    }

    private static void stunned(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, speed * 2.0F + VisualRig.cos(age, 250.0F, 0.5F, 125.0F), -speed * 2.0F);
            float zRot;
            if (time < 8.5F) {
                zRot = 0.0F;
            } else if (time < 9.0F) {
                zRot = VisualRig.cos(age, 5000.0F, -2.0F, 50.0F);
            } else if (time < 9.0833F) {
                zRot = Mth.lerp(1.0F - (time - 9.0F) / 0.0833F, VisualRig.cos(age, 5000.0F, -2.0F, 50.0F), 0.0F);
            } else {
                zRot = 0.0F;
            } p.bone("everything").rotation(0.0F, 0.0F, zRot, true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, 50.0F);
            float baseRotX = -VisualRig.cos(age, 250.0F, -3.5F, -50.0F);
            float baseRotZ = VisualRig.cos(age, 250.0F, -3.5F, 50.0F);
            float yPos;
            if (time < 0.375F) {
                yPos = basePosY + Mth.lerp(time / 0.375F, 0.0F, 3.0F);
            } else if (time < 0.875F) {
                yPos = basePosY + Mth.lerp((time - 0.375F) / 0.5F, 3.0F, -5.0F);
            } else if (time < 7.25F) {
                yPos = basePosY - 5.0F;
            } else if (time < 8.25F) {
                yPos = basePosY + Mth.lerp(time - 7.25F, -5.0F, 0.0F);
            } else if (time < 8.875F) {
                yPos = Mth.lerp((time - 8.25F) / 0.625F, basePosY, -0.5F);
            } else if (time < 9.25F) {
                yPos = Mth.lerp((time - 8.875F) / 0.375F, -0.5F, basePosY + 7.0F);
            } else if (time < 9.625F) {
                yPos = basePosY + 7.0F;
            } else if (time < 10.0F) {
                yPos = Mth.lerp((time - 9.625F) / 0.375F, basePosY + 7.0F, basePosY);
            } else {
                yPos = basePosY;
            } float zPos;
            if (time < 0.375F) {
                zPos = Mth.lerp(time / 0.375F, 0.0F, 3.0F);
            } else if (time < 0.875F) {
                zPos = Mth.lerp((time - 0.375F) / 0.5F, 3.0F, -2.0F);
            } else if (time < 7.25F) {
                zPos = -2.0F;
            } else if (time < 8.25F) {
                zPos = Mth.lerp(time - 7.25F, -2.0F, 0.0F);
            } else {
                zPos = 0.0F;
            } float animRotX;
            if (time < 0.5F) {
                animRotX = Mth.lerp(time / 0.5F, 0.0F, -15.0F);
            } else if (time < 1.0F) {
                animRotX = Mth.lerp((time - 0.5F) / 0.5F, -15.0F, 25.0F);
            } else if (time < 7.25F) {
                animRotX = 25.0F;
            } else if (time < 8.0F) {
                animRotX = Mth.lerp((time - 7.25F) / 0.75F, 25.0F, 0.0F);
            } else if (time < 8.875F) {
                animRotX = 0.0F;
            } else if (time < 9.375F) {
                animRotX = Mth.lerp((time - 8.875F) / 0.5F, 0.0F, -25.0F);
            } else if (time <= 10.1667F) {
                animRotX = Mth.lerp((time - 9.375F) / 0.79170036F, -25.0F, 0.0F);
            } else {
                animRotX = 0.0F;
            } float zRot;
            if (time < 9.375F) {
                zRot = baseRotZ;
            } else if (time <= 10.1667F) {
                float shakeFade = 1.0F - (time - 9.375F) / 0.79170036F;
            zRot = Mth.lerp(shakeFade, baseRotZ, VisualRig.cos(age, 5000.0F, -2.0F, 50.0F));
            } else {
                zRot = baseRotZ;
            } p.bone("head").position(0.0F, yPos, zPos);
            p.bone("head").rotation(baseRotX + animRotX, 0.0F, zRot, true);
        }
        {
            p.bone("rodLayer1Rot").rotation(-speed * 5.0F, 0.0F, 0.0F, true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, 75.0F);
            float yPos;
            if (time < 0.375F) {
                yPos = basePosY + Mth.lerp(time / 0.375F, 0.0F, 3.0F);
            } else if (time < 1.125F) {
                yPos = basePosY + Mth.lerp((time - 0.375F) / 0.75F, 3.0F, -7.0F);
            } else if (time < 7.25F) {
                yPos = basePosY - 7.0F;
            } else if (time < 8.0F) {
                yPos = basePosY + Mth.lerp((time - 7.25F) / 0.75F, -7.0F, 0.0F);
            } else {
                yPos = basePosY;
            } float yRotSpeed;
            if (time < 1.5F) {
                yRotSpeed = Mth.lerp(time / 1.5F, 150.0F, 50.0F);
            } else if (time < 9.0417F) {
                yRotSpeed = 50.0F;
            } else if (time < 9.0833F) {
                yRotSpeed = Mth.lerp((time - 9.0417F) / 0.0416F, 50.0F, 150.0F);
            } else {
                yRotSpeed = 150.0F;
            } float zRotScale;
            if (time < 1.5F) {
                zRotScale = 1.0F - time / 1.5F;
            } else if (time < 9.0417F) {
                zRotScale = 0.0F;
            } else if (time < 9.0833F) {
                zRotScale = (time - 9.0417F) / 0.0416F;
            } else {
                zRotScale = 1.0F;
            } p.bone("rodLayer1").position(0.0F, yPos, 0.0F);
            p.bone("rodLayer1").rotation(0.0F, -age * yRotSpeed, VisualRig.cos(age, 250.0F, -5.0F, 0.0F) * zRotScale, true);
        }
        {
            p.bone("rodLayer2Rot").position(0.0F, 0.0F, speed * 2.0F);
            p.bone("rodLayer2Rot").rotation(-speed * 7.5F, 0.0F, 0.0F, true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, -25.0F);
            float yPos;
            if (time < 0.5F) {
                yPos = basePosY + Mth.lerp(time / 0.5F, 0.0F, 2.0F);
            } else if (time < 1.25F) {
                yPos = basePosY + Mth.lerp((time - 0.5F) / 0.75F, 2.0F, -7.0F);
            } else if (time < 7.125F) {
                yPos = basePosY - 7.0F;
            } else if (time < 7.875F) {
                yPos = basePosY + Mth.lerp((time - 7.125F) / 0.75F, -7.0F, 0.0F);
            } else {
                yPos = basePosY;
            } float yRotSpeed;
            if (time < 1.5F) {
                yRotSpeed = Mth.lerp(time / 1.5F, 125.0F, 40.0F);
            } else if (time < 9.0417F) {
                yRotSpeed = 40.0F;
            } else if (time < 9.0833F) {
                yRotSpeed = Mth.lerp((time - 9.0417F) / 0.0416F, 40.0F, 125.0F);
            } else {
                yRotSpeed = 125.0F;
            } float zRotScale;
            if (time < 1.5F) {
                zRotScale = 1.0F - time / 1.5F;
            } else if (time < 9.0417F) {
                zRotScale = 0.0F;
            } else if (time < 9.0833F) {
                zRotScale = (time - 9.0417F) / 0.0416F;
            } else {
                zRotScale = 1.0F;
            } p.bone("rodLayer2").position(0.0F, yPos, 0.0F);
            p.bone("rodLayer2").rotation(0.0F, age * yRotSpeed, VisualRig.cos(age, 250.0F, -5.0F, 100.0F) * zRotScale, true);
        }
        {
            p.bone("rodLayer3Rot").position(0.0F, 0.0F, speed * 5.0F);
            p.bone("rodLayer3Rot").rotation(-speed * 10.0F, 0.0F, 0.0F, true);
        }
        {
            float basePosY = VisualRig.cos(age, 250.0F, 0.5F, -75.0F);
            float yPos;
            if (time < 0.75F) {
                yPos = basePosY + Mth.lerp(time / 0.75F, 0.0F, -5.0F);
            } else if (time < 7.0F) {
                yPos = basePosY - 5.0F;
            } else if (time < 7.75F) {
                yPos = basePosY + Mth.lerp((time - 7.0F) / 0.75F, -5.0F, 0.0F);
            } else {
                yPos = basePosY;
            } float yRotSpeed;
            if (time < 1.5F) {
                yRotSpeed = Mth.lerp(time / 1.5F, 100.0F, 30.0F);
            } else if (time < 9.0417F) {
                yRotSpeed = 30.0F;
            } else if (time < 9.0833F) {
                yRotSpeed = Mth.lerp((time - 9.0417F) / 0.0416F, 30.0F, 100.0F);
            } else {
                yRotSpeed = 100.0F;
            } float zRotScale;
            if (time < 1.5F) {
                zRotScale = 1.0F - time / 1.5F;
            } else if (time < 9.0417F) {
                zRotScale = 0.0F;
            } else if (time < 9.0833F) {
                zRotScale = (time - 9.0417F) / 0.0416F;
            } else {
                zRotScale = 1.0F;
            } p.bone("rodLayer3").position(0.0F, yPos, 0.0F);
            p.bone("rodLayer3").rotation(0.0F, age * yRotSpeed, VisualRig.cos(age, 250.0F, 7.5F, 75.0F) * zRotScale, true);
        }
        {
            p.bone("shieldLayer1Rot").position(0.0F, 0.0F, speed * 4.0F);
            p.bone("shieldLayer1Rot").rotation(-speed * 8.75F, 0.0F, 0.0F, true);
        }
        {
            float baseRotX = -VisualRig.cos(age, 250.0F, 15.0F, 50.0F);
            float baseRotY = -age * 250.0F;
            float xRot;
            float yRot;
            if (time < 1.0F) {
                xRot = Mth.lerp(time, baseRotX, 0.0F);
            yRot = Mth.lerp(time, baseRotY, 120.0F);
            } else if (time < 9.0417F) {
                xRot = 0.0F;
            yRot = 120.0F;
            } else if (time < 9.0833F) {
                xRot = Mth.lerp((time - 9.0417F) / 0.0416F, 0.0F, baseRotX);
            yRot = Mth.lerp((time - 9.0417F) / 0.0416F, 120.0F, baseRotY);
            } else {
                xRot = baseRotX;
            yRot = baseRotY;
            } p.bone("shieldLayer1").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, -50.0F), 0.0F);
            p.bone("shieldLayer1").rotation(xRot, yRot, 0.0F, true);
        }
        {
            stunnedShieldScale(p.bone("shield"), time);
        }
        {
            stunnedShieldScale(p.bone("shield2"), time);
        }
        {
            stunnedShieldScale(p.bone("shield3"), time);
        }
        {
            stunnedShieldScale(p.bone("shield4"), time);
        }
        {
            stunnedShieldScale(p.bone("shield5"), time);
        }
        {
            stunnedShieldScale(p.bone("shield6"), time);
        }
        {
            stunnedShieldScale(p.bone("shield7"), time);
        }
        {
            p.bone("shieldLayer2Rot").position(0.0F, 0.0F, speed);
            p.bone("shieldLayer2Rot").rotation(-speed * 6.25F, 0.0F, 0.0F, true);
        }
        {
            float baseRotX = -VisualRig.cos(age, 250.0F, -10.0F, 25.0F);
            float baseRotY = age * 250.0F;
            float xRot;
            float yRot;
            if (time < 1.0F) {
                xRot = Mth.lerp(time, baseRotX, 0.0F);
            yRot = Mth.lerp(time, baseRotY, -180.0F);
            } else if (time < 9.0417F) {
                xRot = 0.0F;
            yRot = -180.0F;
            } else if (time < 9.0833F) {
                xRot = Mth.lerp((time - 9.0417F) / 0.0416F, 0.0F, baseRotX);
            yRot = Mth.lerp((time - 9.0417F) / 0.0416F, -180.0F, baseRotY);
            } else {
                xRot = baseRotX;
            yRot = baseRotY;
            } p.bone("shieldLayer2").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 25.0F), 0.0F);
            p.bone("shieldLayer2").rotation(xRot, yRot, 0.0F, true);
        }
        {
            stunnedShieldScale(p.bone("shield2"), time);
        }
        {
            stunnedShieldScale(p.bone("shield3"), time);
        }
        {
            stunnedShieldScale(p.bone("shield4"), time);
        }
        {
            stunnedShieldScale(p.bone("shield5"), time);
        }
        {
            stunnedShieldScale(p.bone("shield6"), time);
        }
        {
            stunnedShieldScale(p.bone("shield7"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation2"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation3"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation4"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation5"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation6"), time);
        }
        {
            stunnedRodPosition(p.bone("shieldRotation7"), time);
        }
        {
            float yPos;
            if (time < 0.5F) {
                yPos = Mth.lerp(time / 0.5F, 0.0F, -8.0F);
            } else if (time < 7.0F) {
                yPos = -8.0F;
            } else if (time < 8.0F) {
                yPos = Mth.lerp(time - 7.0F, -8.0F, 0.0F);
            } else {
                yPos = 0.0F;
            } p.bone("coreParts").position(0.0F, yPos, speed * 1.5F);
        }
        {
            float xRotSpeed;
            float yRotSpeed;
            if (time < 1.0F) {
                xRotSpeed = 200.0F;
            yRotSpeed = 250.0F;
            } else if (time < 9.0833F) {
                xRotSpeed = 100.0F;
            yRotSpeed = 125.0F;
            } else if (time < 9.125F) {
                xRotSpeed = Mth.lerp((time - 9.0833F) / 0.041700363F, 100.0F, 200.0F);
            yRotSpeed = Mth.lerp((time - 9.0833F) / 0.041700363F, 125.0F, 250.0F);
            } else {
                xRotSpeed = 200.0F;
            yRotSpeed = 250.0F;
            } p.bone("core").position(0.0F, VisualRig.cos(age, 250.0F, 0.5F, 0.0F), 0.0F);
            p.bone("core").rotation(-age * xRotSpeed, -age * yRotSpeed, 0.0F, true);
            float scale;
            if (time < 7.75F) {
                scale = 1.0F;
            } else if (time < 9.0F) {
                scale = Mth.lerp((time - 7.75F) / 1.25F, 1.0F, 0.5F);
            } else if (time < 9.125F) {
                scale = Mth.lerp((time - 9.0F) / 0.125F, 0.5F, 1.75F);
            } else if (time < 9.25F) {
                scale = 1.75F;
            } else if (time < 9.5F) {
                scale = Mth.lerp((time - 9.25F) / 0.25F, 1.75F, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("core").uniformScale(scale);
        }
        {
            float yRotSpeed;
            float xRotSpeed;
            if (time < 1.0F) {
                yRotSpeed = -100.0F;
            xRotSpeed = 100.0F;
            } else if (time < 9.0833F) {
                yRotSpeed = -50.0F;
            xRotSpeed = 50.0F;
            } else if (time < 9.125F) {
                float progress = (time - 9.0833F) / 0.041700363F;
            yRotSpeed = Mth.lerp(progress, -50.0F, -100.0F);
            xRotSpeed = Mth.lerp(progress, 50.0F, 100.0F);
            } else {
                yRotSpeed = -100.0F;
            xRotSpeed = 100.0F;
            } p.bone("coreExterior").rotation(0.0F, age * yRotSpeed, age * xRotSpeed, true);
        }
        {
            p.bone("coreRings").rotation(0.0F, age * 200.0F, VisualRig.cos(age, 250.0F, -25.0F, -50.0F), true);
        }
        {
            stunnedRodPosition(p.bone("rodRotation"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation2"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation3"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation4"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation5"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation6"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation7"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation8"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation9"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation10"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation11"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation12"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation13"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation14"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation15"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation16"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation17"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation18"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation19"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation20"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation21"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation22"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation23"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation24"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation25"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation26"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation27"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation28"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation29"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation30"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation31"), time);
        }
        {
            stunnedRodPosition(p.bone("rodRotation32"), time);
        }
    }

    private static void death_math(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").rotation( 0.0F, 0.0F, VisualRig.cos( age, 5000.0F, time <= 10.0F ? Math.max(0.0F, -3.5F * ((time - 1.0F) / 9.0F)) : 0.0F, 0.0F), true);
        }
        {
            float rotSpeed;
            if (time < 1.0F) {
                rotSpeed = 150.0F;
            } else {
                rotSpeed = Mth.lerp((time - 1.0F) / 9.0F, 150.0F, 600.0F);
            } p.bone("rodLayer1").rotation(0.0F, -age * rotSpeed, 0.0F, true);
        }
        {
            float rotSpeed;
            if (time < 1.0F) {
                rotSpeed = 125.0F;
            } else {
                rotSpeed = Mth.lerp((time - 1.0F) / 9.0F, 125.0F, 500.0F);
            } p.bone("rodLayer2").rotation(0.0F, age * rotSpeed, 0.0F, true);
        }
        {
            float rotSpeed;
            if (time < 1.0F) {
                rotSpeed = 100.0F;
            } else {
                rotSpeed = Mth.lerp((time - 1.0F) / 9.0F, 100.0F, 400.0F);
            } p.bone("rodLayer3").rotation(0.0F, age * rotSpeed, 0.0F, true);
        }
    }



   private static void shotRodRotation(VisualRig.Bone b, float time, float xStartSpeed, float zStartSpeed) {
      float xRotSpeed = time < 1.5F
         ? time / 1.5F * xStartSpeed
         : (time < 5.0F ? Mth.lerp((time - 1.5F) / 3.5F, xStartSpeed, 400.0F) : 0.0F);
      float zRotSpeed = time < 1.5F
         ? time / 1.5F * zStartSpeed
         : (time < 5.0F ? Mth.lerp((time - 1.5F) / 3.5F, zStartSpeed, 100.0F) : 0.0F);
      b.rotation(-time * xRotSpeed, 0.0F, VisualRig.cos(time, zRotSpeed, -50.0F, 0.0F), true);
   }

   private static void stunnedShieldScale(VisualRig.Bone b, float time) {
      float scale;
      if (time < 1.0F) {
         scale = 1.0F;
      } else if (time < 1.125F) {
         scale = Mth.lerp((time - 1.0F) / 0.125F, 1.0F, 1.25F);
      } else if (time < 1.25F) {
         scale = Mth.lerp((time - 1.125F) / 0.125F, 1.25F, 0.0F);
      } else if (time < 7.75F) {
         scale = 0.0F;
      } else if (time < 7.875F) {
         scale = Mth.lerp((time - 7.75F) / 0.125F, 0.0F, 1.25F);
      } else if (time < 8.0F) {
         scale = Mth.lerp((time - 7.875F) / 0.125F, 1.25F, 1.0F);
      } else {
         scale = 1.0F;
      }

      b.uniformScale(scale);
   }

   private static void stunnedRodPosition(VisualRig.Bone b, float time) {
      float zPos;
      if (time < 7.75F) {
         zPos = 0.0F;
      } else if (time < 9.0F) {
         zPos = Mth.lerp((time - 7.75F) / 1.25F, 0.0F, 12.0F);
      } else if (time < 9.125F) {
         zPos = Mth.lerp((time - 9.0F) / 0.125F, 12.0F, -13.0F);
      } else if (time < 9.5F) {
         zPos = Mth.lerp((time - 9.125F) / 0.375F, -13.0F, 0.0F);
      } else {
         zPos = 0.0F;
      }

      b.position(0.0F, 0.0F, zPos);
   }
}
