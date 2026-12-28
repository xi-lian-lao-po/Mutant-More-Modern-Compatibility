package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.nio.charset.StandardCharsets;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.server.packs.resources.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import static com.hp.mutantmorecompat.Content.*;

final class Mutations extends SimpleJsonResourceReloadListener<JsonElement> {
    private record Rule(Identifier result, TagKey<Biome> biome, TagKey<MobEffect> effect, Identifier sound,
                        float shake,int duration,int range,TagKey<net.minecraft.world.level.levelgen.structure.Structure> structure,
                        int low,int high,CompoundTag tags,boolean clear,Boolean natural,Integer chance) {
        boolean matches(Mob m) {
            if(low!=-456 && high!=-456 && (m.getY()<low || m.getY()>high)) return false;
            if(biome!=null || structure!=null) {
                boolean correct=biome!=null && m.level().getBiome(m.blockPosition()).is(biome);
                if(!correct && (structure==null || !(m.level() instanceof ServerLevel world)
                        || !world.structureManager().getStructureWithPieceAt(m.blockPosition(),structure).isValid())) return false;
            }
            if(effect==null || BuiltInRegistries.MOB_EFFECT.get(effect).map(set->set.size()==0).orElse(true)) return true;
            return !m.getActiveEffects().isEmpty() && m.getActiveEffects().stream().allMatch(e->e.getEffect().is(effect));
        }
        boolean roll(net.minecraft.util.RandomSource random) {
            var cfg=result.getNamespace().equals(MutantmoreCompat.NS)?Configs.mob(result.getPath()):null;
            boolean enabled=natural!=null?natural:cfg!=null && cfg.b("spawns_naturally");
            if(!enabled) return false;
            int denominator=chance!=null?chance:cfg==null?100:cfg.i("natural_spawn_chance");
            return denominator>0 && random.nextInt(denominator)==0;
        }
        void customize(Mob mob) {
            if(tags.isEmpty()) return;
            var reporter=net.minecraft.util.ProblemReporter.DISCARDING;
            var output=net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter,mob.registryAccess());
            mob.saveWithoutId(output);
            var merged=output.buildResult().merge(tags);
            merged.store("UUID",UUIDUtil.CODEC,mob.getUUID());
            mob.load(net.minecraft.world.level.storage.TagValueInput.create(reporter,mob.registryAccess(),merged));
        }
    }
    private static CompoundTag tags(JsonObject o) {
        if(!o.has("mutatedMobTags")) return new CompoundTag();
        var value=o.get("mutatedMobTags");
        try { return net.minecraft.nbt.TagParser.parseCompoundFully(value.isJsonPrimitive()?value.getAsString():value.toString()); }
        catch(com.mojang.brigadier.exceptions.CommandSyntaxException e) { throw new JsonParseException("Invalid mutatedMobTags",e); }
    }
    private static Rule matching(Mob mob) {
        for(var rule:rules.getOrDefault(mob.getType(),List.of())) if(rule.matches(mob)) return rule;
        return null;
    }

    static boolean sentry(ServerLevelAccessor level,net.minecraft.core.BlockPos pos,net.minecraft.util.RandomSource random) {
        var probe=EntityType.SHULKER.create(level.getLevel(),net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if(probe==null) return false;
        probe.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        var rule=matching(probe);
        if(rule==null || !rule.result.equals(id("mutant_shulker")) || !rule.roll(random)) return false;
        var next=MOBS.get("mutant_shulker").get().create(level.getLevel(),net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
        if(next==null) return false;
        next.copyPosition(probe);
        rule.customize(next);
        next.getPersistentData().putBoolean("SpawnedInStructure",true);
        next.setPersistenceRequired();
        return level.addFreshEntity(next);
    }
    static void spawn(net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent event) {
        Mob old=event.getEntity();
        if(event.isSpawnCancelled() || old.isAddedToLevel() || old instanceof Mutant || !rules.containsKey(old.getType()) || old.getPersistentData().getBooleanOr("MutationInitializing",false)) return;
        var rule=matching(old);
        if(rule==null || !rule.roll(old.getRandom())) return;
        if(convert(old,rule,event.getLevel(),event.getSpawnType(),false)!=null) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }
    private static Mob convert(Mob old,Rule rule,ServerLevelAccessor level,EntitySpawnReason reason,boolean cloud) {
        if(!(BuiltInRegistries.ENTITY_TYPE.getValue(rule.result).create(level.getLevel(),reason) instanceof Mob next)) return null;
        next.copyPosition(old);
        next.setBaby(old.isBaby());
        next.setNoAi(old.isNoAi());
        next.setCustomName(old.getCustomName());
        next.setCustomNameVisible(old.isCustomNameVisible());
        if(old.isPersistenceRequired()) next.setPersistenceRequired();
        next.setInvulnerable(old.isInvulnerable());
        next.setCanPickUpLoot(old.canPickUpLoot());
        for(var slot:EquipmentSlot.values()) if(!old.getItemBySlot(slot).isEmpty())
            next.setItemSlot(slot,old.getItemBySlot(slot).copy());
        // 数据包可能把转换结果再次列为突变起点，生成回调只处理最外层。
        next.getPersistentData().putBoolean("MutationInitializing",true);
        try { next.finalizeSpawn(level,level.getCurrentDifficultyAt(next.blockPosition()),reason,null); }
        finally { next.getPersistentData().remove("MutationInitializing"); }
        rule.customize(next);
        if(cloud && !Terrain.fit(level.getLevel(),next,rule.clear)) return null;
        if(next instanceof Mutant m) {
            int length=switch(m.kind()) {
                case "mutant_wither_skeleton" -> 30;
                case "mutant_blaze" -> 25;
                case "mutant_husk" -> 50;
                case "mutant_hoglin" -> 28;
                case "mutant_frozen_zombie","mutant_shulker" -> 45;
                case "mutant_jungle_zombie" -> 40;
                default -> 0;
            };
            if(length>0) {m.begin("intro",length);m.cue("intro");}
        }
        if(!level.addFreshEntity(next)) return null;
        net.neoforged.neoforge.event.EventHooks.onLivingConvert(old,next);
        if(old.isPassenger()) next.startRiding(old.getVehicle(),true,true);
        old.discard();
        return next;
    }
    private static volatile Map<EntityType<?>,List<Rule>> rules=Map.of();
    private static final TagKey<EntityType<?>> IGNORE=TagKey.create(Registries.ENTITY_TYPE,id("mutation_cloud_cant_aim_for"));
    private static final String LOCK="MutantMoreCloud", ORIGINAL_AI="MutantMorePreviousNoAI";
    private Mutations() { super(net.minecraft.util.ExtraCodecs.JSON,net.minecraft.resources.FileToIdConverter.json("mutation_type")); }
    record Display(Identifier input,Identifier output,String biome,String effect) {
        static final StreamCodec<ByteBuf,Display> CODEC=StreamCodec.composite(
                Identifier.STREAM_CODEC,Display::input,Identifier.STREAM_CODEC,Display::output,
                ByteBufCodecs.STRING_UTF8,Display::biome,ByteBufCodecs.STRING_UTF8,Display::effect,Display::new);
    }
    private record Snapshot(List<Display> entries) implements CustomPacketPayload {
        static final StreamCodec<ByteBuf,Snapshot> CODEC=StreamCodec.composite(
                Display.CODEC.apply(ByteBufCodecs.list()),Snapshot::entries,Snapshot::new);
        static final Type<Snapshot> TYPE=new Type<>(Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"rules"));
        @Override public Type<Snapshot> type() {return TYPE;}
    }
    private static final Map<Identifier,JsonElement> local=new TreeMap<>();
    private static volatile List<Display> synced;
    static List<Display> displayRules() {
        var snapshot=synced;
        return snapshot==null?describe(index(local)):snapshot;
    }
    static volatile Runnable rulesChanged=()->{};
    static void clearDisplay() {synced=null;rulesChanged.run();}
    private static List<Display> describe(Map<EntityType<?>,List<Rule>> source) {
        List<Display> rows=new ArrayList<>();
        source.forEach((type,list)->list.forEach(rule->rows.add(new Display(BuiltInRegistries.ENTITY_TYPE.getKey(type),
                rule.result,rule.biome==null?"":rule.biome.location().toString(),rule.effect==null?"":rule.effect.location().toString()))));
        rows.sort(Comparator.comparing(Display::input));
        return List.copyOf(rows);
    }
    static List<Steps> brewing() {
        return List.of(new Steps("formula_y",ingredients("formula_y")),new Steps("compound_z",ingredients("compound_z")));
    }
    private static List<Item> ingredients(String key) {
        return Configs.mutation.list(key+"_recipe").stream().map(name->BuiltInRegistries.ITEM.getValue(Identifier.parse(name))).toList();
    }
    static void register(IEventBus bus,ArchiveData packs) {
        packs.data.get(MutantmoreCompat.NS).forEach((path,bytes)->{
            if(path.startsWith("mutation_type/") && path.endsWith(".json"))
                local.put(id(path.substring("mutation_type/".length(),path.length()-5)),JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)));
        });
        bus.addListener((RegisterPayloadHandlersEvent event)->event.registrar("1").playToClient(Snapshot.TYPE,
                Snapshot.CODEC,
                (msg,ctx)->{
                    synced=List.copyOf(msg.entries);
                    rulesChanged.run();
                }));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event)->{
            var packet=new Snapshot(describe(rules));
            event.getRelevantPlayers().forEach(player->PacketDistributor.sendToPlayer(player,packet));
        });
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent e)->e.addListener(id("mutation_type"),new Mutations()));
        NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent e)->brewing().forEach(e.getBuilder()::addRecipe));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e)->{
            if (e.getLevel() instanceof ServerLevel && e.getEntity() instanceof Mob mob && mob.getPersistentData().read(LOCK,UUIDUtil.CODEC).isPresent())
                unlock(mob);
        });
    }

    private static boolean active(JsonObject o,String key,boolean required) {
        if (o.has(key)) for (var entry:o.getAsJsonArray(key))
            if (ModList.get().isLoaded(entry.getAsString())!=required) return false;
        return true;
    }
    private static Identifier field(JsonObject o,String key) {
        return o.has(key) && !o.get(key).getAsString().isBlank()?Identifier.parse(o.get(key).getAsString()):null;
    }
    @Override protected void apply(Map<Identifier,JsonElement> entries,ResourceManager resources,ProfilerFiller profiler) {
        rules=index(entries);
        LogUtils.getLogger().info("Indexed {} mutation rules for {} source types",rules.values().stream().mapToInt(List::size).sum(),rules.size());
    }
    private static Map<EntityType<?>,List<Rule>> index(Map<Identifier,JsonElement> entries) {
        Map<EntityType<?>,List<Rule>> updated=new HashMap<>();
        for(var entry:new TreeMap<>(entries).entrySet()) {
            var o=entry.getValue().getAsJsonObject();
            if (!active(o,"requiredMods",true) || !active(o,"modsThatPreventMutation",false)) continue;
            var type=BuiltInRegistries.ENTITY_TYPE.getOptional(field(o,"entityType"));
            var result=field(o,"resultEntityType");
            if(type.isEmpty() || !BuiltInRegistries.ENTITY_TYPE.containsKey(result)) {
                LogUtils.getLogger().warn("Skipping mutation with unavailable entity: {}",entry.getKey());
                continue;
            }
            var shake=o.getAsJsonObject("screenShake");
            updated.computeIfAbsent(type.get(),k->new ArrayList<>()).add(new Rule(result,
                    field(o,"requiredBiomes")!=null ? TagKey.create(Registries.BIOME,field(o,"requiredBiomes")) : null,
                    field(o,"requiredEffects")!=null ? TagKey.create(Registries.MOB_EFFECT,field(o,"requiredEffects")) : null,
                    field(o,"mutatedSoundEvent"),shake==null?0:shake.get("amount").getAsFloat(),
                    shake==null?0:shake.get("duration").getAsInt(),shake==null?0:shake.get("range").getAsInt(),
                    field(o,"requiredStructures")!=null?TagKey.create(Registries.STRUCTURE,field(o,"requiredStructures")):null,
                    o.has("minYLevel")?o.get("minYLevel").getAsInt():-456,o.has("maxYLevel")?o.get("maxYLevel").getAsInt():-456,
                    tags(o),!o.has("breakBlocksWhenMutated") || o.get("breakBlocksWhenMutated").getAsBoolean(),
                    o.has("spawnsNaturally")?o.get("spawnsNaturally").getAsBoolean():null,
                    o.has("naturalSpawnChance")?o.get("naturalSpawnChance").getAsInt():null));
        }
        updated.replaceAll((type,list)->List.copyOf(list));
        return Map.copyOf(updated);
    }

    static int stage(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getIntOr("BrewingProgress",0);
    }
    private static void setStage(ItemStack stack,int value) {
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putInt("BrewingProgress",value));
    }
    record Steps(String result,List<Item> ingredients) implements IBrewingRecipe {
        ItemStack input(int step) {
            var stack=new ItemStack(item("incomplete_"+result));
            setStage(stack,step);
            return stack;
        }
        public boolean isInput(ItemStack s) { return s.is(item("incomplete_"+result)); }
        public boolean isIngredient(ItemStack s) { return ingredients.contains(s.getItem()); }
        public ItemStack getOutput(ItemStack input,ItemStack ingredient) {
            if (!isInput(input)) return ItemStack.EMPTY;
            int step=stage(input);
            if (step<1 || step>ingredients.size() || !ingredient.is(ingredients.get(step-1))) return ItemStack.EMPTY;
            if (step==ingredients.size()) return new ItemStack(item(result));
            var next=input.copyWithCount(1);
            setStage(next,step+1);
            return next;
        }
    }

    static final class Flask extends Item implements ProjectileItem {
        @Override public Shot asProjectile(Level level,net.minecraft.core.Position pos,ItemStack stack,net.minecraft.core.Direction facing) {
            var shot=SHOTS.get("thrown_mutation_potion").get().create(level,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            shot.setItem(stack.copyWithCount(1));
            shot.setPos(pos.x(),pos.y(),pos.z());
            shot.strong=z;
            return shot;
        }
        @Override public DispenseConfig createDispenseConfig() {
            return DispenseConfig.builder().uncertainty(4.5f).power(1.1f).build();
        }
        final boolean incomplete,z;
        Flask(String name) {
            super(props(name).stacksTo(1).rarity(name.startsWith("incomplete_")?Rarity.COMMON:name.equals("compound_z")?Rarity.EPIC:Rarity.RARE));
            incomplete=name.startsWith("incomplete_");
            z=name.endsWith("compound_z");
        }
        @Override public Component getName(ItemStack stack) {
            int n=stage(stack);
            return incomplete && n<2 ? Component.translatable(getDescriptionId()+(n==0?".empty":".filled")) : super.getName(stack);
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> text,TooltipFlag flag) {
            String key=z?"compound_z":"formula_y";
            if(incomplete) {
                text.accept(Component.translatable("mutantmore.mutation_potion_progress",stage(stack),1+Configs.mutation.list(key+"_recipe").size()));
                if(stage(stack)>1) text.accept(Component.translatable("mutantmore.mutation_potion_unstable"));
            } else {
                text.accept(Component.translatable("mutantmore.mutation_potion_complete"));
                text.accept(Component.translatable("mutantmore.mutation_potion_mutate_chance",Configs.mutation.i(key+"_mutate_chance")+"%"));
            }
        }
        @Override public boolean isFoil(ItemStack stack) { return !incomplete || super.isFoil(stack); }
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
            var stack=player.getItemInHand(hand);
            if(incomplete && stage(stack)<=1) {
                var hit=getPlayerPOVHitResult(level,player,ClipContext.Fluid.SOURCE_ONLY);
                var pos=hit.getBlockPos();
                var state=level.getBlockState(pos);
                boolean cauldron=state.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
                if(stage(stack)!=0 || hit.getType()!=HitResult.Type.BLOCK || !level.mayInteract(player,pos)
                        || !cauldron && !level.getFluidState(pos).is(FluidTags.WATER)) return InteractionResult.PASS;
                if(!level.isClientSide()) {
                    if(cauldron) net.minecraft.world.level.block.LayeredCauldronBlock.lowerFillLevel(state,level,pos);
                    setStage(stack,1);
                }
                level.playSound(player,pos,SoundEvents.BOTTLE_FILL,SoundSource.PLAYERS,1,1);
            } else if(level instanceof ServerLevel server) {
                var potion=Shot.create(server,"thrown_mutation_potion",player);
                potion.setItem(stack.copyWithCount(1));
                potion.strong=z;
                potion.shootFromRotation(player,player.getXRot(),player.getYRot(),-10,1,1);
                if(server.addFreshEntity(potion)) {
                    level.playSound(null,player.blockPosition(),SoundEvents.SPLASH_POTION_THROW,SoundSource.PLAYERS,.5f,1);
                    stack.consume(1,player);
                }
            }
            return level.isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        }
    }

    static void award(ServerPlayer player,String path,String key) {
        var advancement=player.level().getServer().getAdvancements().get(id("mutantmore/"+path));
        if (advancement!=null) player.getAdvancements().award(advancement,key);
    }

    private static void unlock(Mob mob) {
        var data=mob.getPersistentData();
        if(data.contains(ORIGINAL_AI)) mob.setNoAi(data.getBooleanOr(ORIGINAL_AI,false));
        data.remove("MutationProgress");
        data.remove(LOCK);
        data.remove(ORIGINAL_AI);
    }
    static void release(Shot cloud,ServerLevel server) {
        if (cloud.target!=null && server.getEntity(cloud.target) instanceof Mob mob) {
            var data=mob.getPersistentData();
            if(cloud.getUUID().equals(data.read(LOCK,UUIDUtil.CODEC).orElse(null))) unlock(mob);
        }
    }
    static float progress(LivingEntity entity) {
        if(!(entity instanceof Mob mob) || Configs.mutation.b("classic_mutations")) return -1;
        var data=mob.getPersistentData();
        if(data.read(LOCK,UUIDUtil.CODEC).isPresent()) return data.getFloatOr("MutationProgress",0);
        if(mob.level().isClientSide()) for(var cloud:mob.level().getEntitiesOfClass(Shot.class,mob.getBoundingBox(),
                s->s.kind.equals("mutation_cloud") && s.locked()==mob && (s.variant()&8)==0)) return cloud.cloudProgress();
        return -1;
    }
    private static boolean candidate(Mob mob) {
        return mob.isAlive() && !mob.isInvulnerable() && !mob.isSpectator() && !mob.getType().builtInRegistryHolder().is(IGNORE)
                && !mob.getPersistentData().read(LOCK,UUIDUtil.CODEC).isPresent() && mob.level().getWorldBorder().isWithinBounds(mob.getBoundingBox());
    }
    static void tick(Shot cloud,ServerLevel server) {
        var cfg=Configs.mutation;
        var state=cloud.getPersistentData();
        var target=cloud.target==null?null:server.getEntity(cloud.target);
        if(!state.contains("Duration")) {
            if(!(target instanceof Mob mob) || !candidate(mob)) {
                if(cloud.age>(cloud.strong?300:100)) { cloud.discard(); return; }
                double radius=cfg.d("mutation_cloud_search_range");
                var box=cloud.getBoundingBox().inflate(radius,cfg.d("mutation_cloud_search_range_y"),radius);
                var nearest=server.getEntitiesOfClass(Mob.class,box,Mutations::candidate).stream()
                        .min(Comparator.comparingDouble(cloud::distanceToSqr));
                cloud.target=nearest.map(Entity::getUUID).orElse(null);
                if(cloud.age%4==1) FollowFx.send(server,"mutation_swirl",cloud,cloud.position());
                return;
            }
            var delta=mob.position().subtract(cloud.position());
            double speed=cfg.d(cloud.strong?"compound_z_cloud_movement_speed":"formula_y_cloud_movement_speed");
            cloud.setDeltaMovement(delta.scale(speed/Math.max(1,delta.length())));
            cloud.setPos(cloud.position().add(cloud.getDeltaMovement()));
            if(!cloud.getBoundingBox().intersects(mob.getBoundingBox())) return;
            var rule=matching(mob);
            boolean success=rule!=null && server.getRandom().nextInt(100)<cfg.i(cloud.strong?"compound_z_mutate_chance":"formula_y_mutate_chance");
            boolean classic=cfg.b("classic_mutations");
            int min=Math.max(1,cfg.i("classic_mutation_min_time"));
            int duration=classic?min+server.getRandom().nextInt(Math.max(1,cfg.i("classic_mutation_max_time")-min)):320;
            state.putInt("Duration",duration);
            state.putBoolean("Classic",classic);
            if(success) state.putString("Result",rule.result.toString());
            state.putString("Fx",success?"mutation":rule!=null?"mutation_swirl":rules.containsKey(mob.getType())?"motion_snowstorm":"sand");
            if(!classic) cloud.playSound(BuiltInRegistries.SOUND_EVENT.getValue(id("entity.mutation_effect."+
                    (success?"successful_mutation":"failed_mutation"))),3,1);
            cloud.age=0;
        }
        if(!(target instanceof Mob mob) || !mob.isAlive()) { cloud.discard(); return; }
        var tag=mob.getPersistentData();
        var lock=tag.read(LOCK,UUIDUtil.CODEC);
        if(lock.isEmpty()) {
            tag.store(LOCK,UUIDUtil.CODEC,cloud.getUUID());
            if(!state.getBooleanOr("Classic",false) && cfg.b("mutating_no_ai")) {
                tag.putBoolean(ORIGINAL_AI,mob.isNoAi());
                mob.getNavigation().stop();
                mob.setNoAi(true);
            }
        } else if(!lock.get().equals(cloud.getUUID())) { cloud.discard(); return; }
        boolean classic=state.getBooleanOr("Classic",false), success=state.contains("Result");
        int duration=Math.max(1,state.getIntOr("Duration",0));
        float progress=Math.min(1,cloud.age/(float)duration);
        tag.putFloat("MutationProgress",progress);
        cloud.lock(mob,progress);
        cloud.setPos(mob.position());
        if(server.getRandom().nextInt(5)==0) mob.hurtServer(server,server.damageSources().magic(),0);
        mob.setPos(mob.position().add(server.getRandom().nextGaussian()*.02,0,server.getRandom().nextGaussian()*.02));
        if(!classic && cloud.age%3==0) Shake.send(server,cloud,cloud.strong?.05f:.01f,3,35);
        if(cloud.age<(classic || success?duration:duration/2)) return;
        unlock(mob);
        var rule=matching(mob);
        if(classic || success) {
            cloud.setPos(mob.getEyePosition());
            Terrain.blast(server,cloud,mob,5,0,false,false,false);
        }
        if(success && rule!=null && rule.result.toString().equals(state.getStringOr("Result",""))) {
            var next=convert(mob,rule,server,EntitySpawnReason.MOB_SUMMONED,true);
            if(next!=null) {
                if(rule.sound!=null) BuiltInRegistries.SOUND_EVENT.getOptional(rule.sound).ifPresent(sound->next.playSound(sound,2.5f,1));
                if(cloud.getOwner() instanceof ServerPlayer player) award(player,"mutate_mob","mutated");
                Shake.send(server,next,rule.shake,rule.duration,rule.range);
            }
        } else mob.hurtServer(server,server.damageSources().magic(),cloud.strong?50:20);
        cloud.discard();
    }
}
