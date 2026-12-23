using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Working HUD and menus for the playable grey-box. Immediate mode on purpose: the
    /// approved design replaces it in phase 5. Coordinates are 720 units tall.</summary>
    public sealed class Hud
    {
        static readonly Color Ink = Kit.Hex(0x10172c), White = Kit.Hex(0xfff5df), Gold = Kit.Hex(0xffca51), Mint = Kit.Hex(0x7ae6d7), Blue = Kit.Hex(0x8dceff), Red = Kit.Hex(0xff5847);
        GUIStyle left, middle, right;
        float scale = 1;
        Rect safe;
        float wide;
        int combo = -1, score = -1; string comboText = "", scoreText = "";

        /// <summary>Call first in OnGUI.</summary>
        public void Begin(Vector2 screen, Rect area)
        {
            if (left == null)
            {
                left = new GUIStyle { alignment = TextAnchor.MiddleLeft, fontStyle = FontStyle.Bold, clipping = TextClipping.Overflow, wordWrap = false };
                middle = new GUIStyle(left) { alignment = TextAnchor.MiddleCenter }; right = new GUIStyle(left) { alignment = TextAnchor.MiddleRight };
            }
            scale = screen.y / 720; wide = screen.x / scale;
            if (wide < 1040) { scale = screen.x / 1040; wide = 1040; }
            safe = new Rect(area.x / scale, area.y / scale, area.width / scale, area.height / scale);
        }
        public float Scale => scale;
        Rect Px(float x, float y, float w, float h) => new Rect(x * scale, y * scale, w * scale, h * scale);
        void Fill(float x, float y, float w, float h, Color c, float round = 6) =>
            GUI.DrawTexture(Px(x, y, w, h), Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0, c, 0, round * scale);
        void Line(float x, float y, float w, float h, Color c, float thick, float round) =>
            GUI.DrawTexture(Px(x, y, w, h), Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0, c, thick * scale, round * scale);
        void Text(string s, float x, float y, float w, float size, Color c, GUIStyle style)
        {
            if (string.IsNullOrEmpty(s)) return;
            style.fontSize = Mathf.Max(8, Mathf.RoundToInt(size * scale));
            var r = Px(x, y - size, w, size * 2);
            style.normal.textColor = new Color(0, 0, 0, c.a * .75f); r.x += 2 * scale; r.y += 2 * scale; GUI.Label(r, s, style);
            r.x -= 2 * scale; r.y -= 2 * scale; style.normal.textColor = c; GUI.Label(r, s, style);
        }
        static Color Fade(Color c, float a) { c.a = a; return c; }

        // ---------------------------------------------------------------- fight
        public void Fight(Fight f, bool touch)
        {
            float x = safe.xMin + 22, y = safe.yMin + 20;
            float bar = f.players > 1 ? 196 : 250, step = bar + 44;
            for (int i = 0; i < f.players; i++) Pilot(f.team[i], x + i * step, y, bar);
            float mid = safe.center.x;
            if (f.score != score) { score = f.score; scoreText = score.ToString("000000"); }
            Text(scoreText, mid - 150, y + 14, 300, 24, White, middle);
            Text(Core.Fight.MARKET_NAMES[f.wave], mid - 200, y + 42, 400, 15, Blue, middle);
            for (int i = 0; i < 4; i++) Fill(mid - 58 + i * 30, y + 58, 24, 5, i < f.wave ? Gold : i == f.wave ? White : Fade(White, .25f), 2);

            var boss = f.foes[0];
            if (f.bossWave() && boss.max > 0 && boss.hp > 0) Boss(boss, mid, y + 82);
            else
            {
                var target = f.focus != null && f.focusTime > 0 && f.focus.hp > 0 ? f.focus : null;
                if (target != null) Foe(target, touch ? safe.xMax - 380 : safe.xMax - 260, y);
            }
            float low = f.bossWave() ? 190 : 140;
            if (f.noticeTicks > 0) Text(f.notice, mid - 400, low, 800, 25, Fade(Gold, Mathf.Min(1, f.noticeTicks / 12f)), middle);
            if (f.street != null && f.street.messageAge > 0) Text(f.street.message, mid - 400, low + 34, 800, 17, Fade(Mint, Mathf.Min(1, f.street.messageAge / 14f)), middle);
            if (f.travel && f.clock / 18 % 3 != 0)
            {
                // Above the touch buttons, below the pause button.
                Text("GO  >>>", safe.xMax - 330, y + 112, 300, 42, Gold, right);
                Text(f.laneLabel(true) + "   BACK LANE", safe.xMax - 330, y + 156, 300, 16, Blue, right);
                Text(f.laneLabel(false) + "   FRONT LANE", safe.xMax - 330, y + 182, 300, 16, Mint, right);
            }
            for (int i = 0; i < f.players; i++)
            {
                var h = f.team[i];
                if (h.chain < 2 || h.comboTime <= 0) continue;
                if (h.chain != combo) { combo = h.chain; comboText = combo + " HITS"; }
                Text(comboText, x + 6 + i * step, y + 132, 240, 30, Fade(Gold, Mathf.Min(1, h.comboTime / 12f)), left);
                break;
            }
        }
        void Pilot(Fight h, float x, float y, float w)
        {
            Color c = h.hero == Hero.ESSA ? Red : Blue;
            Fill(x - 8, y - 8, w + 36, 84, Fade(Ink, .62f), 12);
            Fill(x, y, 6, 66, c, 3);
            Text(h.hero.name, x + 16, y + 8, 160, 18, White, left);
            float full = h.hero.hp;
            Fill(x + 16, y + 22, w, 16, Fade(White, .16f), 5);
            if (h.healthTrail > 0) Fill(x + 16, y + 22, w * h.healthTrail / full, 16, Fade(White, .7f), 5);
            if (h.health > 0) Fill(x + 16, y + 22, w * h.health / full, 16, h.health * 10 < full * 3 ? Red : Kit.Hex(0x58e08a), 5);
            Fill(x + 16, y + 43, w, 9, Fade(White, .16f), 4);
            if (h.power > 0) Fill(x + 16, y + 43, w * h.power / 100, 9, h.power >= h.specialCost() ? Gold : Fade(Gold, .55f), 4);
            Fill(x + 16 + w / 2, y + 41, 2, 13, Ink, 0);
            Fill(x + 16, y + 56, w, 6, Fade(White, .16f), 3);
            if (h.sync > 0) Fill(x + 16, y + 56, w * h.sync / 100, 6, h.linkReady() ? Kit.Hex(0xb79bff) : Fade(Kit.Hex(0xb79bff), .55f), 3);
            if (h.health <= 0 && h.lead.players > 1) Text("DOWN  /  RESCUE", x + 16, y + 92, 260, 14, Red, left);
        }
        void Foe(Fight.Enemy e, float x, float y)
        {
            Fill(x - 8, y - 8, 256, 48, Fade(Ink, .62f), 12);
            Text(District.NAMES[e.type], x, y + 8, 240, 15, White, left);
            Fill(x, y + 20, 240, 10, Fade(White, .16f), 4);
            Fill(x, y + 20, 240f * e.trail / e.max, 10, Fade(White, .7f), 4); Fill(x, y + 20, 240f * e.hp / e.max, 10, e.armored ? Gold : Red, 4);
        }
        void Boss(Fight.Enemy e, float mid, float y)
        {
            float w = Mathf.Min(520, safe.width - 700); w = Mathf.Max(300, w);
            Fill(mid - w / 2 - 10, y - 14, w + 20, 46, Fade(Ink, .62f), 12);
            Text(District.NAMES[2] + (e.disarmed ? "   /   DISARMED" : ""), mid - w / 2, y, w, 15, White, middle);
            Fill(mid - w / 2, y + 12, w, 12, Fade(White, .16f), 4);
            Fill(mid - w / 2, y + 12, w * e.trail / e.max, 12, Fade(White, .7f), 4); Fill(mid - w / 2, y + 12, w * e.hp / e.max, 12, e.armored ? Gold : e.exposed > 0 ? Mint : Red, 4);
            Fill(mid - w / 6, y + 10, 2, 16, Ink, 0); Fill(mid + w / 6, y + 10, 2, 16, Ink, 0);
        }

        // ---------------------------------------------------------------- touch
        public void Touch(TouchPad pad, Fight f)
        {
            float k = 1 / scale;
            void Round(Vector2 at, Vector2 half, Color c, float thick = 0) =>
                GUI.DrawTexture(new Rect(at.x - half.x, at.y - half.y, half.x * 2, half.y * 2), Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0, c, thick, Mathf.Min(half.x, half.y));
            var r = Vector2.one * pad.Radius;
            Round(pad.Stick, r, Fade(Ink, .42f)); Round(pad.Stick, r, Fade(Blue, .45f), 3 * scale);
            Round(pad.Stick + pad.Knob * pad.Radius * .61f, r * .50f, Fade(White, pad.StickHeld ? .85f : .5f));
            foreach (var b in pad.Buttons)
            {
                bool down = b.Finger >= 0, ready = b.Move == Core.Fight.LINK ? f.linkReady() : b.Move == Core.Fight.BURST ? f.power >= f.specialCost() : true;
                var half = b.Half * pad.Unit * (down ? .90f : 1); var c = Kit.Hex(b.Rgb);
                Round(b.At, half, Fade(down ? c : Color.Lerp(Ink, c, .30f), down ? .9f : ready ? .62f : .34f)); Round(b.At, half, Fade(c, ready ? .95f : .35f), 3 * scale);
                Text(b.Label, (b.At.x - half.x) * k, b.At.y * k, half.x * 2 * k, 15 * pad.Unit * k, Fade(White, ready ? 1 : .5f), middle);
            }
            var p = Vector2.one * pad.PauseRadius;
            Round(pad.Pause, p, Fade(Ink, .6f)); Round(pad.Pause, p, Fade(White, .5f), 2 * scale);
            float s = pad.PauseRadius * k;
            Fill(pad.Pause.x * k - s * .34f, pad.Pause.y * k - s * .4f, s * .22f, s * .8f, White, 2); Fill(pad.Pause.x * k + s * .12f, pad.Pause.y * k - s * .4f, s * .22f, s * .8f, White, 2);
        }

        // ---------------------------------------------------------------- menus
        public const int Rows = 6;
        readonly Rect[] rows = new Rect[Rows];
        int rowCount;
        /// <summary>The row under a point in screen pixels, or -1.</summary>
        public int RowAt(Vector2 at) { for (int i = 0; i < rowCount; i++) if (rows[i].Contains(at)) return i; return -1; }
        public void ClearRows() => rowCount = 0;

        public void Menu(string title, string subtitle, string[] items, int choice, string foot)
        {
            Fill(0, 0, wide, 720 * 1.6f, Fade(Ink, .55f), 0);
            float x = safe.xMin + 70;
            Text(title, x, 120, 900, 56, White, left); Text(subtitle, x + 4, 176, 900, 20, Gold, left);
            rowCount = items.Length;
            for (int i = 0; i < items.Length; i++)
            {
                float y = 224 + i * 68; bool on = i == choice;
                rows[i] = Px(x, y, 470, 58);
                Fill(x, y, 470, 58, on ? Gold : Fade(Kit.Hex(0x29304b), .92f), 12);
                Text(items[i], x + 24, y + 29, 430, 22, on ? Ink : White, left);
            }
            Text(foot, x + 4, 672, safe.width - 100, 15, Fade(White, .8f), left);
        }
        public void Result(Fight f, string time, int medals)
        {
            float x = safe.xMax - 430;
            Fill(x, 214, 360, 300, Fade(Ink, .8f), 16);
            Text(f.won ? "GRADE  " + f.grade() : "WAVE  " + (f.wave + 1) + " / 4", x, 256, 360, 40, Gold, middle);
            Text("SCORE   " + f.score, x, 310, 360, 22, White, middle); Text("TIME   " + time, x, 344, 360, 22, White, middle);
            Text("BEST COMBO   " + f.bestChain, x, 378, 360, 22, White, middle);
            string[] names = { "NO KNOCKDOWN", "FAST BOSS", "THREE GOLD" };
            for (int i = 0; i < 3; i++) Text(names[i], x, 420 + i * 28, 360, 17, (medals & 1 << i) != 0 ? Mint : Fade(White, .3f), middle);
        }
    }
}
