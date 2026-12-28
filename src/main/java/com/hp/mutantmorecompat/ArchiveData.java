package com.hp.mutantmorecompat;

import com.google.gson.*;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.regex.Pattern;
import org.hp.hpslib.archive.OriginalArchive;

final class ArchiveData {
    private static final Pattern CLIENT = Pattern.compile("assets/mutantmore/((models|particles|blockstates)/[a-z0-9_/.-]+[.]json|textures/[a-z0-9_./-]+[.]png([.]mcmeta)?|sounds/[a-z0-9_/.-]+[.]ogg|lang/en_us.json|sounds.json|texts/mutantmore_splashes.txt)");
    private static final Pattern SERVER = Pattern.compile("data/(mutantmore/((advancements|loot_tables|recipes|tags|mutation_type|worldgen|damage_type)/[a-z0-9_./-]+[.]json|structures/[a-z0-9_]+[.]nbt)|(minecraft|forge)/tags/[a-z0-9_./-]+[.]json)");
    // 原文件包含四份没有注册项的粒子配置，其中两份引用缺失贴图。
    private static final Set<String> UNUSED=Set.of("particles/red_sand.json","particles/motion_sand.json",
            "particles/red_motion_sand.json","particles/wither_swirl.json");
    final Map<String,Map<String,byte[]>> data = new TreeMap<>(), assets = new TreeMap<>();
    final Set<String> sounds = new TreeSet<>(), particles = new TreeSet<>();

    ArchiveData(boolean client) throws IOException {
        try (var jar = OriginalArchive.open(MutantmoreCompat.MOD_ID, MutantmoreCompat.NS)) {
            var names = new TreeSet<>(jar.list(""));
            var serverHash = sha();
            var clientHash = sha();
            var raw=new TreeMap<String,byte[]>();
            for (String path : names) {
                boolean server = SERVER.matcher(path).matches();
                boolean sound = path.equals("assets/mutantmore/sounds.json");
                if (path.startsWith("assets/mutantmore/particles/") && path.endsWith(".json") && !UNUSED.contains(path.substring(18)))
                    particles.add(path.substring(path.lastIndexOf('/')+1,path.length()-5));
                if (!server && !sound && !(client && CLIENT.matcher(path).matches())) continue;
                byte[] bytes = jar.read(path);
                raw.put(path,bytes);
                if (!client && !server) continue;
                var digest = server ? serverHash : clientHash;
                digest.update(path.getBytes(StandardCharsets.UTF_8));
                digest.update((byte)0);
                digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
                digest.update(bytes);
            }
            if (!HexFormat.of().formatHex(serverHash.digest()).equals("4b8daf4a82320e6c2a0974f04770089d0b4a933a32391b8e1e51563b487845b5")
                    || client && !HexFormat.of().formatHex(clientHash.digest()).equals("4e065081129673643395c2124dedd0de21b7528f3eb0f83e1573cef44de3522e"))
                throw new IOException("Unexpected Mutant More resource set");
            // 先校验全部原始字节，再转换资源及生成物品定义。
            for (var file:raw.entrySet()) {
                String path=file.getKey();
                byte[] bytes=file.getValue();
                if (path.equals("assets/mutantmore/sounds.json")) sounds.addAll(parse(bytes).keySet());
                if (!client && !path.startsWith("data/")) continue;
                String[] key = path.split("/",3);
                if (path.startsWith("data/")) putData(key[1],key[2],bytes);
                else {
                    if (UNUSED.contains(key[2])) continue;
                    if (key[2].equals("models/item/hoglance.json")) {
                        String text=new String(bytes,StandardCharsets.UTF_8).stripTrailing();
                        bytes=text.substring(0,text.length()-1).getBytes(StandardCharsets.UTF_8);
                        parse(bytes);
                    }
                    var namespace=assets.computeIfAbsent(key[1], unused -> new TreeMap<>());
                    namespace.put(key[2],bytes);
                    if(key[2].equals("texts/mutantmore_splashes.txt")) namespace.put("texts/splashes.txt",bytes);
                }
            }
            if (client) ItemDefinitions.generate(assets.get(MutantmoreCompat.NS));
        }
    }

