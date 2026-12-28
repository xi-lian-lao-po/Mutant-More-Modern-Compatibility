package com.hp.mutantmorecompat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import static com.hp.mutantmorecompat.Content.id;

abstract class PetScreens<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    PetScreens(T menu,Inventory inv,Component title,int w,int h) {
        super(menu,inv,title,w,h);
    }
    Button control(int number,int x,int y,int w,int h,Component caption) {
        return addRenderableWidget(Button.builder(caption,b->{
            if(minecraft.gameMode!=null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,number);
        }).bounds(leftPos+x,topPos+y,w,h).build());
    }
    static final class Follower extends PetScreens<Companion> {
        private final Button[] choices=new Button[4];
        Follower(Companion menu,Inventory inv,Component title) {super(menu,inv,title,176,166);}
        @Override protected void init() {
            super.init();
            for(int i=0;i<4;i++) choices[i]=control(i,18,45+i*30,140,20,menu.label(i));
        }
        @Override public void containerTick() {
            super.containerTick();
            for(int i=0;i<4;i++) choices[i].setMessage(menu.label(i));
        }
        @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
            super.extractBackground(g,mx,my,dt);
            g.blit(RenderPipelines.GUI_TEXTURED,id("textures/gui/concoction_w.png"),leftPos,topPos,0,0,imageWidth,imageHeight,256,256);
        }
        @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {g.centeredText(font,title,88,17,0xffffffff);}
    }
    static final class Checker extends PetScreens<RodlingMenu> {
        private static final net.minecraft.resources.Identifier PANEL=id("textures/gui/rodling_checker.png");
        private final Button[] rows=new Button[RodlingMenu.ROWS],checks=new Button[RodlingMenu.ROWS];
        private net.minecraft.client.gui.components.EditBox name;
        private Mutant focused;
        private int setting,clock;
        private boolean dragging;
        private Button settings,all;
        Checker(RodlingMenu menu,Inventory inv,Component title) {super(menu,inv,title,278,192);}
        private void send(int code) {
            if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,code);
        }
        private void sprite(GuiGraphicsExtractor g,int x,int y,int u,int v,int w,int h) {
            g.blit(RenderPipelines.GUI_TEXTURED,PANEL,x,y,u,v,w,h,512,256);
        }
        private void center(GuiGraphicsExtractor g,Component label,int x,int y,int width) {
            int raw=font.width(label);
            float scale=Math.min(1f,width/(float)Math.max(1,raw));
            g.pose().pushMatrix();
            g.pose().translate(x,y+(1f-scale)*4f);
            g.pose().scale(scale,scale);
            g.text(font,label,-raw/2,0,0xffffffff,true);
            g.pose().popMatrix();
        }
        private final class PanelButton extends Button {
            private final int code;
            PanelButton(int code,int x,int y,int w,int h,Runnable action) {
                super(Checker.this.leftPos+x,Checker.this.topPos+y,w,h,Component.empty(),b->action.run(),DEFAULT_NARRATION);
                this.code=code;
            }
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
                int x=getX(),y=getY();
                boolean hover=isHoveredOrFocused();
                if(code<5) {
                    Mutant pet=menu.visiblePet(code);
                    if(pet==null)return;
                    sprite(g,x,y,281,hover || menu.marked(code) && menu.selected()==1?41:5,88,33);
                    InventoryScreen.extractEntityInInventoryFollowsMouse(g,x+3,y+3,x+29,y+30,25,0,x+16,y+16,pet);
                    center(g,pet.getDisplayName(),x+57,y+7,57);
                    if(pet.helmet())sprite(g,x+34,y+19,307,97,9,9);
                    if(pet.shields())sprite(g,x+46,y+19,320,97,9,9);
                } else if(code<10)sprite(g,x,y,menu.marked(code-5)?488:475,hover?51:39,11,11);
                else if(code==10 || code==11)sprite(g,x,y,hover?488:467,code==11?22:8,17,11);
                else if(code==12) {
                    sprite(g,x,y,376,hover?95:80,99,15);
                    center(g,getMessage(),x+49,y+4,91);
                } else {
                    sprite(g,x,y,376,hover?40:0,90,40);
                    center(g,menu.setting(setting),x+45,y+10,82);
                    center(g,menu.label(setting),x+45,y+22,82);
                }
            }
        }
        @Override protected void init() {
            super.init();
            focused=null;
            for(int i=0;i<rows.length;i++) {
                int index=i,y=19+33*i;
                // 小勾选区与整行重叠，先处理勾选，再处理行选择。
                checks[i]=addWidget(new PanelButton(i+5,249,y+18,11,11,()->send(index)));
                rows[i]=addRenderableWidget(new PanelButton(i,176,y,88,33,()->send(16+index)));
            }
            addRenderableWidget(new PanelButton(10,153,26,17,11,()->setting=(setting+5)%6));
            addRenderableWidget(new PanelButton(11,153,85,17,11,()->setting=(setting+1)%6));
            all=addRenderableWidget(new PanelButton(12,175,4,99,15,()->send(menu.selected()>1?7:6)));
            settings=addRenderableWidget(new PanelButton(13,82,41,90,40,()->send(10+setting)));
            name=addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font,leftPos+7,topPos+8,71,12,Component.translatable("container.repair")));
            name.setBordered(false);name.setMaxLength(32);name.setTextColor(0xffffffff);
            name.setResponder(value->{if(name.isFocused() && focused!=null && menu.selected()==1)menu.rename(focused,value);});
            update();
        }
        private void update() {
            Mutant next=null;
            int count=0;
            for(int i=0;i<rows.length;i++) {
                Mutant m=menu.visiblePet(i);
                rows[i].visible=checks[i].visible=m!=null;
                if(m!=null) {
                    rows[i].setMessage(m.getDisplayName());
                    if(menu.marked(i))count++;
                }
            }
            if(count>0) {
                int n=clock/40%count;
                for(int i=0;i<rows.length;i++)if(menu.marked(i) && menu.visiblePet(i)!=null && n--==0)next=menu.visiblePet(i);
            }
            if(focused!=next) {
                focused=next;name.setFocused(false);
                name.setValue(next==null?"":next.getName().getString());
            }
            name.setEditable(focused!=null && menu.selected()==1);
            settings.active=menu.selected()>0;
            settings.setMessage(menu.setting(setting));
            all.setMessage(Component.translatable(RodlingMenu.PREFIX+(menu.selected()>1?"unselect_all":"select_all")));
        }
        @Override public void containerTick() {super.containerTick();clock++;update();}
        @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
            if(x>=leftPos+175 && x<leftPos+276 && menu.pages()>1)send(dy>0?8:9);
            else setting=Math.floorMod(setting+(dy>0?-1:1),6);
            return true;
        }
        private void scroll(double y) {
            int page=Math.clamp((int)((y-topPos-19)*menu.pages()/165),0,Math.max(0,menu.pages()-1));
            if(page!=menu.page())send(25+page);
        }
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
            double mx=event.x(),my=event.y();
            double x=mx-leftPos,y=my-topPos;
            if(x>=265 && x<274 && y>=19 && y<184 && menu.pages()>1) {dragging=true;scroll(my);return true;}
            if(x>=7 && x<25 && y>=25 && y<97 && focused!=null && menu.selected()==1) {send(21+(int)((y-25)/18));return true;}
            return super.mouseClicked(event,twice);
        }
        @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) {
            if(dragging) {scroll(event.y());return true;}
            return super.mouseDragged(event,dx,dy);
        }
        @Override public boolean mouseReleased(MouseButtonEvent event) {
            dragging=false;
            return super.mouseReleased(event);
        }
        @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
            super.extractBackground(g,mx,my,dt);
            int x=leftPos,y=topPos;
            sprite(g,x,y,0,0,278,192);
            sprite(g,x+265,y+19+138*menu.page()/Math.max(1,menu.pages()-1),menu.pages()>1?284:292,98,8,27);
            for(int i=0;i<4;i++) {
                int sy=y+25+i*18;
                if(menu.selected()!=1)sprite(g,x+7,sy,283,76,18,18);
                else switch(i) {
                    case 0,1 -> {
                        if(focused!=null && (i==0?focused.helmet():focused.shields()))
                            g.item(new net.minecraft.world.item.ItemStack(Content.item(i==0?"rodling_helmet":"rodling_shields")),x+8,sy+1);
                        else sprite(g,x+7,sy,284,129+i*18,18,18);
                    }
                    case 2 -> sprite(g,x+7,sy,18*(clock/30%2),196,18,18);
                    case 3 -> sprite(g,x+7,sy,284+18*(clock/30%12),165,18,18);
                }
                sprite(g,x+3,sy-4,i<2?307:i==2?320:333,97,9,9);
            }
            if(focused==null)return;
            InventoryScreen.extractEntityInInventoryFollowsMouse(g,x+25,y+25,x+78,y+97,60,-.075f,mx,my,focused);
            int health=Math.clamp((int)(90*focused.getHealth()/focused.getMaxHealth()),0,90);
            sprite(g,x+82,y+4,399,110,health,15);
            sprite(g,x+82,y+4,307,110,health,15-menu.healing());
            center(g,Component.literal((int)Math.ceil(focused.getHealth())+"/"+(int)Math.ceil(focused.getMaxHealth())),x+127,y+8,86);
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
            super.extractRenderState(g,mx,my,dt);
            for(Button b:checks)if(b.visible)b.extractRenderState(g,mx,my,dt);
            for(Button row:rows)if(row.visible && row.isHovered() && font.width(row.getMessage())>57)g.setTooltipForNextFrame(font,row.getMessage(),mx,my);
            if(settings.isHovered() && (font.width(menu.setting(setting))>82 || font.width(menu.label(setting))>82))
                g.setTooltipForNextFrame(font,menu.setting(setting).copy().append(" ").append(menu.label(setting)),mx,my);
            int x=mx-leftPos,y=my-topPos;
            if(x>=7 && x<25 && y>=25 && y<97) {
                String key=switch((y-25)/18) {
                    case 0 -> "item.mutantmore.rodling_helmet";
                    case 1 -> "item.mutantmore.rodling_shields";
                    case 2 -> "item.minecraft.coal";
                    default -> "item.minecraft.red_dye";
                };
                g.setTooltipForNextFrame(font,Component.translatable(key),mx,my);
            }
        }
        @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {
            g.text(font,Component.translatable(RodlingMenu.PREFIX+"settings"),82,28,0xff404040,false);
        }
    }
}
