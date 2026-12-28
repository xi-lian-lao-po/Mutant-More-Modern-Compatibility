package com.hp.mutantmorecompat;

import java.util.ArrayList;
import java.util.List;

final class SandPattern {
    record Shift(int x,int z) {}
    private static final List<List<Shift>> RINGS=build();
    private static List<List<Shift>> build() {
        List<List<Shift>> groups=new ArrayList<>();
        for(int n=0;n<=12;n++) groups.add(new ArrayList<>());
        for(int x=-12;x<=12;x++) for(int z=-12;z<=12;z++) {
            int square=x*x+z*z;
            if(square<=144) groups.get((int)Math.ceil(Math.sqrt(square))).add(new Shift(x,z));
        }
        return groups.stream().map(List::copyOf).toList();
    }
    static List<Shift> ring(int radius) { 
        if(radius<RINGS.size()) return RINGS.get(radius);
        List<Shift> ring=new ArrayList<>();
        for(int x=-radius;x<=radius;x++) {
            int max=(int)Math.sqrt((double)radius*radius-(double)x*x);
            int min=(int)Math.sqrt(Math.max(0,(double)(radius-1)*(radius-1)-(double)x*x));
            if(Math.abs(x)==radius) ring.add(new Shift(x,0));
            for(int z=min+1;z<=max;z++) {ring.add(new Shift(x,z));ring.add(new Shift(x,-z));}
        }
        return ring;
    }
}
