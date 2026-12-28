package com.hp.mutantmorecompat;

import net.minecraft.util.Mth;

final class MutantShulkerMotion3 {
    static void sample(String name,VisualRig p,float age,float time,float speed) {
        switch(name) {
            case "DEATH" -> death(p,age,time,speed);
            case "IDLE_IN_SHELL" -> idle_in_shell(p,age,time,speed);
            case "IDLE_RARE_IN_SHELL" -> idle_rare_in_shell(p,age,time,speed);
            case "SHOOT_IN_SHELL" -> shoot_in_shell(p,age,time,speed);
            case "ANVIL_CRUSH" -> anvil_crush(p,age,time,speed);
            case "SUMMON_TRAPS" -> summon_traps(p,age,time,speed);
            case "SUMMON_TRAPS_IN_SHELL" -> summon_traps_in_shell(p,age,time,speed);
        }
    }

    private static void death(VisualRig p,float age,float time,float speed) {
        {
            float baseRotXWave = VisualRig.cos(age, 100.0F, 1.5F, 125.0F);
            float baseRotYWave = VisualRig.cos(age, 100.0F, 1.0F, 100.0F);
            float baseRotZWave = VisualRig.cos(age, 100.0F, 1.0F, 75.0F);
            float xRot;
            if (time < 0.1667F) {
                float progress = time / 0.1667F;
            xRot = Mth.lerp(progress, 2.5F + baseRotXWave, 12.5F + baseRotXWave);
            } else if (time < 0.25F) {
                float progress = (time - 0.1667F) / 0.083299994F;
            xRot = Mth.lerp(progress, 12.5F + baseRotXWave, 10.0F + baseRotXWave);
            } else if (time < 0.5F) {
                xRot = 10.0F + baseRotXWave;
            } else if (time < 5.0F) {
                float progress = (time - 0.5F) / 4.5F;
            xRot = Mth.lerp(progress, 10.0F + baseRotXWave, 0.0F);
            } else if (time <= 5.9583F) {
                xRot = 0.0F;
            } else {
                xRot = 0.0F;
            } float yRot;
            if (time < 0.5F) {
                yRot = baseRotYWave;
            } else if (time <= 5.0F) {
                float progress = (time - 0.5F) / 5.0F;
            yRot = Mth.lerp(progress, baseRotYWave, 1800.0F);
            } else {
                yRot = 1800.0F;
            } float zRot;
            if (time < 5.0F) {
                zRot = baseRotZWave;
            } else if (time <= 5.9583F) {
                float progress = (time - 5.0F) / 0.9583001F;
            zRot = Mth.lerp(progress, baseRotZWave, 0.0F);
            } else {
                zRot = 0.0F;
            } float basePosYWave = VisualRig.cos(age, 100.0F, 1.0F, 0.0F);
            float yPos;
            if (time < 0.5F) {
                float progress = time / 0.5F;
            yPos = Mth.lerp(progress, basePosYWave, 0.64F);
            } else if (time < 5.0F) {
                float progress = (time - 0.5F) / 4.5F;
            yPos = Mth.lerp(progress, 0.64F, -4.0F + basePosYWave);
            } else if (time < 5.375F) {
                yPos = -4.0F + basePosYWave;
            } else if (time < 5.5F) {
                float progress = (time - 5.375F) / 0.125F;
            yPos = Mth.lerp(progress, -4.0F + basePosYWave, -6.0F);
            } else if (time < 5.6667F) {
                float progress = (time - 5.5F) / 0.16669989F;
            yPos = Mth.lerp(progress, -6.0F, -2.0F);
            } else if (time < 5.7917F) {
                float progress = (time - 5.6667F) / 0.125F;
            yPos = Mth.lerp(progress, -2.0F, -8.5F);
            } else if (time < 5.8333F) {
                float progress = (time - 5.7917F) / 0.041600227F;
            yPos = Mth.lerp(progress, -8.5F, -8.0F);
            } else {
                yPos = -8.0F;
            } p.bone("box").position(0.0F, yPos, 0.0F);
            p.bone("box").rotation(-xRot, -yRot, zRot, true);
        }
        {
            float baseRotXWave = VisualRig.cos(age, 100.0F, 2.5F, 75.0F);
            float baseRotYWave = VisualRig.cos(age, 100.0F, -2.5F, 125.0F);
            float baseRotZWave = VisualRig.cos(age, 100.0F, 2.5F, 25.0F);
            float xRot;
            if (time < 0.2083F) {
                float progress = time / 0.2083F;
            xRot = Mth.lerp(progress, baseRotXWave, -45.0F + baseRotXWave);
            } else if (time < 0.2917F) {
                float progress = (time - 0.2083F) / 0.08340001F;
            xRot = Mth.lerp(progress, -45.0F + baseRotXWave, -40.0F + baseRotXWave);
            } else {
                xRot = -40.0F + baseRotXWave;
            } float yRot;
            if (time < 0.5F) {
                yRot = baseRotYWave;
            } else if (time <= 5.0F) {
                float progress = (time - 0.5F) / 5.0F;
            yRot = Mth.lerp(progress, baseRotYWave, -1800.0F);
            } else {
                yRot = -1800.0F;
            } float zRot;
            if (time < 5.0F) {
                zRot = baseRotZWave;
            } else if (time <= 5.9583F) {
                float progress = (time - 5.0F) / 0.9583001F;
            zRot = Mth.lerp(progress, baseRotZWave, 0.0F);
            } else {
                zRot = 0.0F;
            } float basePosYWave = VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float yPos;
            if (time < 0.2083F) {
                float progress = time / 0.2083F;
            yPos = Mth.lerp(progress, -1.5F + basePosYWave, -0.5F + basePosYWave);
            } else if (time < 0.5F) {
                yPos = -0.5F + basePosYWave;
            } else if (time < 5.0F) {
                float progress = (time - 0.5F) / 4.5F;
            yPos = Mth.lerp(progress, -0.5F + basePosYWave, 10.5F + basePosYWave);
            } else {
                yPos = 10.5F + basePosYWave;
            } p.bone("head").position(0.0F, yPos, 0.0F);
            p.bone("head").rotation(-xRot, -yRot, zRot, true);
        }
        {
            float baseRotXWave = VisualRig.cos(age, 100.0F, 1.5F, 50.0F);
            float xRot;
            if (time < 0.1667F) {
                float progress = time / 0.1667F;
            xRot = Mth.lerp(progress, baseRotXWave, -40.0F + baseRotXWave);
            } else if (time < 0.25F) {
                float progress = (time - 0.1667F) / 0.083299994F;
            xRot = Mth.lerp(progress, -40.0F + baseRotXWave, -35.0F + baseRotXWave);
            } else if (time < 0.5F) {
                xRot = -35.0F + baseRotXWave;
            } else if (time < 5.0F) {
                float progress = (time - 0.5F) / 4.5F;
            xRot = Mth.lerp(progress, -35.0F + baseRotXWave, 0.0F);
            } else if (time <= 5.9583F) {
                xRot = 0.0F;
            } else {
                xRot = 0.0F;
            } float yRot;
            if (time < 0.5F) {
                yRot = 0.0F;
            } else if (time <= 5.0F) {
                float progress = (time - 0.5F) / 5.0F;
            yRot = Mth.lerp(progress, 0.0F, -3600.0F);
            } else {
                yRot = -3600.0F;
            } float basePosYWave = VisualRig.cos(age, 100.0F, 0.5F, -50.0F);
            float yPos;
            if (time < 0.1667F) {
                float progress = time / 0.1667F;
            yPos = Mth.lerp(progress, -5.0F + basePosYWave, -0.55F);
            } else if (time < 0.25F) {
                float progress = (time - 0.1667F) / 0.083299994F;
            yPos = Mth.lerp(progress, -0.55F, -1.55F);
            } else if (time < 0.5F) {
                yPos = -1.55F;
            } else if (time < 5.0F) {
                float progress = (time - 0.5F) / 4.5F;
            yPos = Mth.lerp(progress, -1.55F, 20.45F);
            } else if (time < 5.75F) {
                yPos = 20.45F;
            } else if (time < 5.9167F) {
                float progress = (time - 5.75F) / 0.16669989F;
            yPos = Mth.lerp(progress, 20.45F, -10.25F);
            } else if (time < 5.9583F) {
                float progress = (time - 5.9167F) / 0.041600227F;
            yPos = Mth.lerp(progress, -10.25F, -9.25F);
            } else {
                yPos = -9.25F;
            } float zPos;
            if (time < 0.1667F) {
                float progress = time / 0.1667F;
            zPos = Mth.lerp(progress, 0.0F, 3.0F);
            } else if (time < 0.25F) {
                zPos = 3.0F;
            } else if (time < 0.5F) {
                zPos = 3.0F;
            } else if (time < 5.0F) {
                float progress = (time - 0.5F) / 4.5F;
            zPos = Mth.lerp(progress, 3.0F, 0.0F);
            } else {
                zPos = 0.0F;
            } p.bone("uppershell").position(0.0F, yPos, zPos);
            p.bone("uppershell").rotation(-xRot, -yRot, 0.0F, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 0.0F);
            float zRotWave = VisualRig.cos(age, 100.0F, -5.0F, 0.0F);
            p.bone("legright1").position(0.0F, yPos, 0.0F);
            p.bone("legright1").rotation(-24.7851F, 38.8447F, -36.3602F + zRotWave, true);
        }
        {
            float baseWave = VisualRig.cos(age, 100.0F, 1.0F, 0.0F);
            p.bone("legright1joint2").rotation(-(50.0F + baseWave * -3.0F), 0.0F, baseWave * -5.0F, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 25.0F);
            float zRotWave = VisualRig.cos(age, 100.0F, -5.0F, 25.0F);
            p.bone("legright2").position(0.0F, yPos, 0.0F);
            p.bone("legright2").rotation(24.7851F, -38.8447F, -36.3602F + zRotWave, true);
        }
        {
            float baseWave = VisualRig.cos(age, 100.0F, 1.0F, 25.0F);
            p.bone("legright2joint2").rotation(-(50.0F + baseWave * -3.0F), 0.0F, baseWave * 5.0F, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, -25.0F);
            float zRotWave = VisualRig.cos(age, 100.0F, 5.0F, -25.0F);
            p.bone("legleft1").position(0.0F, yPos, 0.0F);
            p.bone("legleft1").rotation(-24.78507F, -38.84468F, 36.3602F + zRotWave, true);
        }
        {
            float baseWave = VisualRig.cos(age, 100.0F, 1.0F, -25.0F);
            p.bone("legleft1joint2").rotation(-(50.0F + baseWave * -3.0F), 0.0F, baseWave * 5.0F, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 50.0F);
            float zRotWave = VisualRig.cos(age, 100.0F, 5.0F, 50.0F);
            p.bone("legleft2").position(0.0F, yPos, 0.0F);
            p.bone("legleft2").rotation(24.7851F, 38.8447F, 36.3602F + zRotWave, true);
        }
        {
            float baseWave = VisualRig.cos(age, 100.0F, 1.0F, 50.0F);
            p.bone("legleft2joint2").rotation(-(50.0F + baseWave * -3.0F), 0.0F, baseWave * -5.0F, true);
        }
    }

