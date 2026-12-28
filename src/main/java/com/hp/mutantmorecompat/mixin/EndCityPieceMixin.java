package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.WorldEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;

@Mixin(EndCityPieces.EndCityPiece.class)
abstract class EndCityPieceMixin {
    @Inject(method="handleDataMarker(Ljava/lang/String;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;)V",at=@At("HEAD"),cancellable=true)
    private void mmc$sentry(String marker,BlockPos pos,ServerLevelAccessor world,RandomSource random,BoundingBox bounds,CallbackInfo ci) {
        if(marker.startsWith("Sentry") && bounds.isInside(pos) && WorldEvents.sentry(world,pos,random)) ci.cancel();
    }
}
