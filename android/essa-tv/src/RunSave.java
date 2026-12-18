package com.familyforce.essa.tv;

import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.zip.CRC32;

/** Durable wave boundary. Never serialize references, input IDs, transient hits or earned records. */
final class RunSave {
    private static final int MAGIC=0x46463103;
    static String key(int stage,Hero[] team,int count){
        StringBuilder s=new StringBuilder("route.").append(stage);
        for(int i=0;i<count;i++)s.append('.').append(team[i].ordinal());
        return s.toString();
    }
    static String encode(Fight f){
        if(f.practice||f.bossPractice||f.won||f.checkpoint<=0)return "";
        ByteBuffer buf=ByteBuffer.allocate(1024);
        buf.putInt(MAGIC).putInt(f.district.ordinal()).putInt(f.players).putInt(f.checkpoint);
        for(int i=0;i<f.players;i++)buf.putInt(f.team[i].hero.ordinal());
        for(int x:new int[]{f.bank,f.bankRelics,f.bankKills,f.bankPerfect,f.bankChain,f.attempts})buf.putInt(x);
        if(f.gulf!=null){
            Gulf.Save g=f.gulf.checkpoint;
            if(g==null)return "";
            for(int x:new int[]{g.score,g.level,g.gears,g.kills,g.best,g.near,g.charge,g.streak,g.hits,g.burst,g.nitro})buf.putInt(x);
            buf.putFloat(g.scroll);
            for(int[] member:g.people)for(int x:member)buf.putInt(x);
        }else for(int i=0;i<f.players;i++)for(int x:f.team[i].saved)buf.putInt(x);
        for(int x:f.bankPairs)buf.putInt(x);
        CRC32 crc=new CRC32();crc.update(buf.array(),0,buf.position());buf.putInt((int)crc.getValue());
        return Base64.getEncoder().encodeToString(java.util.Arrays.copyOf(buf.array(),buf.position()));
    }
    static boolean load(Fight f,String data){
        if(data==null||data.length()<40||data.length()>1368||f.practice||f.bossPractice)return false;
        try{
            byte[] raw=Base64.getDecoder().decode(data);
            ByteBuffer b=ByteBuffer.wrap(raw);
            CRC32 crc=new CRC32();crc.update(raw,0,raw.length-4);
            if((int)crc.getValue()!=b.getInt(raw.length-4)||b.getInt()!=MAGIC||
                b.getInt()!=f.district.ordinal()||b.getInt()!=f.players)return false;
            int wave=b.getInt();
            if(wave<1||wave>=f.district.waves()||f.gulf!=null&&wave!=3)return false;
            for(int i=0;i<f.players;i++)if(f.team[i].hero.ordinal()!=b.getInt())return false;
            int score=b.getInt(),relics=b.getInt(),kills=b.getInt(),perfect=b.getInt(),chain=b.getInt(),tries=b.getInt();
            Gulf.Save road=f.gulf==null?null:new Gulf.Save(b,f.players);
            int[][] saved=new int[f.players][10];
            if(road==null){
                for(int[] pilot:saved)for(int j=0;j<pilot.length;j++)pilot[j]=b.getInt();
            }else if(!Float.isFinite(road.scroll)||road.level<1||road.level>4)return false;
            // Legacy payloads end with the CRC. New payloads also bank duo contributions.
            int[] pairs=new int[16];
            if(b.remaining()==68)for(int i=0;i<16;i++){
                pairs[i]=b.getInt();
                if(pairs[i]<0||pairs[i]>0&&(i>=(1<<f.players)||Integer.bitCount(i)!=2))return false;
            }
            if(b.remaining()!=4||score<0||tries<0)return false;
            System.arraycopy(pairs,0,f.bankPairs,0,16);
            f.checkpoint=wave;f.bank=score;f.bankRelics=relics;f.bankKills=kills;f.bankPerfect=perfect;f.bankChain=chain;
            f.attempts=tries;
            if(road!=null)f.gulf.checkpoint=road;
            else for(int i=0;i<f.players;i++)System.arraycopy(saved[i],0,f.team[i].saved,0,10);
            f.retry();
            return true;
        }catch(IllegalArgumentException|java.nio.BufferUnderflowException bad){return false;}
    }
}
