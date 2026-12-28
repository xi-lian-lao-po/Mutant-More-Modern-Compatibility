package com.hp.mutantmorecompat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.*;
import net.minecraft.world.level.pathfinder.*;

final class MutantNavigation extends GroundPathNavigation {
    MutantNavigation(Mob mob,Level level) {super(mob,level);}
    @Override protected PathFinder createPathFinder(int count) {
        nodeEvaluator=new WalkNodeEvaluator() {
            @Override public void prepare(PathNavigationRegion region,Mob mob) {
                super.prepare(region,mob);
                if(mob instanceof Mutant m && ("mutant_wither_skeleton".equals(m.kind()) || "mutant_blaze".equals(m.kind()))) entityHeight=2;
            }
            @Override public PathType getPathType(PathfindingContext context,int x,int y,int z) {
                if(mob instanceof Mutant m && m.walkable!=null && context.level().getBlockState(new BlockPos(x,y,z)).is(m.walkable)
                        && Configs.mob(m.kind())!=null && !m.kind().equals("rodling")
                        && Configs.mob(m.kind()).b("walk_griefing") && !Configs.general.b("mob_griefing_off")
                        && Content.STATS.get(m.kind()).grief().get() && m.level() instanceof net.minecraft.server.level.ServerLevel world && world.getGameRules().get(GameRules.MOB_GRIEFING)) return PathType.OPEN;
                return super.getPathType(context,x,y,z);
            }
        };
        return new PathFinder(nodeEvaluator,count);
    }
    static final class Turn extends MoveControl {
        Turn(Mob mob) {super(mob);}
        @Override protected float rotlerp(float from,float to,float max) {
            return mob.tickCount%3==0?super.rotlerp(from,to,90):from;
        }
    }
}
