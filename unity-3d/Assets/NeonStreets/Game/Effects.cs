using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Everything that explains the fight: strike warnings on the ground, impacts,
    /// hazards and the boss break-up. Pooled, so a fight allocates nothing.</summary>
    public sealed class Effects
    {
        sealed class Shape
        {
            public readonly Transform T; readonly Material m; readonly GameObject go; Color c;
            public Shape(string name, Transform parent, Mesh mesh, uint rgb)
            {
                m = Kit.OwnClear(rgb); c = Kit.Hex(rgb);
                T = Kit.Part(name, parent, mesh, m, Vector3.zero, Vector3.one, default, false); go = T.gameObject; go.SetActive(false);
            }
            public void Off() { if (go.activeSelf) go.SetActive(false); }
            public void On(Vector3 at, Vector3 size, float alpha, uint? rgb = null)
            {
                if (alpha <= .01f) { Off(); return; }
                if (!go.activeSelf) go.SetActive(true);
                if (rgb.HasValue) c = Kit.Hex(rgb.Value);
                c.a = Mathf.Min(1, alpha); Kit.Tint(m, c);
                T.localPosition = at; T.localScale = size;
            }
        }
        readonly Transform root;
        readonly Shape[] lane = new Shape[5], laneFill = new Shape[5], spark = new Shape[30], ring = new Shape[4], feet = new Shape[4], blast = new Shape[10], arc = new Shape[8], steam = new Shape[7];
        readonly Shape water, pull, fog, bang, boltArc, shock;
        readonly int[] fxSeen = new int[5];

        public Effects(Transform parent)
        {
            root = Kit.Group("Effects", parent);
            for (int i = 0; i < 5; i++) { lane[i] = new Shape("Warning", root, Kit.Cube, 0xff3b30); laneFill[i] = new Shape("Warning fill", root, Kit.Cube, 0xff3b30); }
            for (int i = 0; i < spark.Length; i++) spark[i] = new Shape("Spark", root, Kit.Cube, 0xffe08a);
            for (int i = 0; i < 4; i++) { ring[i] = new Shape("Shockwave", root, Kit.Ring(.82f), 0xffffff); feet[i] = new Shape("Marker", root, Kit.Ring(.78f), 0xffffff); }
            for (int i = 0; i < blast.Length; i++) blast[i] = new Shape("Blast", root, Kit.Sphere, 0xffa23c);
            for (int i = 0; i < arc.Length; i++) arc[i] = new Shape("Arc", root, Kit.Cube, 0x9ff6ff);
            for (int i = 0; i < steam.Length; i++) steam[i] = new Shape("Steam", root, Kit.Sphere, 0xdfe8f6);
            water = new Shape("Water", root, Kit.Disc, 0x3fa8ff); pull = new Shape("Magnet", root, Kit.Ring(.9f), 0xff5f7a);
            fog = new Shape("Foam", root, Kit.Sphere, 0xf0f6ff); bang = new Shape("Burst", root, Kit.Sphere, 0xffc46a);
            boltArc = new Shape("Chain", root, Kit.Cube, 0xffe14a); shock = new Shape("Boss shock", root, Kit.Ring(.9f), 0xff6a3c);
        }

        public void Sync(Fight f, Vector3[] heroAt)
        {
            Warnings(f); Heroes(f, heroAt); Hazards(f); Breakup(f);
        }

        void Warnings(Fight f)
        {
            shock.Off();
            for (int i = 0; i < 5; i++)
            {
                var e = f.foes[i];
                bool wind = e.hp > 0 && e.state == Fight.WINDUP, hit = e.hp > 0 && e.state == Fight.STRIKE && e.age <= 9;
                if (!wind && !hit) { lane[i].Off(); laneFill[i].Off(); continue; }
                float grow = wind ? Mathf.Clamp01(e.age / (float)Mathf.Max(1, e.wind)) : 1, alpha = wind ? .20f + .18f * grow : .60f;
                // Orange means armoured: only a kick, a special or a parry stops it.
                uint rgb = e.pattern == Fight.SHOCK ? 0xff8a2c : e.armored ? 0xffa21cu : 0xff3b30u;
                if (e.pattern == Fight.SHOCK)
                {
                    var size = new Vector3(Fight.SHOCK_RANGE * 2 * Arena.Metre, 1, Fight.SHOCK_DEPTH * 2 * Arena.Depth * Arena.Metre);
                    shock.On(Arena.At(e.x, e.y, 2.2f), size, .85f, rgb);
                    lane[i].Off(); laneFill[i].T.localRotation = Quaternion.identity;
                    laneFill[i].On(Arena.At(e.x, e.y, 1.4f), new Vector3(size.x * .7f * grow, .004f, size.z * .7f * grow), alpha, rgb);
                    continue;
                }
                float from = e.pattern == Fight.RUSH ? e.launch : e.x, to = e.pattern == Fight.RUSH ? e.end + 100 * e.face : e.x + e.reach() * e.face;
                float half = e.pattern == Fight.RUSH ? Fight.RUSH_DEPTH : e.depth(), length = Mathf.Abs(to - from), deep = half * 2 * Arena.Depth * Arena.Metre;
                lane[i].On(Arena.At((from + to) * .5f, e.y, 1), new Vector3(length * Arena.Metre, .004f, deep), alpha * .62f, rgb);
                laneFill[i].On(Arena.At(from + (to - from) * grow * .5f, e.y, 1.7f), new Vector3(length * grow * Arena.Metre, .004f, deep * .92f), alpha, rgb);
            }
        }

        void Heroes(Fight f, Vector3[] heroAt)
        {
            for (int i = 0; i < 4; i++)
            {
                if (i >= f.players) { feet[i].Off(); ring[i].Off(); continue; }
                var h = f.team[i];
                uint rgb = h.hero == Hero.ESSA ? 0xff5847u : h.hero == Hero.ADAM ? 0x70baffu : h.hero == Hero.SHAIKHA ? 0xff85c8u : 0x50e2ffu;
                feet[i].On(new Vector3(heroAt[i].x, .02f, heroAt[i].z), new Vector3(.92f, 1, .74f), h.health > 0 ? .75f : .3f, rgb);
                Ring(ring[i], h, rgb);
            }
            if (f.guestVisible()) Ring(ring[3], f.helper, 0x70baff);
            for (int i = 0; i <= f.players && i < 5; i++)
            {
                var h = i < f.players ? f.team[i] : f.helper;
                for (int k = 0; k < 6; k++)
                {
                    int slot = i * 6 + k;
                    if (h == null || h.fxTicks <= 0) { spark[slot].Off(); continue; }
                    float t = (11 - h.fxTicks + 1) / 11f, a = k * 1.05f + h.hitSound * .7f, far = (h.chargedHit ? 74 : 46) * t, big = (h.chargedHit ? .22f : .16f) * (1 - t * .7f);
                    // The core stores the impact on screen: height is folded into its y.
                    float lift = Mathf.Max(40, h.y - h.fy);
                    spark[slot].T.localRotation = Quaternion.Euler(a * 40, a * 70, a * 57);
                    spark[slot].On(Arena.At(h.fx + Mathf.Cos(a) * far, h.y + 26, lift + Mathf.Sin(a) * far), Vector3.one * big, 1.1f - t, h.chargedHit ? 0xfff2b0u : 0xffc24au);
                }
            }
            // Adam's fourth hit jumps to a second enemy.
            Fight chain = null;
            for (int i = 0; i < f.players; i++) if (f.team[i].arcTicks > 0) chain = f.team[i];
            if (chain == null) boltArc.Off();
            else
            {
                Vector3 a = Arena.At(chain.arcX, chain.arcY + 86, 95), b = Arena.At(chain.arcEndX, chain.arcEndY + 86, 95), d = b - a;
                boltArc.T.localRotation = Quaternion.LookRotation(d.sqrMagnitude > .001f ? d : Vector3.right);
                boltArc.On((a + b) * .5f, new Vector3(.05f, .05f, d.magnitude), chain.arcTicks / 12f);
            }
        }
        static void Ring(Shape s, Fight h, uint rgb)
        {
            int start = h.linked ? 16 : 12, t = h.age - start;
            if (h.action != Fight.BURST || h.grab != null || t < 0 || t > 13) { s.Off(); return; }
            float grow = Mathf.Sqrt(Mathf.Clamp01((t + 1) / 9f)), reach = h.linked ? 390 : h.hero.reach + h.dischargePower * 45, deep = h.linked ? 180 : h.hero.depth;
            s.On(Arena.At(h.x, h.y, 5), new Vector3(reach * 2 * grow * Arena.Metre, 1, deep * 2 * grow * Arena.Depth * Arena.Metre), 1 - t / 14f, rgb);
        }

        void Hazards(Fight f)
        {
            // The market clock stops while the street scrolls, so its effects would hang in the air.
            var s = f.travel ? null : f.street;
            if (s == null) { water.Off(); pull.Off(); fog.Off(); bang.Off(); foreach (var a in arc) a.Off(); foreach (var a in steam) a.Off(); return; }
            float m = Arena.Metre;
            water.On(Arena.At(s.waterX + 121, s.waterY, 1.2f), new Vector3(350 * m, 1, 128 * Arena.Depth * m), s.wet > 0 ? Mathf.Min(.5f, s.wet * .02f) : 0);
            pull.On(Arena.At(s.pullX, s.pullY, 3), Vector3.one * (1.2f + (s.magnet % 14) * .22f), s.magnet > 0 ? .8f : 0);
            fog.On(Arena.At(s.bangX, s.bangY, 40), new Vector3(3, 1.1f, 1.6f), s.fog > 0 ? Mathf.Min(.45f, s.fog * .012f) : 0);
            float b = s.blast / 21f;
            bang.On(Arena.At(s.bangX, s.bangY, 50), Vector3.one * (3.1f - 2.2f * b), b * .6f, s.gun == Bazaar.ICE || s.gun == Bazaar.CELL ? 0x9ff0ffu : s.gun == Bazaar.FOAM ? 0xf0f6ffu : 0xffb04au);
            float wide = s.live > 0 && s.wet > 0 ? 302 : 87, deep = s.live > 0 && s.wet > 0 ? 70 : 49;
            for (int i = 0; i < arc.Length; i++)
            {
                if (s.live <= 0 || (f.clock / 3 + i) % 3 == 0) { arc[i].Off(); continue; }
                float u = Mathf.Sin(f.clock / 3 * 1.7f + i * 2.4f), v = Mathf.Cos(f.clock / 3 * 2.3f + i * 1.9f);
                arc[i].T.localRotation = Quaternion.Euler(u * 70, i * 47, v * 60);
                arc[i].On(Arena.At(s.arcX + u * wide, s.arcY + v * deep, 18 + 20 * Mathf.Abs(v)), new Vector3(.03f, .5f, .03f), .95f, i % 2 == 0 ? 0xfff27au : 0x9ff6ffu);
            }
            // The manhole breathes before it erupts, then blows for half a second.
            bool warn = s.hasVent && s.vent > 0 && s.vent <= Bazaar.WARNING[s.level], blow = s.hasVent && s.vent <= 0;
            for (int i = 0; i < steam.Length; i++)
            {
                if (!warn && !blow) { steam[i].Off(); continue; }
                float t = Mathf.Repeat(f.clock * (blow ? .06f : .022f) + i / (float)steam.Length, 1);
                steam[i].On(Arena.At(s.wellX + Mathf.Sin(i * 2.2f) * 18, s.wellY, t * (blow ? 250 : 70)), Vector3.one * ((blow ? .30f : .13f) + t * .35f), (1 - t) * (blow ? .8f : .45f), blow ? 0xffffffu : 0xffb48au);
            }
        }

        void Breakup(Fight f)
        {
            var b = f.breakup;
            for (int i = 0; i < blast.Length; i++)
            {
                int t = b.age - Core.Breakup.TIME[i];
                if (b.age == 0 || t < 0 || t > 22) { blast[i].Off(); continue; }
                float k = t / 22f, size = i == blast.Length - 1 ? 3.4f : 1.05f + .1f * i, lane = b.shell.y;
                blast[i].On(Arena.At(b.cx(i), lane, Mathf.Max(20, lane - b.cy(i))), Vector3.one * size * (.35f + .65f * Mathf.Sqrt(k)), (1 - k) * .85f, i % 3 == 0 ? 0xffe9a0u : i % 3 == 1 ? 0xff8a2cu : 0x7af0ffu);
            }
        }
    }
}
