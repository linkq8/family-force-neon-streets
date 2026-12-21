package com.familyforce.essa.tv;

/** Each district has its own music, panorama, lineup and boss pattern. */
enum District {
    MARKET("Neon Market","market","GRUNT","COURIER","MARKET ENFORCER",null,null,244,246,281),
    SUNDAE("Sundae Palace","sundae","CHERRY","SCOOP","TWIN REACTOR",null,null,146,191,304),
    GULF("Gulf Run","gulf","RIDER","MINELAYER","ROAD TITAN",null,null,0,0,0),
    TRANSIT("Midnight Transit","transit","RAIL RUNNER","WARDEN","RAILMASTER 9","rail_runner","railmaster_9",222,221,328),
    HARBOR("Moonlit Harbor","harbor","LOADER","CRUSHER","TIDEBREAKER","cargo_loader","tidebreaker",279,276,338),
    OCEAN("Ocean Rush","ocean","SKIMMER","DIVER","ABYSS DREADNOUGHT",null,null,0,0,0),
    RELAY("Storm Relay","relay","ARC GUARD","COIL BOT","STORM CONDUCTOR","rail_runner","railmaster_9",222,221,328),
    PALACE("Neon Palace","palace","SENTINEL","VOX","SHADOW PRIME","palace_sentinel","shadow_prime",232,242,326),
    SKY("Sky Strike","sky","WASP","BOMBER","SKY FORTRESS",null,null,0,0,0);

    int legacyRank(){return this==TRANSIT||this==RELAY?1:this==HARBOR?2:this==PALACE?3:0;}
    boolean vehicle(){return this==GULF||this==OCEAN||this==SKY;}
    int route(){return this==SKY?2:this==OCEAN?1:0;}
    String panorama(){return this==SKY?"stage_ocean":asset;}
    int waves(){return this==SUNDAE?7:4;}
    static final District[] ALL=values();
    final String title,asset,track,mini;
    final String[] names,grids;
    final int[] heights;
    District(String name,String key,String common,String second,String boss,String main,String big,
             int h0,int h1,int h2){
        title=name.toUpperCase(java.util.Locale.US);asset="stage_"+key;track=key.equals("relay")?"stage_transit":asset;
        mini="0"+(ordinal()+1)+"    /    "+title;
        names=new String[]{common,second,boss,"PALM"};
        String support=key.equals("transit")||key.equals("relay")?"signal_warden":key.equals("harbor")?"dock_crusher":"vox_avatar";
        grids=new String[]{main,main==null?null:support,big};heights=new int[]{h0,h1,h2};
    }
}
