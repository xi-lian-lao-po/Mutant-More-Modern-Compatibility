package com.hp.mutantmorecompat;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

final class BlazeShieldPart extends PartEntity<Mutant> {
    final int slot;
    BlazeShieldPart(Mutant parent,int index) {
        super(parent);
        slot=index;
        refreshDimensions();
    }
    double angle(float partial) {
        var m=getParent();
        return Math.toRadians(m.yBodyRot+(slot<4?45+slot*90:-30+(slot-4)*120))+(slot<4?1:-1)*m.shieldAngle(partial);
    }
    Vec3 offset(float partial) {
        double a=angle(partial),radius=slot<4?1.5:1.21875;
        return new Vec3(radius*Math.cos(a),slot<4?(getParent().isCrouching()?.75:2):.25,radius*Math.sin(a));
    }
    void align() {
        setOldPosAndRot();
        setPos(getParent().position().add(offset(0)));
    }
    @Override public boolean isPickable() {return getParent().shieldActive(slot);}
    @Override public boolean isPushable() {return false;}
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel damageLevel,DamageSource source,float amount) {
        if(level().isClientSide() || amount<=0 || !isPickable() || source.getEntity()==getParent()) return false;
        ((FireBrain)getParent().brain).breakShield(this);
        return true;
    }
    @Override public EntityDimensions getDimensions(Pose pose) {return EntityDimensions.scalable(1.21875f,1.875f);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {}
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {}
}
