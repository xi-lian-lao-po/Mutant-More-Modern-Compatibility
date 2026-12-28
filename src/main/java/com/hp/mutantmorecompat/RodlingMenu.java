package com.hp.mutantmorecompat;

import java.util.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import static com.hp.mutantmorecompat.Content.*;

final class RodlingMenu extends AbstractContainerMenu {
    static final String PREFIX="gui.mutantmore.rodling_checker.";
    private static final List<String> SETTINGS=List.of("follow_type","attack_type","griefing","show_name","particles","silent");
    static final int ROWS=5;
    private record Rename(int menu,int entity,String text) implements CustomPacketPayload {
        private static final Type<Rename> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"rodling_name"));
        @Override public Type<Rename> type() {return ID;}
    }
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToServer(Rename.ID,
                StreamCodec.composite(ByteBufCodecs.VAR_INT,Rename::menu,ByteBufCodecs.VAR_INT,Rename::entity,
                        ByteBufCodecs.STRING_UTF8,Rename::text,Rename::new),(msg,ctx)->{
                    if(ctx.player() instanceof ServerPlayer p && p.containerMenu instanceof RodlingMenu menu
                            && menu.containerId==msg.menu && menu.stillValid(p) && msg.text.length()<=32
                            && msg.text.chars().noneMatch(ch->ch==167 || Character.isISOControl(ch))) {
                        var pet=menu.single();
                        if(pet!=null && pet.getId()==msg.entity)pet.setCustomName(msg.text.isBlank()?null:Component.literal(msg.text));
                    }
                }));
    }
    void rename(Mutant pet,String text) {
        PacketDistributor.sendToServer(new Rename(containerId,pet.getId(),text));
    }
    private Mutant single() {
        if(selection.size()!=1)return null;
        for(var m:pets)if(selection.contains(m.getUUID()) && accessible(m))return m;
        return null;
    }
    private final Player player;
    private final List<Mutant> pets=new ArrayList<>();
    private final Set<UUID> selection=new HashSet<>();
    // 页码、总页数、选中数、六个设置，然后按行发送实体编号与勾选状态。编号拆成两段，兼容短整数同步。
    private final SimpleContainerData view=new SimpleContainerData(10+ROWS*3);
    static void open(ServerPlayer player,Mutant focused) {
        player.openMenu(new SimpleMenuProvider((id,inv,p)->new RodlingMenu(id,inv,focused),
                Component.translatable("item.mutantmore.rodling_checker")));
    }
    RodlingMenu(int id,Inventory inv) {this(id,inv,null);}
    private RodlingMenu(int id,Inventory inv,Mutant focused) {
        super(CHECKER.get(),id);
        player=inv.player;
        addDataSlots(view);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)
            addSlot(new Slot(inv,9+9*row+col,8+18*col,110+18*row));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+18*col,168));
        if(player instanceof ServerPlayer) {
            pets.addAll(player.level().getEntitiesOfClass(Mutant.class,player.getBoundingBox().inflate(Configs.blazeGear.i("checker_detect_rodling_range")),this::accessible));
            pets.sort(Comparator.comparingDouble(player::distanceToSqr));
            if(!pets.isEmpty()) {
                int index=focused==null?0:Math.max(0,pets.indexOf(focused));
                selection.add(pets.get(index).getUUID());
                view.set(0,Math.max(0,index-ROWS+1));
            }
            refresh();
        }
    }
    private boolean accessible(Mutant pet) {
        return pet.isAlive() && pet.level()==player.level() && pet.ownedRodling(player) && pet.distanceToSqr(player)<=Math.pow(Configs.blazeGear.i("checker_detect_rodling_range"),2);
    }
    int page() {return view.get(0);}
    int pages() {return view.get(1);}
    int selected() {return view.get(2);}
    boolean marked(int row) {return view.get(11+3*row)==1;}
    Mutant visiblePet(int row) {
        int id=(view.get(9+3*row)&65535)|(view.get(10+3*row)<<16);
        return id!=0 && player.level().getEntity(id) instanceof Mutant pet && pet.kind().equals("rodling")?pet:null;
    }
    private void refresh() {
        view.set(1,Math.max(1,pets.size()-ROWS+1));
        view.set(2,selection.size());
        for(int row=0;row<ROWS;row++) {
            int index=page()+row;
            Mutant pet=index<pets.size()?pets.get(index):null;
            int id=pet!=null && accessible(pet)?pet.getId():0;
            view.set(9+3*row,id&65535);
            view.set(10+3*row,id>>>16);
            view.set(11+3*row,id!=0 && selection.contains(pet.getUUID())?1:0);
        }
        var first=pets.stream().filter(m->selection.contains(m.getUUID())).findFirst().orElse(null);
        for(int i=0;i<6;i++) view.set(3+i,first==null?0:Math.floorMod(first.getPersistentData().getInt(SETTINGS.get(i)),i<2?3:2));
    }
    @Override public void broadcastChanges() {
        if(player instanceof ServerPlayer) {
            var pet=single();
            float heal=pet==null?0:pet.getMaxHealth()*Configs.rod.i("tamed_fed_heal_percent")/100f;
            view.set(9+3*ROWS,heal<=0?0:Math.clamp((int)(15*pet.getPersistentData().getFloat("FoodHealing")/heal),0,15));
        }
        super.broadcastChanges();
    }
    int healing() {return view.get(9+3*ROWS);}
    Component setting(int i) {return Component.translatable(PREFIX+SETTINGS.get(i));}
    Component label(int i) {
        int value=view.get(3+i);
        String selected=switch(i) {
            case 0 -> PREFIX+List.of("follow_follow","follow_wander","follow_sit").get(value);
            case 1 -> PREFIX+List.of("attack_sight","attack_provoked","attack_none").get(value);
            case 2,4 -> value==0?"options.on":"options.off";
            default -> value==0?"options.off":"options.on";
        };
        return Component.translatable(selected);
    }
    @Override public boolean stillValid(Player p) {
        return player==p && p.isAlive() && (p.getMainHandItem().is(item("rodling_checker")) || p.getOffhandItem().is(item("rodling_checker")));
    }
    @Override public boolean clickMenuButton(Player who,int button) {
        if(!(who instanceof ServerPlayer) || !stillValid(who) || button<0 || button>24+pages()) return false;
        if(button>=25)view.set(0,button-25);
        else if(button>=21) {
            var pet=single();
            if(pet==null || !pet.checkerItem(player,getCarried(),button-21))return false;
        } else if(button>=16) {
            int i=page()+button-16;
            if(i>=pets.size() || !accessible(pets.get(i)))return false;
            selection.clear();selection.add(pets.get(i).getUUID());
        } else if(button<ROWS) {
            int i=page()+button;
            if(i>=pets.size() || !accessible(pets.get(i))) return false;
            var id=pets.get(i).getUUID();
            if(!selection.remove(id)) selection.add(id);
        } else if(button==5)return false;
        else if(button==6) {
            for(var m:pets) if(accessible(m)) selection.add(m.getUUID());
        } else if(button==7) selection.clear();
        else if(button==8 || button==9) view.set(0,Math.clamp(page()+(button==8?-1:1),0,pages()-1));
        else {
            int index=button-10;
            int value=(view.get(3+index)+1)%(index<2?3:2);
            for(var m:pets) if(selection.contains(m.getUUID()) && accessible(m)) {
                m.getPersistentData().putInt(SETTINGS.get(index),value);
                if(index==5) m.setSilent(value!=0);
                if(index==3) m.setCustomNameVisible(value!=0);
                if(index==1) m.setTarget(null);
            }
        }
        refresh();
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player,int index) {
        if(index<0 || index>=slots.size())return ItemStack.EMPTY;
        var slot=slots.get(index);
        var stack=slot.getItem();
        if(stack.isEmpty() || stack.is(item("rodling_checker")))return ItemStack.EMPTY;
        var copy=stack.copy();
        if(!moveItemStackTo(stack,index<27?27:0,index<27?36:27,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player,stack);
        return copy;
    }
}
