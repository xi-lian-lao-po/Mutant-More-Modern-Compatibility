package com.hp.mutantmorecompat;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class ItemDefinitions {
    private static final List<String> ITEMS=List.of(
            "adaptive_crossbow","compound_z","desert_horn",
            "disc_fragment_adrenaline_rush","disc_fragment_aegis","disc_fragment_forces_unknown",
            "formula_y","freezing_fan","heatstorm_generator",
            "hog_helm","hogfist_gauntlet","hoglance",
            "husk_hammer","icicle_ammo_charge","incomplete_compound_z",
            "incomplete_formula_y","leafblower","music_disc_adrenaline_rush",
            "music_disc_aegis","music_disc_forces_unknown","mutant_blaze_core",
            "mutant_blaze_shields","mutant_blaze_spawn_egg","mutant_frozen_zombie_spawn_egg",
            "mutant_frozen_zombie_spikes","mutant_hoglin_spawn_egg","mutant_hoglin_tusk",
            "mutant_husk_spawn_egg","mutant_husk_vocal_cords","mutant_jungle_zombie_arm",
            "mutant_jungle_zombie_spawn_egg","mutant_jungle_zombie_vine","mutant_jungle_zombie_vine_seed",
            "mutant_shulker_shell","mutant_shulker_shield","mutant_shulker_spawn_egg",
            "mutant_shulker_trap","mutant_shulker_turret","mutant_wither_skeleton_arms",
            "mutant_wither_skeleton_boots","mutant_wither_skeleton_chestplate","mutant_wither_skeleton_leggings",
            "mutant_wither_skeleton_limb","mutant_wither_skeleton_pelvis","mutant_wither_skeleton_rib",
            "mutant_wither_skeleton_rib_cage","mutant_wither_skeleton_shoulder_pad","mutant_wither_skeleton_skull",
            "mutant_wither_skeleton_spawn_egg","quicksand","red_quicksand",
            "rodling_checker","rodling_helmet","rodling_shields",
            "rodling_spawn_egg","sand_cannon","sentry_vine",
            "snowstorm_generator","wither_bomb","withered_scimitar");
    private static final String ITEM="mutantmore:item/";
    private static final List<String> CONTEXTS=List.of("gui","fixed","ground","head","firstperson_lefthand",
            "firstperson_righthand","thirdperson_lefthand","thirdperson_righthand","on_shelf");

    private static JsonObject obj(Object... pairs) {
        var json=new JsonObject();
        for(int i=0;i<pairs.length;i+=2) {
            String key=(String)pairs[i];
            switch(pairs[i+1]) {
                case JsonElement e -> json.add(key,e);
                case Number value -> json.addProperty(key,value);
                case Boolean value -> json.addProperty(key,value);
                default -> json.addProperty(key,pairs[i+1].toString());
            }
        }
        return json;
    }
    private static JsonObject model(String id) {
        return obj("type","minecraft:model","model",id.contains(":")?id:ITEM+id);
    }
    private static JsonObject using(JsonObject active,JsonObject idle) {
        return obj("type","minecraft:condition","property","minecraft:using_item","on_true",active,"on_false",idle);
    }
    private static JsonObject select(String property,JsonArray cases,JsonObject fallback) {
        return obj("type","minecraft:select","property",property,"cases",cases,"fallback",fallback);
    }
    private static JsonObject range(String property,JsonArray entries,JsonObject fallback) {
        return obj("type","minecraft:range_dispatch","property","mutantmore:"+property,"entries",entries,"fallback",fallback);
    }
    private static JsonObject special(String id,String context,boolean active) {
        String base=id+(active && id.equals("mutant_shulker_shield")?"_blocking":"");
        return obj("type","minecraft:special","base",ITEM+base,"model",
                obj("type","mutantmore:held","item",id,"context",context,"active",active));
    }
    private static JsonObject held(String id,boolean active) {
        // 特殊模型提交时不再传入展示上下文，在烘焙前将左右手等视角分开。
        var cases=new JsonArray();
        for(String mode:CONTEXTS) {
            boolean flat=id.equals("mutant_blaze_shields") && !mode.contains("hand");
            cases.add(obj("when",mode,"model",flat?model(id):special(id,mode,active)));
        }
        return select("minecraft:display_context",cases,special(id,"none",active));
    }
    private static JsonObject brew(String name,int count) {
        var stages=new JsonArray();
        for(int i=0;i<=count;i++) stages.add(obj("threshold",i,"model",model(name+"_stage_"+i)));
        return range("brewing_progress",stages,model(name+"_stage_0"));
    }
    private static JsonArray numbers(double... values) {
        var result=new JsonArray();
        for(double value:values)result.add(value);
        return result;
    }
    private static JsonObject projectile(Map<String,byte[]> files,String ammo,boolean inventory) {
        // 原包只有冰锥装填图。沿用弩的展示变换，把原版箭或烟花沿弩槽叠放。
        String suffix=inventory?"_inventory":"";
        String base="adaptive_crossbow_loaded_"+ammo+suffix;
        String parent=ITEM+"adaptive_crossbow_"+(inventory?"loaded_icicle_inventory":"base_loaded_icicle");
        String body=ITEM+"adaptive_crossbow_"+(inventory?"standby_inventory":"pulling_icicle_2");
        files.put("models/item/"+base+".json",bytes(obj("parent",parent,"textures",obj("layer0",body))));
        files.put("models/item/"+base+"_ammo.json",bytes(obj("parent",parent,"textures",obj("layer0","minecraft:item/"+ammo))));
        double angle=Math.toRadians(ammo.equals("arrow")?90:45);
        double scale=ammo.equals("arrow")?1:.82;
        double x=.39-scale*.5*(Math.cos(angle)-Math.sin(angle));
        double y=.61-scale*.5*(Math.sin(angle)+Math.cos(angle));
        var top=model(base+"_ammo");
        top.add("transformation",obj("translation",numbers(x,y,.066),"scale",numbers(scale,scale,1),
                "left_rotation",numbers(0,0,Math.sin(angle/2),Math.cos(angle/2)),"right_rotation",numbers(0,0,0,1)));
        var parts=new JsonArray();
        parts.add(model(base));
        parts.add(top);
        return obj("type","minecraft:composite","models",parts);
    }
    private static JsonObject charged(Map<String,byte[]> files,String ammo) {
        var cases=new JsonArray();
        var modes=new JsonArray();
        for(String mode:List.of("gui","ground","fixed"))modes.add(mode);
        cases.add(obj("when",modes,"model",projectile(files,ammo,true)));
        return select("minecraft:display_context",cases,projectile(files,ammo,false));
    }
    private static JsonObject bow(Map<String,JsonObject> split,Map<String,byte[]> files) {
        var steps=new JsonArray();
        String pull="adaptive_crossbow_pulling_icicle_";
        steps.add(obj("threshold",.6,"model",split.get(pull+1)));
        steps.add(obj("threshold",.9,"model",split.get(pull+2)));
        var normal=using(range("pull",steps,split.get(pull+0)),split.get("adaptive_crossbow"));
        var loaded=split.get("adaptive_crossbow_loaded_icicle");
        var ammo=new JsonArray();
        ammo.add(obj("when","arrow","model",charged(files,"arrow")));
        ammo.add(obj("when","rocket","model",charged(files,"firework_rocket")));
        ammo.add(obj("when","icicle_ammo_charge","model",loaded));
        return obj("type","minecraft:condition","property","mutantmore:loaded","on_false",normal,
                "on_true",select("mutantmore:ammo_type",ammo,loaded));
    }
    private static byte[] bytes(JsonObject value) {
        return value.toString().getBytes(StandardCharsets.UTF_8);
    }
    private static void equipment(Map<String,byte[]> files,String name,String skin) {
        var layers=new JsonObject();
        for(String type:List.of("humanoid","humanoid_leggings","humanoid_baby")) {
            var textures=new JsonArray();
            textures.add(obj("texture","mutantmore:"+name));
            layers.add(type,textures);
            files.put("textures/entity/equipment/"+type+"/"+name+".png",
                    Objects.requireNonNull(files.get("textures/armour/"+skin+".png")));
        }
        files.put("equipment/"+name+".json",bytes(obj("layers",layers)));
    }
    static void generate(Map<String,byte[]> files) {
        var split=new HashMap<String,JsonObject>();
        var animated=new HashSet<String>();
        for(var file:files.entrySet()) {
            String path=file.getKey();
            if(!path.startsWith("models/item/"))continue;
            String id=path.substring(12,path.length()-5);
            var geometry=JsonParser.parseString(new String(file.getValue(),StandardCharsets.UTF_8)).getAsJsonObject();
            geometry.remove("overrides");
            var textures=geometry.getAsJsonObject("textures");
            if(textures!=null && textures.has("particle") && textures.get("particle").getAsString().equals("mutantmore:item/withered_scimitar_flat"))
                textures.addProperty("particle","mutantmore:item/withered_scimitar_inventory");
            if(geometry.has("loader")) {
                if(!geometry.get("loader").getAsString().equals("forge:separate_transforms"))throw new IllegalStateException(path);
                var cases=new JsonArray();
                for(var entry:geometry.getAsJsonObject("perspectives").entrySet()) {
                    cases.add(obj("when",entry.getKey(),"model",model(entry.getValue().getAsJsonObject().get("parent").getAsString())));
                }
                geometry=geometry.getAsJsonObject("base");
                split.put(id,select("minecraft:display_context",cases,model(geometry.get("parent").getAsString())));
            } else if(geometry.has("parent") && geometry.get("parent").getAsString().equals("builtin/entity")) {
                geometry.remove("parent");
                animated.add(id);
                String particle=switch(id) {
                    case "heatstorm_generator","snowstorm_generator" -> "mutantmore:block/"+id+"_off";
                    case "mutant_wither_skeleton_skull","wither_bomb" -> ITEM+"mutant_wither_skeleton/rib";
                    default -> ITEM+(id.contains("shulker_shield")?"mutant_shulker_shield":id);
                };
                geometry.add("textures",obj("particle",particle));
            }
            file.setValue(bytes(geometry));
        }
        for(String id:ITEMS) {
            var root=switch(id) {
                case "adaptive_crossbow" -> bow(split,files);
                case "mutant_shulker_shield" -> using(held(id,true),held(id,false));
                case "mutant_blaze_shields" -> {
                    // 烈焰盾瞬发后由环绕实体维持，兼容持续使用和已生效两种状态。
                    var active=held(id,true);
                    yield using(active,obj("type","minecraft:condition","property","mutantmore:guard_active",
                            "on_true",active,"on_false",held(id,false)));
                }
                case "hoglance" -> using(model("hoglance_charging"),split.get(id));
                case "desert_horn" -> using(model("desert_horn_tooting"),model(id));
                case "incomplete_formula_y" -> brew("formula_y",5);
                case "incomplete_compound_z" -> brew("compound_z",8);
                default -> animated.contains(id)?held(id,false):split.getOrDefault(id,model(id));
            };
            if(id.endsWith("_spawn_egg"))
                files.put("models/item/"+id+".json",bytes(SpawnEggLayers.model(id,root,files)));
            files.put("items/"+id+".json",bytes(obj("model",root)));
        }
        equipment(files,"mutant_wither_skeleton","mutant_wither_skeleton_armour");
        equipment(files,"hog_helm","hog_helm");
    }
}
