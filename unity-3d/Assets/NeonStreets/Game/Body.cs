using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Joint angles in degrees. A positive swing brings a limb forward.</summary>
    public struct Pose
    {
        public float Drop, Pitch, Twist, Roll, Lean, HeadPitch;
        public float ArmL, ElbowL, SpreadL, ArmR, ElbowR, SpreadR;
        public float LegL, KneeL, LegR, KneeR, Stance;
        public float Spin;

        public static Pose Lerp(in Pose a, in Pose b, float t)
        {
            Pose p;
            p.Drop = Mathf.Lerp(a.Drop, b.Drop, t); p.Pitch = Mathf.Lerp(a.Pitch, b.Pitch, t);
            p.Twist = Mathf.Lerp(a.Twist, b.Twist, t); p.Roll = Mathf.Lerp(a.Roll, b.Roll, t);
            p.Lean = Mathf.Lerp(a.Lean, b.Lean, t); p.HeadPitch = Mathf.Lerp(a.HeadPitch, b.HeadPitch, t);
            p.ArmL = Mathf.Lerp(a.ArmL, b.ArmL, t); p.ElbowL = Mathf.Lerp(a.ElbowL, b.ElbowL, t); p.SpreadL = Mathf.Lerp(a.SpreadL, b.SpreadL, t);
            p.ArmR = Mathf.Lerp(a.ArmR, b.ArmR, t); p.ElbowR = Mathf.Lerp(a.ElbowR, b.ElbowR, t); p.SpreadR = Mathf.Lerp(a.SpreadR, b.SpreadR, t);
            p.LegL = Mathf.Lerp(a.LegL, b.LegL, t); p.KneeL = Mathf.Lerp(a.KneeL, b.KneeL, t);
            p.LegR = Mathf.Lerp(a.LegR, b.LegR, t); p.KneeR = Mathf.Lerp(a.KneeR, b.KneeR, t);
            p.Stance = Mathf.Lerp(a.Stance, b.Stance, t); p.Spin = Mathf.Lerp(a.Spin, b.Spin, t);
            return p;
        }
    }

    public enum Cast { Essa, Adam, Shaikha, Sulaiman, Grunt, Courier, Enforcer, Vendor }

    /// <summary>A jointed placeholder figure. The final models replace the parts hanging on the
    /// joints; the poses and timing already follow the combat clock.</summary>
    public sealed class Body
    {
        public readonly Transform Root;
        public readonly Cast Cast;
        public readonly float Height;
        public Transform Hand => handR;
        readonly Transform hips, torso, head, armL, armR, foreL, foreR, legL, legR, shinL, shinR, handR;
        readonly float hipHeight, thigh, shin;
        readonly Material ice;
        readonly GameObject frost;
        Pose now;
        float yaw = 105;
        bool started;

        public Body(Cast cast, Transform parent)
        {
            Cast = cast;
            var look = Look.Of(cast);
            Height = look.Height;
            float h = look.Height;
            Root = Kit.Group(cast.ToString(), parent);
            thigh = h * look.Legs * .5f; shin = h * look.Legs * .5f; hipHeight = thigh + shin;
            float chest = h * look.Chest, wide = h * look.Wide, limb = h * look.Limb, skull = h * look.Head;
            var main = Kit.Solid(look.Main); var trim = Kit.Solid(look.Trim); var dark = Kit.Solid(look.Dark);
            var skin = Kit.Solid(look.Skin); var core = Kit.Glow(look.Core);

            hips = Kit.Group("Hips", Root);
            Kit.Part("Pelvis", hips, Kit.Capsule(wide * .40f, wide * .12f), dark, new Vector3(0, 0, 0), new Vector3(1, .8f, .82f));
            torso = Kit.Group("Torso", hips); torso.localPosition = new Vector3(0, wide * .12f, 0);
            Kit.Part("Chest", torso, Kit.Capsule(wide * .5f, Mathf.Max(0, chest - wide)), main, new Vector3(0, chest * .52f, 0), new Vector3(1, 1, .72f));
            Kit.Ball("Core", torso, core, new Vector3(0, chest * .66f, wide * .33f), new Vector3(.24f, .24f, .12f) * wide);
            Kit.Part("Belt", torso, Kit.Tube(), trim, new Vector3(0, chest * .08f, 0), new Vector3(wide * .92f, wide * .13f, wide * .7f));

            head = Kit.Group("Head", torso); head.localPosition = new Vector3(0, chest + skull * .06f, 0);
            Kit.Ball("Skull", head, skin, new Vector3(0, skull * .5f, 0), new Vector3(.86f, 1, .9f) * skull);

            armL = Arm("ArmL", -1, out foreL, out _); armR = Arm("ArmR", 1, out foreR, out handR);
            legL = Leg("LegL", -1, out shinL); legR = Leg("LegR", 1, out shinR);
            Dress(look, chest, wide, skull);

            ice = Kit.OwnClear(0x9fe8ff); Kit.Tint(ice, Kit.Hex(0x9fe8ff, .42f));
            frost = Kit.Part("Frost", hips, Kit.Capsule(h * .24f, h * .52f), ice, new Vector3(0, h * .06f, 0), Vector3.one, default, false).gameObject;
            frost.SetActive(false);

            Transform Arm(string name, int side, out Transform fore, out Transform hand)
            {
                float upper = h * .165f, lower = h * .15f;
                var a = Kit.Group(name, torso); a.localPosition = new Vector3(side * (wide * .5f + limb * .7f), chest * .86f, 0);
                Kit.Part("Upper", a, Kit.Capsule(limb, upper - limb), main, new Vector3(0, -upper * .5f, 0), Vector3.one);
                Kit.Ball("Shoulder", a, trim, Vector3.zero, Vector3.one * limb * 3.1f);
                fore = Kit.Group("Fore", a); fore.localPosition = new Vector3(0, -upper, 0);
                Kit.Part("Lower", fore, Kit.Capsule(limb * .95f, lower - limb), dark, new Vector3(0, -lower * .5f, 0), Vector3.one);
                hand = Kit.Group("Hand", fore); hand.localPosition = new Vector3(0, -lower - limb * .5f, 0);
                Kit.Ball("Fist", hand, trim, Vector3.zero, Vector3.one * limb * look.Fist);
                return a;
            }
            Transform Leg(string name, int side, out Transform lower)
            {
                float thick = limb * 1.22f;
                var l = Kit.Group(name, hips); l.localPosition = new Vector3(side * wide * .24f, 0, 0);
                Kit.Part("Thigh", l, Kit.Capsule(thick, Mathf.Max(0, thigh - thick)), main, new Vector3(0, -thigh * .5f, 0), Vector3.one);
                lower = Kit.Group("Shin", l); lower.localPosition = new Vector3(0, -thigh, 0);
                Kit.Part("Calf", lower, Kit.Capsule(thick * .92f, Mathf.Max(0, shin - thick)), dark, new Vector3(0, -shin * .5f, 0), Vector3.one);
                Kit.Ball("Knee", lower, trim, new Vector3(0, 0, thick * .45f), Vector3.one * thick * 1.7f);
                Kit.Box("Boot", lower, trim, new Vector3(0, -shin + thick * .5f, thick * .75f), new Vector3(thick * 2.1f, thick, thick * 3.7f));
                return l;
            }
        }

        void Dress(Look look, float chest, float wide, float skull)
        {
            var dark = Kit.Solid(look.Dark); var trim = Kit.Solid(look.Trim); var main = Kit.Solid(look.Main);
            Vector3 At(float x, float y, float z) => new Vector3(x, y, z) * skull;
            switch (Cast)
            {
                case Cast.Essa:
                    Kit.Ball("Hair", head, Kit.Solid(0x1c1512), At(0, .70f, -.05f), At(.88f, .66f, .92f));
                    Kit.Ball("Beard", head, Kit.Solid(0x1c1512), At(0, .24f, .10f), At(.74f, .46f, .74f));
                    Kit.Box("Glasses", head, Kit.Solid(0x101014), At(0, .56f, .40f), At(.74f, .17f, .10f));
                    Kit.Box("Lens", head, Kit.Glow(0xbfefff, .5f), At(0, .56f, .46f), At(.58f, .09f, .02f));
                    break;
                case Cast.Adam:
                    foreach (var p in new[] { At(0, .84f, 0), At(-.28f, .76f, 0), At(.28f, .76f, 0), At(0, .78f, .26f), At(0, .72f, -.28f), At(-.24f, .70f, -.22f), At(.24f, .70f, -.22f) })
                        Kit.Ball("Curl", head, Kit.Solid(0x15100e), p, Vector3.one * skull * .52f);
                    Eyes(0x201812, .10f);
                    break;
                case Cast.Grunt:
                    Kit.Ball("Hood", head, main, At(0, .60f, -.06f), At(1.08f, 1.02f, 1.02f));
                    Kit.Ball("Scarf", head, Kit.Solid(0x7a4fd0), At(0, .16f, .05f), At(1.0f, .46f, 1.0f));
                    Eyes(0xffd84a, .16f, true);
                    Kit.Box("Pack", torso, main, new Vector3(0, chest * .72f, -wide * .62f), new Vector3(wide * 1.0f, chest * .98f, wide * .52f));
                    Kit.Part("Gear", torso, Kit.Ring(.62f), Kit.Glow(0xffb52e, .9f), new Vector3(0, chest * .74f, -wide * .89f), Vector3.one * wide * .55f, new Vector3(-90, 0, 0));
                    break;
                case Cast.Courier:
                    Kit.Ball("Dome", head, trim, At(0, .56f, 0), At(1.32f, 1.22f, 1.28f));
                    Kit.Box("Visor", head, Kit.Solid(0x0b0e16), At(0, .55f, .55f), At(.92f, .50f, .26f));
                    Eyes(0xffb52e, .22f, true, .70f);
                    Kit.Ball("Lantern", torso, Kit.Glow(0xffc24a, 1.1f), new Vector3(0, chest * .40f, wide * .12f), new Vector3(wide * 1.05f, chest * .88f, wide * .80f));
                    break;
                case Cast.Enforcer:
                    Kit.Ball("Helmet", head, main, At(0, .54f, 0), At(1.10f, 1.16f, 1.08f));
                    Kit.Box("Visor", head, Kit.Glow(0x5fe9ff, 1.2f), At(0, .58f, .48f), At(.66f, .16f, .18f));
                    for (int s = -1; s < 2; s += 2)
                        Kit.Part("Horn", head, Kit.Tube(.35f), trim, At(s * .30f, 1.30f, -.05f), At(.12f, .62f, .12f), new Vector3(0, 0, -s * 14));
                    var shield = Kit.Group("Shield", foreL); shield.localPosition = new Vector3(-wide * .10f, -wide * .28f, wide * .12f);
                    Kit.Box("Plate", shield, main, Vector3.zero, new Vector3(wide * .16f, chest * 1.5f, wide * .95f));
                    for (int i = 0; i < 3; i++)
                        Kit.Box("Stripe", shield, Kit.Glow(0xfff0c8, .6f), new Vector3(-wide * .09f, 0, (i - 1) * wide * .28f), new Vector3(wide * .03f, chest * 1.2f, wide * .11f));
                    Kit.Part("Baton", handR, Kit.Tube(), Kit.Glow(0xffe2a0, .9f), new Vector3(0, -wide * .05f, wide * .45f), new Vector3(wide * .13f, wide * .95f, wide * .13f), new Vector3(90, 0, 0));
                    break;
                case Cast.Vendor:
                    Kit.Ball("Cap", head, trim, At(0, .82f, 0), At(.96f, .42f, 1.0f));
                    Eyes(0x201812, .10f);
                    break;
                default:
                    Kit.Ball("Hair", head, dark, At(0, .72f, -.08f), At(.96f, .72f, .98f));
                    Eyes(look.Core, .12f, true);
                    break;
            }
            void Eyes(uint rgb, float size, bool lit = false, float forward = .41f)
            {
                for (int s = -1; s < 2; s += 2)
                    Kit.Ball("Eye", head, lit ? Kit.Glow(rgb, 1.6f) : Kit.Solid(rgb), At(s * .19f, .52f, forward), Vector3.one * skull * size);
            }
        }

        /// <summary>Moves towards a pose. Snap below 1 smooths across combat ticks.</summary>
        public void Set(in Pose target, int face, float snap, bool turnNow = false)
        {
            if (!started) { now = target; started = true; }
            now = Pose.Lerp(now, target, snap);
            // Both directions keep the chest a little open to the camera.
            float want = face >= 0 ? 108 : 252;
            yaw = Mathf.LerpAngle(yaw, want, turnNow ? 1 : .34f);
            hips.localPosition = new Vector3(0, hipHeight - now.Drop * Height, 0);
            hips.localRotation = Quaternion.Euler(now.Pitch, now.Twist * .35f, now.Roll);
            torso.localRotation = Quaternion.Euler(now.Lean, now.Twist, 0);
            head.localRotation = Quaternion.Euler(now.HeadPitch - now.Lean * .5f, -now.Twist * .8f, 0);
            armL.localRotation = Quaternion.Euler(-now.ArmL, 0, -now.SpreadL); foreL.localRotation = Quaternion.Euler(-now.ElbowL, 0, 0);
            armR.localRotation = Quaternion.Euler(-now.ArmR, 0, now.SpreadR); foreR.localRotation = Quaternion.Euler(-now.ElbowR, 0, 0);
            legL.localRotation = Quaternion.Euler(-now.LegL, 0, -now.Stance); shinL.localRotation = Quaternion.Euler(now.KneeL, 0, 0);
            legR.localRotation = Quaternion.Euler(-now.LegR, 0, now.Stance); shinR.localRotation = Quaternion.Euler(now.KneeR, 0, 0);
            Root.localRotation = Quaternion.Euler(0, yaw + now.Spin, 0);
        }
        public void Freeze(bool on) { if (frost.activeSelf != on) frost.SetActive(on); }
        public void Show(bool on) { if (Root.gameObject.activeSelf != on) { Root.gameObject.SetActive(on); if (on) started = false; } }

        readonly struct Look
        {
            public readonly float Height, Legs, Chest, Wide, Limb, Head, Fist;
            public readonly uint Main, Trim, Dark, Skin, Core;
            Look(float height, float legs, float chest, float wide, float limb, float skull, float fist,
                uint main, uint trim, uint dark, uint skin, uint core)
            {
                Height = height; Legs = legs; Chest = chest; Wide = wide; Limb = limb; Head = skull; Fist = fist;
                Main = main; Trim = trim; Dark = dark; Skin = skin; Core = core;
            }
            public static Look Of(Cast c)
            {
                float unit = Arena.Metre;
                switch (c)
                {
                    case Cast.Essa: return new Look(1.77f, .47f, .33f, .215f, .036f, .150f, 3.0f, 0xeef0f4, 0xd8262f, 0x8e96a6, 0xc98f68, 0x43f0ff);
                    case Cast.Adam: return new Look(1.08f, .40f, .32f, .235f, .042f, .235f, 3.1f, 0x1f55e6, 0xf2b02e, 0x16307e, 0xf0b98e, 0x9ff6ff);
                    case Cast.Shaikha: return new Look(1.08f, .40f, .32f, .215f, .038f, .235f, 2.9f, 0xff85c8, 0xffffff, 0x8a3f78, 0xf0b98e, 0x9ff6ff);
                    case Cast.Sulaiman: return new Look(1.24f, .42f, .32f, .220f, .038f, .215f, 2.9f, 0x23bfe0, 0xffffff, 0x16506e, 0xf0b98e, 0xfff08a);
                    case Cast.Grunt: return new Look(District.HEIGHTS[0] * unit, .38f, .34f, .270f, .046f, .185f, 3.7f, 0x1f6f6d, 0xe8642c, 0x3a3f52, 0x12181f, 0xffd84a);
                    case Cast.Courier: return new Look(District.HEIGHTS[1] * unit, .36f, .33f, .235f, .040f, .235f, 3.8f, 0x2c5360, 0x2f8f94, 0x4a4f60, 0x12181f, 0xffc24a);
                    case Cast.Enforcer: return new Look(District.HEIGHTS[2] * unit, .45f, .34f, .250f, .042f, .150f, 3.3f, 0xea6a1c, 0xffa23c, 0x4a4650, 0x18181f, 0x5fe9ff);
                    default: return new Look(1.62f, .45f, .33f, .215f, .036f, .160f, 2.8f, 0x4f7f4a, 0xe9d9a8, 0x4a3a30, 0xc98f68, 0xffd27a);
                }
            }
        }
    }
}
