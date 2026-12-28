package com.hp.mutantmorecompat;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import static com.hp.mutantmorecompat.Configs.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import static com.hp.mutantmorecompat.Content.*;

class Gear extends Item {
    private static final class Deployable extends Gear implements ProjectileItem {
        Deployable() { super("wither_bomb"); }
        @Override public Shot asProjectile(Level level,Position pos,ItemStack stack,Direction facing) {
            var shot=SHOTS.get("wither_bomb").get().create(level);
            shot.setPos(pos.x(),pos.y(),pos.z());
            shot.strong=true;
            return shot;
        }
        @Override public DispenseConfig createDispenseConfig() {
            return DispenseConfig.builder().uncertainty(4.5f).power(.55f).build();
        }
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> FOLIAGE=Terrain.tag("removed_by_leafblower");
    private static final DyeColor[] COLORS=DyeColor.values();
    static DyeColor shieldColor(ItemStack stack) {
        var dye=stack.get(DataComponents.DYED_COLOR);
        if(dye==null) return null;
        int rgb=dye.rgb(),best=Integer.MAX_VALUE;
        DyeColor selected=null;
        for(var candidate:COLORS) {
            int base=candidate.getTextureDiffuseColor();
            int dr=(rgb>>16&255)-(base>>16&255),dg=(rgb>>8&255)-(base>>8&255),db=(rgb&255)-(base&255);
            int dist=dr*dr+dg*dg+db*db;
            if(dist<best) {selected=candidate;best=dist;}
        }
        return selected;
    }
    private static final Set<String> PLACE=Set.of("mutant_shulker_trap","mutant_shulker_turret","sentry_vine");
    private static final String ARM="mutant_jungle_zombie_arm", CROSSBOW="adaptive_crossbow", CHARGE="icicle_ammo_charge";
    private final String key;
    private final TagKey<Item> repair;
    private final TagKey<EntityType<?>> excluded;

    static void register() {
        for(var name:List.of("adaptive_crossbow","desert_horn","hogfist_gauntlet","hoglance","husk_hammer","icicle_ammo_charge",
                "leafblower","mutant_blaze_shields",ARM,"mutant_shulker_trap","mutant_shulker_turret","rodling_checker",
                "sand_cannon","sentry_vine","wither_bomb","withered_scimitar")) ITEMS.register(name,()->name.equals("wither_bomb")?new Deployable():new Gear(name));
        ITEMS.register("mutant_shulker_shield",()->new ShieldItem(new Properties().durability(672).rarity(Rarity.EPIC)) {
            @Override public int getMaxDamage(ItemStack stack) { return shellGear.i("shield_durability"); }
            @Override public Component getName(ItemStack stack) {
                var dye=shieldColor(stack);
                return dye==null?super.getName(stack):Component.translatable("item.mutantmore."+dye.getName()+"_mutant_shulker_shield");
            }
            @Override public boolean isValidRepairItem(ItemStack a,ItemStack b) { return b.is(TagKey.create(Registries.ITEM,id("repairs_mutant_shulker_shield"))); }
        });
        armor("hog_helm",ArmorItem.Type.HELMET);
        armor("mutant_wither_skeleton_chestplate",ArmorItem.Type.CHESTPLATE);
        armor("mutant_wither_skeleton_leggings",ArmorItem.Type.LEGGINGS);
        armor("mutant_wither_skeleton_boots",ArmorItem.Type.BOOTS);
        Companion.register();
        NeoForge.EVENT_BUS.addListener(Gear::bonuses);
    }

