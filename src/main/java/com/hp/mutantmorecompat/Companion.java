package com.hp.mutantmorecompat;

import java.util.List;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.*;
import static com.hp.mutantmorecompat.Content.*;

final class Companion extends AbstractContainerMenu {
    private static final String PREFIX="gui.mutantmore.concoction_w.";
    private static final List<String> OPTIONS=List.of("should_spawn","plays_audio","shows_particles","on_head");
    private final Player player;
    private final SimpleContainerData flags=new SimpleContainerData(4);
    static void register() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e)->e.getDispatcher().register(Commands.literal("concoctionw").executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            if (!unlocked(p)) {ctx.getSource().sendFailure(Component.translatable("command.fail.concoctionw.not_unlocked"));return 0;}
            p.openMenu(new SimpleMenuProvider((menu,inv,who)->new Companion(menu,inv),Component.translatable(PREFIX+"title")));
            return 1;
        })));
        NeoForge.EVENT_BUS.addListener((AdvancementEvent.AdvancementEarnEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p && e.getAdvancement().id().equals(id("mutantmore/kill_all_mutants"))) sync(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e)->restore(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->restore(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e)->restore(e.getEntity()));
    }
    private static void restore(Player p) { if(p instanceof ServerPlayer player && unlocked(player)) sync(player); }
    private static boolean unlocked(ServerPlayer player) {
        var advancement=player.serverLevel().getServer().getAdvancements().get(id("mutantmore/kill_all_mutants"));
        return advancement!=null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
    private static CompoundTag settings(ServerPlayer p) {
        var root=p.getPersistentData();
        if(!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }
    private static boolean enabled(CompoundTag tag,int index) {
        String key="mutantmore."+OPTIONS.get(index);
        return tag.contains(key)?tag.getBoolean(key):index!=3;
    }
    private static void sync(ServerPlayer p) {
        var data=settings(p);
        var world=p.serverLevel();
        var existing=data.hasUUID("MutantPet")?world.getEntity(data.getUUID("MutantPet")):null;
        if(existing instanceof Mutant pet && pet.kind().equals("concoction_w")) {
            if(!enabled(data,0)) pet.discard();
            return;
        }
        if(!enabled(data,0)) return;
        var pet=MOBS.get("concoction_w").get().create(world);
        if(pet==null) return;
        pet.setPos(p.position());pet.own(p);pet.setInvulnerable(true);
        if(world.addFreshEntity(pet)) data.putUUID("MutantPet",pet.getUUID());
    }
    static void follow(Mutant pet,ServerPlayer p) {
        var data=settings(p);
        if(!enabled(data,0) || !data.hasUUID("MutantPet") || !pet.getUUID().equals(data.getUUID("MutantPet"))) {pet.discard();return;}
        pet.setSilent(!enabled(data,1));
        if(enabled(data,2) && pet.getRandom().nextBoolean()) Shot.fx(p.serverLevel(),"concoction_bubble",pet.getEyePosition());
        boolean head=enabled(data,3);
        pet.flag(Mutant.HEAD,head);pet.phase(head?1:0);
        if(head) {
            if(!pet.isPassenger()) {
                net.minecraft.world.entity.Entity seat=p;
                while(seat.getFirstPassenger()!=null && seat.getFirstPassenger()!=pet) seat=seat.getFirstPassenger();
                pet.startRiding(seat,true);
            }
            pet.setDeltaMovement(Vec3.ZERO);
        } else {
            if(pet.isPassenger()) pet.stopRiding();
            double distance=pet.distanceTo(p);
            boolean following=distance>(pet.getPersistentData().getBoolean("Following")?3:7.5);
            pet.getPersistentData().putBoolean("Following",following);
            Vec3 goal=p.position().add(0,1,0).subtract(p.getLookAngle().multiply(1.4,0,1.4));
            if(distance>=15 && pet.brain.valid(goal)) pet.setPos(goal);
            pet.setDeltaMovement(following?goal.subtract(pet.position()).normalize().scale(.4):Vec3.ZERO);
            if(following && pet.tickCount%10==0) pet.cue("step");
        }
    }
    Companion(int menu,Inventory inv) {
        super(COMPANION.get(),menu);
        player=inv.player;
        addDataSlots(flags);
        if(player instanceof ServerPlayer server) refresh(server);
    }
    private void refresh(ServerPlayer server) {
        var tag=settings(server);
        for(int i=0;i<4;i++) flags.set(i,enabled(tag,i)?1:0);
    }
    Component label(int index) {
        return Component.translatable(PREFIX+OPTIONS.get(index)).append(" ").append(Component.translatable(flags.get(index)!=0?"options.on":"options.off"));
    }
    @Override public boolean clickMenuButton(Player who,int index) {
        if(!(who instanceof ServerPlayer server) || !stillValid(who) || index<0 || index>=4 || !unlocked(server)) return false;
        var data=settings(server);
        data.putBoolean("mutantmore."+OPTIONS.get(index),!enabled(data,index));
        sync(server);
        refresh(server);
        broadcastChanges();
        return true;
    }
    @Override public boolean stillValid(Player who) {return who==player && who.isAlive();}
    @Override public ItemStack quickMoveStack(Player p,int index) {return ItemStack.EMPTY;}
}
