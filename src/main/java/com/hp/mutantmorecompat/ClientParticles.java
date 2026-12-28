package com.hp.mutantmorecompat;

import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import java.util.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class ClientParticles extends SingleQuadParticle {
    // 换世界时引擎清空粒子，保留注册好的精灵集供下一次登录使用。
    private static int session;
    private final int createdIn=session;
    static void clear() {session++;}
    private static final Map<String,SpriteSet> sprites=new HashMap<>();
    private static final int[] FIRE={16775239,16560663,13727744},SOUL={9304059,2088676,90726},BLOOD={13838890,10361370,7751767,5912384};
    private final SpriteSet frames;
    private final String key;
    private final Entity target;
    private Vec3 start,center,offset;
    private float size,angle,turn,radius,speed,vertical,vx,vz;
    private int tint;
    private boolean animated=true,empty,exploded;
    static ParticleProvider<SimpleParticleType> provider(String key,SpriteSet frames) {
        sprites.put(key,frames);
        if(key.equals("mutation") || key.equals("mutation_swirl")) {
            // 本地发射时借用不参与移动的横向参数携带云编号，在构造粒子前还原速度。
            return (type,level,x,y,z,dx,dy,dz,random)->{
                Entity owner=level.getEntity((int)dx);
                if(owner instanceof Shot cloud && cloud.kind.equals("mutation_cloud"))
                    return new ClientParticles(level,key,cloud,x,y,z,0,dy,dz);
                return new ClientParticles(level,key,null,x,y,z,dx,dy,dz);
            };
        }
        return (type,level,x,y,z,dx,dy,dz,random)->new ClientParticles(level,key,null,x,y,z,dx,dy,dz);
    }
    static void cloud(ClientLevel level,Entity viewer,Shot cloud,LivingEntity victim) {
        float progress=cloud.cloudProgress();
        boolean classic=(cloud.variant()&8)!=0;
        var spark=Content.FX.get("mutation").get();
        int id=cloud.getId();
        float count=classic?1:progress>.01f?progress*20:0;
        for(int i=0;i<count;i++)
            level.addParticle(spark,victim.getRandomX(1),victim.getRandomY(),victim.getRandomZ(1),id,.75,0);
        if(classic)return;
        var spiral=Content.FX.get("mutation_swirl").get();
        float amount=progress>.01f?progress*1000:1;
        for(int i=0;i<amount;i++)
            level.addParticle(spiral,viewer.getX(),viewer.getY(),viewer.getZ(),id,0,0);
    }
    static void emit(FollowFx fx) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || !sprites.containsKey(fx.key()))return;
        Entity target=mc.level.getEntity(fx.target());
        if(target==null)return;
        if(fx.key().equals("heat") || fx.key().equals("snowstorm")) {
            boolean hot=fx.key().equals("heat");
            double range=hot?Configs.blaze.d("heat_range_y"):Configs.frost.d("roar_snowstorm_range_y");
            var rng=mc.level.getRandom();
            for(int j=0;j<4;j++)for(int h=(int)-range;h<range+target.getBbHeight();h++)
                if(rng.nextInt(1+Math.abs(h)/2)==0 && rng.nextBoolean())
                    mc.particleEngine.add(new ClientParticles(mc.level,fx.key(),target,target.getX(),target.getY()+h,target.getZ(),0,0,0));
            return;
        }
        mc.particleEngine.add(new ClientParticles(mc.level,fx.key(),target,fx.x(),fx.y(),fx.z(),0,0,0));
    }
    private ClientParticles(ClientLevel level,String key,Entity target,double x,double y,double z,double dx,double dy,double dz) {
        super(level,x,y,z,dx,dy,dz,sprites.get(key).first());
        this.key=key;this.target=target;frames=sprites.get(key);
        switch(key) {
            case "dash","sand","poison_cloud","motion_snowstorm" -> {xd+=dx;yd+=dy;zd+=dz;}
            case "mutant_blaze_heal","mutant_shulker_heal" -> {xd*=.01;yd*=.01;zd*=.01;}
            default -> setParticleSpeed(dx,dy,dz);
        }
        switch(key) {
            case "absorb" -> {
                animated=false;friction=1;alpha=0;quadSize=.05f;lifetime=20;
                center=new Vec3(x,y,z);start=scatter(center,1);color(pick(BLOOD));
            }
            case "broken_mutant_blaze_shield" -> {
                xd+=random.nextFloat()*.2-.1;yd+=random.nextFloat()*.25;zd+=random.nextFloat()*.2-.1;
                quadSize*=1.25f;lifetime=20+random.nextInt(20);gravity=1;animated=false;
            }
            case "concoction_bubble" -> {friction=.8f;quadSize*=.5f;lifetime=15+random.nextInt(15);}
            case "dash" -> {quadSize*=1.5f;lifetime=10;animated=false;}
            case "fire_trail" -> {friction=.8f;lifetime=10+random.nextInt(10);}
            case "ground_trail" -> {
                quadSize=.15f;roll=oRoll=target instanceof LivingEntity m?m.yBodyRot:0;lifetime=200;
                color(0);
            }
            case "heat","snowstorm" -> {
                boolean hot=key.equals("heat");
                center=new Vec3(x,y,z);
                offset=target==null?Vec3.ZERO:center.subtract(target.position()).yRot(target.getYRot()*Mth.DEG_TO_RAD);
                radius=(float)(hot?Configs.blaze.d("heat_range"):Configs.frost.d("roar_snowstorm_range"));angle=random.nextFloat()*Mth.TWO_PI;
                speed=.001f+random.nextFloat()*.05f;
                turn=random.nextFloat()*(hot?.06f:.1f);friction=.8f;animated=false;
                quadSize*=random.nextFloat()*3;lifetime=hot?20+random.nextInt(80):30+random.nextInt(100);alpha=0;
            }
            case "motion_snowstorm" -> {quadSize*=random.nextFloat()*3;lifetime=30+random.nextInt(5);hasPhysics=false;animated=false;}
            case "mutant_blaze_charge_shot","rodling_charge_shot" -> {
                center=new Vec3(x,y,z);offset=target==null?Vec3.ZERO:center.subtract(target.position());
                friction=1;lifetime=500;animated=false;alpha=0;
                quadSize=key.equals("rodling_charge_shot")?.75f:6;
                color(chargeColor(false));
            }
            case "mutant_blaze_heal","mutant_shulker_heal" -> {
                friction=.86f;speedUpWhenYMotionIsBlocked=true;quadSize*=2.5f;hasPhysics=false;lifetime=10+random.nextInt(20);
            }
            case "mutant_shulker_bullet" -> {friction=.8f;quadSize*=2.5f;lifetime=10;}
            case "mutant_wither_skeleton_leech" -> {start=new Vec3(x,y,z);quadSize=1;hasPhysics=false;lifetime=20;}
            case "mutation" -> {lifetime=20;quadSize*=2.5f;tint=target instanceof Shot s && (s.variant()&8)==0?MutationLayer.tint(s):0xff91fc;}
            case "mutation_swirl" -> {
                float f=progress();empty=f<=.01f;
                speed=empty?10:.25f+random.nextFloat()*2;
                radius=empty?5:5+random.nextFloat()*f*15;
                angle=random.nextFloat()*360;turn=(float)random.nextGaussian()*.1f;
                vertical=(float)random.nextGaussian()*(empty?2:3);
                center=new Vec3(x,y,z);hasPhysics=false;lifetime=20;alpha=quadSize=0;color(0);
            }
            case "poison_cloud" -> {
                angle=random.nextFloat()*360;quadSize=0;size=.5f+random.nextFloat()*1.5f;lifetime=20+random.nextInt(40);
            }
            case "sand","sand_geyser" -> {
                boolean red=level.getBlockState(BlockPos.containing(x,y-.5,z)).is(Terrain.RED);
                color(red?12543777:16777215);
                if(key.equals("sand")) {quadSize*=1.5f;lifetime=10+random.nextInt(30);}
                else {quadSize=3;lifetime=20;if(Math.abs(dy)<.05)yd=1+random.nextFloat();}
            }
            case "shockwave" -> {friction=1;quadSize=10;lifetime=20;}
            case "wither_bomb","wither_gas" -> {
                float grey=.15f+random.nextFloat()*.1f;
                setColor(grey,grey,grey);quadSize=1;
                if(key.equals("wither_gas"))lifetime=10+random.nextInt(90);
                else {
                    friction=.86f;speedUpWhenYMotionIsBlocked=true;
                    vx=random.nextFloat()*.5f-.25f;vz=random.nextFloat()*.5f-.25f;
                    setParticleSpeed(0,.1+random.nextFloat()*.25,0);lifetime=15+random.nextInt(35);
                }
            }
            default -> throw new IllegalArgumentException(key);
        }
        if(animated)setSpriteFromAge(frames);else setSprite(frames.get(random));
    }
    private int pick(int[] palette) {return palette[random.nextInt(palette.length)];}
    private void color(int rgb) {setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f);}
    private int chargeColor(boolean spark) {
        if(target instanceof Mutant m && m.kind().equals("rodling")) {
            DyeColor dye=DyeColor.byName(m.skin(),null);
            if(dye!=null)return dye.getTextureDiffuseColor();
            if(m.soul())return spark?pick(SOUL):0x00c1ff;
        }
        return spark?pick(FIRE):0xb64800;
    }
    private Vec3 scatter(Vec3 v,float r) {
        return v.add(random.nextGaussian()*r,random.nextGaussian()*r,random.nextGaussian()*r);
    }
    private void absorb(Vec3 from,Vec3 to,float width,int duration,int rgb) {
        ClientParticles spark=new ClientParticles(level,"absorb",null,to.x,to.y,to.z,0,0,0);
        spark.start=from;spark.quadSize=width;spark.lifetime=duration;spark.color(rgb);
        Minecraft.getInstance().particleEngine.add(spark);
    }
    private void at(Vec3 pos) {setPos(pos.x,pos.y,pos.z);}
    private float progress() {return target instanceof Shot s?s.cloudProgress():0;}
    private void orbit() {
        if(target!=null) {
            if(target.isRemoved()) {remove();return;}
            float yaw=target instanceof LivingEntity m?m.yBodyRot:target.getYRot();
            center=target.position().add(offset.yRot(-yaw*Mth.DEG_TO_RAD));
        }
        setPos(center.x+radius*Mth.cos(angle),center.y,center.z+radius*Mth.sin(angle));
        angle+=speed;roll+=turn;oRoll=roll+turn;alpha=age<=2?0:1;
    }
    private void charge(boolean small) {
        if(target instanceof LivingEntity m)center=m.position().add(small?new Vec3(0,m.getBbHeight()*.45,0):
                new Vec3(0,2.5,-1).yRot(-m.yBodyRot*Mth.DEG_TO_RAD));
        at(center);
        if(quadSize>(small?.25f:2))for(int i=0;i<(small?1:10);i++)
            absorb(scatter(center,small?.5f:4),center,small?.05f:.2f,5,chargeColor(true));
        quadSize-=small?.075f:.25f;
        if(quadSize<=0)remove();
        if(age>2)alpha=small?Math.min(1,alpha+.25f):1;
    }
    private void swirl() {
        if(target!=null && target.isRemoved()) {
            if(!exploded) {
                xd=(x-center.x)/3+vx;zd=(z-center.z)/3+vz;exploded=true;
            }
            color(0);quadSize-=.1f;
            if(quadSize<=0)remove();
            return;
        }
        if(target!=null)center=target.position();
        float f=progress();
        double height=target==null?0:target.getBbHeight()*.25;
        setPos(center.x-Mth.sin(angle*Mth.DEG_TO_RAD)*radius,center.y+height+vertical,center.z+Mth.cos(angle*Mth.DEG_TO_RAD)*radius);
        angle+=speed*(empty?1:1+f*15);radius-=empty?.15f:.4f;vertical*=.95f;
        oRoll=roll+=turn;
        if(!empty && f>.01f && target instanceof Shot s) {
            float mix=Mth.clamp(1-radius/(f*10),0,1)*f;
            color(MutationLayer.tint(s));rCol*=mix;gCol*=mix;bCol*=mix;
        }
        if(age>2)alpha=.5f;
        quadSize=Math.min(quadSize+.1f,empty?.5f:1);vx=(float)(x-xo);vz=(float)(z-zo);
        if(radius<=0)remove();
    }
    @Override public void tick() {
        if(createdIn!=session) {remove();return;}
        super.tick();
        if(removed)return;
        float t=(float)age/lifetime;
        switch(key) {
            case "absorb" -> {at(start.lerp(center,t));if(age>2)alpha=1;}
            case "shockwave","concoction_bubble","ground_trail" -> alpha=1-t;
            case "dash","sand","sand_geyser","wither_gas" -> {
                xd*=.95;yd*=.75;zd*=.95;
                if(key.equals("dash")) {quadSize+=.1f;alpha=1-t;}
                if(key.equals("sand_geyser") && Math.abs(yd)<.05)remove();
            }
            case "motion_snowstorm","poison_cloud" -> {
                xd*=.95;yd*=.95;zd*=.95;
                if(key.equals("poison_cloud")) {roll=oRoll=angle;quadSize=Math.min(size,quadSize+.2f);}
                else alpha=1-t;
            }
            case "heat","snowstorm" -> orbit();
            case "mutant_blaze_charge_shot","rodling_charge_shot" -> charge(key.equals("rodling_charge_shot"));
            case "mutant_wither_skeleton_leech" -> {
                if(target==null || target.isRemoved()) {remove();return;}
                Vec3 to=new Vec3(target.getX(),target.getY(.75),target.getZ());
                quadSize=1-t;
                Vec3 pos=start.lerp(to,t);at(pos);
                absorb(scatter(pos,quadSize+.5f),to,.05f,20,pick(BLOOD));
            }
            case "mutation" -> {
                color(tint);rCol=Mth.lerp(t,1,rCol);gCol=Mth.lerp(t,1,gCol);bCol=Mth.lerp(t,1,bCol);
            }
            case "mutation_swirl" -> swirl();
            case "wither_bomb" -> {if(age>2)setParticleSpeed(vx,yd,vz);}
        }
        if(animated && !key.equals("concoction_bubble"))setSpriteFromAge(frames);
    }
    @Override public void extract(QuadParticleRenderState v,Camera camera,float partial) {
        if(key.equals("ground_trail"))extractRotatedQuad(v,camera,new Quaternionf().rotateX(Mth.HALF_PI).rotateZ(roll*Mth.DEG_TO_RAD),partial);
        else super.extract(v,camera,partial);
    }
    @Override public float getQuadSize(float partial) {
        return switch(key) {
            case "mutant_blaze_heal","mutant_shulker_heal","wither_bomb" -> quadSize*Mth.clamp((age+partial)/lifetime*32,0,1);
            default -> quadSize;
        };
    }
    @Override protected int getLightCoords(float partial) {
        return switch(key) {
            case "fire_trail","heat","shockwave","mutant_blaze_charge_shot","rodling_charge_shot","mutant_shulker_bullet",
                    "mutation","mutation_swirl","absorb","mutant_wither_skeleton_leech","wither_bomb" -> LightCoordsUtil.FULL_BRIGHT;
            default -> super.getLightCoords(partial);
        };
    }
    @Override protected Layer getLayer() {return Layer.TRANSLUCENT;}
}
