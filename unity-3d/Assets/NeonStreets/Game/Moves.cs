using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Turns the combat clock into poses. It only reads the simulation: a strike lands on
    /// the tick the core says, and the pose is built around that tick.</summary>
    public static class Moves
    {
        static float Ease(float t) { t = Mathf.Clamp01(t); return t * t * (3 - 2 * t); }
        /// <summary>0 before start, 1 at peak, back to 0 at end.</summary>
        static float Pulse(float t, float start, float peak, float end) =>
            t < peak ? Ease((t - start) / (peak - start)) : Ease((end - t) / (end - peak));

        static Pose Guard(float breath) => new Pose
        {
            Drop = .012f + .006f * breath, Lean = 7, Twist = 14,
            ArmL = 52, ElbowL = 92, SpreadL = 14, ArmR = 34, ElbowR = 104, SpreadR = 12,
            LegL = 17, KneeL = 20, LegR = -13, KneeR = 20, Stance = 7
        };
        static Pose Walk(float cycle, float stride, bool guardUp)
        {
            float a = cycle * Mathf.PI * 2, s = Mathf.Sin(a), c = Mathf.Cos(a);
            return new Pose
            {
                Drop = .010f + .012f * Mathf.Abs(s), Lean = 9, Twist = -9 * s,
                LegL = stride * s, KneeL = 12 + 46 * Mathf.Max(0, c), LegR = -stride * s, KneeR = 12 + 46 * Mathf.Max(0, -c), Stance = 3,
                ArmL = (guardUp ? 30 : 6) - 30 * s, ElbowL = guardUp ? 78 : 42, SpreadL = 11,
                ArmR = (guardUp ? 26 : 6) + 30 * s, ElbowR = guardUp ? 82 : 42, SpreadR = 11
            };
        }
        static Pose Lying(float t)
        {
            float k = Ease(t);
            return new Pose
            {
                Pitch = -88 * k, Drop = .39f * k, Lean = -8 * (1 - k), HeadPitch = -14 * (1 - k),
                ArmL = 30 + 90 * k, ElbowL = 24, SpreadL = 46, ArmR = 20 + 70 * k, ElbowR = 30, SpreadR = 52,
                LegL = 26 * (1 - k) + 6, KneeL = 24, LegR = 10, KneeR = 14, Stance = 11
            };
        }

        // ---------------------------------------------------------------- heroes
        public static Pose Hero(Fight h, float alpha, out float snap)
        {
            snap = .55f;
            float t = h.age + alpha;
            var idle = Guard(Mathf.Sin(h.clock * .083f + h.seat));
            switch (h.action)
            {
                case Fight.PUNCH: return Punch(h, t, idle, ref snap);
                case Fight.KICK:
                {
                    snap = .8f;
                    float coil = Pulse(t, 0, 5, 10), hit = Pulse(t, 5, 10, 25), high = h.kickFinish || h.finish == 3 ? 22 : 0;
                    if (h.finish == 2) high = -44;
                    var p = Pose.Lerp(idle, new Pose
                    {
                        Drop = .02f, Lean = -22 - high * .5f, Twist = 34, HeadPitch = 10, Spin = h.kickFinish ? -26 : -12,
                        LegR = 92 + high, KneeR = 4, LegL = -8, KneeL = 14, Stance = 5,
                        ArmL = 58, ElbowL = 78, SpreadL = 30, ArmR = -28, ElbowR = 46, SpreadR = 34
                    }, hit);
                    p.LegR += 42 * coil * (1 - hit); p.KneeR += 82 * coil * (1 - hit);
                    return p;
                }
                case Fight.LEAP:
                {
                    snap = .7f;
                    float tuck = Pulse(t, 0, 8, 34), hit = Pulse(t, 10, 17, 30);
                    var p = Pose.Lerp(idle, new Pose
                    {
                        Lean = 16, LegL = 74, KneeL = 100, LegR = 46, KneeR = 88, ArmL = 60, ElbowL = 60, SpreadL = 38, ArmR = 20, ElbowR = 50, SpreadR = 44
                    }, tuck);
                    return Pose.Lerp(p, new Pose
                    {
                        Lean = -18, Pitch = 12, Twist = 20, LegR = 78, KneeR = 2, LegL = 34, KneeL = 104, ArmL = 70, ElbowL = 40, SpreadL = 34, ArmR = -40, ElbowR = 30, SpreadR = 40
                    }, hit);
                }
                case Fight.DASH:
                    snap = .8f;
                    return Pose.Lerp(idle, new Pose
                    {
                        Drop = .13f, Pitch = 24, Lean = 30, HeadPitch = -26, LegL = 72, KneeL = 78, LegR = -34, KneeR = 26, Stance = 4,
                        ArmL = 26, ElbowL = 108, SpreadL = 10, ArmR = -52, ElbowR = 34, SpreadR = 16
                    }, Pulse(t, 0, 4, 15));
                case Fight.BURST: return Burst(h, t, idle, ref snap);
                case Fight.BLOCK:
                    snap = .7f;
                    return new Pose
                    {
                        Drop = .035f, Lean = 12, HeadPitch = 8, ArmL = 82, ElbowL = 108, SpreadL = -12, ArmR = 76, ElbowR = 112, SpreadR = -12,
                        LegL = 24, KneeL = 34, LegR = -18, KneeR = 26, Stance = 9
                    };
                case Fight.HURT:
                    snap = .8f;
                    return Pose.Lerp(idle, new Pose
                    {
                        Drop = .03f, Pitch = -12, Lean = -24, HeadPitch = -20, Twist = -18, ArmL = 40, ElbowL = 34, SpreadL = 44, ArmR = 22, ElbowR = 40, SpreadR = 48,
                        LegL = 22, KneeL = 16, LegR = -20, KneeR = 34, Stance = 8
                    }, Pulse(t, -2, 3, 17));
                case Fight.DOWN:
                    snap = .8f;
                    return Lying(t / 17);
            }
            if (h.lead.won) return Victory(h.clock);
            if (h.walkingPose()) { snap = .6f; return Walk(h.walk, 30, true); }
            return idle;
        }
        static Pose Punch(Fight h, float t, Pose idle, ref float snap)
        {
            snap = .85f;
            if (h.tossing)
            {
                var wind = new Pose { Lean = -10, Twist = 44, ArmR = -40, ElbowR = 96, SpreadR = 60, ArmL = 60, ElbowL = 40, SpreadL = 20, LegL = 26, KneeL = 16, LegR = -20, KneeR = 24, Stance = 6 };
                var let = new Pose { Lean = 22, Twist = -34, ArmR = 108, ElbowR = 8, SpreadR = 4, ArmL = 0, ElbowL = 50, SpreadL = 24, LegL = 34, KneeL = 30, LegR = -26, KneeR = 12, Stance = 6 };
                return t < 5 ? Pose.Lerp(idle, wind, Ease(t / 4)) : Pose.Lerp(let, idle, Ease((t - 9) / 8));
            }
            float first = h.fastJab ? 5 : 7;
            float jab = Pulse(t, first - 5, first, first + 4), cross = h.quick ? 0 : Pulse(t, 8, 12, h.duration);
            var one = new Pose
            {
                Drop = .02f, Lean = 14, Twist = -30, ArmR = 92, ElbowR = 3, SpreadR = 2, ArmL = 44, ElbowL = 116, SpreadL = 10,
                LegL = 28, KneeL = 28, LegR = -24, KneeR = 14, Stance = 6
            };
            if (h.toolSwing) { one.ArmR = 70; one.Twist = -46; one.SpreadR = 14; one.Lean = 18; }
            Pose two = h.finish switch
            {
                // Launch: an uppercut that rises through the target.
                3 => new Pose { Drop = -.03f, Lean = -12, Twist = 42, ArmL = 158, ElbowL = 26, SpreadL = 2, ArmR = 24, ElbowR = 104, SpreadR = 14, LegL = 10, KneeL = 6, LegR = -16, KneeR = 24, Stance = 5 },
                // Sweep: low and wide.
                2 => new Pose { Drop = .17f, Lean = 34, Twist = 46, ArmL = 58, ElbowL = 12, SpreadL = 26, ArmR = 10, ElbowR = 90, SpreadR = 30, LegL = 74, KneeL = 86, LegR = -30, KneeR = 40, Stance = 10 },
                // Power finish, counter and delayed smash: full body behind the glove.
                1 or 4 or 5 => new Pose { Drop = .05f, Lean = 26, Twist = 52, ArmL = 100, ElbowL = 0, SpreadL = -4, ArmR = -30, ElbowR = 80, SpreadR = 20, LegL = 48, KneeL = 44, LegR = -38, KneeR = 10, Stance = 6 },
                _ => new Pose { Drop = .02f, Lean = 17, Twist = 36, ArmL = 94, ElbowL = 3, SpreadL = 0, ArmR = 38, ElbowR = 116, SpreadR = 10, LegL = 32, KneeL = 30, LegR = -26, KneeR = 12, Stance = 6 }
            };
            return Pose.Lerp(Pose.Lerp(idle, one, jab), two, cross);
        }
        static Pose Burst(Fight h, float t, Pose idle, ref float snap)
        {
            snap = .8f;
            var raise = new Pose { Drop = -.01f, Lean = -16, ArmL = 172, ElbowL = 22, SpreadL = 10, ArmR = 172, ElbowR = 22, SpreadR = 10, LegL = 14, KneeL = 10, LegR = -14, KneeR = 16, Stance = 8 };
            var slam = new Pose { Drop = .20f, Lean = 52, HeadPitch = -22, ArmL = 62, ElbowL = 6, SpreadL = 6, ArmR = 62, ElbowR = 6, SpreadR = 6, LegL = 78, KneeL = 96, LegR = -16, KneeR = 74, Stance = 12 };
            var thrust = new Pose { Drop = .04f, Lean = 18, ArmL = 92, ElbowL = 2, SpreadL = 6, ArmR = 92, ElbowR = 2, SpreadR = 6, LegL = 36, KneeL = 34, LegR = -30, KneeR = 12, Stance = 8 };
            if (h.grab != null) return Pose.Lerp(idle, raise, Ease(t / 8));
            if (h.linked)
            {
                float at = h.duration >= 38 ? 16 : 12;
                return t < at - 4 ? Pose.Lerp(idle, new Pose { Drop = .05f, Lean = -8, ArmL = -30, ElbowL = 96, SpreadL = 20, ArmR = -30, ElbowR = 96, SpreadR = 20, LegL = 20, KneeL = 30, LegR = -16, KneeR = 30, Stance = 8 }, Ease(t / 8))
                    : Pose.Lerp(thrust, idle, Ease((t - at - 10) / 10));
            }
            return t < 9 ? Pose.Lerp(idle, raise, Ease(t / 7)) : Pose.Lerp(slam, idle, Ease((t - 19) / 10));
        }
        static Pose Victory(int clock) => new Pose
        {
            Lean = -6, ArmR = 170, ElbowR = 14, SpreadR = 14, ArmL = -8, ElbowL = 96, SpreadL = 40, Drop = .006f * Mathf.Sin(clock * .12f), Stance = 7, HeadPitch = -8
        };

        // ---------------------------------------------------------------- enemies
        public static Pose Enemy(Fight.Enemy e, float alpha, int clock, out float snap)
        {
            snap = .55f;
            float t = e.age + alpha;
            var idle = Guard(Mathf.Sin(clock * .07f + e.type * 2));
            if (e.type == 2) { idle.ArmL = 62; idle.ElbowL = 84; idle.SpreadL = 6; }
            var wound = new Pose
            {
                Drop = .03f, Lean = -10, Twist = 48, HeadPitch = 4, ArmR = -46, ElbowR = 98, SpreadR = 30, ArmL = 66, ElbowL = 40, SpreadL = 12,
                LegL = 26, KneeL = 14, LegR = -18, KneeR = 34, Stance = 9
            };
            var strike = new Pose
            {
                Drop = .03f, Lean = 24, Twist = -40, ArmR = 94, ElbowR = 2, SpreadR = 0, ArmL = -14, ElbowL = 84, SpreadL = 22,
                LegL = 42, KneeL = 38, LegR = -34, KneeR = 10, Stance = 7
            };
            var low = new Pose { Drop = .14f, Lean = 44, HeadPitch = -34, Twist = 22, ArmL = 60, ElbowL = 100, SpreadL = 10, ArmR = -40, ElbowR = 80, SpreadR = 16, LegL = 70, KneeL = 82, LegR = -30, KneeR = 40, Stance = 8 };
            var charge = new Pose { Drop = .10f, Lean = 50, HeadPitch = -36, Twist = -30, ArmL = 40, ElbowL = 96, SpreadL = 12, ArmR = 70, ElbowR = 60, SpreadR = 0, LegL = 56, KneeL = 50, LegR = -48, KneeR = 24, Stance = 5 };
            var lift = new Pose { Drop = -.01f, Lean = -18, HeadPitch = -10, ArmL = 160, ElbowL = 26, SpreadL = 20, ArmR = 172, ElbowR = 18, SpreadR = 16, LegL = 12, KneeL = 10, LegR = -14, KneeR = 14, Stance = 11 };
            var quake = new Pose { Drop = .20f, Lean = 48, HeadPitch = -20, ArmL = 60, ElbowL = 14, SpreadL = 14, ArmR = 66, ElbowR = 4, SpreadR = 4, LegL = 80, KneeL = 100, LegR = -14, KneeR = 76, Stance = 14 };
            var ready = e.pattern == Fight.RUSH ? low : e.pattern == Fight.SHOCK ? lift : wound;
            var blow = e.pattern == Fight.RUSH ? charge : e.pattern == Fight.SHOCK ? quake : strike;
            switch (e.state)
            {
                case Fight.WINDUP: snap = .6f; return Pose.Lerp(idle, ready, Ease(t / Mathf.Max(6, e.wind * .7f)));
                case Fight.STRIKE: snap = .85f; return t < 8 ? Pose.Lerp(ready, blow, Ease((t - 2) / 5)) : Pose.Lerp(blow, idle, Ease((t - 13) / 9));
                case Fight.RECOIL:
                    snap = .85f;
                    if (e.ice > 0) return Pose.Lerp(idle, new Pose { Lean = -10, HeadPitch = -12, ArmL = 50, ElbowL = 60, SpreadL = 40, ArmR = 40, ElbowR = 60, SpreadR = 40, LegL = 14, KneeL = 14, LegR = -10, KneeR = 16, Stance = 8 }, .8f);
                    if (e.loft > 0 || e.z > 24) return Lying(.62f);
                    return Pose.Lerp(idle, new Pose
                    {
                        Drop = .02f, Pitch = -10, Lean = -30, HeadPitch = -26, Twist = -22, ArmL = 60, ElbowL = 26, SpreadL = 50, ArmR = 40, ElbowR = 30, SpreadR = 56,
                        LegL = 26, KneeL = 14, LegR = -24, KneeR = 30, Stance = 8
                    }, Pulse(t, -3, 2, e.boss ? 11 : 16));
                case Fight.FALL: snap = .85f; return Lying(t / 14);
                case Fight.ENTRY: snap = .8f; return new Pose { Lean = 6, ArmL = 130, ElbowL = 30, SpreadL = 46, ArmR = 130, ElbowR = 30, SpreadR = 46, LegL = 56, KneeL = 84, LegR = 30, KneeR = 76, Stance = 8 };
                case Fight.HELD: snap = .7f; return Lying(1);
                case Fight.THROWN: { snap = .9f; var p = Lying(1); p.Pitch = -88 - t * 26; return p; }
            }
            if (e.moving) return Walk(e.walk, e.type == 0 ? 25 : 28, true);
            return idle;
        }
        public static Pose Wave(int clock) => new Pose
        {
            ArmR = 150, ElbowR = 24 + 18 * Mathf.Sin(clock * .22f), SpreadR = 16 + 12 * Mathf.Sin(clock * .22f), ArmL = 8, ElbowL = 20, SpreadL = 8, Stance = 5
        };
    }
}
