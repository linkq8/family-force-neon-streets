using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Text;
using System.Text.Json;
using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Replaces the real device reader: the test bot holds the pad.</summary>
    public sealed class Devices
    {
        public readonly Finger[] Fingers = new Finger[10]; public int FingerCount; public bool HasTouch => Preview.Touch;
        public static PadState One, Two;
        public void Poll() { FingerCount = 0; foreach (var f in Preview.Taps) Fingers[FingerCount++] = f; }
        public PadState Read(int seat) => seat == 0 ? One : Two;
    }

    /// <summary>Plays the whole stage through the real game loop with a bot, and writes chosen
    /// frames as data for view.js to draw. Usage: play out hero coop level frames... or check.</summary>
    static class Preview
    {
        public static bool Touch; public static readonly List<Finger> Taps = new List<Finger>();
        static uint seed = 5; static int Next(int n) { seed = unchecked(seed * 1103515245u + 12345u); return (int)(seed >> 16 & 0x7fff) % n; }
        static readonly int[] mode = new int[2], left = new int[2];

        static PadState Bot(Fight f, int i)
        {
            var p = new PadState { Connected = true }; var h = f.team[i];
            if (left[i]-- <= 0) { mode[i] = Next(20); left[i] = 18 + Next(46); }
            if (f.travel) { p.Move = new Vector2(1, 0); return p; }
            foreach (var e in f.foes)
                if (e.hp > 0 && (e.state == Fight.WINDUP && e.age > e.wind - 9 || e.state == Fight.STRIKE && e.age < 9) && Math.Abs(e.x - h.x) < 330 && Math.Abs(e.y - h.y) < 70 && Next(5) > 0) { p.Guard = true; return p; }
            float tx = 640, ty = 536, best = 1e9f; bool hunt = mode[i] < 4 && f.street != null;
            if (hunt) foreach (var t in f.street.things) if (t.hp > 0 && t.owner < 0 && t.id != Bazaar.GRATE) { float d = Math.Abs(t.x - h.x) + Math.Abs(t.y - h.y); if (d < best) { best = d; tx = t.x; ty = t.y; } }
            if (best > 1e8f) foreach (var e in f.foes) if (e.hp > 0) { float d = Math.Abs(e.x - h.x) + 2 * Math.Abs(e.y - h.y); if (d < best) { best = d; tx = e.x; ty = e.y; } }
            float ax = tx - h.x, ay = ty - h.y; p.Move = new Vector2(Math.Abs(ax) > 104 ? Math.Sign(ax) : 0, Math.Abs(ay) > 17 ? Math.Sign(ay) : 0);
            if (hunt && Next(9) == 0) p.Guard = true;
            if (Math.Abs(ax) < 170 && Math.Abs(ay) < 52 && Next(7) == 0)
            {
                int r = Next(40);
                p.Pressed |= 1 << (r < 18 ? Fight.PUNCH : r < 28 ? Fight.KICK : r < 30 ? Fight.LEAP : r < 32 ? Fight.DASH : r < 36 ? Fight.BURST : r < 38 ? Fight.LINK : Fight.QUICK);
            }
            return p;
        }

        // ---------------------------------------------------------------- export
        static readonly Dictionary<Mesh, int> meshes = new Dictionary<Mesh, int>();
        static float[] Rgb(Color c) => new[] { c.r, c.g, c.b, c.a };
        static object Dump(CameraRig rig)
        {
            int baseId = Shader.PropertyToID("_BaseColor"), glowId = Shader.PropertyToID("_EmissionColor");
            var items = new List<object>();
            foreach (var g in GameObject.All)
            {
                var r = g.GetComponent<MeshRenderer>(); if (r == null || !g.Active) continue;
                var mesh = g.GetComponent<MeshFilter>().sharedMesh; if (!meshes.TryGetValue(mesh, out int id)) meshes[mesh] = id = meshes.Count;
                var w = g.transform.World(); var m = r.sharedMaterial;
                items.Add(new
                {
                    mesh = id, kind = m.name, shadow = r.shadowCastingMode == UnityEngine.Rendering.ShadowCastingMode.On, color = Rgb(m.Colors[baseId]), glow = m.Colors.TryGetValue(glowId, out var e) ? Rgb(e) : null,
                    at = new[] { w.x.x, w.x.y, w.x.z, w.y.x, w.y.y, w.y.z, w.z.x, w.z.y, w.z.z, w.p.x, w.p.y, w.p.z }
                });
            }
            var cam = rig.Camera; var c = cam.transform.World();
            return new
            {
                items, gui = GUI.Commands.ToArray(), width = Screen.width, height = Screen.height,
                camera = new { fov = cam.fieldOfView, near = cam.nearClipPlane, far = cam.farClipPlane, back = Rgb(cam.backgroundColor), at = new[] { c.p.x, c.p.y, c.p.z }, look = new[] { c.z.x, c.z.y, c.z.z }, up = new[] { c.y.x, c.y.y, c.y.z } },
                lights = GameObject.All.Select(g => g.GetComponent<Light>()).Where(l => l != null).Select(l => { var w = l.transform.World(); return new { color = Rgb(l.color), power = l.intensity, look = new[] { w.z.x, w.z.y, w.z.z }, shadow = l.shadows != LightShadows.None }; }),
                sky = Rgb(RenderSettings.ambientSkyColor), side = Rgb(RenderSettings.ambientEquatorColor), ground = Rgb(RenderSettings.ambientGroundColor),
                fog = Rgb(RenderSettings.fogColor), fogFrom = RenderSettings.fogStartDistance, fogTo = RenderSettings.fogEndDistance
            };
        }
        static object Meshes() => meshes.OrderBy(k => k.Value).Select(k => new { v = k.Key.V.SelectMany(p => new[] { p.x, p.y, p.z }), n = k.Key.N.SelectMany(p => new[] { p.x, p.y, p.z }), t = k.Key.T }).ToArray();

        static T Field<T>(object o, string name) => (T)o.GetType().GetField(name, BindingFlags.Instance | BindingFlags.NonPublic).GetValue(o);

        static int Main(string[] a)
        {
            Resources.Root = a[0]; string outDir = a[1]; int hero = int.Parse(a[2]); bool two = a[3] == "1"; int level = int.Parse(a[4]);
            var size = a[5].Split('x'); Screen.width = int.Parse(size[0]); Screen.height = int.Parse(size[1]); Touch = a[6] == "1";
            int inset = a.Length > 8 ? int.Parse(a[8]) : 0;
            Screen.safeArea = new Rect(inset, inset / 3f, Screen.width - 2 * inset, Screen.height - inset / 3f); Screen.dpi = a.Length > 9 ? float.Parse(a[9]) : 0;
            Directory.CreateDirectory(outDir);
            // "auto" keeps one frame of each interesting event; "from-to/step" keeps a run of frames.
            string want = a[7]; int from = -1, to = -1, every = 1; if (want != "auto" && want != "none") { var q = want.Split('-', '/'); from = int.Parse(q[0]); to = int.Parse(q[1]); every = int.Parse(q[2]); }
            PlayerPrefs.SetInt("hero", hero); PlayerPrefs.SetInt("level", level);

            NeonGame game = null;
            foreach (var t in new[] { typeof(Kit), typeof(NeonGame) })
                foreach (var m in t.GetMethods(BindingFlags.Static | BindingFlags.NonPublic).Where(m => m.GetCustomAttribute<RuntimeInitializeOnLoadMethodAttribute>() != null)) m.Invoke(null, null);
            game = GameObject.All.Select(g => g.GetComponent<NeonGame>()).First(g => g != null);
            var rig = Field<CameraRig>(game, "rig"); var update = game.GetType().GetMethod("Update", BindingFlags.Instance | BindingFlags.NonPublic); var gui = game.GetType().GetMethod("OnGUI", BindingFlags.Instance | BindingFlags.NonPublic);
            var seen = new HashSet<string>(); int saved = 0, frame = 0, most = 0, hidden = 0, retries = 0; float widest = 0;
            var options = new JsonSerializerOptions { IncludeFields = true };
            void Save(string name)
            {
                File.WriteAllText(Path.Combine(outDir, name + ".json"), JsonSerializer.Serialize(Dump(rig), options)); saved++;
            }
            void Once(string name, bool now) { if (want == "auto" && now && seen.Add(name)) Save($"{saved:00}-{name}"); }
            void Frame(float dt)
            {
                Time.unscaledDeltaTime = dt; Time.unscaledTime += dt; GUI.Commands.Clear(); update.Invoke(game, null); gui.Invoke(game, null); frame++;
                Taps.Clear(); Devices.One.Accept = Devices.One.Start = false; Devices.One.Pressed = Devices.Two.Pressed = 0;
            }
            for (int i = 0; i < 40; i++) Frame(1 / 60f);
            Once("home", true);
            Devices.One.Connected = true; Devices.Two.Connected = two; Devices.One.Accept = true; Frame(1 / 60f);
            if (game.State != NeonGame.Screens.Play) throw new Exception("START did not start the stage");
            int start = frame; float aspect = Screen.width / (float)Screen.height;
            if (Touch) TestTouch(game);
            while (frame - start < 60 * 600)
            {
                var f = game.Fight;
                Devices.One = Bot(f, 0); if (f.players > 1) Devices.Two = Bot(f, 1);
                if (Touch) { Devices.One.Connected = false; int bits = Devices.One.Pressed; Devices.One.Pressed = 0; for (int m = 1; m <= Fight.LINK; m++) if ((bits & 1 << m) != 0) f.press(m); }
                // Uneven frame times, as a phone would have. A run of video frames stays even.
                Frame(from >= 0 ? 1 / 60f : 1 / 60f * (.6f + Next(80) / 100f));
                int n = frame - start;
                if (from >= 0) { if (n >= from && n < to && (n - from) % every == 0) Save($"f{n:00000}"); if (n >= to) break; }
                if (game.State == NeonGame.Screens.Result)
                {
                    Once(f.won ? "won" : "lost", true); if (f.won) break;
                    if (++retries > 30) break;
                    for (int i = 0; i < 30; i++) Frame(1 / 60f);
                    Devices.One.Accept = true; Frame(1 / 60f); continue;
                }
                most = Math.Max(most, GameObject.All.Count(g => g.Active && g.GetComponent<MeshRenderer>() != null));
                // Every living player must stay inside the picture.
                var cam = rig.Camera.transform.World(); float half = MathF.Tan(rig.Camera.fieldOfView * Mathf.Deg2Rad / 2) * aspect;
                for (int i = 0; i < f.players; i++)
                {
                    var p = Arena.At(f.team[i].x, f.team[i].y, 60) - cam.p; float deep = p.x * cam.z.x + p.y * cam.z.y + p.z * cam.z.z, off = Math.Abs(p.x) / (deep * half);
                    if (f.team[i].health > 0) { widest = Math.Max(widest, off); if (off > 1) hidden++; }
                }
                var foes = f.foes.Where(e => e.hp > 0 && e.max > 0).ToArray(); var h = f.team[0];
                Once("wave1", f.wave == 0 && !f.travel && foes.Length > 1 && f.clock > 60); Once("windup", foes.Any(e => e.state == Fight.WINDUP && e.age > 12));
                Once("punch", h.action == Fight.PUNCH && h.age is 8 or 12 && h.fxTicks > 0); Once("kick", h.action == Fight.KICK && h.age == 11 && h.fxTicks > 0); Once("leap", h.action == Fight.LEAP && h.age == 17); Once("burst", h.action == Fight.BURST && !h.linked && h.age == 17);
                Once("link", h.linked && h.age == 20); Once("tool", f.street?.hand[0] != null); Once("knockdown", foes.Any(e => e.state == Fight.RECOIL && e.loft > 0) || f.foes.Any(e => e.state == Fight.FALL && e.age == 12)); Once("travel", f.travel && f.clock % 40 == 0);
                Once("wave2", f.wave == 1 && !f.travel && f.age > 0 && foes.Length > 1); Once("wave3", f.wave == 2 && !f.travel && foes.Length > 1); Once("water", f.street != null && f.street.wet > 20); Once("vent", f.street != null && f.street.hasVent && f.street.vent <= 0);
                Once("boss", f.bossWave() && !f.travel && foes.Any(e => e.type == 2 && e.state == Fight.READY)); Once("shock", foes.Any(e => e.pattern == Fight.SHOCK && e.state == Fight.WINDUP && e.age > 14)); Once("rush", foes.Any(e => e.pattern == Fight.RUSH && e.state == Fight.WINDUP && e.age > 14)); Once("breakup", f.breakup.age > 60);
            }
            File.WriteAllText(Path.Combine(outDir, "meshes.json"), JsonSerializer.Serialize(Meshes(), options));
            Console.WriteLine($"hero={Hero.PLAYABLE[hero].name} two={two} level={level} {Screen.width}x{Screen.height} touch={Touch}: result={(game.Fight.won ? "WON" : game.State.ToString())} retries={retries} seconds={(frame - start) / 60} score={game.Fight.score} mostRenderers={most} framesWithPlayerOffScreen={hidden} widest={widest:0.00} saved={saved}");
            if (from < 0) Console.WriteLine("  sounds " + string.Join(" ", AudioSource.Played.Select(k => k.Key + "=" + k.Value)));
            return hidden > 0 || from < 0 && !game.Fight.won ? 1 : 0;

            void TestTouch(NeonGame g)
            {
                var pad = Field<TouchPad>(g, "touch"); var f = g.Fight; Devices.One.Connected = false;
                void Tap(int id, Phase phase, Vector2 at) { Taps.Add(new Finger { Id = id, Phase = phase, At = at }); }
                void Expect(bool ok, string what) { if (!ok) throw new Exception("Touch test failed: " + what); }
                foreach (var b in pad.Buttons) Expect(b.At.x + b.Half.x * pad.Unit <= Screen.width && b.At.y + b.Half.y * pad.Unit <= Screen.height + 1, b.Label + " outside the screen");
                for (int i = 0; i < 60; i++) Frame(1 / 60f);
                float x = f.x; var s = pad.Stick; Tap(1, Phase.Down, s); Frame(1 / 60f);
                for (int i = 0; i < 20; i++) { Tap(1, Phase.Held, s + new Vector2(pad.Radius, 0)); Frame(1 / 60f); }
                Expect(f.x > x + 20, "stick does not walk"); var punch = pad.Buttons.First(b => b.Move == Fight.PUNCH);
                Tap(1, Phase.Held, s); Tap(2, Phase.Down, punch.At); Frame(1 / 60f); Expect(f.action == Fight.PUNCH, "second finger does not punch");
                Tap(1, Phase.Up, s); Tap(2, Phase.Up, punch.At); Frame(1 / 60f); Expect(f.dx == 0 && !pad.StickHeld, "stick does not release");
                for (int i = 0; i < 60; i++) Frame(1 / 60f);
                var guard = pad.Buttons.First(b => b.Move == Fight.BLOCK); for (int i = 0; i < 6; i++) { Tap(3, i == 0 ? Phase.Down : Phase.Held, guard.At); Frame(1 / 60f); }
                Expect(f.action == Fight.BLOCK, "guard does not hold"); Tap(3, Phase.Up, guard.At); Frame(1 / 60f);
                Tap(4, Phase.Down, pad.Pause); Frame(1 / 60f); Expect(g.State == NeonGame.Screens.Pause, "pause button"); Once("pause", true);
                for (int i = 0; i < 30; i++) Frame(1 / 60f);
                Devices.One.Accept = true; Frame(1 / 60f); Expect(g.State == NeonGame.Screens.Play, "continue");
                Console.WriteLine("TOUCH PASS stick, second finger, release, guard, pause");
            }
        }
    }
}
