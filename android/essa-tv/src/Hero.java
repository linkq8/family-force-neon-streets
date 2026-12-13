package com.familyforce.essa.tv;

/** Scale uses the project's standing reference heights. Combat stays on a 60 Hz clock. */
enum Hero {
    ESSA("Armored Titan", "Neon Break", "Break armor with a close-range shockwave.", 0xffff5847,177,120,1f,46,258,110),
    ADAM("Royal Armor", "Nova Smash", "Slam the ground to hit both sides. Higher health.", 0xff70baff,108,145,.92f,62,221,125),
    SHAIKHA("Ice Princess", "Pink Blizzard", "Freeze enemies across lanes for a follow-up.", 0xffff85c8,108,115,1.08f,40,305,176),
    SULAIMAN("Sky Hero", "Sky Dash", "Rush forward and hit distant enemies in your lane.", 0xff50e2ff,124,120,1.19f,52,364,82);

    static final Hero[] ALL=values();
    final String role,special,tip,scoreKey,badge;
    final int color,hp,burstDamage,reach,depth;
    final float scale,speed;
    Hero(String job,String move,String description,int accent,int cm,int life,float pace,int damage,int range,int lanes){
        role=job.toUpperCase(java.util.Locale.US);special=move.toUpperCase(java.util.Locale.US);
        tip=description;color=accent;scale=cm/177f;hp=life;speed=pace;
        burstDamage=damage;reach=range;depth=lanes;
        scoreKey=ordinal()==0?"high":"best_"+name();
        badge="0"+(ordinal()+1)+"   /   "+name();
    }
    static Hero saved(String id){
        for(Hero h:ALL)if(h.name().equals(id))return h;
        return ESSA;
    }
}