    private static MessageDigest sha() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    private static JsonObject parse(byte[] bytes) {
        return JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private void putData(String ns, String path, byte[] bytes) throws IOException {
        path = path.replaceFirst("^recipes/","recipe/").replaceFirst("^structures/","structure/")
                .replaceFirst("^advancements/","advancement/").replaceFirst("^loot_tables/","loot_table/");
        path = path.replaceFirst("^tags/(block|item|entity_type)s/","tags/$1/");
        if (ns.equals("mutantmore") && path.equals("tags/block/removed_by_leafblower.json")) {
            var tag=parse(bytes);
            var values=tag.getAsJsonArray("values");
            for(int i=0;i<values.size();i++) {
                var entry=values.get(i);
                if(entry.isJsonPrimitive() && entry.getAsString().equals("minecraft:grass"))
                    values.set(i,new JsonPrimitive("minecraft:short_grass"));
            }
            bytes=tag.toString().getBytes(StandardCharsets.UTF_8);
        }
        if (ns.equals("mutantmore") && path.equals("tags/item/repairs_mutant_shulker_turret.json")) {
            var tag=parse(bytes);
            var values=tag.getAsJsonArray("values");
            for(int i=0;i<values.size();i++) {
                var entry=values.get(i);
                if(entry.isJsonPrimitive() && entry.getAsString().equals("minecraft:raw_cod"))
                    values.set(i,new JsonPrimitive("minecraft:cod"));
            }
            bytes=tag.toString().getBytes(StandardCharsets.UTF_8);
        }
        if (ns.equals("forge")) {
            ns = "minecraft";
            path = "tags/item/" + switch (path.substring(path.lastIndexOf('/')+1)) {
                case "helmets.json" -> "head_armor.json";
                case "chestplates.json" -> "chest_armor.json";
                case "leggings.json" -> "leg_armor.json";
                case "boots.json" -> "foot_armor.json";
                default -> throw new IOException("Unknown legacy armor tag " + path);
            };
        }
        if (path.equals("worldgen/structure_set/derelict_laboratories.json")) {
            var json=parse(bytes);
            var placement=json.getAsJsonObject("placement");
            placement.addProperty("salt",placement.get("salt").getAsInt());
            bytes=json.toString().getBytes(StandardCharsets.UTF_8);
        }
        if (path.startsWith("recipe/") || path.startsWith("advancement/") || path.startsWith("loot_table/")) {
            var json = parse(bytes);
            if (path.startsWith("recipe/")) {
                var keys=json.getAsJsonObject("key");
                if(keys!=null) for(var key:keys.entrySet()) key.setValue(ingredient(key.getValue()));
                var ingredients=json.getAsJsonArray("ingredients");
                if(ingredients!=null) for(int i=0;i<ingredients.size();i++) ingredients.set(i,ingredient(ingredients.get(i)));
            }
            if (json.has("result") && json.get("result").isJsonObject()) stack(json.getAsJsonObject("result"));
            if (json.has("display")) {
                var display=json.getAsJsonObject("display");
                stack(display.getAsJsonObject("icon"));
                // 新版进度背景由资源标识自动补齐纹理目录与后缀。
                if(display.has("background")) display.addProperty("background",display.get("background").getAsString()
                        .replace(":textures/",":").replaceFirst("[.]png$",""));
            }
            migrate(json);
            bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        }
        if (data.computeIfAbsent(ns, unused -> new TreeMap<>()).put(path,bytes) != null)
            throw new IOException("Duplicate mapped data " + ns + ":" + path);
    }

    private static JsonElement ingredient(JsonElement value) throws IOException {
        if(value.isJsonArray()) {
            var choices=new JsonArray();
            for(var choice:value.getAsJsonArray()) choices.add(ingredient(choice));
            return choices;
        }
        if(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) return value;
        if(value.isJsonObject() && value.getAsJsonObject().size()==1) {
            var entry=value.getAsJsonObject();
            if(entry.has("item")) {
                var item=entry.get("item").getAsString();
                return new JsonPrimitive(item.equals("minecraft:chain")?"minecraft:iron_chain":item);
            }
            if(entry.has("tag")) return new JsonPrimitive("#"+entry.get("tag").getAsString());
        }
        throw new IOException("Unexpected recipe ingredient: "+value);
    }

    private static void stack(JsonObject stack) {
        if (stack != null && stack.has("item")) stack.add("id",stack.remove("item"));
        if(stack!=null && stack.has("nbt") && stack.get("nbt").getAsString().equals("{Damage:0}")) {
            stack.remove("nbt");
            var components=new JsonObject();
            components.addProperty("minecraft:damage",0);
            stack.add("components",components);
        }
    }

    private static void migrate(JsonElement e) {
        if (e.isJsonArray()) { e.getAsJsonArray().forEach(ArchiveData::migrate); return; }
        if (!e.isJsonObject()) return;
        var o = e.getAsJsonObject();
        if (o.has("structure")) o.add("structures",o.remove("structure"));
        if (o.has("function") && o.get("function").getAsString().equals("minecraft:looting_enchant")) {
            o.addProperty("function","minecraft:enchanted_count_increase");
            o.addProperty("enchantment","minecraft:looting");
        }
        if (o.has("condition") && o.get("condition").getAsString().equals("minecraft:match_tool")) {
            var p = o.getAsJsonObject("predicate");
            if (p.has("enchantments")) {
                var conditions = new JsonObject();
                var list = p.remove("enchantments").getAsJsonArray();
                for (var element : list) {
                    var entry = element.getAsJsonObject();
                    if (entry.has("enchantment")) entry.add("enchantments",entry.remove("enchantment"));
                }
                conditions.add("minecraft:enchantments",list);
                p.add("predicates",conditions);
            }
        }
        o.entrySet().forEach(entry -> migrate(entry.getValue()));
    }
}
