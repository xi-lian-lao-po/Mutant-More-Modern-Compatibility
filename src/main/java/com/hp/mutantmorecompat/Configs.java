package com.hp.mutantmorecompat;

import java.util.*;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.minecraft.resources.ResourceLocation;

// 注册阶段和本地配方浏览可能早于配置加载，此时使用同一份默认值。
final class Configs {
    private static final ModConfigSpec.Builder server=new ModConfigSpec.Builder(), client=new ModConfigSpec.Builder();
    private static final Map<String,Group> groups=new HashMap<>();
    static Group mob(String key) { return groups.get(key); }
    static Group view(String key) { return groups.get(key+"_view"); }

    static final class Group {
        private final boolean local;
        private final Map<String,ModConfigSpec.ConfigValue<?>> values=new HashMap<>();
        Group(String name,boolean local) {
            this.local=local;
            groups.put(name+(local?"_view":""),this);
            builder().push(name);
        }
        private ModConfigSpec.Builder builder() { return local?client:server; }
        private void option(String key,Object value) {
            var b=builder();
            values.put(key,switch(value) {
                case Integer i -> b.defineInRange(key,i,0,Integer.MAX_VALUE);
                case Double d -> b.defineInRange(key,d,key.endsWith("attack_speed")?-1024:0,Double.MAX_VALUE);
                case Boolean flag -> b.define(key,flag);
                case List<?> list -> b.defineList(key,list.stream().map(Object::toString).toList(),()->"minecraft:air",
                        o->o instanceof String text && ResourceLocation.tryParse(text)!=null);
                default -> b.define(key,value.toString());
            });
        }
        private Object value(String key) {
            var v=Objects.requireNonNull(values.get(key),key);
            var spec=local?CLIENT:Content.CONFIG;
            return spec!=null && spec.isLoaded()?v.get():v.getDefault();
        }
        boolean b(String key) { return (boolean)value(key); }
        int i(String key) { return (int)value(key); }
        double d(String key) { return ((Number)value(key)).doubleValue(); }
        float f(String key) { return (float)d(key); }
        String text(String key) { return (String)value(key); }
        List<String> list(String key) { return ((List<?>)value(key)).stream().map(Object::toString).toList(); }
        ModConfigSpec.DoubleValue decimal(String key) { return (ModConfigSpec.DoubleValue)values.get(key); }
        ModConfigSpec.IntValue integer(String key) { return (ModConfigSpec.IntValue)values.get(key); }
    }

    static final Group bow=new Group("adaptive_crossbow",false);
    static {
        bow.option("durability",465);
        server.pop();
    }

    static final Group freeze=new Group("freezing_effect",false);
    static {
        freeze.option("max_freezing_amount",200);
        server.pop();
    }

    static final Group heatView=new Group("heat",true);
    static {
        heatView.option("show_heat_hearts",true);
        heatView.option("show_pure_orange_heat_overlay",false);
        heatView.option("show_static_flame_heat_overlay",false);
        heatView.option("show_animated_flame_heat_overlay",true);
        heatView.option("show_orange_edges_heat_overlay",false);
        heatView.option("show_ash_heat_overlay",true);
        client.pop();
    }

    static final Group heat=new Group("heat",false);
    static {
        heat.option("cool_down_speed",0.025);
        heat.option("cool_down_delay",40);
        heat.option("damage",2.0);
        heat.option("damage_interval",20);
        server.pop();
    }

    static final Group blazeView=new Group("mutant_blaze",true);
    static {
        blazeView.option("show_health_bar",false);
        blazeView.option("play_battle_music",true);
        blazeView.option("armoured_texture",true);
        client.pop();
    }

