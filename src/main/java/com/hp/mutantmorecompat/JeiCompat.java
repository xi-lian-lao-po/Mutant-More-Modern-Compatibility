package com.hp.mutantmorecompat;

import java.util.*;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import static com.hp.mutantmorecompat.Content.*;

@JeiPlugin
public final class JeiCompat implements IModPlugin {
    private static final RecipeType<Mutations.Display> TYPE=new RecipeType<>(id("mutation"),Mutations.Display.class);
    private volatile IJeiRuntime active;
    private final Set<Mutations.Display> known=new HashSet<>();
    private List<Mutations.Display> visible=List.of();

    @Override public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"jei");
    }
    @Override public void registerItemSubtypes(ISubtypeRegistration registration) {
        var progress=new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack stack,UidContext context) {
                return Mutations.stage(stack);
            }
            @Override public String getLegacyStringSubtypeInfo(ItemStack stack,UidContext context) {
                return Integer.toString(Mutations.stage(stack));
            }
        };
        for(var steps:Mutations.brewing()) registration.registerSubtypeInterpreter(item("incomplete_"+steps.result()),progress);
    }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }
    private record BrewStep(List<ItemStack> inputs,List<ItemStack> ingredients,ItemStack output,int steps,ResourceLocation uid)
            implements IJeiBrewingRecipe {
        @Override public List<ItemStack> getPotionInputs() {return inputs;}
        @Override public List<ItemStack> getIngredients() {return ingredients;}
        @Override public ItemStack getPotionOutput() {return output;}
        @Override public int getBrewingSteps() {return steps;}
        @Override public ResourceLocation getUid() {return uid;}
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        List<IJeiBrewingRecipe> brews=new ArrayList<>();
        for(var chain:Mutations.brewing()) {
            for(int step=1;step<=chain.ingredients().size();step++) {
                var input=chain.input(step);
                var reagent=new ItemStack(chain.ingredients().get(step-1));
                brews.add(new BrewStep(List.of(input),List.of(reagent),chain.getOutput(input,reagent),step,
                        id("brewing/"+chain.result()+"/"+step)));
            }
        }
        registration.addRecipes(RecipeTypes.BREWING,brews);
        visible=Mutations.displayRules();
        known.clear();
        known.addAll(visible);
        registration.addRecipes(TYPE,visible);
    }
    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        var manager=runtime.getRecipeManager();
        active=runtime;
        Mutations.rulesChanged=()->Minecraft.getInstance().execute(()->{
            if(active!=runtime)return;
            var next=Mutations.displayRules();
            if(next.equals(visible)) return;
            manager.hideRecipes(TYPE,visible.stream().filter(row->!next.contains(row)).toList());
            var added=next.stream().filter(known::add).toList();
            if(!added.isEmpty()) manager.addRecipes(TYPE,added);
            manager.unhideRecipes(TYPE,next);
            visible=next;
        });
        Mutations.rulesChanged.run();
    }
    @Override public void onRuntimeUnavailable() {
        active=null;
        Mutations.rulesChanged=()->{};
        known.clear();
        visible=List.of();
    }

    private static final class Category implements IRecipeCategory<Mutations.Display> {
        private final IDrawable icon,arrow,plus;
        Category(IGuiHelper gui) {
            icon=gui.createDrawableItemStack(new ItemStack(item("compound_z")));
            arrow=gui.getRecipeArrow();
            plus=gui.getRecipePlusSign();
        }
        @Override public RecipeType<Mutations.Display> getRecipeType() {return TYPE;}
        @Override public Component getTitle() {return Component.translatable("jei.mutantmore_compat.mutation");}
        @Override public IDrawable getIcon() {return icon;}
        @Override public int getWidth() {return 150;}
        @Override public int getHeight() {return 72;}
        private static SpawnEggItem egg(ResourceLocation key) {
            return SpawnEggItem.byId(BuiltInRegistries.ENTITY_TYPE.get(key));
        }
        @Override public void setRecipe(IRecipeLayoutBuilder layout,Mutations.Display row,IFocusGroup focus) {
            var input=egg(row.input());
            var output=egg(row.output());
            if(input!=null) layout.addInputSlot(12,6).setStandardSlotBackground().addItemStack(new ItemStack(input));
            layout.addInputSlot(57,6).setStandardSlotBackground().addItemStacks(
                    List.of(new ItemStack(item("formula_y")),new ItemStack(item("compound_z"))));
            if(output!=null) layout.addOutputSlot(122,6).setOutputSlotBackground().addItemStack(new ItemStack(output));
        }
        private static void label(GuiGraphics g,Component text,int center,int y,int width) {
            var font=Minecraft.getInstance().font;
            float scale=Math.min(1,width/(float)Math.max(1,font.width(text)));
            g.pose().pushPose();
            g.pose().translate(center,y,0);
            g.pose().scale(scale,scale,1);
            g.drawString(font,text,-font.width(text)/2,0,0xff494047,false);
            g.pose().popPose();
        }
        @Override public void draw(Mutations.Display row,IRecipeSlotsView slots,GuiGraphics g,double x,double y) {
            plus.draw(g,36,9);
            arrow.draw(g,84,6);
            label(g,BuiltInRegistries.ENTITY_TYPE.get(row.input()).getDescription(),37,29,71);
            label(g,BuiltInRegistries.ENTITY_TYPE.get(row.output()).getDescription(),113,29,71);
            if(!row.biome().isEmpty()) label(g,Component.translatable("jei.mutantmore_compat.biome","#"+row.biome()),75,44,148);
            if(!row.effect().isEmpty()) label(g,Component.translatable("jei.mutantmore_compat.effect","#"+row.effect()),75,57,148);
        }
    }
}
