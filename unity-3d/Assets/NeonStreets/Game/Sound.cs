using System.Collections.Generic;
using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Neon's own music and effects. The heat layer follows the fight's intensity.</summary>
    public sealed class Sound
    {
        readonly AudioSource music, heat;
        readonly AudioSource[] voices = new AudioSource[14];
        readonly Dictionary<string, AudioClip> clips = new Dictionary<string, AudioClip>();
        int next;
        string song;
        float level;
        public bool Enabled = true;

        public Sound(GameObject host)
        {
            AudioSource Make(bool loop)
            {
                var s = host.AddComponent<AudioSource>();
                s.playOnAwake = false; s.loop = loop; s.spatialBlend = 0;
                return s;
            }
            music = Make(true); heat = Make(true);
            for (int i = 0; i < voices.Length; i++) voices[i] = Make(false);
        }
        AudioClip Clip(string name)
        {
            if (!clips.TryGetValue(name, out var c)) clips[name] = c = Resources.Load<AudioClip>("Sound/" + name);
            return c;
        }
        public void Toggle()
        {
            Enabled = !Enabled;
            if (!Enabled) { music.Stop(); heat.Stop(); } else { var s = song; song = null; Music(s); }
        }
        public void Music(string name, bool loop = true)
        {
            if (song == name) return;
            song = name;
            if (!Enabled || name == null) return;
            // Both layers get one start time, so they stay on the same beat.
            double start = AudioSettings.dspTime + .08;
            music.Stop(); heat.Stop();
            music.clip = Clip(name); music.loop = loop; music.volume = .55f; music.PlayScheduled(start);
            if (name == "neon" || name == "warden") { heat.clip = Clip(name + "Heat"); heat.volume = 0; heat.PlayScheduled(start); }
        }
        public void Pause(bool on) { if (on) { music.Pause(); heat.Pause(); } else if (Enabled) { music.UnPause(); heat.UnPause(); } }
        public void Heat(float intensity, float dt)
        {
            level = Mathf.MoveTowards(level, Mathf.Clamp01(intensity), dt * .8f);
            heat.volume = .55f * level;
        }
        public void Play(string name, float x = 640, float pitch = 1, float gain = .58f)
        {
            if (!Enabled) return;
            var v = voices[next]; next = (next + 1) % voices.Length;
            v.clip = Clip(name); v.pitch = pitch; v.volume = gain; v.panStereo = Mathf.Clamp((x - 640) / 1280, -.42f, .42f);
            v.Play();
        }

        // ---- the same cue rules as Neon's activity ----
        static readonly (string clip, float pitch)[] Contact =
        {
            ("punch", 1), ("punch", .78f), ("damage", 1), ("fx1", .8f), ("fx1", 1.35f), ("special", 1), ("special", .86f), ("special", 1.2f), ("special", 1.3f)
        };
        int links, boxes, prize, kos, serial, meter;
        bool travelling;
        public void Before(Fight f)
        {
            links = f.linkSound; boxes = f.crateSound; prize = f.prize; kos = f.defeated; meter = f.power;
            serial = f.street == null ? 0 : f.street.serial; travelling = f.travel;
            f.street?.contacts.begin(f);
        }
        public void After(Fight f, bool active)
        {
            if (f.street != null)
            {
                var c = f.street.contacts; c.end(f);
                for (int i = 0; i < c.count.Length; i++) if (c.count[i] > 0) Play(Contact[i].clip, c.x[i], Contact[i].pitch * c.pitch[i]);
                if (f.street.serial != serial && f.street.sound > 0) Play("fx" + f.street.sound, f.street.pan);
            }
            if (active && f.breakup.pulse()) Play(f.breakup.age == Breakup.CORE ? "fx7" : "fx2", f.breakup.cx(f.breakup.index), f.breakup.age == Breakup.CORE ? .7f : 1.15f, .8f);
            if (prize > 1 && f.prize == 0 && !f.travel) Play("pickup", f.crateX);
            if (boxes != f.crateSound) Play(f.crateHits == 2 ? "fx2" : "fx1", f.crateX, 1.19f);
            if (links != f.linkSound) Play("special", f.x, .78f);
            if (active && !f.travel)
            {
                if (f.age == 2 && f.action >= Fight.PUNCH && f.action <= Fight.DASH) Play("jump", f.x, f.action == Fight.PUNCH ? 1.3f : .87f, .23f);
                foreach (var e in f.foes)
                {
                    if (e.hp <= 0) continue;
                    if (e.state == Fight.WINDUP && e.age == 0) Play("fx8", e.x, e.armored ? .75f : 1.2f, .38f);
                    if (e.pattern == Fight.SHOCK && e.state == Fight.STRIKE && e.age == 7) Play("fx7", e.x);
                }
            }
            if (kos != f.defeated) Play("fx2", f.fx, .85f);
            if (meter < 100 && f.power == 100) Play("pickup", 640, 1.2f);
            else if (!travelling && f.travel) Play("clear");
        }
        public static float Intensity(Fight f)
        {
            float level = 0;
            if (!f.practice && !f.travel)
            {
                level = .02f + (f.wave >= 3 ? .08f : 0);
                foreach (var e in f.foes) if (e.state == Fight.WINDUP || e.state == Fight.STRIKE) level += .075f;
                for (int i = 0; i < f.players; i++) if (f.team[i].health > 0 && f.team[i].health * 10 < f.team[i].hero.hp * 3) { level += .12f; break; }
            }
            if (f.bossWave() && f.foes[0].hp > 0 && f.foes[0].max > 0) level = Mathf.Max(level, .16f + .84f * (1 - f.foes[0].hp / (float)f.foes[0].max));
            return f.breakup.age == 0 ? level : 0;
        }
    }
}