    private static AttributeModifier bonus(String key,double amount) {
        return new AttributeModifier(id(key),amount,AttributeModifier.Operation.ADD_VALUE);
    }
    private static void bonuses(ItemAttributeModifierEvent event) {
        var stack=event.getItemStack();
        if(!(stack.getItem() instanceof ArmorItem || stack.getItem() instanceof Devices.SkullItem)) return;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!id.getNamespace().equals(MutantmoreCompat.NS)) return;
        boolean helm=id.getPath().equals("hog_helm");
        var slot=EquipmentSlotGroup.bySlot(((Equipable)stack.getItem()).getEquipmentSlot());
        String part=switch(slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            default -> "boots";
        };
        var cfg=helm?hogGear:boneGear;
        String prefix=helm?"helmet_":"armour_";
        event.removeAllModifiersFor(Attributes.ARMOR);
        event.removeAllModifiersFor(Attributes.ARMOR_TOUGHNESS);
        event.removeAllModifiersFor(Attributes.KNOCKBACK_RESISTANCE);
        event.addModifier(Attributes.ARMOR,bonus(part,cfg.i(helm?"helmet_armour_value":"armour_"+part+"_armour_value")),slot);
        event.addModifier(Attributes.ARMOR_TOUGHNESS,bonus(part,cfg.d(prefix+"armour_toughness")),slot);
        event.addModifier(Attributes.KNOCKBACK_RESISTANCE,bonus(part,cfg.d(prefix+"knockback_resistance")),slot);
        if(!helm && slot==EquipmentSlotGroup.HEAD) event.addModifier(Attributes.ATTACK_SPEED,bonus(part,cfg.d("armour_helmet_attack_speed_increase")),slot);
        if(slot==EquipmentSlotGroup.CHEST) event.addModifier(Attributes.ATTACK_DAMAGE,bonus(part,cfg.d("armour_chestplate_damage_increase")),slot);
    }
    @Override public int getEnchantmentValue() {
        return switch(key) {
            case CROSSBOW -> 12;
            case "withered_scimitar" -> boneGear.i("scimitar_enchantment_value");
            default -> 10;
        };
    }
    @Override public boolean supportsEnchantment(ItemStack stack,Holder<Enchantment> enchantment) {
        return switch(key) {
            case "hogfist_gauntlet","hoglance","husk_hammer" ->
                    enchantment.is(TagKey.create(Registries.ENCHANTMENT,id(key+"_enchanted_with")))
                    || enchantment.is(Enchantments.UNBREAKING) || enchantment.is(Enchantments.MENDING)
                    || enchantment.is(Enchantments.VANISHING_CURSE);
            default -> super.supportsEnchantment(stack,enchantment);
        };
    }
    private static boolean canGrab(Player p,LivingEntity v) {
        return v!=p && v.isAlive() && !v.isSpectator() && !p.isAlliedTo(v) &&
                (!(v instanceof Player q) || !q.isCreative() && p.canHarmPlayer(q)) &&
                p.canInteractWithEntity(v,1) && p.hasLineOfSight(v);
    }
    private static LivingEntity grabbed(ServerPlayer p) {
        var data=p.getPersistentData();
        if(!data.hasUUID("MutantMoreGrab") || data.getLong("MutantMoreGrabUntil")<p.level().getGameTime()) return null;
        return p.serverLevel().getEntity(data.getUUID("MutantMoreGrab")) instanceof LivingEntity v && canGrab(p,v)?v:null;
    }
    static void attackWhileUsing(ServerPlayer p) {
        if(!p.isAlive() || p.isSpectator()) return;
        var data=p.getPersistentData();
        long now=p.level().getGameTime();
        if(!p.isUsingItem()) {
            var stack=p.getMainHandItem();
            if(stack.is(item("leafblower")) && data.getLong("NextWindMode")<=now) {
                state(stack,"Clear",1-state(stack,"Clear"));
                data.putLong("NextWindMode",now+6);
            }
            return;
        }
        var stack=p.getUseItem();
        if(stack.is(item("mutant_shulker_shield")) && p.isBlocking() && !p.getCooldowns().isOnCooldown(stack.getItem())
                && data.getInt("ShieldTimer")==0) {
            data.putInt("ShieldTimer",24);
            UseAttack.shield(p,24);
            p.getCooldowns().addCooldown(stack.getItem(),shellGear.i("shield_shoot_cooldown"));
            Content.play(p,"item.mutant_shulker_shield.shoot");
            stack.hurtAndBreak(3,p,LivingEntity.getSlotForHand(p.getUsedItemHand()));
        } else if(stack.is(item(ARM)) && grabbed(p)!=null) {
            data.putLong("StrangleUntil",now+3);
            UseAttack.grip(p);
        }
    }

    static void shieldTick(ServerPlayer player) {
        var data=player.getPersistentData();
        int timer=data.getInt("ShieldTimer");
        if(timer<=0) return;
        data.putInt("ShieldTimer",--timer);
        if(timer==11 && player.isAlive() && !player.isSpectator()) {
            var shot=Shot.create(player.serverLevel(),"mutant_shulker_bullet",player);
            shot.setPos(player.getX(),player.getEyeY()-.25,player.getZ());
            shot.damage=shellGear.f("shield_bullet_damage");
            var aim=player.getLookAngle();
            shot.shoot(aim.x,aim.y,aim.z,2,1);
            player.serverLevel().addFreshEntity(shot);
            Content.play(player,"entity.mutant_shulker.shoot");
        }
        if(timer==1 && player.getUseItem().is(item("mutant_shulker_shield"))) player.stopUsingItem();
    }

