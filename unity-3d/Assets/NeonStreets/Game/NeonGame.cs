using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Runs the first stage: menu, fight, pause and result. The core advances on a fixed
    /// 60 Hz clock whatever the display does; the view interpolates between two ticks.</summary>
    public sealed class NeonGame : MonoBehaviour
    {
        public enum Screens { Home, Play, Pause, Result }
        const float Tick = 1 / 60f;

        public Screens State { get; private set; } = Screens.Home;
        public Fight Fight { get; private set; } = new Fight();
        CameraRig rig; Street street; Effects effects; Sound sound; Hud hud; Devices devices;
        readonly TouchPad touch = new TouchPad();
        readonly Body[,] heroes = new Body[5, 4];
        readonly Body[,] enemies = new Body[5, 3];
        readonly Transform[] tools = new Transform[4 * 29];
        readonly Vector3[] heroNow = new Vector3[5], heroOld = new Vector3[5], foeNow = new Vector3[5], foeOld = new Vector3[5], shown = new Vector3[5];
        float scrollNow, scrollOld, clock, stateTime, playTime;
        int choice, hero, level = 1, ticks;
        bool useTouch, coop;
        string[] items = new string[0];
        string timeText = "";

        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        static void Boot()
        {
            if (FindFirstObjectByType<NeonGame>() == null) new GameObject("Neon Streets 3D").AddComponent<NeonGame>();
        }

        void Awake()
        {
            Application.targetFrameRate = 60;
            Screen.sleepTimeout = SleepTimeout.NeverSleep;
            useGUILayout = false;
            Lights();
            rig = new CameraRig(transform); street = new Street(transform); effects = new Effects(transform);
            sound = new Sound(gameObject); hud = new Hud(); devices = new Devices();
            hero = PlayerPrefs.GetInt("hero", 0); level = Mathf.Clamp(PlayerPrefs.GetInt("level", 1), 0, 3);
            if (PlayerPrefs.GetInt("sound", 1) == 0) sound.Toggle();
            useTouch = devices.HasTouch || Application.isEditor;
            Go(Screens.Home);
        }
        void Lights()
        {
            RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Trilight;
            RenderSettings.ambientSkyColor = Kit.Hex(0x7f8fd0); RenderSettings.ambientEquatorColor = Kit.Hex(0x6a6496); RenderSettings.ambientGroundColor = Kit.Hex(0x3a3048);
            RenderSettings.fog = true; RenderSettings.fogMode = FogMode.Linear; RenderSettings.fogColor = Kit.Hex(0x0f1740);
            RenderSettings.fogStartDistance = 13; RenderSettings.fogEndDistance = 26;
            Lamp("Key", new Vector3(48, -32, 0), 0xffe2c0, 1.25f, true); Lamp("Rim", new Vector3(28, 150, 0), 0x6f9cff, .55f, false);
        }
        void Lamp(string name, Vector3 euler, uint rgb, float power, bool shadow)
        {
            var l = Kit.Group(name, transform).gameObject.AddComponent<Light>();
            l.type = LightType.Directional; l.color = Kit.Hex(rgb); l.intensity = power; l.shadows = shadow ? LightShadows.Hard : LightShadows.None;
            l.transform.localRotation = Quaternion.Euler(euler);
        }

        // ---------------------------------------------------------------- flow
        void Go(Screens next)
        {
            State = next; stateTime = 0; choice = 0; touch.Release(); Refresh();
            sound.Pause(next == Screens.Pause);
            if (next == Screens.Home) sound.Music("menu");
            if (next == Screens.Result) { sound.Heat(0, 9); sound.Music(Fight.won ? "win" : "loss", false); }
        }
        void Refresh()
        {
            string audio = "SOUND   " + (sound.Enabled ? "ON" : "OFF");
            items = State switch
            {
                Screens.Home => new[] { "START", "HERO   < " + Hero.PLAYABLE[hero].name + " >", "LEVEL   < " + Bazaar.LEVEL[level] + " >", audio },
                Screens.Pause => new[] { "CONTINUE", "RESTART STAGE", audio, "MAIN MENU" },
                Screens.Result => Fight.won ? new[] { "PLAY AGAIN", "MAIN MENU" } : new[] { Fight.checkpoint > 0 ? "RETRY FROM WAVE " + (Fight.checkpoint + 1) : "RETRY", "RESTART STAGE", "MAIN MENU" },
                _ => new string[0]
            };
            if (items.Length == 0) hud.ClearRows();
        }
        /// <summary>Starts the stage. A second pad brings the other hero in.</summary>
        public void StartStage(bool two)
        {
            coop = two;
            Fight = new Fight { marketLevel = level, elite = level == 3 };
            Fight.lineup(two ? new[] { Hero.PLAYABLE[hero], Hero.PLAYABLE[1 - hero] } : new[] { Hero.PLAYABLE[hero] }, two ? 2 : 1);
            Fight.start(false);
            PlayerPrefs.SetInt("hero", hero); PlayerPrefs.SetInt("level", level); PlayerPrefs.Save();
            playTime = 0; Begin();
        }
        void Begin()
        {
            clock = 0; Snapshot(); Snapshot(); rig.Cut(); song = null; Go(Screens.Play);
        }
        void Accept(int row)
        {
            sound.Play("confirm");
            switch (State)
            {
                case Screens.Home:
                    if (row == 0) StartStage(devices.Read(1).Connected);
                    else if (row == 3) ToggleSound(); else Change(1);
                    break;
                case Screens.Pause:
                    if (row == 0) Go(Screens.Play); else if (row == 1) StartStage(coop); else if (row == 2) ToggleSound(); else Go(Screens.Home);
                    break;
                case Screens.Result:
                    if (row == items.Length - 1) Go(Screens.Home);
                    else if (row == 0 && !Fight.won) { Fight.retry(); Begin(); } else StartStage(coop);
                    break;
            }
        }
        void ToggleSound() { sound.Toggle(); PlayerPrefs.SetInt("sound", sound.Enabled ? 1 : 0); Refresh(); }
        void Change(int step)
        {
            if (State != Screens.Home) return;
            if (choice == 1) hero = (hero + step + Hero.PLAYABLE.Length) % Hero.PLAYABLE.Length;
            else if (choice == 2) level = (level + step + 4) % 4; else return;
            sound.Play("move", 640, 1, .26f); Refresh();
        }
        void OnApplicationPause(bool away) { if (away && State == Screens.Play) Go(Screens.Pause); }

        void Update()
        {
            float dt = Mathf.Min(Time.unscaledDeltaTime, .1f);
            var size = new Vector2(Screen.width, Screen.height); var area = Screen.safeArea;
            // Unity's safe area starts at the bottom left; the HUD counts from the top.
            area = new Rect(area.x, size.y - area.yMax, area.width, area.height);
            devices.Poll(); touch.Layout(size, area, Screen.dpi); stateTime += dt;
            if (devices.FingerCount > 0) useTouch = true;
            var pad = devices.Read(0); var second = devices.Read(1);
            if (pad.Connected && (pad.Pressed != 0 || pad.Start)) useTouch = false;
            Advance(dt, pad, second, size.x / size.y);
        }
        /// <summary>One displayed frame. Separate from Update so a test can drive it.</summary>
        public void Advance(float dt, PadState pad, PadState second, float aspect)
        {
            if (State == Screens.Play) Play(dt, pad, second);
            else Menus(pad);
            float alpha = State == Screens.Play ? Mathf.Clamp01(clock / Tick) : 1;
            Draw(alpha);
            if (State == Screens.Home) rig.Drift(Time.unscaledTime, aspect);
            else if (State != Screens.Pause) rig.Follow(Fight, aspect, dt);
        }
        void Menus(PadState pad)
        {
            if (pad.StepY != 0) { choice = (choice + pad.StepY + items.Length) % items.Length; sound.Play("move", 640, 1, .26f); }
            if (pad.StepX != 0) Change(pad.StepX);
            for (int i = 0; i < devices.FingerCount; i++)
            {
                var t = devices.Fingers[i];
                if (t.Phase != Phase.Down) continue;
                int row = hud.RowAt(t.At);
                if (row >= 0) { choice = row; if (stateTime > .35f) { Accept(row); return; } }
            }
            if (stateTime < .35f) return;
            if (pad.Accept) Accept(choice);
            else if (State == Screens.Pause && (pad.Start || pad.Back)) Go(Screens.Play);
        }

        // ---------------------------------------------------------------- simulation
        void Play(float dt, PadState pad, PadState second)
        {
            if (touch.Read(devices.Fingers, devices.FingerCount, Fight) || pad.Start || second.Start) { Go(Screens.Pause); return; }
            Press(Fight, pad); if (Fight.players > 1) Press(Fight.team[1], second);
            clock += dt; playTime += dt;
            for (int i = 0; i < 4 && clock >= Tick; i++)
            {
                clock -= Tick;
                Steer(Fight, pad); touch.Apply(Fight);
                if (Fight.players > 1) Steer(Fight.team[1], second);
                Step();
                if (Fight.won || Fight.lost) { timeText = $"{(int)playTime / 60}:{(int)playTime % 60:00}"; Go(Screens.Result); return; }
            }
            // After a hitch, slow down instead of replaying the lost time.
            if (clock >= Tick) clock = 0;
        }
        static void Press(Fight h, PadState p) { for (int m = 1; m <= Fight.LINK; m++) if ((p.Pressed & 1 << m) != 0) h.press(m); }
        static void Steer(Fight h, PadState p)
        {
            float length = Mathf.Max(1, p.Move.magnitude);
            h.dx = p.Move.x / length; h.dy = p.Move.y / length; h.guard = p.Guard;
        }
        string song;
        void Step()
        {
            bool active = Fight.freeze == 0;
            sound.Before(Fight); Fight.step(); sound.After(Fight, active);
            sound.Heat(Sound.Intensity(Fight), Tick);
            string next = Fight.bossWave() ? "warden" : "neon";
            if (next != song) sound.Music(song = next);
            ticks++; Snapshot();
        }
        void Snapshot()
        {
            scrollOld = scrollNow; scrollNow = Fight.scroll;
            for (int i = 0; i < 5; i++)
            {
                heroOld[i] = heroNow[i]; foeOld[i] = foeNow[i];
                var h = Pilot(i); if (h != null) heroNow[i] = new Vector3(h.x, h.y, h.z);
                var e = Fight.foes[i]; foeNow[i] = new Vector3(e.x, e.y, e.z);
            }
        }
        Fight Pilot(int i) => i < Fight.players ? Fight.team[i] : i == 4 ? Fight.helper : null;
        static Vector3 Between(Vector3 a, Vector3 b, float t) => (b - a).sqrMagnitude > 120 * 120 ? b : Vector3.Lerp(a, b, t);

        // ---------------------------------------------------------------- view
        int drawn = -1;
        void Draw(float alpha)
        {
            bool playing = State != Screens.Home;
            Arena.Scroll = playing ? Mathf.Lerp(scrollOld, scrollNow, alpha) : 0;
            // Pose smoothing belongs to the combat clock, not to the display rate.
            bool fresh = drawn != ticks; drawn = ticks;
            float hold = Fight.freeze > 0 ? 0 : alpha;
            for (int i = 0; i < 5; i++) DrawHero(i, playing ? Pilot(i) : null, alpha, hold, fresh);
            for (int i = 0; i < 5; i++) DrawEnemy(i, playing, alpha, hold, fresh);
            street.Sync(Fight, alpha); effects.Sync(Fight, shown);
        }
        void DrawHero(int i, Fight h, float alpha, float hold, bool fresh)
        {
            bool on = h != null && (i < 4 || Fight.guestVisible());
            int cast = on ? h.hero.ordinal() : -1;
            for (int k = 0; k < 4; k++) if (heroes[i, k] != null && k != cast) heroes[i, k].Show(false);
            if (!on) { Hold(i, -1, null); return; }
            var b = heroes[i, cast] ??= new Body((Cast)cast, transform);
            b.Show(true);
            var p = Between(heroOld[i], heroNow[i], alpha);
            b.Root.localPosition = shown[i] = Arena.At(p.x, p.y, p.z);
            var pose = Moves.Hero(h, hold, out float snap);
            if (fresh) b.Set(pose, h.face, snap, h.action != Fight.FREE);
            bool blink = h.invincible > 0 && h.action != Fight.DASH && h.action != Fight.BURST && h.health > 0 && Fight.clock / 4 % 2 == 0;
            b.Root.localScale = blink ? new Vector3(1.03f, 1.03f, 1.03f) : Vector3.one;
            var held = i < 4 && Fight.street != null ? Fight.street.hand[h.seat] : null;
            Hold(i, held == null ? -1 : held.id, b);
        }
        void Hold(int seat, int id, Body b)
        {
            if (seat > 3) return;
            for (int k = 0; k < 29; k++)
            {
                var t = tools[seat * 29 + k];
                if (k == id && b != null)
                {
                    if (t == null) t = tools[seat * 29 + k] = Tools.Build(k, transform);
                    if (t.parent != b.Hand) { t.SetParent(b.Hand, false); t.localPosition = new Vector3(0, 0, .10f); t.localRotation = Quaternion.Euler(0, -90, 0); }
                }
                if (t != null && t.gameObject.activeSelf != (k == id)) t.gameObject.SetActive(k == id);
            }
        }
        void DrawEnemy(int i, bool playing, float alpha, float hold, bool fresh)
        {
            var e = Fight.foes[i];
            bool on = playing && e.visible() && !(Fight.breakup.age >= Breakup.CORE && i == 0);
            for (int k = 0; k < 3; k++) if (enemies[i, k] != null && (!on || k != e.type)) enemies[i, k].Show(false);
            if (!on) return;
            var b = enemies[i, e.type] ??= new Body(Cast.Grunt + e.type, transform);
            b.Show(true);
            var p = Between(foeOld[i], foeNow[i], alpha);
            bool breaking = Fight.breakup.age > 0 && i == 0;
            float shake = breaking ? Mathf.Sin(Fight.clock * 1.9f) * 3 : 0;
            b.Root.localPosition = Arena.At(p.x + shake, p.y, Mathf.Max(0, p.z));
            var pose = Moves.Enemy(breaking ? Fight.breakup.shell : e, hold, Fight.clock, out float snap);
            if (fresh) b.Set(pose, e.face, snap, e.state == Fight.THROWN || e.state == Fight.HELD);
            b.Freeze(e.ice > 0 && e.hp > 0);
            float fade = e.hp <= 0 && e.state == Fight.FALL && !breaking ? Mathf.Clamp01((56 - e.age) / 16f) : 1;
            b.Root.localScale = Vector3.one * fade;
        }

        void OnGUI()
        {
            if (Event.current.type != EventType.Repaint) return;
            var size = new Vector2(Screen.width, Screen.height); var area = Screen.safeArea;
            hud.Begin(size, new Rect(area.x, size.y - area.yMax, area.width, area.height));
            string keys = useTouch ? "STICK MOVE   /   HOLD GUARD TO PICK UP   /   GUARD + PUNCH TO THROW" : "X PUNCH   Y KICK   A JUMP   B DASH   L1 GUARD   R1 POWER   R2 LINK";
            switch (State)
            {
                case Screens.Home: hud.Menu("NEON STREETS 3D", "STAGE 1   /   NEON MARKET   /   PLAYABLE DRAFT", items, choice, keys); break;
                case Screens.Play: hud.Fight(Fight, useTouch); if (useTouch) hud.Touch(touch, Fight); break;
                case Screens.Pause: hud.Menu("PAUSED", Fight.MARKET_NAMES[Fight.wave], items, choice, keys); break;
                case Screens.Result: hud.Menu(Fight.won ? "STAGE CLEAR" : "GAME OVER", Bazaar.LEVEL[level], items, choice, ""); hud.Result(Fight, timeText, Fight.medals()); break;
            }
        }
    }
}
