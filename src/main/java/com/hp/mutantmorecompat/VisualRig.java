package com.hp.mutantmorecompat;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

// 骨架共享烘焙定义，姿态只属于当前渲染器。时间表以秒存储，外部时钟统一以刻传入。
final class VisualRig {
    private static final Map<String,LayerDefinition> layers=new HashMap<>();
    private static final Map<String,List<String>> children=new HashMap<>();
    private static final Map<String,Clip> clips=new HashMap<>();
    private static final Map<String,List<Wave>> waves=new HashMap<>();
    private record Clip(float length,boolean loop,List<Track> tracks) {}
    private record Wave(String name,int axis,String mode,float[] values) {}
    private record Track(String name,int axis,float[] times,boolean[] cubic,float[] values,int[] functions) {}
    private static int axis(String a) {
        return "PRS".indexOf(a.charAt(0))*3+(a.length()>1?"XYZ".indexOf(a.charAt(1)):0);
    }
    private static float f(String[] row,int i) {return Float.parseFloat(row[i]);}
    private static List<String[]> rows(String file) throws IOException {
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                VisualRig.class.getResourceAsStream("/mm_visual/"+file+".json")),StandardCharsets.UTF_8))) {
            return Arrays.asList(new com.google.gson.Gson().fromJson(in,String[][].class));
        }
    }
    private static void geometry() throws IOException {
        var rows=rows("parts");
        for(int i=0;i<rows.size();) {
            String[] header=rows.get(i++);
            String name=header[1];
            MeshDefinition mesh=name.equals("HogHelm")?HumanoidModel.createMesh(CubeDeformation.NONE,0):new MeshDefinition();
            var parts=new HashMap<String,PartDefinition>();
            parts.put("root",mesh.getRoot());
            while(i<rows.size() && !rows.get(i)[0].equals("=")) {
                String[] p=rows.get(i++);
                var list=CubeListBuilder.create();
                while(i<rows.size() && "<>".contains(rows.get(i)[0])) {
                    String[] q=rows.get(i++);
                    list.texOffs(Integer.parseInt(q[1]),Integer.parseInt(q[2])).mirror(q[0].equals("<"))
                            .addBox(f(q,3),f(q,4),f(q,5),f(q,6),f(q,7),f(q,8),new CubeDeformation(f(q,9)));
                }
                PartPose pose=p.length==5?PartPose.offset(f(p,2),f(p,3),f(p,4)):
                        PartPose.offsetAndRotation(f(p,2),f(p,3),f(p,4),f(p,5),f(p,6),f(p,7));
                String node=p[1];
                // 新版人形模型从头部查找帽层，疣猪头盔的头部原点跟随穿戴者。
                if(name.equals("MutantWitherSkeletonArmour") && node.equals("hat"))p[0]="head";
                if(name.equals("HogHelm") && node.equals("head"))pose=PartPose.offset(0,0,0);
                if(name.equals("MutantBlaze") && p[0].startsWith("shieldLayer") && node.matches("shield[2-7]?")) {
                    int slot=switch(node) {
                        case "shield7" -> 0;
                        case "shield4" -> 1;
                        case "shield5" -> 2;
                        case "shield6" -> 3;
                        case "shield3" -> 4;
                        case "shield" -> 5;
                        default -> 6;
                    };
                    p[0]="root";
                    node="guard"+slot;
                }
                parts.put(p[1],parts.get(p[0]).addOrReplaceChild(node,list,pose));
                children.computeIfAbsent(name,k->new ArrayList<>()).add(p[0]+" "+p[1]+" "+node);
            }
            layers.put(name,LayerDefinition.create(mesh,Integer.parseInt(header[2]),Integer.parseInt(header[3])));
        }
    }
    static {
        try {
            geometry();
            Clip clip=null;
            for(String[] row:rows("clips")) {
                if(row[0].equals("=")) {
                    clip=new Clip(f(row,2),row[3].equals("1"),new ArrayList<>());
                    clips.put(row[1],clip);
                    continue;
                }
                int n=(row.length-2)/5;
                Track track=new Track(row[0],axis(row[1]),new float[n],new boolean[n],new float[n*3],new int[n*3]);
                for(int j=0;j<n;j++) {
                    int i=2+5*j;
                    track.times[j]=f(row,i);
                    track.cubic[j]=row[i+1].equals("C");
                    for(int d=0;d<3;d++) {
                        String v=row[i+2+d];
                        if(v.startsWith("@")) track.functions[j*3+d]=1+Integer.parseInt(v.substring(1));
                        else track.values[j*3+d]=Float.parseFloat(v);
                    }
                }
                clip.tracks.add(track);
            }
            List<Wave> bank=null;
            for(String[] row:rows("waves")) {
                if(row[0].equals("=")) {bank=new ArrayList<>(); waves.put(row[1],bank); continue;}
                float[] values=new float[row.length-3];
                for(int j=0;j<values.length;j++) values[j]=f(row,3+j);
                bank.add(new Wave(row[0],axis(row[1]),row[2],values));
            }
        } catch(IOException ex) {throw new UncheckedIOException(ex);}
    }

    record Bone(ModelPart part) {
        void rotation(float x,float y,float z,boolean degrees) {
            float k=degrees?Mth.DEG_TO_RAD:1;
            part.xRot-=x*k; part.yRot-=y*k; part.zRot+=z*k;
        }
        void position(float x,float y,float z) {part.x-=x;part.y-=y;part.z+=z;}
        void scale(float x,float y,float z) {part.xScale+=x-1;part.yScale+=y-1;part.zScale+=z-1;}
        void uniformScale(float v) {scale(v,v,v);}
        void add(int axis,float x) {
            switch(axis) {
                case 0 -> part.x+=x;
                case 1 -> part.y-=x;
                case 2 -> part.z+=x;
                case 3 -> part.xRot+=x*Mth.DEG_TO_RAD;
                case 4 -> part.yRot+=x*Mth.DEG_TO_RAD;
                case 5 -> part.zRot+=x*Mth.DEG_TO_RAD;
                case 6 -> part.xScale+=x;
                case 7 -> part.yScale+=x;
                case 8 -> part.zScale+=x;
            }
        }
    }
    final String type;
    final ModelPart root;
    private final Map<String,Bone> bones=new HashMap<>();
    private final ModelPart[] parts;
    private float age,time;
    float ground,walk,left,right;
    boolean dying,firing;
    VisualRig(String type) {
        this.type=type;
        root=layers.get(type).bakeRoot();
        bones.put("root",new Bone(root));
        for(String edge:children.get(type)) {
            String[] pair=edge.split(" ");
            bones.put(pair[1],new Bone(part(pair[0]).getChild(pair[2])));
        }
        parts=root.getAllParts().toArray(ModelPart[]::new);
        if(type.equals("MutantBlaze")) {
            int[] slots={7,4,5,6,3,1,2};
            for(int i=0;i<7;i++) bones.put("guard"+i,bone("shield"+(slots[i]==1?"":slots[i])));
        }
    }
    Bone bone(String name) {return bones.get(name);}
    ModelPart part(String name) {return bone(name).part;}
    void reset(float tick) {
        age=tick/20;
        dying=firing=false;
        for(ModelPart p:parts) {p.resetPose();p.visible=true;}
    }
    // 提交队列稍后才读取模型。逐实体保存平移、旋转、缩放与可见性，避免共用模型串帧。
    float[] capture(float[] pose) {
        if(pose==null || pose.length!=parts.length*10)pose=new float[parts.length*10];
        int i=0;
        for(ModelPart p:parts) {
            pose[i++]=p.x;pose[i++]=p.y;pose[i++]=p.z;
            pose[i++]=p.xRot;pose[i++]=p.yRot;pose[i++]=p.zRot;
            pose[i++]=p.xScale;pose[i++]=p.yScale;pose[i++]=p.zScale;
            pose[i++]=p.visible?1:0;
        }
        return pose;
    }
    void restore(float[] pose) {
        int i=0;
        for(ModelPart p:parts) {
            p.x=pose[i++];p.y=pose[i++];p.z=pose[i++];
            p.xRot=pose[i++];p.yRot=pose[i++];p.zRot=pose[i++];
            p.xScale=pose[i++];p.yScale=pose[i++];p.zScale=pose[i++];
            p.visible=pose[i++]!=0;
        }
    }
    static float cos(float t,float speed,float amount,float phase) {
        return (float)Math.cos(Math.toRadians(phase+t*speed))*amount;
    }
    void wave(String name,float speed,float strength) {
        if(strength==0)return;
        for(Wave wave:waves.get(type+"."+name)) {
            float[] v=wave.values;
            boolean rot=wave.axis>=3 && wave.axis<6;
            float x=switch(wave.mode) {
                case "spin" -> age*speed*v[0]*(rot?1:Mth.DEG_TO_RAD);
                case "sin" -> Mth.clamp(v[0]*Mth.cos(age*Mth.DEG_TO_RAD*speed*v[1]+v[4]*(rot?Mth.DEG_TO_RAD:1)),v[2],v[3]);
                default -> v[0];
            };
            bone(wave.name).add(wave.axis,x*strength);
        }
    }
    private float value(Track track,int i,int axis) {
        int offset=i*3+axis,id=track.functions[offset];
        return id==0?track.values[offset]:CurveFunctions.value(id-1,age,time,ground,walk,left,right);
    }
    void play(String name,float ticks) {play(name,ticks,1);}
    void play(String name,float ticks,float weight) {
        Clip clip=Objects.requireNonNull(clips.get(type+"."+name),name);
        time=ticks/20;
        if(clip.loop && clip.length>0) time%=clip.length;
        switch(type) {
            case "MutantBlaze" -> MutantBlazeMotion.sample(name,this,age,time,weight);
            case "MutantShulker" -> {
                MutantShulkerMotion1.sample(name,this,age,time,weight);
                MutantShulkerMotion2.sample(name,this,age,time,weight);
                MutantShulkerMotion3.sample(name,this,age,time,weight);
                if(name.equals("WALK"))weight=1;
            }
            case "MutantShulkerTrap" -> MutantShulkerTrapMotion.sample(name,this,age,time,weight);
            case "MutantShulkerTurret" -> MutantShulkerTurretMotion.sample(name,this,age,time,weight);
            case "MutantBlazeShields" -> MutantBlazeShieldsMotion.sample(name,this,age,time,weight);
            case "MutantShulkerBullet" -> MutantShulkerBulletMotion.sample(name,this,age,time,weight);
            case "ConcoctionW" -> ConcoctionWMotion.sample(name,this,age,time,weight);
            case "Rodling" -> RodlingMotion.sample(name,this,age,time,weight);
        }
        for(Track track:clip.tracks) {
            Bone b=bone(track.name);
            // 冰冻僵尸的砸地曲线有一条仅尸壳存在的沙块轨道。
            if(b==null)continue;
            int last=track.times.length-1,i=0;
            while(i<last && track.times[i+1]<time)i++;
            int j=Math.min(last,i+1);
            float dt=track.times[j]-track.times[i];
            float t=dt==0?0:Mth.clamp((time-track.times[i])/dt,0,1);
            for(int d=0;d<3;d++) {
                float a=value(track,i,d),z=value(track,j,d);
                float x=track.cubic[j]?Mth.catmullrom(t,value(track,Math.max(0,i-1),d),a,z,value(track,Math.min(last,j+1),d)):Mth.lerp(t,a,z);
                b.add(track.axis+d,(track.axis==6?x-1:x)*weight);
            }
        }
    }
}