    static final Group blaze=new Group("mutant_blaze",false);
    static {
        blaze.option("exp_reward",50);
        blaze.option("max_health",250.0);
        blaze.option("movement_speed",0.25);
        blaze.option("flying_sideways_speed",0.2);
        blaze.option("flying_sideways_change_speed",0.004);
        blaze.option("flying_movement_speed",0.25);
        blaze.option("flying_vertical_speed",0.1);
        blaze.option("knockback_resistance",1.0);
        blaze.option("armour",10.0);
        blaze.option("armour_toughness",0.0);
        blaze.option("follow_player_distance",64.0);
        blaze.option("follow_non_player_distance",25.0);
        blaze.option("fireball_damage",12.0);
        blaze.option("fireball_explosion_damage",10.0);
        blaze.option("fireball_explosion_radius",3.0);
        blaze.option("fireball_fire_length",5);
        blaze.option("rod_damage",4.0);
        blaze.option("rod_fire_length",3);
        blaze.option("stunnable",true);
        blaze.option("stun_shockwave_damage",20.0);
        blaze.option("stun_shockwave_fire_length",7);
        blaze.option("stun_shockwave_disable_shield_length",100);
        blaze.option("stun_shockwave_range",7.5);
        blaze.option("ignores_invulnerability_time",true);
        blaze.option("shield_regenerate_speed",300);
        blaze.option("uses_fireball_attack",true);
        blaze.option("fireball_attack_extra_fireballs_health_threshold_1",75);
        blaze.option("fireball_attack_extra_fireballs_health_threshold_2",50);
        blaze.option("fireball_attack_cooldown",100);
        blaze.option("uses_rod_shot",true);
        blaze.option("rod_shot_cooldown",600);
        blaze.option("rodling_shot_max_nearby_rodlings",1);
        blaze.option("rodling_shot_rodling_amount",2);
        blaze.option("rodling_shot_armoured_rodlings_health_threshold",50);
        blaze.option("rodling_shot_shielded_rodlings_health_threshold",25);
        blaze.option("rodling_shot_shoot_armoured_rodlings_chance",50);
        blaze.option("rodling_shot_shoot_shielded_rodlings_chance",50);
        blaze.option("uses_fly",true);
        blaze.option("fly_health_threshold",50);
        blaze.option("fly_below_target_start_distance",10.0);
        blaze.option("stop_flying_time",300);
        blaze.option("fly_height",2.0);
        blaze.option("fly_land_search_range_horizontal",15);
        blaze.option("fly_land_search_range_vertical",10);
        blaze.option("fly_approach_target_min_distance",20.0);
        blaze.option("fly_avoid_target_max_distance",15.0);
        blaze.option("fly_cooldown",400);
        blaze.option("avoids_corridors",true);
        blaze.option("avoid_corridor_movement_speed_multiplier",1.5);
        blaze.option("avoids_target",true);
        blaze.option("avoid_target_max_range",10.0);
        blaze.option("stop_avoiding_target_min_distance",15.0);
        blaze.option("avoid_target_movement_speed_multiplier",1.35);
        blaze.option("attacks_players",true);
        blaze.option("following_movement_speed_multiplier",1.35);
        blaze.option("following_target_distance",20.0);
        blaze.option("explode_into_parts",true);
        blaze.option("parts_glow",false);
        blaze.option("part_collision_damage",8.0);
        blaze.option("part_fire_length",5);
        blaze.option("part_persist_length",6000);
        blaze.option("part_amount",32);
        blaze.option("rodling_part_amount",1);
        blaze.option("walk_griefing",true);
        blaze.option("walk_griefing_drops_blocks",false);
        blaze.option("fireball_griefing",true);
        blaze.option("fireball_griefing_drops_blocks",false);
        blaze.option("fireball_explosion_fire",true);
        blaze.option("rod_griefing",true);
        blaze.option("rod_griefing_drops_blocks",false);
        blaze.option("rod_fire",true);
        blaze.option("heat_griefing",true);
        blaze.option("heat_griefing_chance",20);
        blaze.option("hurt_griefing",true);
        blaze.option("hurt_griefing_drops_blocks",false);
        blaze.option("heat_range",10.0);
        blaze.option("heat_range_y",5.0);
        blaze.option("heat_speed",0.005);
        blaze.option("heats_fire_immune_mobs",false);
        blaze.option("despawns",false);
        blaze.option("spawns_naturally",false);
        blaze.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group blazeGearView=new Group("mutant_blaze_rewards",true);
    static {
        blazeGearView.option("shields_first_person_opacity",0.15);
        client.pop();
    }

    static final Group blazeGear=new Group("mutant_blaze_rewards",false);
    static {
        blazeGear.option("shields_use_cooldown",2400);
        blazeGear.option("checker_detect_rodling_range",20);
        blazeGear.option("generator_heat_range",10.0);
        blazeGear.option("generator_heat_range_y",5.0);
        blazeGear.option("generator_heat_speed",0.005);
        blazeGear.option("generator_heats_fire_immune_mobs",false);
        blazeGear.option("generator_heat_griefing",false);
        blazeGear.option("generator_heat_griefing_chance",20);
        server.pop();
    }

    static final Group rod=new Group("rodling",false);
    static {
        rod.option("hostile_exp_reward",5);
        rod.option("hostile_fireball_damage",6.0);
        rod.option("hostile_fireball_fire_length",5);
        rod.option("hostile_fireball_griefing",true);
        rod.option("hostile_shoot_max_distance",10.0);
        rod.option("hostile_max_health",10.0);
        rod.option("hostile_armour",0.0);
        rod.option("hostile_armour_toughness",0.0);
        rod.option("hostile_movement_speed",0.125);
        rod.option("hostile_follow_range",30.0);
        rod.option("hostile_knockback_resistance",0.0);
        rod.option("hostile_ignores_invulnerability_time",true);
        rod.option("hostile_shield_regenerate_speed",150);
        rod.option("hostile_attacks_players",true);
        rod.option("hostile_following_movement_speed_multiplier",1.5);
        rod.option("hostile_following_target_distance",7.5);
        rod.option("tamed_fireball_damage",3.0);
        rod.option("tamed_fireball_fire_length",5);
        rod.option("tamed_friendly_fire",false);
        rod.option("tamed_shoot_max_distance",10.0);
        rod.option("tamed_max_health",15.0);
        rod.option("tamed_armour",0.0);
        rod.option("tamed_armour_toughness",0.0);
        rod.option("tamed_movement_speed",0.125);
        rod.option("tamed_follow_range",20.0);
        rod.option("tamed_knockback_resistance",0.0);
        rod.option("tamed_ignores_invulnerability_time",true);
        rod.option("tamed_shield_regenerate_speed",150);
        rod.option("tamed_fed_heal_percent",20);
        rod.option("tamed_heal_time",100);
        rod.option("tamed_following_movement_speed_multiplier",1.5);
        rod.option("tamed_follow_target_wanted_distance",7.5);
        rod.option("tamed_follow_owner_movement_speed_multiplier",1.5);
        rod.option("tamed_follow_owner_start_min_distance",7.5);
        rod.option("tamed_follow_owner_stop_max_distance",5.0);
        server.pop();
    }

    static final Group frostView=new Group("mutant_frozen_zombie",true);
    static {
        frostView.option("show_health_bar",false);
        frostView.option("play_battle_music",true);
        client.pop();
    }

    static final Group frost=new Group("mutant_frozen_zombie",false);
    static {
        frost.option("exp_reward",40);
        frost.option("max_health",100.0);
        frost.option("movement_speed",0.22);
        frost.option("knockback_resistance",1.0);
        frost.option("armour",2.0);
        frost.option("armour_toughness",0.0);
        frost.option("follow_player_distance",64.0);
        frost.option("follow_non_player_distance",20.0);
        frost.option("melee_attack_damage",6.0);
        frost.option("melee_attack_freezing_length",140);
        frost.option("melee_attack_freezing_level",0);
        frost.option("thrown_icicle_damage",12.0);
        frost.option("thrown_icicle_disable_shield_length",60);
        frost.option("thrown_icicle_freezing_length",100);
        frost.option("thrown_icicle_freezing_level",0);
        frost.option("lost_life_thrown_icicle_bonus",1);
        frost.option("roar_min_summoned_zombies",3);
        frost.option("roar_max_summoned_zombies",7);
        frost.option("roar_summon_zombies_range",10);
        frost.option("roar_summoned_zombie_type","dungeons_mobs:frozen_zombie");
        frost.option("roar_snowstorm_duration",300);
        frost.option("roar_snowstorm_range",20.0);
        frost.option("roar_snowstorm_range_y",10.0);
        frost.option("roar_snowstorm_freeze_speed",1);
        frost.option("roar_snowstorm_max_freeze_amount",200);
        frost.option("ice_smash_damage",14.0);
        frost.option("ice_smash_disable_shield_length",400);
        frost.option("icicle_slam_icicle_damage",16.0);
        frost.option("icicle_slam_icicle_row_length",30);
        frost.option("icicle_slam_freezing_length",100);
        frost.option("icicle_slam_freezing_level",1);
        frost.option("ignores_invulnerability_time",true);
        frost.option("uses_melee_attack",true);
        frost.option("max_melee_attack_distance",4.0);
        frost.option("melee_attack_cooldown",20);
        frost.option("uses_icicle_throw",true);
        frost.option("icicle_throw_cooldown",10);
        frost.option("min_icicle_throw_distance",4.0);
        frost.option("max_icicle_throw_distance",30.0);
        frost.option("uses_roar",true);
        frost.option("min_roar_cooldown",500);
        frost.option("max_roar_cooldown",800);
        frost.option("uses_snow_throw",true);
        frost.option("snow_throw_cooldown",100);
        frost.option("uses_ice_smash",true);
        frost.option("uses_icicle_slam",true);
        frost.option("min_icicle_slam_cooldown",200);
        frost.option("max_icicle_slam_cooldown",400);
        frost.option("max_icicle_slam_distance",40.0);
        frost.option("attacks_baby_turtles",true);
        frost.option("attacks_players",true);
        frost.option("following_movement_speed_multiplier",1.2);
        frost.option("following_movement_speed_multiplier_snowstorm",1.6);
        frost.option("follow_target_wanted_distance",20.0);
        frost.option("get_up_times",2);
        frost.option("walk_griefing",true);
        frost.option("walk_griefing_drops_blocks",false);
        frost.option("hurt_griefing",true);
        frost.option("hurt_griefing_drops_blocks",false);
        frost.option("snowstorm_griefing",true);
        frost.option("despawns",false);
        frost.option("spawns_naturally",false);
        frost.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group frostGear=new Group("mutant_frozen_zombie_rewards",false);
    static {
        frostGear.option("generator_snowstorm_range",14.0);
        frostGear.option("generator_snowstorm_range_y",7.0);
        frostGear.option("generator_freeze_speed",1);
        frostGear.option("generator_max_freeze_amount",100);
        frostGear.option("generator_snowstorm_griefing",false);
        frostGear.option("generator_snowstorm_griefing_amount",10);
        frostGear.option("generator_slowness_length",200);
        frostGear.option("generator_slowness_level",1);
        frostGear.option("generator_weakness_length",200);
        frostGear.option("generator_weakness_level",0);
        frostGear.option("fan_freeze_speed",1);
        frostGear.option("fan_max_freeze_amount",200);
        frostGear.option("fan_ice_cube_max_health",50.0);
        frostGear.option("charge_icicle_damage",10.0);
        frostGear.option("charge_icicle_disable_shield_length",20);
        frostGear.option("charge_icicle_freezing_length",40);
        frostGear.option("charge_icicle_freezing_level",0);
        frostGear.option("charge_max_ammo",20);
        frostGear.option("charge_charge_interval",10);
        frostGear.option("charge_load_duration",40);
        frostGear.option("charge_durability_consumption",1);
        server.pop();
    }

    static final Group hogView=new Group("mutant_hoglin",true);
    static {
        hogView.option("show_health_bar",false);
        hogView.option("play_battle_music",true);
        client.pop();
    }

    static final Group hog=new Group("mutant_hoglin",false);
    static {
        hog.option("exp_reward",45);
        hog.option("max_health",250.0);
        hog.option("movement_speed",0.28);
        hog.option("knockback_resistance",1.0);
        hog.option("armour",12.0);
        hog.option("armour_toughness",0.0);
        hog.option("follow_player_distance",64.0);
        hog.option("follow_non_player_distance",15.0);
        hog.option("attack_knockback",1.75);
        hog.option("basic_attack_damage",8.0);
        hog.option("stomp_attack_damage",4.0);
        hog.option("stomp_attack_range",25.0);
        hog.option("stomp_attack_falling_block_damage",10.0);
        hog.option("charge_attack_damage",14.0);
        hog.option("charge_disable_shield_length",200);
        hog.option("kick_attack_damage",18.0);
        hog.option("kick_disable_shield_length",300);
        hog.option("kick_slowness_length",100);
        hog.option("kick_slowness_level",2);
        hog.option("death_damage",16.0);
        hog.option("death_range",30.0);
        hog.option("death_falling_block_damage",14.0);
        hog.option("ignores_invulnerability_time",true);
        hog.option("uses_charge",true);
        hog.option("min_charge_cooldown",200);
        hog.option("max_charge_cooldown",400);
        hog.option("lost_health_percent_for_bonus_charge",20);
        hog.option("uses_basic_attack",true);
        hog.option("max_basic_attack_distance",4.0);
        hog.option("max_basic_attack_damage_distance",5.0);
        hog.option("basic_attack_cooldown",15);
        hog.option("uses_stomp_attack",true);
        hog.option("min_stomp_cooldown",100);
        hog.option("max_stomp_cooldown",300);
        hog.option("uses_kick_attack",true);
        hog.option("max_kick_attack_distance",4.0);
        hog.option("kick_cooldown",40);
        hog.option("attacks_players",true);
        hog.option("following_movement_speed_multiplier",1.3);
        hog.option("follow_target_wanted_distance",0.0);
        hog.option("walk_griefing",true);
        hog.option("walk_griefing_drops_blocks",false);
        hog.option("hurt_griefing",true);
        hog.option("hurt_griefing_drops_blocks",false);
        hog.option("charge_griefing",true);
        hog.option("charge_griefing_drops_blocks",false);
        hog.option("stomp_griefing",true);
        hog.option("stomp_griefing_drops_blocks",false);
        hog.option("death_griefing",true);
        hog.option("enrage_amount",0.15);
        hog.option("enrage_duration",40);
        hog.option("max_enrage_duration",200);
        hog.option("enrage_lower_speed",0.05);
        hog.option("enraged_speed_multiplier",0.25);
        hog.option("enraged_damage_multiplier",0.5);
        hog.option("enraged_knockback_multiplier",0.5);
        hog.option("despawns",false);
        hog.option("spawns_naturally",false);
        hog.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group hogGearView=new Group("mutant_hoglin_rewards",true);
    static {
        hogGearView.option("helmet_show_fully_enraged_screen_overlay",true);
        client.pop();
    }

    static final Group hogGear=new Group("mutant_hoglin_rewards",false);
    static {
        hogGear.option("helmet_durability_multiplier",37);
        hogGear.option("helmet_armour_value",3);
        hogGear.option("helmet_armour_toughness",3.0);
        hogGear.option("helmet_enchantment_value",15);
        hogGear.option("helmet_knockback_resistance",0.1);
        hogGear.option("helmet_max_rage_level",4);
        hogGear.option("helmet_initial_rage_duration_increase",40);
        hogGear.option("helmet_rage_duration_increase",30);
        hogGear.option("helmet_max_rage_duration",200);
        hogGear.option("helmet_rage_damage_multiplier",0.2);
        hogGear.option("lance_charge_durability_consumption",5);
        hogGear.option("lance_charge_damage",12.0);
        hogGear.option("lance_charge_cooldown",100);
        hogGear.option("lance_durability",400);
        hogGear.option("lance_attack_speed",-2.5);
        hogGear.option("lance_attack_damage",7.0);
        hogGear.option("lance_attack_range_increase",0.5);
        hogGear.option("gauntlet_stomp_durability_consumption",5);
        hogGear.option("gauntlet_stomp_damage",8.0);
        hogGear.option("gauntlet_stomp_range",10.0);
        hogGear.option("gauntlet_stomp_cooldown",150);
        hogGear.option("gauntlet_durability",600);
        hogGear.option("gauntlet_attack_speed",-1.0);
        hogGear.option("gauntlet_attack_damage",5.0);
        server.pop();
    }

    static final Group huskView=new Group("mutant_husk",true);
    static {
        huskView.option("show_health_bar",false);
        huskView.option("play_battle_music",true);
        huskView.option("cacti",false);
        client.pop();
    }

    static final Group husk=new Group("mutant_husk",false);
    static {
        husk.option("exp_reward",40);
        husk.option("max_health",180.0);
        husk.option("movement_speed",0.24);
        husk.option("knockback_resistance",1.0);
        husk.option("armour",4.0);
        husk.option("armour_toughness",0.0);
        husk.option("follow_player_distance",64.0);
        husk.option("follow_non_player_distance",20.0);
        husk.option("sand_boulder_damage",10.0);
        husk.option("sand_boulder_lifespan",100);
        husk.option("basic_attack_damage",14.0);
        husk.option("basic_attack_knockback",1.0);
        husk.option("basic_attack_shockwave_length",7);
        husk.option("punch_attack_damage",16.0);
        husk.option("punch_attack_disable_shield_length",120);
        husk.option("punch_attack_hunger_length",200);
        husk.option("punch_attack_hunger_level",1);
        husk.option("roar_min_summoned_zombies",2);
        husk.option("roar_max_summoned_zombies",5);
        husk.option("roar_summon_zombies_range",15);
        husk.option("roar_summoned_zombie_type","minecraft:husk");
        husk.option("roar_damage",4.0);
        husk.option("roar_damage_range",16.0);
        husk.option("roar_quicksand_range",12.0);
        husk.option("geyser_attack_damage",8.0);
        husk.option("geyser_attack_shockwave_length",12);
        husk.option("geyser_attack_slam_damage",16.0);
        husk.option("geyser_attack_slam_disable_shield_length",150);
        husk.option("geyser_attack_slam_hunger_length",200);
        husk.option("geyser_attack_slam_hunger_level",1);
        husk.option("ignores_invulnerability_time",true);
        husk.option("uses_sand_throw",true);
        husk.option("min_sand_throw_cooldown",100);
        husk.option("max_sand_throw_cooldown",200);
        husk.option("min_sand_throw_distance",5.0);
        husk.option("max_sand_throw_distance",30.0);
        husk.option("uses_basic_attack",true);
        husk.option("max_basic_attack_distance",14.0);
        husk.option("basic_attack_cooldown",10);
        husk.option("uses_punch_attack",true);
        husk.option("max_punch_attack_distance",4.0);
        husk.option("punch_attack_cooldown",60);
        husk.option("uses_roar",true);
        husk.option("min_roar_cooldown",400);
        husk.option("max_roar_cooldown",600);
        husk.option("uses_geyser_attack",true);
        husk.option("max_geyser_attack_distance",18.0);
        husk.option("min_geyser_attack_cooldown",300);
        husk.option("max_geyser_attack_cooldown",400);
        husk.option("attacks_baby_turtles",true);
        husk.option("attacks_players",true);
        husk.option("following_movement_speed_multiplier",1.2);
        husk.option("follow_target_wanted_distance",10.0);
        husk.option("get_up_times",1);
        husk.option("walk_griefing",true);
        husk.option("walk_griefing_drops_blocks",false);
        husk.option("hurt_griefing",true);
        husk.option("hurt_griefing_drops_blocks",false);
        husk.option("sand_boulder_griefing",true);
        husk.option("punch_attack_griefing",true);
        husk.option("roar_attack_griefing",true);
        husk.option("geyser_attack_griefing",true);
        husk.option("despawns",false);
        husk.option("spawns_naturally",false);
        husk.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group huskGear=new Group("mutant_husk_rewards",false);
    static {
        huskGear.option("hammer_shockwave_length",5);
        huskGear.option("hammer_shockwave_cooldown",40);
        huskGear.option("hammer_shockwave_damage",6.0);
        huskGear.option("hammer_shockwave_knockback",0.5);
        huskGear.option("hammer_geyser_knockback",0.8);
        huskGear.option("hammer_shockwave_durability_consumption",5);
        huskGear.option("hammer_durability",500);
        huskGear.option("hammer_attack_speed",-3.0);
        huskGear.option("hammer_attack_damage",8.0);
        huskGear.option("cannon_durability",75);
        huskGear.option("cannon_use_cooldown",200);
        huskGear.option("cannon_damage",7.0);
        huskGear.option("cannon_sand_boulder_lifespan",60);
        huskGear.option("cannon_griefing",true);
        huskGear.option("horn_durability",100);
        huskGear.option("horn_use_cooldown",200);
        huskGear.option("horn_damage_range",14.0);
        huskGear.option("horn_damage",4.0);
        huskGear.option("horn_quicksand_range",12.0);
        huskGear.option("horn_griefing",true);
        server.pop();
    }

    static final Group jungleView=new Group("mutant_jungle_zombie",true);
    static {
        jungleView.option("show_health_bar",false);
        jungleView.option("play_battle_music",true);
        client.pop();
    }

    static final Group jungle=new Group("mutant_jungle_zombie",false);
    static {
        jungle.option("exp_reward",40);
        jungle.option("max_health",60.0);
        jungle.option("movement_speed",0.24);
        jungle.option("knockback_resistance",1.0);
        jungle.option("armour",2.0);
        jungle.option("armour_toughness",0.0);
        jungle.option("follow_player_distance",64.0);
        jungle.option("follow_non_player_distance",20.0);
        jungle.option("punch_attack_damage",10.0);
        jungle.option("punch_attack_disable_shield_length",100);
        jungle.option("punch_attack_poison_length",60);
        jungle.option("punch_attack_poison_level",0);
        jungle.option("strangle_attack_damage",6.0);
        jungle.option("strangle_attack_poison_length",120);
        jungle.option("strangle_attack_poison_level",1);
        jungle.option("vine_attack_damage",8.0);
        jungle.option("vine_attack_poison_length",80);
        jungle.option("vine_attack_poison_level",0);
        jungle.option("slam_attack_damage",12.0);
        jungle.option("jump_poison_cloud_damage",2.0);
        jungle.option("ignores_invulnerability_time",true);
        jungle.option("uses_punch_attack",true);
        jungle.option("max_punch_attack_distance",4.0);
        jungle.option("max_punch_attack_damage_distance",6.0);
        jungle.option("punch_attack_cooldown",60);
        jungle.option("uses_strangle_attack",true);
        jungle.option("max_strangle_attack_distance",13.0);
        jungle.option("max_strangle_attack_grab_distance",15.0);
        jungle.option("min_strangle_attack_cooldown",200);
        jungle.option("max_strangle_attack_cooldown",400);
        jungle.option("uses_vine_attack",true);
        jungle.option("max_vine_attack_distance",9.0);
        jungle.option("vine_attack_cooldown",20);
        jungle.option("uses_slam_attack",true);
        jungle.option("max_slam_attack_distance",13.0);
        jungle.option("max_slam_attack_grab_distance",13.0);
        jungle.option("min_slam_attack_cooldown",300);
        jungle.option("max_slam_attack_cooldown",500);
        jungle.option("uses_jump",true);
        jungle.option("min_jump_distance",20.0);
        jungle.option("min_jump_distance_y",5.0);
        jungle.option("attacks_baby_turtles",true);
        jungle.option("attacks_players",true);
        jungle.option("following_movement_speed_multiplier",1.5);
        jungle.option("follow_target_wanted_distance",0.0);
        jungle.option("get_up_times",4);
        jungle.option("death_poison_cloud_damage",2.0);
        jungle.option("walk_griefing",true);
        jungle.option("walk_griefing_drops_blocks",false);
        jungle.option("jump_griefing",true);
        jungle.option("jump_griefing_drops_blocks",false);
        jungle.option("hurt_griefing",true);
        jungle.option("hurt_griefing_drops_blocks",false);
        jungle.option("despawns",false);
        jungle.option("spawns_naturally",false);
        jungle.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group jungleGear=new Group("mutant_jungle_zombie_rewards",false);
    static {
        jungleGear.option("arm_grab_durability_consumption",1);
        jungleGear.option("arm_strangle_damage",2.0);
        jungleGear.option("arm_grab_cooldown",200);
        jungleGear.option("arm_max_grab_duration",200);
        jungleGear.option("arm_durability",200);
        jungleGear.option("arm_attack_range_increase",2.0);
        jungleGear.option("leafblower_use_durability_consumption",1);
        jungleGear.option("leafblower_poison_damage",1.0);
        jungleGear.option("leafblower_suck_cooldown",20);
        jungleGear.option("leafblower_blow_cooldown",200);
        jungleGear.option("leafblower_max_use_duration",200);
        jungleGear.option("leafblower_durability",200);
        jungleGear.option("leafblower_shoot_range",15);
        jungleGear.option("vine_attack_damage",6.0);
        jungleGear.option("vine_attack_poison_length",100);
        jungleGear.option("vine_attack_poison_level",1);
        jungleGear.option("vine_attack_cooldown",5);
        jungleGear.option("vine_slam_damage",10.0);
        jungleGear.option("vine_slam_cooldown",100);
        jungleGear.option("vine_locked_horizontal_movement",true);
        jungleGear.option("vine_max_health",100.0);
        jungleGear.option("vine_repair_heal_percent",10);
        jungleGear.option("vine_knockback_resistance",1.0);
        jungleGear.option("vine_armour",0.0);
        jungleGear.option("vine_armour_toughness",0.0);
        jungleGear.option("vine_follow_range",15.0);
        jungleGear.option("vine_friendly_fire",false);
        jungleGear.option("vine_ignores_invulnerability_time",true);
        server.pop();
    }

    static final Group phantomView=new Group("mutant_phantom",true);
    static {
        phantomView.option("show_health_bar",false);
        phantomView.option("play_battle_music",true);
        client.pop();
    }

    static final Group phantom=new Group("mutant_phantom",false);
    static {
        phantom.option("exp_reward",40);
        phantom.option("max_health",150.0);
        phantom.option("flying_movement_speed",0.24);
        phantom.option("ground_movement_speed",0.24);
        phantom.option("knockback_resistance",1.0);
        phantom.option("armour",0.0);
        phantom.option("armour_toughness",0.0);
        phantom.option("follow_player_distance",64.0);
        phantom.option("follow_non_player_distance",20.0);
        phantom.option("ignores_invulnerability_time",true);
        phantom.option("attacks_players",true);
        phantom.option("following_movement_speed_multiplier",1.2);
        phantom.option("follow_target_wanted_distance",10.0);
        phantom.option("revive_health",75.0);
        phantom.option("walk_griefing",true);
        phantom.option("walk_griefing_drops_blocks",false);
        phantom.option("hurt_griefing",true);
        phantom.option("hurt_griefing_drops_blocks",false);
        phantom.option("despawns",false);
        phantom.option("spawns_naturally",false);
        phantom.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group shellView=new Group("mutant_shulker",true);
    static {
        shellView.option("show_health_bar",false);
        shellView.option("play_battle_music",true);
        client.pop();
    }

    static final Group shell=new Group("mutant_shulker",false);
    static {
        shell.option("exp_reward",60);
        shell.option("max_health",300.0);
        shell.option("movement_speed",0.275);
        shell.option("flying_movement_speed",1.0);
        shell.option("knockback_resistance",1.0);
        shell.option("armour",10.0);
        shell.option("armour_toughness",0.0);
        shell.option("follow_player_distance",64.0);
        shell.option("follow_non_player_distance",25.0);
        shell.option("mutant_shulker_bullet_damage",8.0);
        shell.option("mutant_shulker_bullet_hits",3);
        shell.option("mutant_shulker_bullet_explosion_size",2.0);
        shell.option("mutant_shulker_bullet_levitation_length",100);
        shell.option("mutant_shulker_bullet_levitation_level",3);
        shell.option("bite_damage",25.0);
        shell.option("bite_disable_shield_length",160);
        shell.option("fly_damage",10.0);
        shell.option("anvil_crush_damage",30.0);
        shell.option("death_explosion_damage",30.0);
        shell.option("ignores_invulnerability_time",true);
        shell.option("shell_heal_amount",1.0);
        shell.option("shell_heal_interval",10);
        shell.option("enters_shell",true);
        shell.option("leaves_shell",true);
        shell.option("uses_fly",true);
        shell.option("uses_anvil_crush",true);
        shell.option("uses_scatter_traps",true);
        shell.option("uses_scatter_traps_in_shell",true);
        shell.option("uses_bite",true);
        shell.option("uses_shoot",true);
        shell.option("uses_shoot_in_shell",true);
        shell.option("attacks_players",true);
        shell.option("no_target_enter_shell",true);
        shell.option("leave_shell_health_healed",25.0);
        shell.option("enter_shell_health_threshold",50);
        shell.option("enter_shell_cooldown",400);
        shell.option("no_target_enter_shell_chance",25);
        shell.option("targeting_enter_shell_chance",5);
        shell.option("following_movement_speed_multiplier",1.5);
        shell.option("follow_target_wanted_distance",10.0);
        shell.option("fly_health_threshold",75);
        shell.option("stop_flying_time",400);
        shell.option("fly_cooldown",600);
        shell.option("enters_shell_after_flying",true);
        shell.option("getting_hit_cancels_flying",true);
        shell.option("anvil_crush_chance",35);
        shell.option("scatter_traps_chance",100);
        shell.option("scatter_traps_in_shell_chance",100);
        shell.option("max_bite_distance",4.0);
        shell.option("max_bite_damage_distance",5.0);
        shell.option("shoot_chance",15);
        shell.option("shoot_max_nearby_mutant_shulker_bullets",0);
        shell.option("shoot_in_shell_chance",25);
        shell.option("shoot_in_shell_max_nearby_mutant_shulker_bullets",4);
        shell.option("teleports_when_hit",true);
        shell.option("teleport_when_hit_chance",5);
        shell.option("teleports_to_follow_target",true);
        shell.option("teleports_while_flying",true);
        shell.option("teleports_while_in_shell",true);
        shell.option("basic_teleport_chance",125);
        shell.option("teleports_in_water",true);
        shell.option("teleports_to_avoid_falling_into_the_void",true);
        shell.option("mutant_shulker_bullet_griefing",true);
        shell.option("mutant_shulker_bullet_griefing_drops_blocks",false);
        shell.option("death_griefing",true);
        shell.option("death_griefing_drops_blocks",false);
        shell.option("flight_griefing",true);
        shell.option("flight_griefing_drops_blocks",false);
        shell.option("walk_griefing",true);
        shell.option("walk_griefing_drops_blocks",false);
        shell.option("hurt_griefing",true);
        shell.option("hurt_griefing_drops_blocks",false);
        shell.option("spawn_griefing",true);
        shell.option("spawn_griefing_drops_blocks",true);
        shell.option("despawns",false);
        shell.option("spawns_naturally",false);
        shell.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group shellGear=new Group("mutant_shulker_rewards",false);
    static {
        shellGear.option("shield_durability",672);
        shellGear.option("shield_bullet_damage",8.0);
        shellGear.option("shield_bullet_explosion_size",2.0);
        shellGear.option("shield_bullet_levitation_length",100);
        shellGear.option("shield_bullet_levitation_level",3);
        shellGear.option("shield_shoot_cooldown",200);
        shellGear.option("shield_bullet_griefing",false);
        shellGear.option("shield_bullet_griefing_drops_blocks",true);
        shellGear.option("turret_mutant_shulker_bullet_damage",8.0);
        shellGear.option("turret_mutant_shulker_bullet_explosion_size",2.0);
        shellGear.option("turret_mutant_shulker_bullet_levitation_length",100);
        shellGear.option("turret_mutant_shulker_bullet_levitation_level",3);
        shellGear.option("turret_mutant_shulker_bullet_griefing",false);
        shellGear.option("turret_mutant_shulker_bullet_griefing_drops_blocks",true);
        shellGear.option("turret_shulker_bullet_damage",4.0);
        shellGear.option("turret_shulker_bullet_levitation_length",200);
        shellGear.option("turret_shulker_bullet_levitation_level",0);
        shellGear.option("turret_ignores_levitating_mobs",true);
        shellGear.option("turret_shoot_cooldown",60);
        shellGear.option("turret_locked_horizontal_movement",true);
        shellGear.option("turret_max_health",200.0);
        shellGear.option("turret_repair_heal_percent",50);
        shellGear.option("turret_knockback_resistance",1.0);
        shellGear.option("turret_armour",10.0);
        shellGear.option("turret_armour_toughness",0.0);
        shellGear.option("turret_follow_range",30.0);
        shellGear.option("turret_friendly_fire",false);
        shellGear.option("trap_mutant_shulker_damage",10.0);
        shellGear.option("trap_player_damage",10.0);
        shellGear.option("trap_mutant_shulker_multiuse",false);
        shellGear.option("trap_player_multiuse",true);
        shellGear.option("trap_turns_to_bullet",true);
        shellGear.option("trap_turn_to_bullet_time",300);
        shellGear.option("trap_slowness_length",80);
        shellGear.option("trap_slowness_level",1);
        shellGear.option("trap_thorns_damage",4.0);
        shellGear.option("trap_max_health",5.0);
        shellGear.option("trap_armour",5.0);
        shellGear.option("trap_armour_toughness",0.0);
        shellGear.option("trap_knockback_resistance",1.0);
        shellGear.option("trap_shulker_bullet_damage",8.0);
        shellGear.option("trap_shulker_bullet_levitation_length",100);
        shellGear.option("trap_shulker_bullet_levitation_level",0);
        server.pop();
    }

    static final Group boneView=new Group("mutant_wither_skeleton",true);
    static {
        boneView.option("show_health_bar",false);
        boneView.option("play_battle_music",true);
        client.pop();
    }

    static final Group bone=new Group("mutant_wither_skeleton",false);
    static {
        bone.option("exp_reward",40);
        bone.option("max_health",200.0);
        bone.option("movement_speed",0.27);
        bone.option("crouching_movement_speed_decrease",0.05);
        bone.option("knockback_resistance",1.0);
        bone.option("armour",6.0);
        bone.option("armour_toughness",0.0);
        bone.option("follow_player_distance",64.0);
        bone.option("follow_non_player_distance",15.0);
        bone.option("melee_attack_damage",8.0);
        bone.option("melee_attack_knockback",0.2);
        bone.option("melee_attack_leech_amount",4.0);
        bone.option("melee_attack_wither_length",200);
        bone.option("melee_attack_wither_level",0);
        bone.option("rib_crush_damage",16.0);
        bone.option("rib_crush_leech_amount",16.0);
        bone.option("rib_crush_disable_shield_length",100);
        bone.option("rib_crush_wither_length",150);
        bone.option("rib_crush_wither_level",2);
        bone.option("wither_slash_damage",6.0);
        bone.option("wither_slash_leech_amount",4.0);
        bone.option("wither_slash_wither_length",300);
        bone.option("wither_slash_wither_level",0);
        bone.option("big_wither_slash_damage",16.0);
        bone.option("big_wither_slash_leech_amount",12.0);
        bone.option("big_wither_slash_wither_length",300);
        bone.option("big_wither_slash_wither_level",0);
        bone.option("block_damage",4.0);
        bone.option("block_slowness_length",100);
        bone.option("block_slowness_level",3);
        bone.option("lunge_damage",20.0);
        bone.option("lunge_disable_shield_length",300);
        bone.option("wither_breath_wither_length",100);
        bone.option("wither_breath_wither_level",1);
        bone.option("wither_breath_slowness_length",80);
        bone.option("wither_breath_slowness_level",0);
        bone.option("wither_breath_blindness_length",40);
        bone.option("ignores_invulnerability_time",true);
        bone.option("walks_on_lava",true);
        bone.option("uses_melee_attack",true);
        bone.option("melee_attack_cooldown",10);
        bone.option("max_melee_attack_distance",3.0);
        bone.option("max_melee_attack_damage_distance",3.5);
        bone.option("uses_rib_crush",true);
        bone.option("min_rib_crush_cooldown",100);
        bone.option("max_rib_crush_cooldown",200);
        bone.option("max_rib_crush_distance",3.0);
        bone.option("max_rib_crush_damage_distance",3.5);
        bone.option("uses_wither_slash",true);
        bone.option("min_wither_slash_cooldown",100);
        bone.option("max_wither_slash_cooldown",300);
        bone.option("min_wither_slash_distance",10.0);
        bone.option("max_wither_slash_distance",50.0);
        bone.option("uses_block",true);
        bone.option("block_hit_requirement",5);
        bone.option("uses_lunge",true);
        bone.option("lunge_cooldown",100);
        bone.option("min_lunge_distance",15.0);
        bone.option("uses_wither_breath",true);
        bone.option("min_wither_breath_cooldown",400);
        bone.option("max_wither_breath_cooldown",800);
        bone.option("max_wither_breath_distance",15.0);
        bone.option("attacks_baby_turtles",true);
        bone.option("attacks_players",true);
        bone.option("following_movement_speed_multiplier",1.5);
        bone.option("following_target_distance",0.0);
        bone.option("explode_into_parts",true);
        bone.option("parts_glow",false);
        bone.option("part_collision_damage",6.0);
        bone.option("part_collision_wither_mobs_length",150);
        bone.option("part_collision_wither_mobs_level",1);
        bone.option("part_persist_length",6000);
        bone.option("walk_griefing",true);
        bone.option("walk_griefing_drops_blocks",false);
        bone.option("hurt_griefing",true);
        bone.option("hurt_griefing_drops_blocks",false);
        bone.option("lunge_griefing",true);
        bone.option("lunge_griefing_drops_blocks",false);
        bone.option("despawns",false);
        bone.option("spawns_naturally",false);
        bone.option("natural_spawn_chance",100);
        server.pop();
    }

    static final Group boneGear=new Group("mutant_wither_skeleton_rewards",false);
    static {
        boneGear.option("scimitar_shoot_wither_slash_speed",30);
        boneGear.option("scimitar_shoot_wither_slash_durability_consumption",5);
        boneGear.option("scimitar_wither_slash_damage",4.0);
        boneGear.option("scimitar_wither_slash_wither_length",300);
        boneGear.option("scimitar_wither_slash_wither_level",0);
        boneGear.option("scimitar_attack_wither_length",200);
        boneGear.option("scimitar_attack_wither_level",0);
        boneGear.option("scimitar_durability",350);
        boneGear.option("scimitar_attack_speed",-2.6);
        boneGear.option("scimitar_attack_damage",6.0);
        boneGear.option("scimitar_enchantment_value",15);
        boneGear.option("armour_durability_multiplier",17);
        boneGear.option("armour_helmet_armour_value",3);
        boneGear.option("armour_helmet_attack_speed_increase",0.25);
        boneGear.option("armour_chestplate_armour_value",7);
        boneGear.option("armour_chestplate_damage_increase",2.0);
        boneGear.option("armour_leggings_armour_value",6);
        boneGear.option("armour_boots_armour_value",3);
        boneGear.option("armour_enchantment_value",15);
        boneGear.option("armour_armour_toughness",0.0);
        boneGear.option("armour_knockback_resistance",0.1);
        boneGear.option("bomb_detection_range",7.5);
        boneGear.option("bomb_damage_range",7.5);
        boneGear.option("bomb_wither_length",220);
        boneGear.option("bomb_wither_level",3);
        boneGear.option("bomb_slowness_length",260);
        boneGear.option("bomb_slowness_level",1);
        boneGear.option("bomb_blindness_length",180);
        boneGear.option("bomb_damage_interval",10);
        boneGear.option("bomb_damage",1.0);
        server.pop();
    }

    static final Group generalView=new Group("general",true);
    static {
        generalView.option("show_health_bars_on",false);
        generalView.option("play_battle_music_off",false);
        client.pop();
    }

    static final Group general=new Group("general",false);
    static {
        general.option("mob_griefing_off",false);
        general.option("quicksand_griefing_off",false);
        general.option("griefing_drops_blocks_on",false);
        general.option("mutant_despawning_on",false);
        general.option("mutants_explode_into_parts_off",false);
        general.option("mutant_parts_glow_on",false);
        general.option("mutants_attack_players_off",false);
        general.option("friendly_fire_on",false);
        server.pop();
    }

    static final Group miscView=new Group("misc",true);
    static {
        miscView.option("battle_music_volume",0.5);
        miscView.option("screen_shake_amount",1.0);
        miscView.option("custom_panorama",true);
        client.pop();
    }

    static final Group mutation=new Group("mutation",false);
    static {
        mutation.option("formula_y_mutate_chance",10);
        mutation.option("compound_z_mutate_chance",100);
        mutation.option("formula_y_cloud_movement_speed",0.2);
        mutation.option("compound_z_cloud_movement_speed",0.4);
        mutation.option("mutation_cloud_search_range",12.0);
        mutation.option("mutation_cloud_search_range_y",6.0);
        mutation.option("mutating_no_ai",true);
        mutation.option("classic_mutations",false);
        mutation.option("classic_mutation_min_time",100);
        mutation.option("classic_mutation_max_time",300);
        mutation.option("formula_y_recipe",List.of("minecraft:nether_wart","minecraft:gunpowder","minecraft:golden_carrot","minecraft:fermented_spider_eye","minecraft:crying_obsidian"));
        mutation.option("compound_z_recipe",List.of("mutantmore:formula_y","minecraft:glowstone_dust","minecraft:golden_apple","minecraft:experience_bottle","minecraft:prismarine_crystals","minecraft:redstone","minecraft:sculk_catalyst","minecraft:end_crystal"));
        server.pop();
    }

    static final Group sand=new Group("quicksand",false);
    static {
        sand.option("min_lifespan",200);
        sand.option("max_lifespan",400);
        sand.option("horizontal_movement_multiplication",0.75);
        sand.option("vertical_movement_multiplication",0.5);
        sand.option("player_quicksand_doesnt_vanish",true);
        server.pop();
    }

    static final ModConfigSpec CLIENT=client.build();
    static ModConfigSpec.Builder serverBuilder() { return server; }
}