    private static void idle_in_shell(VisualRig p,float age,float time,float speed) {
        {
            p.bone("head").position(0.0F, -1.5F + VisualRig.cos(age, 100.0F, 0.5F, 50.0F), 0.0F);
            p.bone("head").rotation( -VisualRig.cos(age, 100.0F, 2.5F, 75.0F), -VisualRig.cos(age, 100.0F, -2.5F, 125.0F), VisualRig.cos(age, 100.0F, 2.5F, 25.0F), true);
        }
        {
            p.bone("uppershell").position(0.0F, -9.25F, 0.0F);
        }
        {
            p.bone("shoulderleft3").position(1.0F, -1.0F, -1.0F);
        }
        {
            p.bone("shoulderright2").position(-1.0F, -1.0F, 1.0F);
        }
        {
            p.bone("shoulderright3").position(-1.0F, -1.0F, -1.0F);
        }
        {
            p.bone("shoulderleft2").position(1.0F, -1.0F, 1.0F);
        }
        {
            p.bone("shoulderleft4").position(1.0F, 1.0F, -1.0F);
        }
        {
            p.bone("shoulderright4").position(-1.0F, 1.0F, 1.0F);
        }
        {
            p.bone("shoulderright5").position(-1.0F, 1.0F, -1.0F);
        }
        {
            p.bone("shoulderleft5").position(1.0F, 1.0F, 1.0F);
        }
        {
            p.bone("legright1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legright2Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft2Rotator").uniformScale(0.0F);
        }
    }

