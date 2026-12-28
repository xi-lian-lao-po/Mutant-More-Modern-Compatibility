package com.hp.mutantmorecompat;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;
import static com.hp.mutantmorecompat.MutantmoreCompat.NS;

final class Content {
    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(NS,path); }
    static Item item(String name) { return BuiltInRegistries.ITEM.get(id(name)); }
    static Block block(String name) { return BuiltInRegistries.BLOCK.get(id(name)); }
    private static final DeferredRegister<MapDecorationType> MARKERS=DeferredRegister.create(Registries.MAP_DECORATION_TYPE,NS);
    static final DeferredHolder<MapDecorationType,MapDecorationType> LAB_MARKER=MARKERS.register("derelict_laboratory",
            ()->new MapDecorationType(id("map/derelict_laboratory"),true,0x78658d,true,false));
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,MutantmoreCompat.MOD_ID);
    static final Supplier<MenuType<RodlingMenu>> CHECKER=MENUS.register("rodling_checker",()->new MenuType<>(RodlingMenu::new,FeatureFlags.VANILLA_SET));
    static final Supplier<MenuType<Companion>> COMPANION=MENUS.register("concoction_w",()->new MenuType<>(Companion::new,FeatureFlags.VANILLA_SET));
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE,NS);
    static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,NS);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT,NS);
    static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE,NS);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT,NS);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,NS);
    private static final DeferredRegister<ArmorMaterial> MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,MutantmoreCompat.MOD_ID);
    static final DeferredHolder<ArmorMaterial,ArmorMaterial> HOG_ARMOR=material("hog_helm",true);
    static final DeferredHolder<ArmorMaterial,ArmorMaterial> WITHER_ARMOR=material("mutant_wither_skeleton",false);
    private static DeferredHolder<SoundEvent,SoundEvent> witherEquip;

    private static DeferredHolder<ArmorMaterial,ArmorMaterial> material(String name,boolean hog) {
        return MATERIALS.register(name,()->new ArmorMaterial(
                Map.of(ArmorItem.Type.HELMET,3,ArmorItem.Type.CHESTPLATE,7,ArmorItem.Type.LEGGINGS,6,ArmorItem.Type.BOOTS,3),
                15,hog?SoundEvents.ARMOR_EQUIP_IRON:witherEquip,
                ()->Ingredient.of(net.minecraft.tags.TagKey.create(Registries.ITEM,id(hog?"repairs_hog_helm":"repairs_mutant_wither_skeleton_armour"))),
                List.of(new ArmorMaterial.Layer(id(name))),hog?3:0,.1f));
    }
    static void play(Entity e,String name) {
        e.level().playSound(null,e.blockPosition(),BuiltInRegistries.SOUND_EVENT.get(id(name)),e.getSoundSource(),1,1);
    }
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NS);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NS);
    static final Map<String,Supplier<EntityType<Mutant>>> MOBS = new LinkedHashMap<>();
    static final Map<String,Supplier<EntityType<Shot>>> SHOTS = new LinkedHashMap<>();
    static final Map<String,Supplier<BlockEntityType<Devices.Tile>>> DEVICES = new HashMap<>();
    static final Map<String,Supplier<SimpleParticleType>> FX = new HashMap<>();
    static final Map<String,Stats> STATS = new HashMap<>();
    static final ModConfigSpec.Builder CFG = Configs.serverBuilder();
    static final ModConfigSpec.BooleanValue BARS = CFG.define("bossBars",false);
    static final ModConfigSpec.IntValue REVIVES=Configs.husk.integer("get_up_times");
    static final ModConfigSpec.IntValue ICE_LIVES=Configs.frost.integer("get_up_times");
    static final ModConfigSpec.IntValue VINE_LIVES=Configs.jungle.integer("get_up_times");
    static final ModConfigSpec.BooleanValue SUMMON=CFG.comment("允许召唤援军").define("summonMinions",true);
    static final ModConfigSpec.IntValue REINFORCEMENTS=CFG.comment("每个首领在附近可维持的同类特殊援军数量，零为不限制").defineInRange("nearbyMinionsPerType",0,0,256);
    static final ModConfigSpec.IntValue SAND_TICKS=Configs.sand.integer("min_lifespan");
    static final ModConfigSpec.BooleanValue BYPASS=CFG.comment("连续攻击穿透受击冷却").define("comboBypass",true);
    static ModConfigSpec CONFIG;
    static net.minecraft.world.damagesource.DamageSource damage(String key,Entity direct,Entity owner) {
        var types=direct.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new net.minecraft.world.damagesource.DamageSource(types.getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE,id(key))),direct,owner);
    }
    record Stats(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue attack, ModConfigSpec.BooleanValue grief,
                 double speed, double defense, double resistance, double hp, double damage) {}
    static final DeferredHolder<MobEffect,MobEffect> RAGE = effect("enraged",0xac231c,true);
    static final DeferredHolder<MobEffect,MobEffect> FREEZE = effect("freezing",0x8feffa,false);
    static final DeferredHolder<MobEffect,MobEffect> FATIGUE = effect("jumping_fatigue",0xcb974d,false);
    private static DeferredHolder<MobEffect,MobEffect> effect(String key,int color,boolean positive) {
        return EFFECTS.register(key, () -> new MobEffect(positive?MobEffectCategory.BENEFICIAL:MobEffectCategory.HARMFUL,color) {});
    }

    private static void mob(String key,float width,float height,double health,double damage,double speed,double armor,double resistance) {
        MOBS.put(key,TYPES.register(key,() -> {
            var builder = EntityType.Builder.<Mutant>of((type,level)->new Mutant(type,level,key), MobCategory.MONSTER)
                    .sized(width,height).clientTrackingRange(10).updateInterval(3);
            if (Set.of("mutant_blaze","mutant_wither_skeleton","rodling").contains(key)) builder.fireImmune();
            return builder.build(id(key).toString());
        }));
        var options=Configs.mob(key);
        CFG.push(key);
        STATS.put(key,new Stats(options!=null && !key.equals("rodling")?options.decimal("max_health"):CFG.comment("首次生成时的生命上限").defineInRange("health",health,1,1024),
                CFG.comment("技能基础攻击力").defineInRange("damage",damage,0,2048),
                CFG.comment("允许在全局规则开启时改动地形").define("grief",true),
                speed,armor,resistance,health,damage));
        CFG.pop();
    }

    static void register(IEventBus bus, ArchiveData packs) {
        mob("mutant_husk",1.9f,3.4f,180,14,.24,4,1);
        mob("mutant_blaze",1.9f,4.5f,250,10,.25,10,1);
        mob("mutant_shulker",2.75f,2.75f,300,10,.275,10,1);
        mob("mutant_wither_skeleton",1.25f,3.9f,200,14,.27,6,1);
        mob("mutant_hoglin",2.9f,3.0f,250,14,.28,12,1);
        mob("mutant_frozen_zombie",1.8f,3.2f,100,12,.22,2,1);
        mob("mutant_jungle_zombie",1.8f,3.2f,60,10,.24,2,1);
        mob("mutant_phantom",2.9f,2.5f,150,10,.24,0,1);
        mob("rodling",0.25f,0.65f,10,6,.125,0,0);
        mob("mutant_shulker_trap",0.95f,0.5f,5,6,0,5,1);
        mob("mutant_shulker_turret",1.25f,4.25f,200,6,0,10,1);
        mob("sentry_vine",1.25f,3.0f,100,6,0,0,1);
        mob("concoction_w",0.5f,0.75f,12,2,.32,0,0);
        CONFIG = CFG.build();
        for (String key : List.of("mutation_cloud","mutant_wither_skeleton_body_part","wither_bomb","mutant_blaze_shields",
                "zombie_resurrection","area_damage","icicle_spike","ice_cube","thrown_mutation_potion","wither_slash",
                "mutant_shulker_bullet","custom_shulker_bullet","mutant_blaze_fireball","rodling_fireball",
                "mutant_blaze_rod_projectile","sand_boulder","thrown_icicle","giant_snowball")) {
            float width=switch(key) {
                case "mutation_cloud","sand_boulder" -> 1.5f;
                case "mutant_wither_skeleton_body_part" -> .7f;
                case "wither_bomb" -> .75f;
                case "mutant_blaze_shields" -> .4f;
                case "zombie_resurrection" -> .6f;
                case "icicle_spike" -> 1.6f;
                case "thrown_mutation_potion" -> .25f;
                case "wither_slash" -> 1.25f;
                case "mutant_shulker_bullet" -> .85f;
                case "custom_shulker_bullet","rodling_fireball" -> .3125f;
                case "mutant_blaze_rod_projectile" -> .5f;
                case "giant_snowball" -> 1.8f;
                default -> 1f;
            };
            float height=switch(key) {
                case "mutant_blaze_shields" -> 1.6f;
                case "zombie_resurrection" -> 1.95f;
                case "icicle_spike" -> 2f;
                case "wither_slash" -> .25f;
                default -> width;
            };
            SHOTS.put(key,TYPES.register(key,()->EntityType.Builder.<Shot>of((type,level)->new Shot(type,level,key),MobCategory.MISC)
                    .sized(width,height).clientTrackingRange(8).updateInterval(2).build(id(key).toString())));
        }
        for (String name : packs.sounds) {
            var event=SOUNDS.register(name,()->SoundEvent.createVariableRangeEvent(id(name)));
            if(name.equals("item.mutant_wither_skeleton_armour.equip")) witherEquip=event;
        }
        for (String name : packs.particles) FX.put(name,PARTICLES.register(name,()->new SimpleParticleType(false)));
        Devices.register();
        for (String key : List.of("mutant_wither_skeleton","mutant_shulker","mutant_blaze","rodling","mutant_husk","mutant_hoglin",
                "mutant_frozen_zombie","mutant_jungle_zombie")) {
            int[] colors=switch(key) {
                case "mutant_wither_skeleton" -> new int[]{0x262629,0x947868};
                case "mutant_shulker" -> new int[]{0x80568f,0xe3d98c};
                case "mutant_blaze" -> new int[]{0xb64e15,0xffda45};
                case "rodling" -> new int[]{0xf6ac2e,0x633729};
                case "mutant_husk" -> new int[]{0xb29b6c,0x594b37};
                case "mutant_hoglin" -> new int[]{0xb56b60,0xffe2b5};
                case "mutant_frozen_zombie" -> new int[]{0x517c91,0xb2f4ff};
                case "mutant_jungle_zombie" -> new int[]{0x405b30,0xb3cf54};
                default -> throw new IllegalArgumentException(key);
            };
            ITEMS.register(key+"_spawn_egg",()->new DeferredSpawnEggItem(MOBS.get(key),colors[0],colors[1],new Item.Properties()));
        }
        for (String key : List.of("formula_y","compound_z","incomplete_formula_y","incomplete_compound_z"))
            ITEMS.register(key,()->new Mutations.Flask(key));
        for (String key : List.of("disc_fragment_adrenaline_rush","disc_fragment_aegis","disc_fragment_forces_unknown",
                "mutant_husk_vocal_cords","mutant_frozen_zombie_spikes","mutant_hoglin_tusk","mutant_wither_skeleton_arms",
                "mutant_wither_skeleton_limb","mutant_wither_skeleton_pelvis","mutant_wither_skeleton_rib",
                "mutant_wither_skeleton_rib_cage","mutant_wither_skeleton_shoulder_pad","mutant_blaze_core",
                "mutant_shulker_shell","rodling_helmet","rodling_shields","mutant_jungle_zombie_vine"))
            ITEMS.register(key,()->new Item(new Item.Properties().stacksTo(key.startsWith("rodling_")?1:64)));
        for (String key : List.of("adrenaline_rush","aegis","forces_unknown"))
            ITEMS.register("music_disc_"+key,()->new Item(new Item.Properties().stacksTo(1).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG,id(key)))));
        Gear.register();
        TABS.register("mutantmore",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.mutant_more"))
                .icon(()->new ItemStack(item("formula_y"))).displayItems((params,output)->ITEMS.getEntries().forEach(e->output.accept(e.get()))).build());
        MARKERS.register(bus);
        MENUS.register(bus);
        TYPES.register(bus);
        TILES.register(bus);
        EFFECTS.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        MATERIALS.register(bus);
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->{
            DispenserBlock.registerProjectileBehavior(item("formula_y"));
            DispenserBlock.registerProjectileBehavior(item("compound_z"));
            DispenserBlock.registerProjectileBehavior(item("wither_bomb"));
            DispenserBlock.registerBehavior(item(Devices.SKULL),ArmorItem.DISPENSE_ITEM_BEHAVIOR);
            CauldronInteraction.WATER.map().put(item("mutant_shulker_shield"),CauldronInteraction.DYED_ITEM);
        }));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event)->MOBS.forEach((key,type)->{
            Stats s = STATS.get(key);
            event.put(type.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,s.hp)
                    .add(Attributes.ATTACK_DAMAGE,s.damage).add(Attributes.MOVEMENT_SPEED,s.speed)
                    .add(Attributes.ARMOR,s.defense).add(Attributes.FOLLOW_RANGE,64)
                    .add(Attributes.KNOCKBACK_RESISTANCE,s.resistance).add(Attributes.STEP_HEIGHT,1.1).build());
        }));
    }
}