    private static void armor(String name,ArmorItem.Type type) {
        boolean hog=name.equals("hog_helm");
        ITEMS.register(name,()->new ArmorItem(hog?HOG_ARMOR:WITHER_ARMOR,type,new Properties().durability(type.getDurability(hog?37:17))) {
            @Override public int getMaxDamage(ItemStack stack) { return type.getDurability(hog?hogGear.i("helmet_durability_multiplier"):boneGear.i("armour_durability_multiplier")); }
            @Override public int getEnchantmentValue() { return hog?hogGear.i("helmet_enchantment_value"):boneGear.i("armour_enchantment_value"); }
            @Override public ResourceLocation getArmorTexture(ItemStack stack,Entity entity,EquipmentSlot slot,ArmorMaterial.Layer layer,boolean inner) {
                return id("textures/armour/"+(hog?"hog_helm":"mutant_wither_skeleton_armour")+".png");
            }
            @Override public boolean isValidRepairItem(ItemStack stack,ItemStack material) {
                return material.is(TagKey.create(Registries.ITEM,id(hog?"repairs_hog_helm":"repairs_mutant_wither_skeleton_armour")));
            }
        });
    }
    private static Properties properties(String name) {
        if(name.equals("wither_bomb")) return new Properties().stacksTo(16).fireResistant().rarity(Rarity.RARE);
        if(PLACE.contains(name)) return new Properties().stacksTo(name.endsWith("_trap")?64:1).rarity(name.endsWith("_turret")?Rarity.EPIC:Rarity.RARE);
        if(name.equals("rodling_checker") || name.equals(CHARGE)) return new Properties().stacksTo(1).rarity(Rarity.RARE);
        if(name.equals("mutant_blaze_shields")) return new Properties().stacksTo(1).fireResistant();
        return new Properties().durability(durability(name)).rarity(name.equals(CROSSBOW)?Rarity.UNCOMMON:Rarity.RARE);
    }
    private static int durability(String key) {
        return Math.max(1,switch(key) {
            case CROSSBOW -> bow.i("durability");
            case "desert_horn" -> huskGear.i("horn_durability");
            case "hogfist_gauntlet" -> hogGear.i("gauntlet_durability");
            case "hoglance" -> hogGear.i("lance_durability");
            case "husk_hammer" -> huskGear.i("hammer_durability");
            case "sand_cannon" -> huskGear.i("cannon_durability");
            case "leafblower" -> jungleGear.i("leafblower_durability");
            case ARM -> jungleGear.i("arm_durability");
            case "withered_scimitar" -> boneGear.i("scimitar_durability");
            default -> 1;
        });
    }
    @Override public int getMaxDamage(ItemStack stack) { return durability(key); }
    @Override public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        var builder=ItemAttributeModifiers.builder();
        String prefix=switch(key) {
            case "hoglance" -> "lance";
            case "hogfist_gauntlet" -> "gauntlet";
            case "husk_hammer" -> "hammer";
            case "withered_scimitar" -> "scimitar";
            default -> "";
        };
        if(!prefix.isEmpty()) {
            var cfg=prefix.equals("hammer")?huskGear:prefix.equals("scimitar")?boneGear:hogGear;
            builder.add(Attributes.ATTACK_DAMAGE,new AttributeModifier(BASE_ATTACK_DAMAGE_ID,cfg.d(prefix+"_attack_damage"),AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
            builder.add(Attributes.ATTACK_SPEED,new AttributeModifier(BASE_ATTACK_SPEED_ID,cfg.d(prefix+"_attack_speed"),AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        }
        if(key.equals(ARM) || key.equals("hoglance")) builder.add(Attributes.ENTITY_INTERACTION_RANGE,
                bonus("reach",key.equals(ARM)?jungleGear.d("arm_attack_range_increase"):hogGear.d("lance_attack_range_increase")),EquipmentSlotGroup.MAINHAND);
        return builder.build();
    }
    @Override public boolean mineBlock(ItemStack stack,Level level,net.minecraft.world.level.block.state.BlockState state,BlockPos pos,LivingEntity user) {
        int cost=switch(key) {
            case "husk_hammer","hoglance","withered_scimitar" -> 2;
            case "hogfist_gauntlet" -> 1;
            default -> 0;
        };
        if(cost==0) return super.mineBlock(stack,level,state,pos,user);
        if(state.getDestroySpeed(level,pos)!=0) stack.hurtAndBreak(cost,user,EquipmentSlot.MAINHAND);
        return true;
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity user) {
        if(key.equals("withered_scimitar")) target.addEffect(new MobEffectInstance(MobEffects.WITHER,
                boneGear.i("scimitar_attack_wither_length"),boneGear.i("scimitar_attack_wither_level")),user);
        if(!Set.of("withered_scimitar","hoglance","hogfist_gauntlet","husk_hammer").contains(key)) return false;
        stack.hurtAndBreak(1,user,EquipmentSlot.MAINHAND);
        return true;
    }

    Gear(String name) {
        super(properties(name));
        key=name;
        repair=TagKey.create(Registries.ITEM,id("repairs_"+key));
        excluded=TagKey.create(Registries.ENTITY_TYPE,id(switch(key) {
            case "hoglance" -> "hoglance_charging_player_cant_hurt";
            case "hogfist_gauntlet" -> "hogfist_gauntlet_stomping_player_cant_hurt";
            case "husk_hammer" -> "husk_hammer_shockwave_cant_hurt";
            case "leafblower" -> "leafblower_cant_affect";
            default -> key+"_cant_hurt";
        }));
    }
    @Override public boolean isValidRepairItem(ItemStack stack,ItemStack material) { return material.is(repair); }
    private static LivingEntity aim(Player user,double range) {
        var look=user.getLookAngle().scale(range);
        var hit=ProjectileUtil.getEntityHitResult(user,user.getEyePosition(),user.getEyePosition().add(look),
                user.getBoundingBox().expandTowards(look).inflate(1),e->e instanceof LivingEntity m && m.isAlive() && user.hasLineOfSight(m),range*range);
        return hit==null?null:(LivingEntity)hit.getEntity();
    }
    static int state(ItemStack stack,String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt(key);
    }
    private static void state(ItemStack stack,String key,int value) {
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putInt(key,value));
    }
    private static int ammunition(ItemStack stack) {
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return tag.contains("Spent")?Math.max(0,8-tag.getInt("Spent")):tag.getInt("Ammo");
    }
    private static void ammunition(ItemStack stack,int amount,int time) {
        CustomData.update(DataComponents.CUSTOM_DATA,stack,data->{
            data.remove("Spent");
            data.remove("NextCharge");
            data.putInt("Ammo",Math.clamp(amount,0,frostGear.i("charge_max_ammo")));
            data.putInt("ChargeTime",time);
        });
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity user,int slot,boolean active) {
        if(!key.equals(CHARGE) || level.isClientSide) return;
        int ammo=ammunition(stack);
        if(ammo>=frostGear.i("charge_max_ammo")) return;
        int time=state(stack,"ChargeTime")-1;
        if(time<=0) ammunition(stack,ammo+1,frostGear.i("charge_charge_interval"));
        else state(stack,"ChargeTime",time);
    }
    @Override public boolean isBarVisible(ItemStack stack) {
        return key.equals(CHARGE)?ammunition(stack)<frostGear.i("charge_max_ammo"):super.isBarVisible(stack);
    }
    @Override public int getBarWidth(ItemStack stack) {
        return key.equals(CHARGE)?13*ammunition(stack)/Math.max(1,frostGear.i("charge_max_ammo")):super.getBarWidth(stack);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> out,TooltipFlag flag) {
        if(!key.equals(CHARGE)) return;
        out.add(Component.translatable("mutantmore.icicle_ammo_charge.desc"));
        out.add(Component.translatable("mutantmore.ammo_charge.ammo",ammunition(stack),frostGear.i("charge_max_ammo")));
        if(isBarVisible(stack)) out.add(Component.translatable("mutantmore.ammo_charge.charge_time",state(stack,"ChargeTime")));
    }

    private static int enchant(ItemStack s,LivingEntity user,ResourceKey<Enchantment> enchantment) {
        return s.getEnchantmentLevel(user.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(enchantment));
    }
    static int chargeTicks(ItemStack stack,LivingEntity user) {
        int normal=frostGear.i("charge_load_duration");
        return Math.max(1,normal-normal/6*enchant(stack,user,Enchantments.QUICK_CHARGE));
    }
    private static void sound(Player p,SoundEvent sound) {
        p.level().playSound(null,p.blockPosition(),sound,p.getSoundSource(),1,1);
    }
    private void pay(Player p,InteractionHand hand,int cooldown,int cost) {
        if(cooldown>0) p.getCooldowns().addCooldown(this,cooldown);
        if(cost>0) p.getItemInHand(hand).hurtAndBreak(cost,p,LivingEntity.getSlotForHand(hand));
    }
    private int rageDelay(Player p,int cooldown) {
        var rage=p.getEffect(RAGE);
        if(rage==null) return cooldown;
        p.removeEffect(RAGE);
        p.addEffect(new MobEffectInstance(RAGE,rage.getDuration(),Math.max(0,rage.getAmplifier()-1)));
        return cooldown/(1+rage.getAmplifier()*2);
    }
    private boolean affects(Player p,Entity v) {
        return v!=p && v.isAlive() && !v.isSpectator() && !v.getType().is(excluded) && !p.isAlliedTo(v)
                && (!(v instanceof Player other) || !other.isCreative() && p.canHarmPlayer(other));
    }
    static void push(Entity entity,Vec3 impulse) {
        double scale=entity instanceof LivingEntity living?1-living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE):1;
        entity.push(impulse.x*scale,impulse.y*scale,impulse.z*scale);
        entity.hurtMarked=true;
    }
    @Override public InteractionResult useOn(UseOnContext ctx) {
        var p=ctx.getPlayer();
        if(p==null || p.getCooldowns().isOnCooldown(this)) return InteractionResult.PASS;
        var stack=ctx.getItemInHand();
        var location=ctx.getClickLocation();
        if(key.equals("husk_hammer") || key.equals("hogfist_gauntlet")) {
            boolean hammer=key.equals("husk_hammer");
            if(hammer && ctx.getClickedFace()!=Direction.UP) return InteractionResult.FAIL;
            if(ctx.getLevel() instanceof ServerLevel level) {
                if(hammer) {
                    Content.play(p,"entity.mutant_husk.thud");
                    Shake.send(level,p,.04f,5,5);
                    Shot.hammer(level,p,location);
                    pay(p,ctx.getHand(),huskGear.i("hammer_shockwave_cooldown"),huskGear.i("hammer_shockwave_durability_consumption"));
                } else {
                    double range=hogGear.d("gauntlet_stomp_range");
                    Shot.fx(level,"shockwave",location);
                    Shake.send(level,p,.15f,13,(int)range);
                    sound(p,SoundEvents.GENERIC_EXPLODE.value());
                    pay(p,ctx.getHand(),rageDelay(p,hogGear.i("gauntlet_stomp_cooldown")),hogGear.i("gauntlet_stomp_durability_consumption"));
                    for(var v:level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range),v->v.onGround() && affects(p,v))) {
                        v.hurt(Content.damage("earthquake_attack",p,p),hogGear.f("gauntlet_stomp_damage"));
                        push(v,new Vec3(level.random.nextGaussian()*.25,.3,level.random.nextGaussian()*.25));
                        Shot.fx(level,"ground_trail",v.position());
                    }
                }
            }
        } else if(key.equals("wither_bomb")) {
            if(ctx.getLevel() instanceof ServerLevel level) {
                var bomb=Shot.create(level,key,p);
                bomb.setPos(location);
                if(!level.noCollision(bomb) || !level.addFreshEntity(bomb)) return InteractionResult.FAIL;
                stack.consume(1,p);
            }
        } else if(PLACE.contains(key)) {
            if(ctx.getLevel() instanceof ServerLevel level) {
                var clicked=ctx.getClickedPos();
                if(!level.mayInteract(p,clicked)) return InteractionResult.FAIL;
                if(key.equals("mutant_shulker_trap") && level.getBlockEntity(clicked) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner) {
                    spawner.setEntityId(MOBS.get(key).get(),level.random);
                    var state=level.getBlockState(clicked);
                    level.sendBlockUpdated(clicked,state,state,3);
                    level.gameEvent(p,net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE,clicked);
                    stack.consume(1,p);
                    return InteractionResult.CONSUME;
                }
                var mob=MOBS.get(key).get().create(level);
                if(mob==null) return InteractionResult.FAIL;
                var pos=ctx.getClickedPos();
                if(!level.getBlockState(pos).getCollisionShape(level,pos).isEmpty()) pos=pos.relative(ctx.getClickedFace());
                if(!level.mayInteract(p,pos)) return InteractionResult.FAIL;
                mob.setPos(Vec3.atBottomCenterOf(pos));
                mob.own(p);
                mob.inheritColor(shieldColor(stack));
                if(stack.has(DataComponents.CUSTOM_NAME)) mob.setCustomName(stack.getHoverName());
                if(!level.noCollision(mob) || !level.addFreshEntity(mob)) return InteractionResult.FAIL;
                level.gameEvent(p,net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE,pos);
                stack.consume(1,p);
            }
        } else return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }
    @Override public UseAnim getUseAnimation(ItemStack s) {
        return switch(key) {
            case CROSSBOW -> UseAnim.CROSSBOW;
            case "hoglance" -> UseAnim.SPEAR;
            case "sand_cannon" -> UseAnim.BOW;
            case "desert_horn" -> UseAnim.TOOT_HORN;
            default -> UseAnim.NONE;
        };
    }
    @Override public int getUseDuration(ItemStack stack,LivingEntity e) {
        return switch(key) {
            case "hoglance" -> 15;
            case "desert_horn" -> 40;
            case ARM -> jungleGear.i("arm_max_grab_duration");
            case "leafblower" -> jungleGear.i("leafblower_max_use_duration");
            default -> 72000;
        };
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user) {
        if(key.equals(ARM) || key.equals("leafblower")) releaseUsing(stack,level,user,0);
        return stack;
    }
    @Override public void releaseUsing(ItemStack stack,Level level,LivingEntity e,int left) {
        if(!(level instanceof ServerLevel world) || !(e instanceof Player p)) return;
        int charged=getUseDuration(stack,e)-left;
        if(key.equals(ARM)) {
            p.getPersistentData().remove("MutantMoreGrab");
            p.getPersistentData().remove("MutantMoreGrabUntil");
            p.getCooldowns().addCooldown(this,jungleGear.i("arm_grab_cooldown"));
        } else if(key.equals("leafblower")) {
            p.getCooldowns().addCooldown(this,jungleGear.i(state(stack,"Clear")==1?"leafblower_suck_cooldown":"leafblower_blow_cooldown"));
        } else if(key.equals("sand_cannon") && charged>=10) {
            var boulder=Shot.create(world,"sand_boulder",p);
            boulder.damage=huskGear.f("cannon_damage");
            boulder.shootFromRotation(p,p.getXRot(),p.getYRot(),0,.75f,1.5f);
            world.addFreshEntity(boulder);
            Shake.send(world,p,.03f,13,5);
            sound(p,SoundEvents.GENERIC_EXPLODE.value());
            pay(p,p.getUsedItemHand(),huskGear.i("cannon_use_cooldown"),1);
        } else if(key.equals(CROSSBOW) && charged>=chargeTicks(stack,p)) {
            var charge=findAmmo(p);
            if(charge.isEmpty()) return;
            ammunition(charge,ammunition(charge)-1,state(charge,"ChargeTime"));
            state(stack,"Loaded",1);
            sound(p,SoundEvents.CROSSBOW_LOADING_END.value());
        }
    }
    private static ItemStack findAmmo(Player p) {
        for(int i=0;i<p.getInventory().getContainerSize();i++) {
            var stack=p.getInventory().getItem(i);
            if(stack.is(item(CHARGE)) && ammunition(stack)>0) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override public void onUseTick(Level level,LivingEntity user,ItemStack stack,int left) {
        if(!(level instanceof ServerLevel world) || !(user instanceof ServerPlayer p)) return;
        int t=getUseDuration(stack,p)-left;
        switch(key) {
            case CROSSBOW -> {
                int quick=enchant(stack,p,Enchantments.QUICK_CHARGE);
                if(t==chargeTicks(stack,p)/5) sound(p,switch(quick) {
                    case 0 -> SoundEvents.CROSSBOW_LOADING_START.value();
                    case 1 -> SoundEvents.CROSSBOW_QUICK_CHARGE_1.value();
                    case 2 -> SoundEvents.CROSSBOW_QUICK_CHARGE_2.value();
                    default -> SoundEvents.CROSSBOW_QUICK_CHARGE_3.value();
                });
                if(t==chargeTicks(stack,p)/2 && quick==0) sound(p,SoundEvents.CROSSBOW_LOADING_MIDDLE.value());
            }
            case ARM -> {
                var victim=grabbed(p);
                if(victim==null) {p.releaseUsingItem();return;}
                if(victim instanceof Mutant m && m.kind().equals("mutant_jungle_zombie") && m.action().equals("grab") && m.getTarget()==p) {
                    if(p.getDeltaMovement().y<.7) push(p,new Vec3(0,.45,0));
                    Mutations.award(p,"mutant_jungle_zombie_arm_fly","flew");
                }
                if(t<2) return;
                if(p.getPersistentData().getLong("StrangleUntil")>world.getGameTime())
                    victim.hurt(Content.damage("strangle",p,p),jungleGear.f("arm_strangle_damage"));
                var point=p.position().add(0,1.25,0).add(p.getLookAngle().scale(p.entityInteractionRange()/2));
                Vec3 delta=point.subtract(victim.position());
                push(victim,delta.normalize().scale(Math.min(.6,delta.length()*.4)).subtract(victim.getDeltaMovement().scale(.45)));
                victim.fallDistance=0;
            }
            case "hoglance" -> {
                var mount=p.getVehicle()==null?p:p.getVehicle();
                double speed=mount instanceof LivingEntity living?living.getAttributeValue(Attributes.MOVEMENT_SPEED)*7.5:.75;
                var motion=Vec3.directionFromRotation(0,p.getPersistentData().getFloat("LanceYaw")).scale(speed);
                mount.setDeltaMovement(motion);
                mount.hurtMarked=true;
                p.invulnerableTime=15;
                Shot.fx(world,"dash",mount.position().add(motion));
                for(var victim:world.getEntities(mount,mount.getBoundingBox(),v->affects(p,v))) {
                    push(victim,motion.scale(1.25));
                    victim.hurt(Content.damage("cant_avoid",p,p),hogGear.f("lance_charge_damage")*(p==mount?1:2));
                }
            }
            case "leafblower" -> { if(t>=2) wind(world,p,state(stack,"Clear")==1); }
            case "desert_horn" -> {
                if(huskGear.b("horn_griefing")) Terrain.horn(world,p,huskGear.d("horn_quicksand_range"));
            }
        }
    }

    private void wind(ServerLevel world,ServerPlayer p,boolean suck) {
        var origin=p.getEyePosition().add(0,-.5,0);
        var direction=p.getLookAngle();
        int range=jungleGear.i("leafblower_shoot_range");
        var bounds=new AABB(origin,origin.add(direction.scale(range+1))).inflate(1);
        var targets=world.getEntities(p,bounds,v->affects(p,v) && p.hasLineOfSight(v));
        for(int i=2;i<range+2;i++) {
            var center=origin.add(direction.scale(i));
            var column=new AABB(center.subtract(1,1,1),center.add(1,1,1));
            for(var v:targets) {
                if(!v.getBoundingBox().intersects(column)) continue;
                if(suck) {
                    double scale=v instanceof net.minecraft.world.entity.item.ItemEntity?1.75:Math.clamp(1-v.getBbWidth(),0,1);
                    push(v,origin.subtract(v.position()).normalize().multiply(.025,.035,.025).scale(scale));
                } else if(v instanceof LivingEntity living && living.canBeAffected(new MobEffectInstance(MobEffects.POISON))) {
                    float amount=Math.min(jungleGear.f("leafblower_poison_damage"),living.getHealth()-1);
                    if(amount>0) living.hurt(Content.damage("poison_cloud",p,p),amount);
                }
            }
            if(suck) {
                for(var pos:BlockPos.betweenClosed(BlockPos.containing(column.minX,column.minY,column.minZ),BlockPos.containing(column.maxX,column.maxY,column.maxZ))) {
                    if(world.random.nextInt(20)==0 && world.hasChunkAt(pos) && world.getBlockState(pos).is(FOLIAGE)
                            && world.mayInteract(p,pos)) p.gameMode.destroyBlock(pos.immutable());
                }
            } else if(i==2) world.sendParticles(FX.get("poison_cloud").get(),center.x,center.y,center.z,0,direction.x,direction.y,direction.z,1);
        }
    }

    private InteractionResult guard(Player p,LivingEntity target,InteractionHand hand) {
        if(target.isInvulnerable() || p.getCooldowns().isOnCooldown(this)) return InteractionResult.FAIL;
        if(p.level() instanceof ServerLevel world) {
            var data=target.getPersistentData();
            if(data.hasUUID("GuardSource") && world.getEntity(data.getUUID("GuardSource")) instanceof Shot) return InteractionResult.FAIL;
            var barrier=Shot.create(world,"mutant_blaze_shields",target);
            barrier.setPos(target.position());
            if(!world.addFreshEntity(barrier)) return InteractionResult.FAIL;
            target.addTag("mutantmore.flame_guard");
            data.putUUID("GuardSource",barrier.getUUID());
            data.putInt("FlameGuard",4);
            Content.play(target,"entity.mutant_blaze_shields.appear");
            pay(p,hand,blazeGear.i("shields_use_cooldown"),0);
        }
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack,Player p,LivingEntity v,InteractionHand hand) {
        if(key.equals("mutant_blaze_shields") && p.isShiftKeyDown()) return guard(p,v,hand);
        if(!key.equals(ARM) || !canGrab(p,v) || p.getCooldowns().isOnCooldown(this)) return InteractionResult.PASS;
        if(!p.level().isClientSide) {
            p.getPersistentData().putUUID("MutantMoreGrab",v.getUUID());
            p.getPersistentData().putLong("MutantMoreGrabUntil",p.level().getGameTime()+getUseDuration(stack,p));
            pay(p,hand,0,jungleGear.i("arm_grab_durability_consumption"));
        }
        p.startUsingItem(hand);
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
        var stack=p.getItemInHand(hand);
        if(key.equals("mutant_blaze_shields")) {
            if(p.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
            return new InteractionResultHolder<>(guard(p,p,hand),stack);
        }
        if(key.equals(CROSSBOW) && state(stack,"Loaded")==0 && findAmmo(p).isEmpty()) return InteractionResultHolder.fail(stack);
        if(key.equals("hoglance") || key.equals("desert_horn") || key.equals("leafblower") || key.equals("sand_cannon")
                || key.equals(CROSSBOW) && state(stack,"Loaded")==0) {
            p.startUsingItem(hand);
            if(level instanceof ServerLevel world) switch(key) {
                case "hoglance" -> {
                    p.getPersistentData().putFloat("LanceYaw",p.getYHeadRot());
                    pay(p,hand,rageDelay(p,hogGear.i("lance_charge_cooldown")),hogGear.i("lance_charge_durability_consumption"));
                }
                case "leafblower" -> pay(p,hand,0,jungleGear.i("leafblower_use_durability_consumption"));
                case "desert_horn" -> {
                    Content.play(p,"entity.mutant_husk.roar");
                    sound(p,SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value());
                    Shake.send(world,p,.02f,33,15);
                    Shot.fx(world,"sand",p.position());
                    double r=huskGear.d("horn_damage_range");
                    for(var v:world.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(r,r/2,r),v->affects(p,v))) {
                        v.invulnerableTime=0;
                        v.hurt(p.damageSources().playerAttack(p),huskGear.f("horn_damage"));
                        var d=v.position().subtract(p.position()).multiply(1,0,1);
                        push(v,d.scale(4/Math.max(.001,d.lengthSqr())).add(0,.2,0));
                    }
                    pay(p,hand,huskGear.i("horn_use_cooldown"),1);
                }
            }
            return InteractionResultHolder.consume(stack);
        }
        if(!key.equals(CROSSBOW) && !key.equals("withered_scimitar") && !key.equals("wither_bomb") && !key.equals("rodling_checker"))
            return InteractionResultHolder.pass(stack);
        if(level instanceof ServerLevel world) switch(key) {
            case CROSSBOW -> {
                int spread=enchant(stack,p,Enchantments.MULTISHOT)>0?1:0;
                for(int i=-spread;i<=spread;i++) {
                    var shot=Shot.create(world,"thrown_icicle",p);
                    shot.damage=frostGear.f("charge_icicle_damage");
                    var aim=p.getLookAngle().yRot(i*.174533f);
                    shot.setPos(shot.position().add(0,-.5,0));
                    shot.shoot(aim.x,aim.y,aim.z,3.5f,1);
                    world.addFreshEntity(shot);
                }
                sound(p,SoundEvents.CROSSBOW_SHOOT);
                state(stack,"Loaded",0);
                pay(p,hand,0,(spread*2+1)*frostGear.i("charge_durability_consumption"));
            }
            case "withered_scimitar" -> {
                var shot=Shot.create(world,"wither_slash",p);
                shot.damage=boneGear.f("scimitar_wither_slash_damage");
                shot.setPos(p.getX(),p.getY(.6),p.getZ());
                var aim=p.getLookAngle();
                shot.shoot(aim.x,aim.y,aim.z,2,0);
                world.addFreshEntity(shot);
                Content.play(p,"entity.mutant_wither_skeleton.fire_slash");
                Shake.send(world,p,.04f,5,5);
                pay(p,hand,boneGear.i("scimitar_shoot_wither_slash_speed"),boneGear.i("scimitar_shoot_wither_slash_durability_consumption"));
            }
            case "wither_bomb" -> {
                Content.play(p,"item.wither_bomb.throw");
                var bomb=Shot.create(world,key,p);
                bomb.strong=true;
                bomb.shootFromRotation(p,p.getXRot(),p.getYRot(),-10,.5f,1);
                world.addFreshEntity(bomb);
                stack.consume(1,p);
            }
            case "rodling_checker" -> {
                if(p instanceof ServerPlayer player) RodlingMenu.open(player,aim(p,blazeGear.i("checker_detect_rodling_range")) instanceof Mutant focused?focused:null);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