    private static void idle_rare_in_shell(VisualRig p,float age,float time,float speed) {
        {
            float basePosY = VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float yPos;
            if (time < 0.5F) {
                yPos = basePosY + Mth.lerp(time / 0.5F, -1.5F, 0.5F);
            } else if (time < 0.75F) {
                yPos = basePosY + Mth.lerp((time - 0.5F) / 0.25F, 0.5F, 0.25F);
            } else if (time < 1.75F) {
                yPos = basePosY + 0.25F;
            } else if (time < 2.0F) {
                yPos = basePosY + Mth.lerp((time - 1.75F) / 0.25F, 0.25F, 0.5F);
            } else if (time < 2.5F) {
                yPos = basePosY + Mth.lerp((time - 2.0F) / 0.5F, 0.5F, -1.5F);
            } else {
                yPos = basePosY - 1.5F;
            } p.bone("head").position(0.0F, yPos, 0.0F);
            p.bone("head").rotation( -VisualRig.cos(age, 100.0F, 2.5F, 75.0F), -VisualRig.cos(age, 100.0F, -2.5F, 125.0F), VisualRig.cos(age, 100.0F, 2.5F, 25.0F), true);
        }
        {
            float xRot;
            if (time < 0.0833F) {
                xRot = Mth.lerp(time / 0.0833F, 0.0F, 3.16F);
            } else if (time < 0.5F) {
                xRot = Mth.lerp((time - 0.0833F) / 0.4167F, 3.16F, -27.5F);
            } else if (time < 0.625F) {
                xRot = Mth.lerp((time - 0.5F) / 0.125F, -27.5F, -25.0F + VisualRig.cos(age, 175.0F, -2.5F, -25.0F));
            } else if (time < 1.75F) {
                xRot = -25.0F + VisualRig.cos(age, 175.0F, -2.5F, -25.0F);
            } else if (time < 1.875F) {
                xRot = Mth.lerp((time - 1.75F) / 0.125F, -25.0F + VisualRig.cos(age, 175.0F, -2.5F, -25.0F), -27.5F);
            } else if (time < 2.3333F) {
                xRot = Mth.lerp((time - 1.875F) / 0.4583001F, -27.5F, 3.16F);
            } else if (time < 2.4167F) {
                xRot = Mth.lerp((time - 2.3333F) / 0.08339977F, 3.16F, 0.0F);
            } else {
                xRot = 0.0F;
            } p.bone("uppershell").rotation(-xRot, 0.0F, 0.0F, true);
        }
        {
            p.bone("legright1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legright2Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft2Rotator").uniformScale(0.0F);
        }
    }

