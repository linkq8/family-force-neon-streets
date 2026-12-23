using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Grey-box market. Fixed scenery uses Neon's panorama coordinates, so the pavilion,
    /// alley and posts stand where the encounters expect them.</summary>
    public sealed class Street
    {
        readonly Transform root;
        readonly Prop[] props = new Prop[32];
        readonly Transform coin, crate, table, prize, power, vendor;
        readonly Body vendorBody;

        public Street(Transform parent)
        {
            root = Kit.Group("Market", parent);
            var scenery = Kit.Group("Scenery", root);
            Ground(scenery); Buildings(scenery); Lanterns(scenery); Kit.Bake(scenery);
            for (int i = 0; i < props.Length; i++) props[i] = new Prop(Kit.Group("Prop " + i, root));

            coin = Kit.Group("Gold", root);
            Kit.Part("Disc", coin, Kit.Tube(), Kit.Glow(0xffc93a, .9f), Vector3.zero, new Vector3(.34f, .06f, .34f), new Vector3(90, 0, 0));
            crate = Kit.Group("Crate", root);
            Kit.Box("Wood", crate, Kit.Solid(0x9a6b3c), new Vector3(0, .27f, 0), new Vector3(.58f, .54f, .50f));
            Kit.Box("Band", crate, Kit.Glow(0x48e0c8, .7f), new Vector3(0, .27f, 0), new Vector3(.60f, .09f, .52f));
            table = Kit.Group("Table", root);
            Kit.Box("Top", table, Kit.Solid(0x8a4a2c), new Vector3(0, .58f, 0), new Vector3(1.05f, .07f, .55f));
            for (int i = 0; i < 4; i++) Kit.Box("Leg", table, Kit.Solid(0x5a321f), new Vector3(i % 2 == 0 ? -.45f : .45f, .28f, i < 2 ? -.2f : .2f), new Vector3(.07f, .56f, .07f));
            prize = Pickup("Recovery", 0x58f08a); power = Pickup("Power", 0x64b8ff);
            vendor = Kit.Group("Vendor", root); vendorBody = new Body(Cast.Vendor, vendor);
        }
        Transform Pickup(string name, uint rgb)
        {
            var t = Kit.Group(name, root);
            Kit.Box("Across", t, Kit.Glow(rgb, 1.2f), Vector3.zero, new Vector3(.34f, .11f, .11f));
            Kit.Box("Up", t, Kit.Glow(rgb, 1.2f), Vector3.zero, new Vector3(.11f, .34f, .11f));
            return t;
        }

        // ---------------------------------------------------------------- scenery
        static void Ground(Transform parent)
        {
            var g = Kit.Group("Ground", parent);
            Vector3 mid = Arena.Fixed(1060, 560);
            Kit.Box("Road", g, Kit.Solid(0x2a3558), mid + new Vector3(0, -.1f, -2.6f), new Vector3(27, .2f, 8.6f));
            var joint = Kit.Solid(0x1f2846);
            foreach (int lane in new[] { 450, 489, 526, 562, 603, 645, 690, 740, 800 })
                Kit.Box("Course", g, joint, Arena.Fixed(1060, lane, .4f), new Vector3(27, .008f, .022f));
            for (int x = -500; x < 2640; x += 112)
                Kit.Box("Joint", g, joint, Arena.Fixed(x, 625, .4f), new Vector3(.02f, .008f, 4.4f), new Vector3(0, Mathf.Clamp((x - 940) / 60f, -16, 16), 0));
            Kit.Box("Kerb", g, Kit.Solid(0x55628c), Arena.Fixed(1060, 428, 7), new Vector3(27, .12f, .12f));
            Kit.Box("Walk", g, Kit.Solid(0x39456c), Arena.Fixed(1060, 330, 6), new Vector3(27, .10f, 2.2f));
        }
        static void Buildings(Transform parent)
        {
            var b = Kit.Group("Shops", parent);
            //         x     width  height wall      awning    light
            Shop(b, -330, 2.7f, 3.0f, 0x3a2f4c, 0xb8423c, 0xffb25a);
            Shop(b, 70, 2.6f, 3.3f, 0x2f3a58, 0x2f8f94, 0xffd27a);
            Shop(b, 430, 2.5f, 3.0f, 0x43304a, 0xd8862f, 0xffa34a);
            Shop(b, 760, 1.9f, 3.5f, 0x2f3f5c, 0x9a3f78, 0xff8fb0);
            // The central alley stays open at 940.
            Pavilion(b);
            Shop(b, 1640, 2.6f, 3.1f, 0x3a3050, 0x3f8a5a, 0xffd27a);
            Shop(b, 2010, 2.6f, 3.4f, 0x2f3a58, 0xb8423c, 0xffa34a);
            Shop(b, 2380, 2.7f, 3.0f, 0x43304a, 0x2f8f94, 0xffb25a);
            var far = Kit.Group("Skyline", parent);
            for (int i = 0; i < 15; i++)
            {
                float x = -6.5f + i * 2.15f, tall = 3.6f + 2.5f * Mathf.Abs(Mathf.Sin(i * 2.31f)), z = 6.4f + (i % 3) * 1.1f;
                Kit.Box("Tower", far, Kit.Solid(i % 2 == 0 ? 0x141c3cu : 0x182246u), new Vector3(x, tall * .5f, z), new Vector3(1.9f, tall, 1.2f));
                for (int k = 0; k < 4; k++)
                    if ((i * 7 + k * 5) % 4 != 0)
                        Kit.Box("Window", far, Kit.Glow((i + k) % 3 == 0 ? 0x5fb8ffu : 0xffc46au, .7f), new Vector3(x - .5f + (k % 2) * .9f, tall - .7f - (k / 2) * .8f, z - .62f), new Vector3(.22f, .30f, .03f));
            }
        }
        static void Shop(Transform parent, float at, float width, float tall, uint wall, uint awning, uint light)
        {
            var s = Kit.Group("Shop", parent); s.localPosition = Arena.Fixed(at, 340);
            Kit.Box("Wall", s, Kit.Solid(wall), new Vector3(0, tall * .5f, 1.0f), new Vector3(width, tall, .2f));
            Kit.Box("Inside", s, Kit.Glow(light, .32f), new Vector3(0, 1.45f, .88f), new Vector3(width * .86f, 1.0f, .04f));
            Kit.Box("Counter", s, Kit.Solid(0x6a4228), new Vector3(0, .48f, .35f), new Vector3(width * .88f, .85f, .55f));
            for (int i = 0; i < 5; i++)
                Kit.Ball("Goods", s, Kit.Solid(i % 2 == 0 ? 0xd8542fu : 0xe0b23au), new Vector3((i - 2) * width * .17f, .98f, .28f), new Vector3(.30f, .20f, .28f));
            for (int side = -1; side < 2; side += 2)
                Kit.Box("Post", s, Kit.Solid(0x4a2c1c), new Vector3(side * width * .47f, 1.15f, -.05f), new Vector3(.09f, 2.3f, .09f));
            for (int i = 0; i < 6; i++)
                Kit.Box("Awning", s, Kit.Solid(i % 2 == 0 ? awning : 0xd9cdb4u), new Vector3((i - 2.5f) * width / 6, 2.28f, .22f), new Vector3(width / 6, .06f, 1.15f), new Vector3(-20, 0, 0));
            Kit.Box("Sign", s, Kit.Glow(light, 1.1f), new Vector3(0, tall - .32f, .86f), new Vector3(width * .5f, .26f, .08f));
        }
        static void Pavilion(Transform parent)
        {
            var s = Kit.Group("Pavilion", parent); s.localPosition = Arena.Fixed(Bazaar.PAVILION, 340);
            Kit.Box("Wall", s, Kit.Solid(0x5a2c2c), new Vector3(0, 1.7f, 1.05f), new Vector3(3.9f, 3.4f, .2f));
            for (int i = -1; i < 2; i += 2)
            {
                Kit.Box("Column", s, Kit.Solid(0xb03a2e), new Vector3(i * 1.05f, 1.3f, -.25f), new Vector3(.16f, 2.6f, .16f));
                Kit.Box("Side counter", s, Kit.Solid(0x6a4228), new Vector3(i * 1.55f, .5f, .3f), new Vector3(.85f, .9f, .55f));
                Kit.Box("Side light", s, Kit.Glow(0xffb25a, .4f), new Vector3(i * 1.55f, 1.5f, .92f), new Vector3(.75f, .9f, .04f));
            }
            Kit.Box("Roof", s, Kit.Solid(0x2f6f62), new Vector3(0, 2.75f, .2f), new Vector3(4.3f, .16f, 1.7f), new Vector3(-10, 0, 0));
            Kit.Box("Upper roof", s, Kit.Solid(0x3c8a78), new Vector3(0, 3.35f, .5f), new Vector3(2.9f, .16f, 1.2f), new Vector3(-10, 0, 0));
            Kit.Box("Name", s, Kit.Glow(0xff5a4a, 1.3f), new Vector3(0, 3.02f, -.22f), new Vector3(1.5f, .24f, .08f));
        }
        static void Lanterns(Transform parent)
        {
            var l = Kit.Group("Lanterns", parent);
            for (int i = 0; i < 22; i++)
            {
                float x = -4.5f + i * 1.12f, sag = Mathf.Sin((i % 5) / 4f * Mathf.PI) * .28f;
                Kit.Ball("Lantern", l, Kit.Glow(i % 3 == 0 ? 0xffb03au : 0xff4a34u, 1.5f), new Vector3(x, 2.62f - sag, 1.22f), new Vector3(.20f, .25f, .20f));
            }
        }

        // ---------------------------------------------------------------- live objects
        public void Sync(Fight f, float alpha)
        {
            var s = f.street;
            for (int i = 0; i < props.Length; i++) props[i].Sync(f, s?.things[i]);
            Place(coin, f.coin, f.coinX, f.coinY, 52 + 8 * Mathf.Sin(f.clock * .1f), f.clock * 4);
            bool box = f.showCrate() && f.crateHits < 2;
            Place(crate, box, f.crateX, f.crateY, 0, 0);
            Place(prize, f.prize > 0 && !f.travel && (f.prize > 90 || f.prize / 6 % 2 == 0), f.crateX, f.crateY, 56 + 7 * Mathf.Sin(f.clock * .1f), f.clock * 3);
            Place(table, f.tableLife > 0 && !f.bossWave() && !f.practice, f.tableX, f.tableY, 0, f.tableLife == 1 ? 9 : 0);
            Place(power, f.tableDrop, f.tableX, f.tableY, 56, f.clock * 3);
            bool trapped = s != null && s.wave == 1;
            Place(vendor, trapped, Bazaar.PAVILION - Arena.Scroll, 372, 0, 0);
            if (trapped) vendorBody.Set(Moves.Wave(f.clock), 1, .4f);
        }
        static void Place(Transform t, bool on, float x, float lane, float height, float turn)
        {
            if (t.gameObject.activeSelf != on) t.gameObject.SetActive(on);
            if (!on) return;
            t.localPosition = Arena.At(x, lane, height); t.localRotation = Quaternion.Euler(0, turn, 0);
        }

        /// <summary>One slot of the market's pool. Shapes are built once per kind and reused.</summary>
        sealed class Prop
        {
            readonly Transform slot;
            readonly Transform[] shapes = new Transform[29];
            Transform bolt;
            int shown = -1;
            public Prop(Transform t) { slot = t; }

            void Show(int id)
            {
                if (shown == id) return;
                if (shown >= 0) Shape(shown).gameObject.SetActive(false);
                shown = id;
                if (id >= 0) Shape(id).gameObject.SetActive(true);
            }
            Transform Shape(int id)
            {
                if (id == 100) return bolt != null ? bolt : bolt = Kit.Ball("Bolt", slot, Kit.Glow(0x7af0ff, 2), Vector3.zero, new Vector3(.42f, .14f, .14f));
                return shapes[id] != null ? shapes[id] : shapes[id] = Tools.Build(id, slot);
            }
            public void Sync(Fight f, Bazaar.Part p)
            {
                if (p == null || p.max == 0 || p.owner >= 0) { Show(-1); return; }
                bool broken = p.hp <= 0;
                if (broken && (p.timer <= 0 || p.portable() || p.id == Bazaar.DOOR)) { Show(-1); return; }
                bool shot = p.id == Bazaar.GUN && p.uses == 0;
                Show(shot ? 100 : p.id);
                var t = Shape(shown);
                float shake = p.flinch > 0 ? Mathf.Sin(p.flinch * 2.4f) * 3 : 0, lane = p.y, up = p.z;
                // A hanging sign is stored at its height on screen, above the kerb line.
                if (p.id == Bazaar.SIGN) { lane = 426; up = 433 - p.y; }
                t.localPosition = Arena.At(p.x + shake, lane, up);
                float turn = p.portable() && p.airborne ? p.age * 31 : p.vx != 0 ? p.age * 14 * Mathf.Sign(-p.vx) : 0;
                bool wall = p.id == Bazaar.DOOR || p.id == Bazaar.GLASS || p.id == Bazaar.SIGN;
                float lean = p.max > 1 && p.hp == 1 && !broken && !wall ? 7 : 0;
                float yaw = p.id == Bazaar.BAR && f.street != null ? -Mathf.Atan(f.street.barSlope(p) * Arena.Depth) * Mathf.Rad2Deg : 0;
                t.localRotation = p.portable() ? Quaternion.Euler(0, turn, 0) : Quaternion.Euler(0, yaw, lean + (p.vx != 0 && p.id == Bazaar.DRUM ? turn : 0));
                t.localScale = broken ? new Vector3(1.15f, .16f + .02f * p.timer, 1.15f) : Vector3.one;
                if (p.id == Bazaar.GRATE) t.localScale = Vector3.one;
            }
        }
    }

    /// <summary>Placeholder shapes for every market prop and hand tool.</summary>
    public static class Tools
    {
        public static Transform Build(int id, Transform parent)
        {
            string name = id < Bazaar.NAMES.Length ? Bazaar.NAMES[id] : "PROP";
            var t = Kit.Group(name, parent);
            Material steel = Kit.Solid(0x9fb0c8), dark = Kit.Solid(0x333a4e), wood = Kit.Solid(0x9a6b3c), red = Kit.Solid(0xd23c34);
            void Rod(string n, Material m, Vector3 at, float length, float thick, Vector3 euler) =>
                Kit.Part(n, t, Kit.Tube(), m, at, new Vector3(thick, length, thick), euler);
            var flat = new Vector3(0, 0, 90);
            switch (id)
            {
                case Bazaar.PIPE: Rod("Pipe", steel, new Vector3(0, .06f, 0), .95f, .08f, flat); break;
                case Bazaar.BAT: Rod("Bat", wood, new Vector3(0, .06f, 0), .85f, .11f, flat); break;
                case Bazaar.WRENCH: Rod("Handle", steel, new Vector3(0, .06f, 0), .6f, .08f, flat); Kit.Box("Jaw", t, steel, new Vector3(.34f, .06f, 0), new Vector3(.18f, .10f, .24f)); break;
                case Bazaar.ARM: Rod("Arm", Kit.Solid(0xe8642c), new Vector3(0, .10f, 0), .55f, .17f, flat); Kit.Ball("Fist", t, Kit.Glow(0xffb52e, .8f), new Vector3(.34f, .11f, 0), Vector3.one * .25f); break;
                case Bazaar.CELL: Rod("Cell", Kit.Glow(0x6ff0ff, 1.1f), new Vector3(0, .15f, 0), .30f, .2f, default); break;
                case Bazaar.CONE: Kit.Part("Cone", t, Kit.Tube(.15f), Kit.Solid(0xff7a2c), new Vector3(0, .22f, 0), new Vector3(.32f, .44f, .32f)); break;
                case Bazaar.FOAM: Rod("Bottle", red, new Vector3(0, .2f, 0), .40f, .17f, default); Kit.Box("Nozzle", t, dark, new Vector3(.05f, .43f, 0), new Vector3(.16f, .06f, .05f)); break;
                case Bazaar.SHIELD: Kit.Box("Shield", t, Kit.Solid(0xea6a1c), new Vector3(0, .06f, 0), new Vector3(.75f, .07f, .5f)); Kit.Box("Stripe", t, Kit.Glow(0xfff0c8, .6f), new Vector3(0, .10f, 0), new Vector3(.6f, .02f, .1f)); break;
                case Bazaar.ICE: Kit.Ball("Frost", t, Kit.Glow(0xa8ecff, .9f), new Vector3(0, .14f, 0), Vector3.one * .28f); break;
                case Bazaar.MAGNET: Rod("Bar", red, new Vector3(0, .24f, 0), .3f, .11f, flat); Rod("Leg", steel, new Vector3(-.13f, .12f, 0), .24f, .1f, default); Rod("Leg", steel, new Vector3(.13f, .12f, 0), .24f, .1f, default); break;
                case Bazaar.BOARD: Kit.Box("Plank", t, wood, new Vector3(0, .05f, 0), new Vector3(1.0f, .06f, .2f)); break;
                case Bazaar.GUN: Rod("Barrel", dark, new Vector3(.12f, .13f, 0), .7f, .15f, flat); Kit.Box("Stock", t, Kit.Solid(0x2f8f94), new Vector3(-.2f, .13f, 0), new Vector3(.3f, .2f, .18f)); Kit.Ball("Muzzle", t, Kit.Glow(0x7af0ff, 1.4f), new Vector3(.48f, .13f, 0), Vector3.one * .13f); break;
                case Bazaar.HYDRANT: Rod("Body", red, new Vector3(0, .30f, 0), .60f, .27f, default); Kit.Ball("Cap", t, red, new Vector3(0, .62f, 0), new Vector3(.32f, .2f, .32f)); Rod("Arms", Kit.Solid(0xf2b02e), new Vector3(0, .40f, 0), .46f, .12f, flat); break;
                case Bazaar.LID: Kit.Part("Lid", t, Kit.Tube(), steel, new Vector3(0, .04f, 0), new Vector3(.6f, .06f, .6f)); break;
                case Bazaar.BOX: Kit.Box("Cabinet", t, Kit.Solid(0x4f7f6a), new Vector3(0, .55f, 0), new Vector3(.58f, 1.1f, .36f)); Kit.Box("Warning", t, Kit.Glow(0xffe14a, 1), new Vector3(0, .72f, -.19f), new Vector3(.24f, .24f, .02f), new Vector3(0, 0, 45)); break;
                case Bazaar.CART: Kit.Box("Bed", t, wood, new Vector3(0, .45f, 0), new Vector3(.95f, .34f, .5f)); for (int i = 0; i < 4; i++) Kit.Part("Wheel", t, Kit.Tube(), dark, new Vector3(i % 2 == 0 ? -.33f : .33f, .15f, i < 2 ? -.24f : .24f), new Vector3(.30f, .06f, .30f), new Vector3(90, 0, 0)); Kit.Ball("Load", t, Kit.Solid(0xe0b23a), new Vector3(0, .68f, 0), new Vector3(.7f, .3f, .4f)); break;
                case Bazaar.DOOR: for (int i = 0; i < 5; i++) Kit.Box("Slat", t, Kit.Solid(i % 2 == 0 ? 0x7c8aa6u : 0x68758fu), new Vector3(0, .2f + i * .4f, 0), new Vector3(1.7f, .39f, .08f)); break;
                case Bazaar.SIGN: Kit.Box("Board", t, Kit.Glow(0xff4fa0, 1.1f), Vector3.zero, new Vector3(1.0f, .34f, .1f)); break;
                case Bazaar.GLASS: Kit.Box("Pane", t, Kit.Clear(0x9fe0ff, .30f), new Vector3(0, .95f, 0), new Vector3(1.7f, 1.5f, .05f)); Kit.Box("Sill", t, steel, new Vector3(0, .15f, 0), new Vector3(1.8f, .3f, .14f)); Kit.Box("Top", t, steel, new Vector3(0, 1.75f, 0), new Vector3(1.8f, .1f, .14f)); break;
                case Bazaar.BAR: for (int i = 0; i < 2; i++) for (int k = 0; k < 4; k++) Kit.Box("Rail", t, k % 2 == 0 ? red : Kit.Solid(0xf2f2f2), new Vector3((k - 1.5f) * .18f, .42f + i * .28f, 0), new Vector3(.18f, .15f, .07f)); for (int s = -1; s < 2; s += 2) Kit.Box("Post", t, steel, new Vector3(s * .33f, .4f, 0), new Vector3(.06f, .8f, .28f)); break;
                case Bazaar.DRUM: Rod("Drum", Kit.Solid(0xd8542f), new Vector3(0, .38f, 0), .76f, .5f, default); Rod("Band", Kit.Glow(0xffe14a, .8f), new Vector3(0, .42f, 0), .12f, .52f, default); break;
                case Bazaar.GRATE: Kit.Part("Rim", t, Kit.Ring(.8f), steel, new Vector3(0, .014f, 0), new Vector3(1.0f, 1, 1.0f), default, false); Kit.Part("Grate", t, Kit.Disc, dark, new Vector3(0, .01f, 0), new Vector3(.8f, 1, .8f), default, false); break;
                default: Kit.Box("Block", t, wood, new Vector3(0, .3f, 0), new Vector3(.6f, .6f, .4f)); break;
            }
            return t;
        }
    }
}
