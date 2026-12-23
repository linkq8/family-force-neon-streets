using System;

namespace NeonStreets.Core
{
/// <summary>The four Neon heroes. Only Essa and Adam are playable in the first 3D stage.
/// The other two stay in the core so the parity test covers every rule of the original.</summary>
public sealed class Hero
{
    public static readonly Hero ESSA=new Hero(0,"ESSA","ARMORED TITAN","NEON BREAK",177,120,1f,46,258,110);
    public static readonly Hero ADAM=new Hero(1,"ADAM","ROYAL ARMOR","NOVA SMASH",108,145,.92f,62,221,125);
    public static readonly Hero SHAIKHA=new Hero(2,"SHAIKHA","ICE PRINCESS","PINK BLIZZARD",108,115,1.08f,40,305,176);
    public static readonly Hero SULAIMAN=new Hero(3,"SULAIMAN","SKY HERO","SKY DASH",124,120,1.19f,52,364,82);
    public static readonly Hero[] ALL={ESSA,ADAM,SHAIKHA,SULAIMAN};
    public static readonly Hero[] PLAYABLE={ESSA,ADAM};

    readonly int index;
    public readonly string name,role,special;
    public readonly int hp,burstDamage,reach,depth;
    /// <summary>Height relative to Essa's 177 cm.</summary>
    public readonly float scale;
    public readonly float speed;

    Hero(int i,string id,string job,string move,int cm,int life,float pace,int damage,int range,int lanes)
    {
        index=i;name=id;role=job;special=move;scale=cm/177f;hp=life;speed=pace;
        burstDamage=damage;reach=range;depth=lanes;
    }
    public int ordinal(){return index;}
}

/// <summary>Neon Market: the only district in the first 3D version.</summary>
public static class District
{
    public const int WAVES=4;
    public static readonly string[] NAMES={"GRUNT","COURIER","MARKET ENFORCER"};
    /// <summary>Standing heights in arena units, same scale as the feet coordinates.</summary>
    public static readonly int[] HEIGHTS={244,246,281};
}

/// <summary>The part of Neon's MarketMotion that the simulation itself reads.</summary>
public static class MarketMotion
{
    const float WALK_CADENCE=.82f;
    /// <summary>Street distance covered by one full walk cycle.</summary>
    public static float stride(Hero hero){return (hero==Hero.ESSA?172f:239f*hero.scale)/WALK_CADENCE;}
    public static float ease(float x){x=Math.Max(0,Math.Min(1,x));return x*x*(3-2*x);}
}
}