    private static void shoot_in_shell(VisualRig p,float age,float time,float speed) {
        {
            float basePosWave = VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float yPos;
            if (time < 0.375F) {
                yPos = -1.5F + basePosWave;
            } else if (time < 0.875F) {
                yPos = Mth.lerp((time - 0.375F) / 0.5F, -1.5F, 3.5F) + basePosWave;
            } else if (time < 1.25F) {
                yPos = Mth.lerp((time - 0.875F) / 0.375F, 3.5F, 2.5F) + basePosWave;
            } else if (time < 1.75F) {
                yPos = 2.5F + basePosWave;
            } else if (time < 1.9167F) {
                yPos = Mth.lerp((time - 1.75F) / 0.1667F, 2.5F, 3.5F) + basePosWave;
            } else if (time < 2.1667F) {
                yPos = 3.5F + basePosWave;
            } else if (time < 2.3333F) {
                yPos = Mth.lerp((time - 2.1667F) / 0.16660023F, 3.5F, -1.5F) + basePosWave;
            } else {
                yPos = -1.5F + basePosWave;
            } float baseRotX = VisualRig.cos(age, 100.0F, 2.5F, 75.0F);
            float baseRotY = VisualRig.cos(age, 100.0F, -2.5F, 125.0F);
            float baseRotZ = VisualRig.cos(age, 100.0F, 2.5F, 25.0F);
            float xRot;
            float yRot;
            float zRot;
            if (time < 0.125F) {
                xRot = 0.0F;
            yRot = 0.0F;
            zRot = 0.0F;
            } else if (time < 0.375F) {
                float fade = 1.0F - (time - 0.125F) / 0.25F;
            xRot = baseRotX * fade;
            yRot = baseRotY * fade;
            zRot = baseRotZ * fade;
            } else if (time < 2.1667F) {
                xRot = 0.0F;
            yRot = 0.0F;
            zRot = 0.0F;
            } else if (time < 2.3333F) {
                float fade = (time - 2.1667F) / 0.16660023F;
            xRot = baseRotX * fade;
            yRot = baseRotY * fade;
            zRot = baseRotZ * fade;
            } else {
                xRot = baseRotX;
            yRot = baseRotY;
            zRot = baseRotZ;
            } p.bone("head").position(0.0F, yPos, 0.0F);
            p.bone("head").rotation(-xRot, -yRot, zRot, true);
        }
        {
            p.bone("legright1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legright2Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft2Rotator").uniformScale(0.0F);
        }
    }

