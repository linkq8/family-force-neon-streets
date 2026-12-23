using NeonStreets.Core;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>The approved view: a tilted side camera that follows the players along the street.
    /// It never rotates with the player, so left, right and the lanes keep one meaning.</summary>
    public sealed class CameraRig
    {
        const float Tilt = 21, Lens = 26, Eye = .94f;
        public readonly Camera Camera;
        readonly Transform view;
        float aim, aimHeight, centre, height = 4.4f, shake;
        bool placed;
        public bool Shake = true;

        public CameraRig(Transform parent)
        {
            view = Kit.Group("Side camera", parent);
            Camera = view.gameObject.AddComponent<Camera>();
            Camera.fieldOfView = Lens; Camera.nearClipPlane = .3f; Camera.farClipPlane = 60;
            Camera.clearFlags = CameraClearFlags.SolidColor; Camera.backgroundColor = Kit.Hex(0x0a1030);
            view.gameObject.AddComponent<AudioListener>();
        }
        public void Cut() => placed = false;

        /// <summary>Frames every living player, then as many enemies as fit.</summary>
        public void Follow(Fight f, float aspect, float dt)
        {
            float lo = float.MaxValue, hi = float.MinValue; int face = 0;
            for (int i = 0; i < f.players; i++)
            {
                var h = f.team[i];
                if (h.health <= 0 && f.players > 1) continue;
                lo = Mathf.Min(lo, h.x); hi = Mathf.Max(hi, h.x); face += h.face;
            }
            if (lo > hi) { lo = f.team[0].x; hi = lo; }
            float most = 1100;
            // Nearest first: a far enemy may stay outside, a close one never does.
            for (int n = 0, used = 0; n < f.foes.Length; n++)
            {
                int best = -1; float cost = float.MaxValue;
                for (int i = 0; i < f.foes.Length; i++)
                {
                    var e = f.foes[i];
                    if ((used & 1 << i) != 0 || e.hp <= 0 || e.max == 0) continue;
                    float away = Mathf.Max(lo - e.x, e.x - hi);
                    if (away < cost) { cost = away; best = i; }
                }
                if (best < 0) break;
                used |= 1 << best;
                float a = Mathf.Min(lo, f.foes[best].x), b = Mathf.Max(hi, f.foes[best].x);
                if (b - a > most) break;
                lo = a; hi = b;
            }
            float lead = f.travel ? 150 : 40 * Mathf.Clamp(face, -1, 1);
            float want = ((lo + hi) * .5f + lead) * Arena.Metre;
            float span = (hi - lo) * Arena.Metre + 2.6f;
            // A squarer screen (tablet, open foldable) needs more height to show the same street.
            float tall = Mathf.Clamp(span / aspect, 4.0f, Mathf.Max(4.9f, 8.6f / aspect));
            if (f.breakup.age > 0) { want = f.breakup.x * Arena.Metre; tall = Mathf.Max(3.5f, 6.0f / aspect); }

            float half = tall * aspect * .5f, left = -.75f + half, right = Arena.Width * Arena.Metre + .75f - half;
            want = left < right ? Mathf.Clamp(want, left, right) : Arena.Width * Arena.Metre * .5f;
            want += Arena.Scroll * Arena.Metre;
            // Two soft steps in a row: the camera starts and stops gently instead of jerking.
            float move = placed ? 1 - Mathf.Exp(-dt * 9) : 1, zoom = placed ? 1 - Mathf.Exp(-dt * (tall > height ? 6.5f : 3)) : 1;
            aim = Mathf.Lerp(aim, want, move); centre = Mathf.Lerp(centre, aim, move);
            aimHeight = Mathf.Lerp(aimHeight, tall, zoom); height = Mathf.Lerp(height, aimHeight, zoom); placed = true;

            shake = Shake ? Mathf.Max(shake * Mathf.Exp(-dt * 11), f.kickback * .006f + (f.breakup.pulse() ? .05f : 0)) : 0;
            Place(centre + Mathf.Sin(f.clock * 2.1f) * shake, height, Mathf.Cos(f.clock * 2.7f) * shake);
        }
        /// <summary>Slow glance along the street behind the menus.</summary>
        public void Drift(float time, float aspect)
        {
            placed = false;
            Place(3.6f + Mathf.Sin(time * .12f) * 1.6f, Mathf.Max(4.6f, 7.4f / aspect), 0);
        }
        void Place(float x, float tall, float up)
        {
            float distance = tall * .5f / Mathf.Tan(Lens * .5f * Mathf.Deg2Rad), a = Tilt * Mathf.Deg2Rad;
            view.localPosition = new Vector3(x, Eye + up + Mathf.Sin(a) * distance, -Mathf.Cos(a) * distance);
            view.localRotation = Quaternion.Euler(Tilt, 0, 0);
        }
    }
}
