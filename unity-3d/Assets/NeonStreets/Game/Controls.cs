using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    public enum Phase { Down, Held, Up }
    /// <summary>One finger, in screen pixels with y growing downwards.</summary>
    public struct Finger { public int Id; public Phase Phase; public Vector2 At; }

    /// <summary>One pilot's pad or keyboard, already translated to Neon's moves.</summary>
    public struct PadState
    {
        public bool Connected, Guard, Start, Accept, Back;
        public Vector2 Move;
        /// <summary>Bit per Fight move pressed on this frame.</summary>
        public int Pressed;
        /// <summary>Menu step on this frame: -1 up or left, 1 down or right.</summary>
        public int StepX, StepY;
    }

    /// <summary>Neon's approved touch layout: floating stick on the left, seven moves on the
    /// right. The coordinates come from TouchPad.java and its 1280 x 720 reference.</summary>
    public sealed class TouchPad
    {
        public sealed class Button { public int Move; public string Label; public Vector2 Home, At, Half; public uint Rgb; public int Finger = -1; }
        public readonly Button[] Buttons =
        {
            Make(Fight.PUNCH, "PUNCH", 1171, 515, 117, 117, 0xff5847), Make(Fight.KICK, "KICK", 1022, 619, 177, 83, 0xffa23c),
            Make(Fight.LEAP, "JUMP", 1192, 637, 95, 95, 0x7ae6d7), Make(Fight.DASH, "DASH", 920, 520, 89, 89, 0x8dceff),
            Make(Fight.BURST, "POWER", 1134, 390, 177, 80, 0xffca51), Make(Fight.BLOCK, "GUARD", 1039, 504, 95, 95, 0xd6e2f4),
            Make(Fight.LINK, "LINK", 933, 403, 168, 77, 0xb79bff)
        };
        static Button Make(int move, string label, float x, float y, float w, float h, uint rgb) =>
            new Button { Move = move, Label = label, Home = new Vector2(x, y), Half = new Vector2(w, h) * .5f, Rgb = rgb };

        static readonly Vector2 StickHome = new Vector2(145, 550);
        const float StickRadius = 95;
        public Vector2 Stick, Knob, Pause;
        public float Radius, PauseRadius, Unit;
        Rect safe; Vector2 screen, home;
        int stickFinger = -1;
        bool guardTap;
        public bool StickHeld => stickFinger >= 0;

        public void Layout(Vector2 size, Rect area, float dpi)
        {
            if (size == screen && area == safe) return;
            screen = size; safe = area;
            // On a tablet the buttons keep a hand's size instead of growing with the screen.
            float unit = Mathf.Min(area.width / 1280, area.height / 720);
            if (dpi > 40) unit = Mathf.Min(unit, dpi / 160 * .72f);
            Unit = unit; Radius = StickRadius * unit; PauseRadius = 34 * unit;
            home = Stick = new Vector2(area.xMin + StickHome.x * unit, area.yMax - (720 - StickHome.y) * unit);
            foreach (var b in Buttons)
                b.At = new Vector2(area.xMax - (1280 - b.Home.x) * unit, area.yMax - (720 - b.Home.y) * unit);
            Pause = new Vector2(area.xMax - 62 * unit, area.yMin + 54 * unit);
            Release();
        }
        public void Release()
        {
            stickFinger = -1; Knob = Vector2.zero; Stick = home; guardTap = false;
            foreach (var b in Buttons) b.Finger = -1;
        }
        Button Hit(Vector2 p)
        {
            Button best = null; float cost = float.MaxValue;
            foreach (var b in Buttons)
            {
                float dx = Mathf.Abs(p.x - b.At.x) / (b.Half.x * Unit), dy = Mathf.Abs(p.y - b.At.y) / (b.Half.y * Unit);
                if (dx > 1.12f || dy > 1.12f) continue;
                float d = dx * dx + dy * dy;
                if (d < cost) { cost = d; best = b; }
            }
            return best;
        }
        /// <summary>Returns true when pause was touched.</summary>
        public bool Read(Finger[] fingers, int count, Fight f)
        {
            bool pause = false;
            for (int i = 0; i < count; i++)
            {
                var t = fingers[i];
                if (t.Phase == Phase.Down)
                {
                    if ((t.At - Pause).magnitude < PauseRadius * 1.25f) { pause = true; continue; }
                    var b = Hit(t.At);
                    if (b != null)
                    {
                        if (b.Finger >= 0) continue;
                        b.Finger = t.Id;
                        if (b.Move == Fight.BLOCK) guardTap = true; else f.press(b.Move);
                    }
                    else if (stickFinger < 0 && t.At.x < screen.x * .42f && t.At.y > screen.y * .28f)
                    {
                        stickFinger = t.Id;
                        Stick = new Vector2(Mathf.Max(t.At.x, safe.xMin + Radius), Mathf.Min(t.At.y, safe.yMax - Radius));
                    }
                }
                else if (t.Phase == Phase.Up)
                {
                    if (stickFinger == t.Id) { stickFinger = -1; Knob = Vector2.zero; Stick = home; }
                    foreach (var b in Buttons) if (b.Finger == t.Id) b.Finger = -1;
                }
                if (t.Phase != Phase.Up && stickFinger == t.Id)
                {
                    var d = t.At - Stick; float length = d.magnitude;
                    Knob = d * (Mathf.Clamp01((length / Radius - .12f) / .56f) / Mathf.Max(1, length));
                }
            }
            return pause;
        }
        public void Apply(Fight f)
        {
            if (StickHeld) { f.dx = Knob.x; f.dy = Knob.y; }
            foreach (var b in Buttons) if (b.Move == Fight.BLOCK && (b.Finger >= 0 || guardTap)) f.guard = true;
            guardTap = false;
        }
    }
}