    private static void anvil_crush(VisualRig p,float age,float time,float speed) {
        {
            float baseHeadBob = VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float animTime = time;
            float yPos;
            if (animTime < 0.3333F) {
                yPos = Mth.lerp(animTime / 0.3333F, -1.5F + baseHeadBob, -1.44F);
            } else if (animTime < 0.6667F) {
                yPos = Mth.lerp((animTime - 0.3333F) / 0.3334F, -1.44F, baseHeadBob);
            } else if (animTime < 0.75F) {
                yPos = Mth.lerp((animTime - 0.6667F) / 0.083299994F, baseHeadBob, -0.25F + baseHeadBob);
            } else if (animTime < 0.9583F) {
                yPos = -0.25F + baseHeadBob;
            } else if (animTime < 1.4167F) {
                yPos = Mth.lerp((animTime - 0.9583F) / 0.4584F, -0.25F + baseHeadBob, 2.25F + baseHeadBob);
            } else if (animTime < 1.9167F) {
                yPos = 2.25F + baseHeadBob;
            } else if (animTime < 2.1667F) {
                yPos = Mth.lerp((animTime - 1.9167F) / 0.24999988F, 2.25F + baseHeadBob, -1.5F + baseHeadBob);
            } else {
                yPos = -1.5F + baseHeadBob;
            } float xRot = VisualRig.cos(age, 100.0F, 2.5F, 75.0F);
            float yRot = VisualRig.cos(age, 100.0F, -2.5F, 125.0F);
            float zRot = VisualRig.cos(age, 100.0F, 2.5F, 25.0F);
            p.bone("head").position(0.0F, yPos, 0.0F);
            p.bone("head").rotation(-xRot, -yRot, zRot, true);
        }
        {
            p.bone("legright1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legright2Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft2Rotator").uniformScale(0.0F);
        }
    }

