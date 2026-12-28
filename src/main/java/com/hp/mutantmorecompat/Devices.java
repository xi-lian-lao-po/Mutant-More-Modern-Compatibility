package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static com.hp.mutantmorecompat.Content.*;

final class Devices {
    static final String VINE="mutant_jungle_zombie_vine", SKULL="mutant_wither_skeleton_skull", WALL="mutant_wither_skeleton_wall_skull";
    static final TagKey<Item> BOOTS=TagKey.create(Registries.ITEM,id("quicksand_immune_boots"));
    static final TagKey<EntityType<?>> IMMUNE=TagKey.create(Registries.ENTITY_TYPE,id("unaffected_by_quicksand"));

    static void register() {
        BLOCKS.register(VINE,()->new CropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT).setId(ResourceKey.create(Registries.BLOCK,id(VINE)))) {
            @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx) {
                int height=switch(getAge(state)) {case 0,1 -> 7; case 2,3 -> 11; case 7 -> 24; default -> 16;};
                return Block.box(4,0,4,12,height,12);
            }
            @Override protected ItemLike getBaseSeedId() { return item(VINE+"_seed"); }
        });
        ITEMS.register(VINE+"_seed",()->new BlockItem(block(VINE),props(VINE+"_seed")));
        for (String key : List.of("heatstorm_generator","snowstorm_generator","freezing_fan","quicksand","red_quicksand",SKULL,WALL)) {
            String tile = key.equals(SKULL)||key.equals(WALL) ? "custom_skull" : key.endsWith("quicksand") ? "quicksand" : key;
            BLOCKS.register(key,()->switch(tile) {
                case "quicksand" -> new Sand(key);
                case "custom_skull" -> key.equals(SKULL)?new Head():new WallHead();
                case "freezing_fan" -> new Fan();
                default -> new Generator(tile);
            });
            if (!key.equals(WALL)) ITEMS.register(key,()->key.equals(SKULL) ?
                    new SkullItem() :
                    new BlockItem(block(key),props(key).useBlockDescriptionPrefix()));
            DEVICES.computeIfAbsent(tile,k->TILES.register(k,()->new BlockEntityType<Tile>(
                    (BlockPos p,BlockState s)->new Tile(k,p,s),switch(k) {
                        case "quicksand" -> new Block[]{block("quicksand"),block("red_quicksand")};
                        case "custom_skull" -> new Block[]{block(SKULL),block(WALL)};
                        default -> new Block[]{block(k)};
                    })));
        }
    }

    static final class Tile extends BlockEntity {
        BlockState restore;
        Tile(String name,BlockPos p,BlockState state) { super(DEVICES.get(name).get(),p,state); }
        @Override protected void saveAdditional(ValueOutput tag) {
            super.saveAdditional(tag);
            if (restore!=null) tag.store("Ground",BlockState.CODEC,restore);
        }
        @Override protected void loadAdditional(ValueInput tag) {
            super.loadAdditional(tag);
            restore=tag.read("Ground",BlockState.CODEC).orElse(null);
        }
    }

    static class Device extends Block implements EntityBlock {
        final String name;
        final TagKey<EntityType<?>> immune;
        final TagKey<Item> armor;
        Device(String name,Properties properties) {
            super(properties);
            this.name=name;
            immune=TagKey.create(Registries.ENTITY_TYPE,id(name.equals("heatstorm_generator") ? "heatstorm_generator_cant_heat":"unaffected_by_"+name+"_snowstorms"));
            armor=TagKey.create(Registries.ITEM,id("resists_"+name+"_snowstorms"));
        }
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new Tile(name,p,s); }
        @Override protected void onPlace(BlockState s,Level level,BlockPos p,BlockState old,boolean moving) {
            if (!old.is(this)) checkPower(s,level,p);
        }
        @Override protected void neighborChanged(BlockState s,Level level,BlockPos p,Block source,net.minecraft.world.level.redstone.Orientation from,boolean moving) {
            checkPower(s,level,p);
        }
        private void checkPower(BlockState s,Level level,BlockPos p) {
            if (level.isClientSide() || name.equals("quicksand") || name.equals("custom_skull")) return;
            boolean on=level.hasNeighborSignal(p);
            if (s.hasProperty(BlockStateProperties.POWERED) && on!=s.getValue(BlockStateProperties.POWERED))
                level.setBlock(p,s.setValue(BlockStateProperties.POWERED,on),2);
            if (on) level.scheduleTick(p,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel level,BlockPos p,RandomSource rng) {
            if (!level.hasNeighborSignal(p)) return;
            if(name.equals("heatstorm_generator")) {
                Heat.area(level,new AABB(p),null,Configs.blazeGear,"generator_",immune);
                if(Configs.blazeGear.b("generator_heat_griefing") && rng.nextInt(Math.max(1,Configs.blazeGear.i("generator_heat_griefing_chance")))==0)
                    weather(level,p,rng,true);
            } else {
                boolean fan=this instanceof Fan;
                var cfg=Configs.frostGear;
                double radius=cfg.d("generator_snowstorm_range");
                var area=new AABB(p).inflate(radius,cfg.d("generator_snowstorm_range_y"),radius);
                if(fan) {
                    var dir=s.getValue(BlockStateProperties.FACING);
                    area=new AABB(p.relative(dir)).expandTowards(dir.getUnitVec3().scale(13));
                } else if(cfg.b("generator_snowstorm_griefing")) {
                    for(int i=0;i<cfg.i("generator_snowstorm_griefing_amount");i++) weather(level,p,rng,false);
                }
                int cap=cfg.i(fan?"fan_max_freeze_amount":"generator_max_freeze_amount");
                int speed=cfg.i(fan?"fan_freeze_speed":"generator_freeze_speed");
                if(fan || radius>0) outer: for(var e:level.getEntitiesOfClass(LivingEntity.class,area,LivingEntity::isAlive)) {
                    if(e.isSpectator() || e instanceof net.minecraft.world.entity.player.Player player && player.isCreative()
                            || e.getType().builtInRegistryHolder().is(immune) || e.getType().builtInRegistryHolder().is(STORM_IMMUNE)) continue;
                    for(var slot:Content.ARMOR_SLOTS) if(e.getItemBySlot(slot).is(armor)) continue outer;
                    Heat.freeze(e,speed,cap);
                    if(e.getPersistentData().read("MutantIce",UUIDUtil.CODEC).isPresent()) continue;
                    if(fan) {
                        if(e.isFullyFrozen() && e.getMaxHealth()<=cfg.d("fan_ice_cube_max_health")) Shot.bindIce(e);
                    } else if(e.getTicksFrozen()>=cap-10) {
                        int slow=cfg.i("generator_slowness_length");
                        e.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS,slow,cfg.i("generator_slowness_level")));
                        e.addEffect(new MobEffectInstance(FATIGUE,slow));
                        e.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS,cfg.i("generator_weakness_length"),cfg.i("generator_weakness_level")));
                    }
                }
            }
            level.scheduleTick(p,this,1);
        }
        private static final TagKey<EntityType<?>> STORM_IMMUNE=TagKey.create(Registries.ENTITY_TYPE,id("unaffected_by_snowstorms"));
        private void weather(ServerLevel level,BlockPos origin,RandomSource random,boolean hot) {
            var cfg=hot?Configs.blazeGear:Configs.frostGear;
            String key=hot?"generator_heat_range":"generator_snowstorm_range";
            int r=(int)cfg.d(key), y=(int)cfg.d(key+"_y");
            if(r<=0 || y<=0) return;
            var pos=origin.offset(random.nextInt(2*r)-r,random.nextInt(2*y)-y,random.nextInt(2*r)-r);
            if(!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return;
            var old=level.getBlockState(pos);
            if(old.isAir()) {
                var next=hot?BaseFireBlock.getState(level,pos):Blocks.SNOW.defaultBlockState();
                if(next.canSurvive(level,pos)) level.setBlockAndUpdate(pos,next);
            } else if(!hot && old.is(Blocks.SNOW) && old.getValue(SnowLayerBlock.LAYERS)<8)
                level.setBlockAndUpdate(pos,old.cycle(SnowLayerBlock.LAYERS));
        }
    }
    static final class SkullItem extends StandingAndWallBlockItem {
        SkullItem() {
            super(block(SKULL),block(WALL),Direction.DOWN,props(SKULL).useBlockDescriptionPrefix()
                    .humanoidArmor(material(false),ArmorType.HELMET));
        }
        @Override public int getMaxDamage(ItemStack stack) { return ArmorType.HELMET.getDurability(Configs.boneGear.i("armour_durability_multiplier")); }
        @Override public void inventoryTick(ItemStack stack,ServerLevel level,Entity user,EquipmentSlot slot) {
            Gear.enchantability(stack,Configs.boneGear.i("armour_enchantment_value"));
        }
    }
    static final class Generator extends Device {
        Generator(String name) {
            super(name,Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().setId(ResourceKey.create(Registries.BLOCK,id(name))));
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.POWERED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BlockStateProperties.POWERED); }
    }
    static final class Head extends Device {
        Head() { super("custom_skull",Properties.of().strength(1).noOcclusion().setId(ResourceKey.create(Registries.BLOCK,id(SKULL)))); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BlockStateProperties.ROTATION_16); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(BlockStateProperties.ROTATION_16,net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(c.getRotation()));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext ctx) { return Block.box(4,0,4,12,8,12); }
        @Override protected BlockState rotate(BlockState state,Rotation rotation) {
            return state.setValue(BlockStateProperties.ROTATION_16,rotation.rotate(state.getValue(BlockStateProperties.ROTATION_16),16));
        }
        @Override protected BlockState mirror(BlockState state,Mirror mirror) {
            return state.setValue(BlockStateProperties.ROTATION_16,mirror.mirror(state.getValue(BlockStateProperties.ROTATION_16),16));
        }
    }
    static final class WallHead extends Device {
        WallHead() { super("custom_skull",Properties.of().strength(1).noOcclusion().setId(ResourceKey.create(Registries.BLOCK,id(WALL)))); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            for(var dir:c.getNearestLookingDirections()) {
                if (!dir.getAxis().isHorizontal()) continue;
                var p=c.getClickedPos().relative(dir);
                if(c.getLevel().getBlockState(p).isFaceSturdy(c.getLevel(),p,dir.getOpposite()))
                    return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir.getOpposite());
            }
            return null;
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext ctx) { 
            return switch(s.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                case NORTH -> Block.box(4,4,8,12,12,16);
                case SOUTH -> Block.box(4,4,0,12,12,8);
                case WEST -> Block.box(8,4,4,16,12,12);
                default -> Block.box(0,4,4,8,12,12);
            };
        }
        @Override protected BlockState rotate(BlockState state,Rotation rotation) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        @Override protected BlockState mirror(BlockState state,Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
    }
    static final class Fan extends Device {
        @Override protected BlockState rotate(BlockState state,Rotation rotation) {
            return state.setValue(BlockStateProperties.FACING,rotation.rotate(state.getValue(BlockStateProperties.FACING)));
        }
        @Override protected BlockState mirror(BlockState state,Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.FACING)));
        }
        Fan() {
            super("freezing_fan",Properties.ofFullCopy(Blocks.DISPENSER).setId(ResourceKey.create(Registries.BLOCK,id("freezing_fan"))));
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING,Direction.NORTH).setValue(BlockStateProperties.POWERED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            b.add(BlockStateProperties.FACING,BlockStateProperties.POWERED);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(BlockStateProperties.FACING,c.getNearestLookingDirection().getOpposite());
        }
    }
    static final class Sand extends Device {
        Sand(String key) {
            super("quicksand",Properties.ofFullCopy(Blocks.SAND).noOcclusion().setId(ResourceKey.create(Registries.BLOCK,id(key))));
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.PERSISTENT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(BlockStateProperties.PERSISTENT);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(BlockStateProperties.PERSISTENT,
                    ctx.getPlayer()!=null && Configs.sand.b("player_quicksand_doesnt_vanish"));
        }
        @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP);
        }
        @Override protected BlockState updateShape(BlockState state,LevelReader level,ScheduledTickAccess ticks,BlockPos pos,Direction side,BlockPos neighbor,BlockState other,RandomSource random) {
            return side==Direction.DOWN && !state.canSurvive(level,pos)?Blocks.AIR.defaultBlockState():state;
        }
        @Override protected void tick(BlockState state,ServerLevel level,BlockPos p,RandomSource rng) {
            // 只恢复当前方块实体保存的原地表。

            if (level.getBlockEntity(p) instanceof Tile tile && tile.restore!=null)
                level.setBlockAndUpdate(p,tile.restore);
        }
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack) {
            if(level instanceof ServerLevel server && !state.getValue(BlockStateProperties.PERSISTENT)
                    && server.getBlockEntity(pos) instanceof Tile tile) {
                tile.restore=Blocks.AIR.defaultBlockState();
                tile.setChanged();
                server.scheduleTick(pos,this,Terrain.sandTime(server));
            }
        }
        @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
            return Block.box(0,0,0,16,4,16);
        }
        @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter world,BlockPos p,CollisionContext ctx) {
            return Block.box(0,0,0,16,4,16);
        }
        @Override protected void entityInside(BlockState state,Level level,BlockPos p,Entity entity,InsideBlockEffectApplier effects,boolean precise) {
            if(entity.fallDistance>5 || entity.getY()>p.getY()+.25 || !level.getEntitiesOfClass(Shot.class,entity.getBoundingBox(),
                    e->e.kind.equals("area_damage") && e.getPersistentData().getIntOr("AreaType",0)==2).isEmpty()) return;
            double horizontal=Configs.sand.d("horizontal_movement_multiplication");
            if (!entity.getType().builtInRegistryHolder().is(IMMUNE) && !(entity instanceof LivingEntity e && e.getItemBySlot(EquipmentSlot.FEET).is(BOOTS)))
                entity.makeStuckInBlock(state,new Vec3(horizontal,Configs.sand.d("vertical_movement_multiplication"),horizontal));
        }
    }
}
