package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantShulkerMotion1 {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "IDLE" -> idle(p,age,time,speed);
            case "IDLE_RARE" -> idle_rare(p,age,time,speed);
            case "SPINNING" -> spinning(p,age,time,speed);
            case "WALK" -> walk(p,age,time,speed);
        }
    }

    private static void idle(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, 9.0F, 0.0F);
        }
        {
            p.bone("box").position(0.0F, VisualRig.cos(age, 100.0F, 1.0F, 0.0F), 0.0F);
            p.bone("box").rotation( -(2.5F + VisualRig.cos(age, 100.0F, 1.5F, 125.0F)), -VisualRig.cos(age, 100.0F, 1.0F, 100.0F), VisualRig.cos(age, 100.0F, 1.0F, 75.0F), true);
        }
        {
            p.bone("head").position(0.0F, -1.5F + VisualRig.cos(age, 100.0F, 0.5F, 50.0F), 0.0F);
            p.bone("head").rotation( -VisualRig.cos(age, 100.0F, 2.5F, 75.0F), -VisualRig.cos(age, 100.0F, -2.5F, 125.0F), VisualRig.cos(age, 100.0F, 2.5F, 25.0F), true);
        }
        {
            p.bone("uppershell").position(0.0F, -5.0F + VisualRig.cos(age, 100.0F, 0.5F, -50.0F), 0.0F);
            p.bone("uppershell").rotation(-VisualRig.cos(age, 100.0F, 1.5F, 50.0F), 0.0F, 0.0F, true);
        }
        {
            p.bone("legright1").position(0.0F, VisualRig.cos(age, 100.0F, 1.0F, 0.0F), 0.0F);
            p.bone("legright1").rotation(-24.7851F, 38.8447F, -36.3602F + VisualRig.cos(age, 100.0F, -5.0F, 0.0F), true);
        }
        {
            p.bone("legright1joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legright1joint2").rotation( -(50.0F + VisualRig.cos(age, 100.0F, -3.0F, 0.0F)), 0.0F, VisualRig.cos(age, 100.0F, -5.0F, 0.0F), true);
        }
        {
            p.bone("legright2").position(0.0F, VisualRig.cos(age, 100.0F, 1.0F, 25.0F), 0.0F);
            p.bone("legright2").rotation(24.7851F, -38.8447F, -36.3602F + VisualRig.cos(age, 100.0F, -5.0F, 25.0F), true);
        }
        {
            p.bone("legright2joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legright2joint2").rotation( -(50.0F + VisualRig.cos(age, 100.0F, -3.0F, 25.0F)), 0.0F, VisualRig.cos(age, 100.0F, 5.0F, 25.0F), true);
        }
        {
            p.bone("legleft1").position(0.0F, VisualRig.cos(age, 100.0F, 1.0F, -25.0F), 0.0F);
            p.bone("legleft1").rotation(-24.78507F, -38.84468F, 36.3602F + VisualRig.cos(age, 100.0F, 5.0F, -25.0F), true);
        }
        {
            p.bone("legleft1joint1").rotation(0.0F, 0.0F, 90.0F, true);
        }
        {
            p.bone("legleft1joint2").rotation( -(50.0F + VisualRig.cos(age, 100.0F, -3.0F, -25.0F)), 0.0F, VisualRig.cos(age, 100.0F, 5.0F, -25.0F), true);
        }
        {
            p.bone("legleft2").position(0.0F, VisualRig.cos(age, 100.0F, 1.0F, 50.0F), 0.0F);
            p.bone("legleft2").rotation(24.7851F, 38.8447F, 36.3602F + VisualRig.cos(age, 100.0F, 5.0F, 50.0F), true);
        }
        {
            p.bone("legleft2joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legleft2joint2").rotation( -(50.0F + VisualRig.cos(age, 100.0F, -3.0F, 50.0F)), 0.0F, VisualRig.cos(age, 100.0F, -5.0F, 50.0F), true);
        }
    }

    private static void idle_rare(VisualRig p,float age,float time,float speed) {
        {
            float animTime = time;
            float ageSeconds = age;
            float boxRotXSlowWave = VisualRig.cos(ageSeconds, 100.0F, 1.5F, 125.0F);
            float boxRotXFastWave = VisualRig.cos(ageSeconds, 750.0F, 1.0F, 125.0F);
            float boxRotYWave = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 100.0F);
            float boxRotZWave = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 75.0F);
            float boxBasePosY = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 0.0F);
            float boxRotX;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            float startRot = 2.5F + boxRotXSlowWave;
            float endRot = -2.5F + boxRotXSlowWave;
            boxRotX = Mth.lerp(progress, startRot, endRot);
            } else if (animTime < 0.625F) {
                boxRotX = -2.5F + boxRotXSlowWave;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            float startRot = -2.5F + boxRotXSlowWave;
            float endRot = 15.0F + boxRotXFastWave;
            boxRotX = Mth.lerp(progress, startRot, endRot);
            } else if (animTime < 1.75F) {
                boxRotX = 15.0F + boxRotXFastWave;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            float startRot = 15.0F + boxRotXFastWave;
            float endRot = 2.5F + boxRotXSlowWave;
            boxRotX = Mth.lerp(progress, startRot, endRot);
            } else {
                boxRotX = 2.5F + boxRotXSlowWave;
            } float boxPosY;
            if (animTime < 0.625F) {
                boxPosY = boxBasePosY;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            float endPos = 1.0F + boxBasePosY;
            boxPosY = Mth.lerp(progress, boxBasePosY, endPos);
            } else if (animTime < 1.75F) {
                boxPosY = 1.0F + boxBasePosY;
            } else if (animTime < 2.125F) {
                float progress = (animTime - 1.75F) / 0.375F;
            float startPos = 1.0F + boxBasePosY;
            boxPosY = Mth.lerp(progress, startPos, boxBasePosY);
            } else {
                boxPosY = boxBasePosY;
            } float boxPosZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            boxPosZ = Mth.lerp(progress, 0.0F, 1.0F);
            } else if (animTime < 0.625F) {
                boxPosZ = 1.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            boxPosZ = Mth.lerp(progress, 1.0F, -1.0F);
            } else if (animTime < 1.75F) {
                boxPosZ = -1.0F;
            } else if (animTime < 2.125F) {
                float progress = (animTime - 1.75F) / 0.375F;
            boxPosZ = Mth.lerp(progress, -1.0F, 0.0F);
            } else {
                boxPosZ = 0.0F;
            } p.bone("box").position(0.0F, boxPosY, boxPosZ);
            p.bone("box").rotation(-boxRotX, -boxRotYWave, boxRotZWave, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float headBaseRotXWave = VisualRig.cos(ageSeconds, 100.0F, 2.5F, 75.0F);
            float headBaseRotY = VisualRig.cos(ageSeconds, 100.0F, -2.5F, 125.0F);
            float headBaseRotZ = VisualRig.cos(ageSeconds, 100.0F, 2.5F, 25.0F);
            float headBasePosY = -1.5F + VisualRig.cos(ageSeconds, 100.0F, 0.5F, 50.0F);
            float headRotX;
            if (animTime < 0.625F) {
                headRotX = headBaseRotXWave;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            float endRot = -12.5F + headBaseRotXWave;
            headRotX = Mth.lerp(progress, headBaseRotXWave, endRot);
            } else if (animTime < 1.875F) {
                headRotX = -12.5F + headBaseRotXWave;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.875F) / 0.125F;
            float startRot = -12.5F + headBaseRotXWave;
            headRotX = Mth.lerp(progress, startRot, headBaseRotXWave);
            } else {
                headRotX = headBaseRotXWave;
            } p.bone("head").position(0.0F, headBasePosY, 0.0F);
            p.bone("head").rotation(-headRotX, -headBaseRotY, headBaseRotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float upperShellBaseRotXWave = VisualRig.cos(ageSeconds, 100.0F, 1.5F, 50.0F);
            float upperShellFastRotXWave = VisualRig.cos(ageSeconds, 750.0F, 1.0F, 75.0F);
            float upperShellBasePosY = -5.0F + VisualRig.cos(ageSeconds, 100.0F, 0.5F, -50.0F);
            float upperShellRotX;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            upperShellRotX = Mth.lerp(progress, upperShellBaseRotXWave, 0.0F);
            } else if (animTime < 0.625F) {
                upperShellRotX = 0.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            float endRot = -32.5F + upperShellFastRotXWave;
            upperShellRotX = Mth.lerp(progress, 0.0F, endRot);
            } else if (animTime < 1.8333F) {
                upperShellRotX = -32.5F + upperShellFastRotXWave;
            } else if (animTime < 2.25F) {
                float progress = (animTime - 1.8333F) / 0.4167F;
            float startRot = -32.5F + upperShellFastRotXWave;
            upperShellRotX = Mth.lerp(progress, startRot, upperShellBaseRotXWave);
            } else {
                upperShellRotX = upperShellBaseRotXWave;
            } float upperShellPosY;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            upperShellPosY = Mth.lerp(progress, upperShellBasePosY, -9.0F);
            } else if (animTime < 0.625F) {
                upperShellPosY = -9.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            upperShellPosY = Mth.lerp(progress, -9.0F, -4.0F);
            } else if (animTime < 1.8333F) {
                upperShellPosY = -4.0F;
            } else if (animTime < 2.25F) {
                float progress = (animTime - 1.8333F) / 0.4167F;
            upperShellPosY = Mth.lerp(progress, -4.0F, upperShellBasePosY);
            } else {
                upperShellPosY = upperShellBasePosY;
            } float upperShellPosZ;
            if (animTime < 0.625F) {
                upperShellPosZ = 0.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            upperShellPosZ = Mth.lerp(progress, 0.0F, 1.0F);
            } else if (animTime < 1.8333F) {
                upperShellPosZ = 1.0F;
            } else if (animTime < 2.25F) {
                float progress = (animTime - 1.8333F) / 0.4167F;
            upperShellPosZ = Mth.lerp(progress, 1.0F, 0.0F);
            } else {
                upperShellPosZ = 0.0F;
            } p.bone("uppershell").position(0.0F, upperShellPosY, upperShellPosZ);
            p.bone("uppershell").rotation(-upperShellRotX, 0.0F, 0.0F, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float legRight1PosBaseY = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 0.0F);
            float legRight1PosShiftY = VisualRig.cos(ageSeconds, 100.0F, 1.0F, -25.0F);
            float legRight1RotZBase = -36.3602F + VisualRig.cos(ageSeconds, 100.0F, -5.0F, 0.0F);
            float legRight1RotZMid = -39.2406F + VisualRig.cos(ageSeconds, 100.0F, -5.0F, -25.0F);
            float legRight1RotZLow = -26.0614F + VisualRig.cos(ageSeconds, 100.0F, -5.0F, -25.0F);
            float legRight1RotX;
            float legRight1RotY;
            float legRight1RotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legRight1RotX = Mth.lerp(progress, 24.7851F, 26.6849F);
            legRight1RotY = Mth.lerp(progress, -38.8447F, -43.3451F);
            legRight1RotZ = Mth.lerp(progress, legRight1RotZBase, legRight1RotZMid);
            } else if (animTime < 0.625F) {
                legRight1RotX = 26.6849F;
            legRight1RotY = -43.3451F;
            legRight1RotZ = legRight1RotZMid;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legRight1RotX = Mth.lerp(progress, 26.6849F, 17.29758F);
            legRight1RotY = Mth.lerp(progress, -43.3451F, -47.115F);
            legRight1RotZ = Mth.lerp(progress, legRight1RotZMid, legRight1RotZLow);
            } else if (animTime < 1.75F) {
                legRight1RotX = 17.29758F;
            legRight1RotY = -47.115F;
            legRight1RotZ = legRight1RotZLow;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            legRight1RotX = Mth.lerp(progress, 17.29758F, 24.7851F);
            legRight1RotY = Mth.lerp(progress, -47.115F, -38.8447F);
            legRight1RotZ = Mth.lerp(progress, legRight1RotZLow, legRight1RotZBase);
            } else {
                legRight1RotX = 24.7851F;
            legRight1RotY = -38.8447F;
            legRight1RotZ = legRight1RotZBase;
            } float legRight1PosZ;
            float legRight1PosY;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legRight1PosY = Mth.lerp(progress, legRight1PosBaseY, legRight1PosShiftY);
            legRight1PosZ = Mth.lerp(progress, 0.0F, 2.0F);
            } else if (animTime < 0.625F) {
                legRight1PosY = legRight1PosShiftY;
            legRight1PosZ = 2.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legRight1PosY = Mth.lerp(progress, legRight1PosShiftY, -2.0F + legRight1PosShiftY);
            legRight1PosZ = Mth.lerp(progress, 2.0F, -2.0F);
            } else if (animTime < 1.75F) {
                legRight1PosY = -2.0F + legRight1PosShiftY;
            legRight1PosZ = -2.0F;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            legRight1PosY = Mth.lerp(progress, -2.0F + legRight1PosShiftY, legRight1PosBaseY);
            legRight1PosZ = Mth.lerp(progress, -2.0F, 0.0F);
            } else {
                legRight1PosY = legRight1PosBaseY;
            legRight1PosZ = 0.0F;
            } p.bone("legright1").position(0.0F, legRight1PosY, legRight1PosZ);
            p.bone("legright1").rotation(-legRight1RotX, -legRight1RotY, legRight1RotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float baseWaveX = VisualRig.cos(ageSeconds, 100.0F, -3.0F, 0.0F);
            float baseWaveZ = VisualRig.cos(ageSeconds, 100.0F, -5.0F, 0.0F);
            float shiftedWaveX = VisualRig.cos(ageSeconds, 100.0F, -3.0F, -25.0F);
            float shiftedWaveZ = VisualRig.cos(ageSeconds, 100.0F, -5.0F, -25.0F);
            float rotX0 = 50.0F + baseWaveX;
            float rotX05 = 44.9902F + shiftedWaveX;
            float rotY05 = 1.0091F;
            float rotZ05 = -1.1099F + shiftedWaveZ;
            float rotX075 = 62.0081F + shiftedWaveX;
            float rotY075 = 9.4039F;
            float rotZ075 = -6.5342F + shiftedWaveZ;
            float jointRotX;
            float jointRotY;
            float jointRotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            jointRotX = Mth.lerp(progress, rotX0, rotX05);
            jointRotY = Mth.lerp(progress, 0.0F, rotY05);
            jointRotZ = Mth.lerp(progress, baseWaveZ, rotZ05);
            } else if (animTime < 0.625F) {
                jointRotX = rotX05;
            jointRotY = rotY05;
            jointRotZ = rotZ05;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            jointRotX = Mth.lerp(progress, rotX05, rotX075);
            jointRotY = Mth.lerp(progress, rotY05, rotY075);
            jointRotZ = Mth.lerp(progress, rotZ05, rotZ075);
            } else if (animTime < 1.75F) {
                jointRotX = rotX075;
            jointRotY = rotY075;
            jointRotZ = rotZ075;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            jointRotX = Mth.lerp(progress, rotX075, rotX0);
            jointRotY = Mth.lerp(progress, rotY075, 0.0F);
            jointRotZ = Mth.lerp(progress, rotZ075, baseWaveZ);
            } else {
                jointRotX = rotX0;
            jointRotY = 0.0F;
            jointRotZ = baseWaveZ;
            } p.bone("legright1joint2").rotation(-jointRotX, -jointRotY, jointRotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float legRight2WaveZ = VisualRig.cos(ageSeconds, 100.0F, -5.0F, 25.0F);
            float legRight2BasePosY = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 25.0F);
            float legRight2RaisedPosY = 3.0F + legRight2BasePosY;
            float rotZ0 = -36.3602F + legRight2WaveZ;
            float rotZ05 = -35.0554F + legRight2WaveZ;
            float rotZ075 = -55.0457F + legRight2WaveZ;
            float legRight2RotX;
            float legRight2RotY;
            float legRight2RotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legRight2RotX = Mth.lerp(progress, -24.7851F, -23.99189F);
            legRight2RotY = Mth.lerp(progress, 38.8447F, 36.56301F);
            legRight2RotZ = Mth.lerp(progress, rotZ0, rotZ05);
            } else if (animTime < 0.625F) {
                legRight2RotX = -23.99189F;
            legRight2RotY = 36.56301F;
            legRight2RotZ = rotZ05;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legRight2RotX = Mth.lerp(progress, -23.99189F, -35.23202F);
            legRight2RotY = Mth.lerp(progress, 36.56301F, 39.08929F);
            legRight2RotZ = Mth.lerp(progress, rotZ05, rotZ075);
            } else if (animTime < 1.7917F) {
                legRight2RotX = -35.23202F;
            legRight2RotY = 39.08929F;
            legRight2RotZ = rotZ075;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.7917F) / 0.2083F;
            legRight2RotX = Mth.lerp(progress, -35.23202F, -24.7851F);
            legRight2RotY = Mth.lerp(progress, 39.08929F, 38.8447F);
            legRight2RotZ = Mth.lerp(progress, rotZ075, rotZ0);
            } else {
                legRight2RotX = -24.7851F;
            legRight2RotY = 38.8447F;
            legRight2RotZ = rotZ0;
            } float legRight2PosZ;
            float legRight2PosY;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legRight2PosY = legRight2BasePosY;
            legRight2PosZ = Mth.lerp(progress, 0.0F, 1.0F);
            } else if (animTime < 0.625F) {
                legRight2PosY = legRight2BasePosY;
            legRight2PosZ = 1.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legRight2PosY = Mth.lerp(progress, legRight2BasePosY, legRight2RaisedPosY);
            legRight2PosZ = Mth.lerp(progress, 1.0F, -4.0F);
            } else if (animTime < 1.7917F) {
                legRight2PosY = legRight2RaisedPosY;
            legRight2PosZ = -4.0F;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.7917F) / 0.2083F;
            legRight2PosY = Mth.lerp(progress, legRight2RaisedPosY, legRight2BasePosY);
            legRight2PosZ = Mth.lerp(progress, -4.0F, 0.0F);
            } else {
                legRight2PosY = legRight2BasePosY;
            legRight2PosZ = 0.0F;
            } p.bone("legright2").position(0.0F, legRight2PosY, legRight2PosZ);
            p.bone("legright2").rotation(-legRight2RotX, -legRight2RotY, legRight2RotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float waveX = VisualRig.cos(ageSeconds, 100.0F, -3.0F, 25.0F);
            float waveZ = VisualRig.cos(ageSeconds, 100.0F, 5.0F, 25.0F);
            float rotX0 = 50.0F + waveX;
            float rotX05 = 51.9903F + waveX;
            float rotY05 = 1.13584F;
            float rotZ05 = -0.9798F + waveZ;
            float rotX075 = 31.9857F + waveX;
            float rotY075 = -1.27933F;
            float rotZ075 = 2.8148F + waveZ;
            float jointRotX;
            float jointRotY;
            float jointRotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            jointRotX = Mth.lerp(progress, rotX0, rotX05);
            jointRotY = Mth.lerp(progress, 0.0F, rotY05);
            jointRotZ = Mth.lerp(progress, waveZ, rotZ05);
            } else if (animTime < 0.625F) {
                jointRotX = rotX05;
            jointRotY = rotY05;
            jointRotZ = rotZ05;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            jointRotX = Mth.lerp(progress, rotX05, rotX075);
            jointRotY = Mth.lerp(progress, rotY05, rotY075);
            jointRotZ = Mth.lerp(progress, rotZ05, rotZ075);
            } else if (animTime < 1.7917F) {
                jointRotX = rotX075;
            jointRotY = rotY075;
            jointRotZ = rotZ075;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.7917F) / 0.2083F;
            jointRotX = Mth.lerp(progress, rotX075, rotX0);
            jointRotY = Mth.lerp(progress, rotY075, 0.0F);
            jointRotZ = Mth.lerp(progress, rotZ075, waveZ);
            } else {
                jointRotX = rotX0;
            jointRotY = 0.0F;
            jointRotZ = waveZ;
            } p.bone("legright2joint2").rotation(-jointRotX, -jointRotY, jointRotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float legLeft1PosBaseY = VisualRig.cos(ageSeconds, 100.0F, 1.0F, -25.0F);
            float legLeft1PosLowerY = -2.0F + legLeft1PosBaseY;
            float rotZBase = 36.3602F + VisualRig.cos(ageSeconds, 100.0F, 5.0F, -25.0F);
            float rotZMid = 39.2406F + VisualRig.cos(ageSeconds, 100.0F, 5.0F, -25.0F);
            float rotZLow = 26.0614F + VisualRig.cos(ageSeconds, 100.0F, 5.0F, -25.0F);
            float legLeft1RotX;
            float legLeft1RotY;
            float legLeft1RotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legLeft1RotX = Mth.lerp(progress, 24.78507F, 26.68489F);
            legLeft1RotY = Mth.lerp(progress, 38.84468F, 43.34512F);
            legLeft1RotZ = Mth.lerp(progress, rotZBase, rotZMid);
            } else if (animTime < 0.625F) {
                legLeft1RotX = 26.68489F;
            legLeft1RotY = 43.34512F;
            legLeft1RotZ = rotZMid;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legLeft1RotX = Mth.lerp(progress, 26.68489F, 17.29758F);
            legLeft1RotY = Mth.lerp(progress, 43.34512F, 47.11505F);
            legLeft1RotZ = Mth.lerp(progress, rotZMid, rotZLow);
            } else if (animTime < 1.75F) {
                legLeft1RotX = 17.29758F;
            legLeft1RotY = 47.11505F;
            legLeft1RotZ = rotZLow;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            legLeft1RotX = Mth.lerp(progress, 17.29758F, 24.78507F);
            legLeft1RotY = Mth.lerp(progress, 47.11505F, 38.84468F);
            legLeft1RotZ = Mth.lerp(progress, rotZLow, rotZBase);
            } else {
                legLeft1RotX = 24.78507F;
            legLeft1RotY = 38.84468F;
            legLeft1RotZ = rotZBase;
            } float legLeft1PosZ;
            float legLeft1PosY;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legLeft1PosY = legLeft1PosBaseY;
            legLeft1PosZ = Mth.lerp(progress, 0.0F, 2.0F);
            } else if (animTime < 0.625F) {
                legLeft1PosY = legLeft1PosBaseY;
            legLeft1PosZ = 2.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legLeft1PosY = Mth.lerp(progress, legLeft1PosBaseY, legLeft1PosLowerY);
            legLeft1PosZ = Mth.lerp(progress, 2.0F, -2.0F);
            } else if (animTime < 1.75F) {
                legLeft1PosY = legLeft1PosLowerY;
            legLeft1PosZ = -2.0F;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            legLeft1PosY = Mth.lerp(progress, legLeft1PosLowerY, legLeft1PosBaseY);
            legLeft1PosZ = Mth.lerp(progress, -2.0F, 0.0F);
            } else {
                legLeft1PosY = legLeft1PosBaseY;
            legLeft1PosZ = 0.0F;
            } p.bone("legleft1").position(0.0F, legLeft1PosY, legLeft1PosZ);
            p.bone("legleft1").rotation(-legLeft1RotX, -legLeft1RotY, legLeft1RotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float waveX = VisualRig.cos(ageSeconds, 100.0F, -3.0F, -25.0F);
            float waveZ = VisualRig.cos(ageSeconds, 100.0F, 5.0F, -25.0F);
            float rotX0 = 50.0F + waveX;
            float rotX05 = 44.9902F + waveX;
            float rotY05 = -1.00909F;
            float rotZ05 = 1.1099F + waveZ;
            float rotX075 = 62.0081F + waveX;
            float rotY075 = -9.40393F;
            float rotZ075 = 6.5342F + waveZ;
            float jointRotX;
            float jointRotY;
            float jointRotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            jointRotX = Mth.lerp(progress, rotX0, rotX05);
            jointRotY = Mth.lerp(progress, 0.0F, rotY05);
            jointRotZ = Mth.lerp(progress, waveZ, rotZ05);
            } else if (animTime < 0.625F) {
                jointRotX = rotX05;
            jointRotY = rotY05;
            jointRotZ = rotZ05;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            jointRotX = Mth.lerp(progress, rotX05, rotX075);
            jointRotY = Mth.lerp(progress, rotY05, rotY075);
            jointRotZ = Mth.lerp(progress, rotZ05, rotZ075);
            } else if (animTime < 1.75F) {
                jointRotX = rotX075;
            jointRotY = rotY075;
            jointRotZ = rotZ075;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.75F) / 0.25F;
            jointRotX = Mth.lerp(progress, rotX075, rotX0);
            jointRotY = Mth.lerp(progress, rotY075, 0.0F);
            jointRotZ = Mth.lerp(progress, rotZ075, waveZ);
            } else {
                jointRotX = rotX0;
            jointRotY = 0.0F;
            jointRotZ = waveZ;
            } p.bone("legleft1joint2").rotation(-jointRotX, -jointRotY, jointRotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float baseWaveY50 = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 50.0F);
            float baseWaveY25 = VisualRig.cos(ageSeconds, 100.0F, 1.0F, 25.0F);
            float legLeft2RaisedPosY = 3.0F + baseWaveY25;
            float rotZ0 = 36.3602F + VisualRig.cos(ageSeconds, 100.0F, 5.0F, 50.0F);
            float rotZ05 = 35.0554F + VisualRig.cos(ageSeconds, 100.0F, 5.0F, 25.0F);
            float rotZ075 = 55.0457F + VisualRig.cos(ageSeconds, 100.0F, 5.0F, 25.0F);
            float legLeft2RotX;
            float legLeft2RotY;
            float legLeft2RotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legLeft2RotX = Mth.lerp(progress, -24.7851F, -23.99189F);
            legLeft2RotY = Mth.lerp(progress, -38.8447F, -36.563F);
            legLeft2RotZ = Mth.lerp(progress, rotZ0, rotZ05);
            } else if (animTime < 0.625F) {
                legLeft2RotX = -23.99189F;
            legLeft2RotY = -36.563F;
            legLeft2RotZ = rotZ05;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legLeft2RotX = Mth.lerp(progress, -23.99189F, -35.23202F);
            legLeft2RotY = Mth.lerp(progress, -36.563F, -39.0893F);
            legLeft2RotZ = Mth.lerp(progress, rotZ05, rotZ075);
            } else if (animTime < 1.7917F) {
                legLeft2RotX = -35.23202F;
            legLeft2RotY = -39.0893F;
            legLeft2RotZ = rotZ075;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.7917F) / 0.2083F;
            legLeft2RotX = Mth.lerp(progress, -35.23202F, -24.7851F);
            legLeft2RotY = Mth.lerp(progress, -39.0893F, -38.8447F);
            legLeft2RotZ = Mth.lerp(progress, rotZ075, rotZ0);
            } else {
                legLeft2RotX = -24.7851F;
            legLeft2RotY = -38.8447F;
            legLeft2RotZ = rotZ0;
            } float legLeft2PosZ;
            float legLeft2PosY;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            legLeft2PosY = baseWaveY50;
            legLeft2PosZ = Mth.lerp(progress, 0.0F, 1.0F);
            } else if (animTime < 0.625F) {
                legLeft2PosY = baseWaveY25;
            legLeft2PosZ = 1.0F;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            legLeft2PosY = Mth.lerp(progress, baseWaveY25, legLeft2RaisedPosY);
            legLeft2PosZ = Mth.lerp(progress, 1.0F, -4.0F);
            } else if (animTime < 1.7917F) {
                legLeft2PosY = legLeft2RaisedPosY;
            legLeft2PosZ = -4.0F;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.7917F) / 0.2083F;
            legLeft2PosY = Mth.lerp(progress, legLeft2RaisedPosY, baseWaveY50);
            legLeft2PosZ = Mth.lerp(progress, -4.0F, 0.0F);
            } else {
                legLeft2PosY = baseWaveY50;
            legLeft2PosZ = 0.0F;
            } p.bone("legleft2").position(0.0F, legLeft2PosY, legLeft2PosZ);
            p.bone("legleft2").rotation(-legLeft2RotX, -legLeft2RotY, legLeft2RotZ, true);
        }
        {
            float animTime = time;
            float ageSeconds = age;
            float waveX50 = VisualRig.cos(ageSeconds, 100.0F, -3.0F, 50.0F);
            float waveZ50 = VisualRig.cos(ageSeconds, 100.0F, -5.0F, 50.0F);
            float waveX25 = VisualRig.cos(ageSeconds, 100.0F, -3.0F, 25.0F);
            float waveZ25 = VisualRig.cos(ageSeconds, 100.0F, -5.0F, 25.0F);
            float rotX0 = 50.0F + waveX50;
            float rotX05 = 51.9903F + waveX25;
            float rotY05 = -1.1358F;
            float rotZ05 = 0.9798F + waveZ25;
            float rotX075 = 31.9857F + waveX25;
            float rotY075 = 1.2793F;
            float rotZ075 = -2.8148F + waveZ25;
            float jointRotX;
            float jointRotY;
            float jointRotZ;
            if (animTime < 0.5F) {
                float progress = animTime / 0.5F;
            jointRotX = Mth.lerp(progress, rotX0, rotX05);
            jointRotY = Mth.lerp(progress, 0.0F, rotY05);
            jointRotZ = Mth.lerp(progress, waveZ50, rotZ05);
            } else if (animTime < 0.625F) {
                jointRotX = rotX05;
            jointRotY = rotY05;
            jointRotZ = rotZ05;
            } else if (animTime < 0.75F) {
                float progress = (animTime - 0.625F) / 0.125F;
            jointRotX = Mth.lerp(progress, rotX05, rotX075);
            jointRotY = Mth.lerp(progress, rotY05, rotY075);
            jointRotZ = Mth.lerp(progress, rotZ05, rotZ075);
            } else if (animTime < 1.7917F) {
                jointRotX = rotX075;
            jointRotY = rotY075;
            jointRotZ = rotZ075;
            } else if (animTime < 2.0F) {
                float progress = (animTime - 1.7917F) / 0.2083F;
            jointRotX = Mth.lerp(progress, rotX075, rotX0);
            jointRotY = Mth.lerp(progress, rotY075, 0.0F);
            jointRotZ = Mth.lerp(progress, rotZ075, waveZ50);
            } else {
                jointRotX = rotX0;
            jointRotY = 0.0F;
            jointRotZ = waveZ50;
            } p.bone("legleft2joint2").rotation(-jointRotX, -jointRotY, jointRotZ, true);
        }
    }

    private static void spinning(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, VisualRig.cos(age, 250.0F, 1.25F, 0.0F), 0.0F);
        }
        {
            p.bone("head").position(0.0F, VisualRig.cos(age, 250.0F, 1.0F, 25.0F), 0.0F);
        }
        {
            p.bone("uppershell").position(0.0F, -5.0F + VisualRig.cos(age, 250.0F, 2.0F, 50.0F), 0.0F);
            p.bone("uppershell").rotation( -VisualRig.cos(age, 250.0F, 4.0F, 75.0F), -VisualRig.cos(age, 275.0F, 2.0F, 85.0F), VisualRig.cos(age, 260.0F, 3.0F, 95.0F), true);
        }
        {
            p.bone("legright1").rotation(-40.144F, 22.32924F, -65.7495F + VisualRig.cos(age, 250.0F, -25.0F, 25.0F), true);
        }
        {
            p.bone("legright1joint2").rotation(-27.5F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legright2").rotation(132.79488F, 18.88952F, 106.6854F + VisualRig.cos(age, 250.0F, -25.0F, 125.0F), true);
        }
        {
            p.bone("legright2joint2").position(0.0F, -1.2F, -0.6F);
            p.bone("legright2joint2").rotation(27.5F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legleft1").rotation(-42.18626F, -17.38772F, 71.7511F + VisualRig.cos(age, 250.0F, -25.0F, -50.0F), true);
        }
        {
            p.bone("legleft1joint2").rotation(-27.5F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legleft2").rotation(133.41006F, -20.71501F, -108.501F + VisualRig.cos(age, 250.0F, -25.0F, -100.0F), true);
        }
        {
            p.bone("legleft2joint2").position(0.0F, -1.2F, -0.6F);
            p.bone("legleft2joint2").rotation(27.5F, 0.0F, 0.0F, true);
        }
        {
            p.bone("lowershell").rotation( -VisualRig.cos(age, 500.0F, 2.5F, 0.0F), -age * 600.0F, VisualRig.cos(age, 300.0F, 5.0F, 50.0F), true);
        }
        {
            p.bone("tendons").rotation( -VisualRig.cos(age, 500.0F, 2.5F, 0.0F), -age * 150.0F, VisualRig.cos(age, 300.0F, 5.0F, 50.0F), true);
            p.bone("tendons").scale(0.75F, 1.0F, 0.75F);
        }
        {
            p.bone("legs").position(0.0F, 3.0F, 0.0F);
            p.bone("legs").rotation( -VisualRig.cos(age, 500.0F, 2.5F, 0.0F), -age * 600.0F, VisualRig.cos(age, 300.0F, 5.0F, 50.0F), true);
        }
        {
            p.bone("shoulders3").position(0.0F, 1.9F, 0.0F);
        }
    }

    private static void walk(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, 9.0F, 0.0F);
        }
        {
            p.bone("legright1").rotation( 0.56242F, 0.6518F, 67.6561F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, 25.0F, 140.0F), 0.0F, 360.0F), true);
        }
        {
            p.bone("legright1joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legright1joint2").rotation( -(50.0F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, -25.0F, 140.0F), -360.0F, 0.0F)), 0.0F, 0.0F, true);
        }
        {
            p.bone("legright2").rotation( 0.56242F, 0.65181F, 67.6561F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, 25.0F, 230.0F), 0.0F, 360.0F), true);
        }
        {
            p.bone("legright2joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legright2joint2").rotation( -(50.0F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, -25.0F, 230.0F), -360.0F, 0.0F)), 0.0F, 0.0F, true);
        }
        {
            p.bone("legleft1").rotation( 0.56242F, -0.6518F, -67.6561F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, -25.0F, 410.0F), -360.0F, 0.0F), true);
        }
        {
            p.bone("legleft1joint1").rotation(0.0F, 0.0F, 90.0F, true);
        }
        {
            p.bone("legleft1joint2").rotation( -(50.0F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, -25.0F, 410.0F), -360.0F, 0.0F)), 0.0F, 0.0F, true);
        }
        {
            p.bone("legleft2").rotation( 0.56242F, -0.6518F, -67.6561F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, -25.0F, 320.0F), -360.0F, 0.0F), true);
        }
        {
            p.bone("legleft2joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            p.bone("legleft2joint2").rotation( -(50.0F + Mth.clamp(VisualRig.cos(age, speed * 250.0F, -25.0F, 320.0F), -360.0F, 0.0F)), 0.0F, 0.0F, true);
        }
        {
            float walkSpeed = speed * 250.0F;
            p.bone("legright1Rotator").position(0.0F, Mth.clamp(VisualRig.cos(age, walkSpeed, 2.5F, 140.0F), 0.0F, 360.0F), 0.0F);
            p.bone("legright1Rotator").rotation(-(30.0F + VisualRig.cos(age, walkSpeed, 50.0F, 90.0F)), 0.0F, -90.0F, true);
        }
        {
            float walkSpeed = speed * 250.0F;
            p.bone("legright2Rotator").position(0.0F, Mth.clamp(VisualRig.cos(age, walkSpeed, 2.5F, 230.0F), 0.0F, 360.0F), 0.0F);
            p.bone("legright2Rotator").rotation(-(-30.0F + VisualRig.cos(age, walkSpeed, 50.0F, 180.0F)), 0.0F, -90.0F, true);
        }
        {
            float walkSpeed = speed * 250.0F;
            p.bone("legleft1Rotator").position(0.0F, Mth.clamp(VisualRig.cos(age, walkSpeed, 2.5F, 410.0F), 0.0F, 360.0F), 0.0F);
            p.bone("legleft1Rotator").rotation(-(30.0F + VisualRig.cos(age, walkSpeed, 50.0F, 360.0F)), 0.0F, 90.0F, true);
        }
        {
            float walkSpeed = speed * 250.0F;
            p.bone("legleft2Rotator").position(0.0F, Mth.clamp(VisualRig.cos(age, walkSpeed, 2.5F, 320.0F), 0.0F, 360.0F), 0.0F);
            p.bone("legleft2Rotator").rotation(-(-30.0F + VisualRig.cos(age, walkSpeed, 50.0F, 270.0F)), 0.0F, 90.0F, true);
        }
        {
            float fastWalkSpeed = speed * 500.0F;
            p.bone("box").position(0.0F, VisualRig.cos(age, fastWalkSpeed, 1.5F, 0.0F), 0.0F);
            p.bone("box").rotation( -(2.5F + VisualRig.cos(age, fastWalkSpeed, 2.5F, 25.0F)), 0.0F, VisualRig.cos(age, speed * 250.0F, 1.0F, -25.0F), true);
        }
        {
            float fastWalkSpeed = speed * 500.0F;
            p.bone("head").position(0.0F, VisualRig.cos(age, fastWalkSpeed, 0.5F, 75.0F), 0.0F);
            p.bone("head").rotation( -VisualRig.cos(age, fastWalkSpeed, 2.5F, 100.0F), 0.0F, VisualRig.cos(age, speed * 250.0F, 1.0F, 25.0F), true);
        }
        {
            p.bone("uppershell").position(0.0F, -5.0F + VisualRig.cos(age, speed * 100.0F, 0.5F, -50.0F), 0.0F);
            p.bone("uppershell").rotation(-(-10.0F + VisualRig.cos(age, speed * 500.0F, 2.5F, 50.0F)), 0.0F, 0.0F, true);
        }
    }

}