    private static void summon_traps(VisualRig p,float age,float time,float speed) {
        {
            p.bone("everything").position(0.0F, 9.0F, 0.0F);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 0.0F);
            float xRot = 2.5F + VisualRig.cos(age, 100.0F, 1.5F, 125.0F);
            float yRot = VisualRig.cos(age, 100.0F, 1.0F, 100.0F);
            float zRot = VisualRig.cos(age, 100.0F, 1.0F, 75.0F);
            p.bone("box").position(0.0F, yPos, 0.0F);
            p.bone("box").rotation(-xRot, -yRot, zRot, true);
        }
        {
            float baseRotX = VisualRig.cos(age, 100.0F, 2.5F, 75.0F);
            float baseRotY = VisualRig.cos(age, 100.0F, -2.5F, 125.0F);
            float baseRotZ = VisualRig.cos(age, 100.0F, 2.5F, 25.0F);
            float basePosY = -1.5F + VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float raisedPosY = 0.5F + VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float xRot;
            float yRot;
            float zRot;
            if (time < 0.7917F) {
                float progress = time / 0.7917F;
            xRot = Mth.lerp(progress, baseRotX, -2.25F);
            yRot = Mth.lerp(progress, baseRotY, 2.28F);
            zRot = Mth.lerp(progress, baseRotZ, -0.61F);
            } else if (time < 1.625F) {
                float progress = (time - 0.7917F) / 0.8333F;
            float spinYaw = baseRotY - 360.0F;
            xRot = Mth.lerp(progress, -2.25F, baseRotX);
            yRot = Mth.lerp(progress, 2.28F, spinYaw);
            zRot = Mth.lerp(progress, -0.61F, baseRotZ);
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            float spinYaw = baseRotY - 360.0F;
            xRot = baseRotX;
            yRot = Mth.lerp(progress, spinYaw, baseRotY);
            zRot = baseRotZ;
            } else {
                xRot = baseRotX;
            yRot = baseRotY;
            zRot = baseRotZ;
            } float yPos;
            float zPos;
            if (time < 0.7917F) {
                yPos = basePosY;
            zPos = 0.0F;
            } else if (time < 1.5F) {
                float progress = (time - 0.7917F) / 0.7083F;
            yPos = Mth.lerp(progress, basePosY, raisedPosY);
            zPos = Mth.lerp(progress, 0.0F, -5.0F);
            } else if (time < 2.5F) {
                float progress = time - 1.5F;
            yPos = Mth.lerp(progress, raisedPosY, basePosY);
            zPos = Mth.lerp(progress, -5.0F, 0.0F);
            } else {
                yPos = basePosY;
            zPos = 0.0F;
            } p.bone("head").position(0.0F, yPos, zPos);
            p.bone("head").rotation(-xRot, -yRot, zRot, true);
        }
        {
            float baseRotX = VisualRig.cos(age, 100.0F, 1.5F, 50.0F);
            float xRot;
            float yRot;
            if (time < 0.7917F) {
                float progress = time / 0.7917F;
            xRot = Mth.lerp(progress, baseRotX, -0.95F);
            yRot = 0.0F;
            } else if (time < 1.5F) {
                float progress = (time - 0.7917F) / 0.7083F;
            float loweredRotX = -22.5F + baseRotX;
            xRot = Mth.lerp(progress, -0.95F, loweredRotX);
            yRot = Mth.lerp(progress, 0.0F, 360.0F);
            } else if (time < 1.625F) {
                xRot = -22.5F + baseRotX;
            yRot = 360.0F;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            xRot = Mth.lerp(progress, -22.5F + baseRotX, baseRotX);
            yRot = Mth.lerp(progress, 360.0F, 0.0F);
            } else {
                xRot = baseRotX;
            yRot = 0.0F;
            } float basePosY = -5.0F + VisualRig.cos(age, 100.0F, 0.5F, -50.0F);
            float yPos;
            if (time < 0.5F) {
                float progress = time / 0.5F;
            yPos = Mth.lerp(progress, basePosY, -9.3F);
            } else if (time < 0.7917F) {
                yPos = -9.3F;
            } else if (time < 0.9167F) {
                float progress = (time - 0.7917F) / 0.125F;
            yPos = Mth.lerp(progress, -9.3F, -11.45F);
            } else if (time < 1.25F) {
                float progress = (time - 0.9167F) / 0.3333F;
            yPos = Mth.lerp(progress, -11.45F, -3.3F);
            } else if (time < 1.625F) {
                yPos = -3.3F;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            yPos = Mth.lerp(progress, -3.3F, basePosY);
            } else {
                yPos = basePosY;
            } p.bone("uppershell").position(0.0F, yPos, 0.0F);
            p.bone("uppershell").rotation(-xRot, -yRot, 0.0F, true);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 50.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderleft3").uniformScale(scale);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 0.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderright2").uniformScale(scale);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 25.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderright3").uniformScale(scale);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 75.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderleft2").uniformScale(scale);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 0.0F);
            float zRot = -36.3602F + VisualRig.cos(age, 100.0F, -5.0F, 0.0F);
            p.bone("legright1").position(0.0F, yPos, 0.0F);
            p.bone("legright1").rotation(-24.7851F, 38.8447F, zRot, true);
        }
        {
            p.bone("legright1joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            float xRot = 50.0F + VisualRig.cos(age, 100.0F, -3.0F, 0.0F);
            float zRot = VisualRig.cos(age, 100.0F, -5.0F, 0.0F);
            p.bone("legright1joint2").rotation(-xRot, 0.0F, zRot, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 25.0F);
            float zRot = -36.3602F + VisualRig.cos(age, 100.0F, -5.0F, 25.0F);
            p.bone("legright2").position(0.0F, yPos, 0.0F);
            p.bone("legright2").rotation(24.7851F, -38.8447F, zRot, true);
        }
        {
            p.bone("legright2joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            float xRot = 50.0F + VisualRig.cos(age, 100.0F, -3.0F, 25.0F);
            float zRot = VisualRig.cos(age, 100.0F, 5.0F, 25.0F);
            p.bone("legright2joint2").rotation(-xRot, 0.0F, zRot, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, -25.0F);
            float zRot = 36.3602F + VisualRig.cos(age, 100.0F, 5.0F, -25.0F);
            p.bone("legleft1").position(0.0F, yPos, 0.0F);
            p.bone("legleft1").rotation(-24.78507F, -38.84468F, zRot, true);
        }
        {
            p.bone("legleft1joint1").rotation(0.0F, 0.0F, 90.0F, true);
        }
        {
            float xRot = 50.0F + VisualRig.cos(age, 100.0F, -3.0F, -25.0F);
            float zRot = VisualRig.cos(age, 100.0F, 5.0F, -25.0F);
            p.bone("legleft1joint2").rotation(-xRot, 0.0F, zRot, true);
        }
        {
            float yPos = VisualRig.cos(age, 100.0F, 1.0F, 50.0F);
            float zRot = 36.3602F + VisualRig.cos(age, 100.0F, 5.0F, 50.0F);
            p.bone("legleft2").position(0.0F, yPos, 0.0F);
            p.bone("legleft2").rotation(24.7851F, 38.8447F, zRot, true);
        }
        {
            p.bone("legleft2joint1").rotation(-90.0F, 0.0F, 0.0F, true);
        }
        {
            float xRot = 50.0F + VisualRig.cos(age, 100.0F, -3.0F, 50.0F);
            float zRot = VisualRig.cos(age, 100.0F, -5.0F, 50.0F);
            p.bone("legleft2joint2").rotation(-xRot, 0.0F, zRot, true);
        }
    }

    private static void summon_traps_in_shell(VisualRig p,float age,float time,float speed) {
        {
            float basePosYOffset = VisualRig.cos(age, 100.0F, 0.5F, 50.0F);
            float basePosYDown = -1.5F + basePosYOffset;
            float basePosYUp = 0.5F + basePosYOffset;
            float yPos;
            float zPos;
            if (time < 0.375F) {
                yPos = basePosYDown;
            zPos = 0.0F;
            } else if (time < 1.0833F) {
                float progress = (time - 0.375F) / 0.7083F;
            yPos = Mth.lerp(progress, basePosYDown, basePosYUp);
            zPos = Mth.lerp(progress, 0.0F, -5.0F);
            } else if (time < 2.0833F) {
                float progress = (time - 1.0833F) / 1.0000001F;
            yPos = Mth.lerp(progress, basePosYUp, basePosYDown);
            zPos = Mth.lerp(progress, -5.0F, 0.0F);
            } else {
                yPos = basePosYDown;
            zPos = 0.0F;
            } float baseRotX = VisualRig.cos(age, 100.0F, 2.5F, 75.0F);
            float baseRotY = VisualRig.cos(age, 100.0F, -2.5F, 125.0F);
            float baseRotZ = VisualRig.cos(age, 100.0F, 2.5F, 25.0F);
            float rotationX;
            float rotationY;
            float rotationZ;
            if (time < 0.375F) {
                float progress = time / 0.375F;
            rotationX = Mth.lerp(progress, baseRotX, -2.25F);
            rotationY = Mth.lerp(progress, baseRotY, 2.28F);
            rotationZ = Mth.lerp(progress, baseRotZ, -0.61F);
            } else if (time < 1.2083F) {
                float progress = (time - 0.375F) / 0.8333F;
            float spinningBaseRotY = -360.0F + baseRotY;
            rotationX = Mth.lerp(progress, -2.25F, baseRotX);
            rotationY = Mth.lerp(progress, 2.28F, spinningBaseRotY);
            rotationZ = Mth.lerp(progress, -0.61F, baseRotZ);
            } else if (time < 2.0833F) {
                float progress = (time - 1.2083F) / 0.8750001F;
            float spinningBaseRotY = -360.0F + baseRotY;
            rotationX = baseRotX;
            rotationY = Mth.lerp(progress, spinningBaseRotY, baseRotY);
            rotationZ = baseRotZ;
            } else {
                rotationX = baseRotX;
            rotationY = baseRotY;
            rotationZ = baseRotZ;
            } p.bone("head").position(0.0F, yPos, zPos);
            p.bone("head").rotation(-rotationX, -rotationY, rotationZ, true);
        }
        {
            float shellRotWave = VisualRig.cos(age, 100.0F, 1.5F, 50.0F);
            float shellPosWave = VisualRig.cos(age, 100.0F, 0.5F, -50.0F);
            float shellBasePosY = -5.0F + shellPosWave;
            float rotationX;
            if (time < 0.375F) {
                float progress = time / 0.375F;
            rotationX = Mth.lerp(progress, 0.0F, -0.95F);
            } else if (time < 1.0833F) {
                float progress = (time - 0.375F) / 0.7083F;
            rotationX = Mth.lerp(progress, -0.95F, -22.5F + shellRotWave);
            } else if (time < 2.0833F) {
                float progress = (time - 1.0833F) / 1.0000001F;
            rotationX = Mth.lerp(progress, -22.5F + shellRotWave, shellRotWave);
            } else if (time <= 2.5F) {
                float progress = (time - 2.0833F) / 0.4166999F;
            rotationX = Mth.lerp(progress, shellRotWave, 0.0F);
            } else {
                rotationX = 0.0F;
            } float rotationY;
            if (time < 1.0833F) {
                rotationY = 0.0F;
            } else if (time < 1.2083F) {
                float progress = (time - 1.0833F) / 0.125F;
            rotationY = Mth.lerp(progress, 0.0F, 360.0F);
            } else if (time < 2.0833F) {
                float progress = (time - 1.2083F) / 0.8750001F;
            rotationY = Mth.lerp(progress, 360.0F, 0.0F);
            } else {
                rotationY = 0.0F;
            } float posY;
            if (time < 0.375F) {
                float progress = time / 0.375F;
            posY = Mth.lerp(progress, -9.25F, -9.3F);
            } else if (time < 0.5F) {
                float progress = (time - 0.375F) / 0.125F;
            posY = Mth.lerp(progress, -9.3F, -11.45F);
            } else if (time < 0.8333F) {
                float progress = (time - 0.5F) / 0.3333F;
            posY = Mth.lerp(progress, -11.45F, -3.3F);
            } else if (time < 1.2083F) {
                posY = -3.3F;
            } else if (time < 2.0833F) {
                float progress = (time - 1.2083F) / 0.8750001F;
            posY = Mth.lerp(progress, -3.3F, shellBasePosY);
            } else if (time <= 2.5F) {
                float progress = (time - 2.0833F) / 0.4166999F;
            posY = Mth.lerp(progress, shellBasePosY, -9.25F);
            } else {
                posY = -9.25F;
            } p.bone("uppershell").position(0.0F, posY, 0.0F);
            p.bone("uppershell").rotation(-rotationX, -rotationY, 0.0F, true);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 50.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderleft3").uniformScale(scale);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 0.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderright2").uniformScale(scale);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 25.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderright3").uniformScale(scale);
        }
        {
            float baseScale = 1.0F + VisualRig.cos(age, 1000.0F, 0.1F, 75.0F);
            float scale;
            if (time < 1.625F) {
                scale = baseScale;
            } else if (time < 2.5F) {
                float progress = (time - 1.625F) / 0.875F;
            scale = Mth.lerp(progress, baseScale, 1.0F);
            } else {
                scale = 1.0F;
            } p.bone("shoulderleft2").uniformScale(scale);
        }
        {
            p.bone("tendons").position(0.0F, -1.0F, 0.0F);
        }
        {
            p.bone("legright1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legright2Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft1Rotator").uniformScale(0.0F);
        }
        {
            p.bone("legleft2Rotator").uniformScale(0.0F);
        }
    }

}
