using NeonStreets.Core;
using UnityEngine;
using UnityEngine.InputSystem;
using UnityEngine.InputSystem.Controls;
using UnityEngine.InputSystem.EnhancedTouch;
using Touch = UnityEngine.InputSystem.EnhancedTouch.Touch;

namespace NeonStreets
{
    /// <summary>The only file that talks to real devices. Moves match Pad.java: X punch, Y kick,
    /// A jump, B dash, L1 guard, L2 quick, R1 power, R2 link.</summary>
    public sealed class Devices
    {
        public readonly Finger[] Fingers = new Finger[10];
        public int FingerCount;
        public bool HasTouch => Touchscreen.current != null;
        /// <summary>Seat 0 also owns the keyboard. A second pad joins as the other hero.</summary>
        readonly Gamepad[] seats = new Gamepad[2];
        readonly Vector2[] last = new Vector2[2];

        public Devices() { if (!EnhancedTouchSupport.enabled) EnhancedTouchSupport.Enable(); }

        public void Poll()
        {
            FingerCount = 0;
            foreach (var t in Touch.activeTouches)
            {
                if (FingerCount == Fingers.Length) break;
                var at = t.screenPosition;
                Fingers[FingerCount++] = new Finger
                {
                    Id = t.touchId, At = new Vector2(at.x, Screen.height - at.y),
                    Phase = t.phase == UnityEngine.InputSystem.TouchPhase.Began ? Phase.Down
                        : t.phase == UnityEngine.InputSystem.TouchPhase.Ended || t.phase == UnityEngine.InputSystem.TouchPhase.Canceled ? Phase.Up : Phase.Held
                };
            }
            // A mouse acts as one finger, so the touch layout can be tried in the editor.
            var mouse = Mouse.current;
            if (FingerCount == 0 && mouse != null && (mouse.leftButton.isPressed || mouse.leftButton.wasReleasedThisFrame))
            {
                var at = mouse.position.ReadValue();
                Fingers[FingerCount++] = new Finger
                {
                    Id = 9999, At = new Vector2(at.x, Screen.height - at.y),
                    Phase = mouse.leftButton.wasPressedThisFrame ? Phase.Down : mouse.leftButton.wasReleasedThisFrame ? Phase.Up : Phase.Held
                };
            }
            for (int i = 0; i < seats.Length; i++) if (seats[i] != null && !seats[i].added) seats[i] = null;
            foreach (var pad in Gamepad.all)
            {
                if (pad == seats[0] || pad == seats[1]) continue;
                if (seats[0] == null) seats[0] = pad; else if (seats[1] == null) seats[1] = pad;
            }
        }
        public PadState Read(int seat)
        {
            var s = new PadState(); var p = seats[seat];
            Vector2 menu = Vector2.zero;
            if (p != null)
            {
                s.Connected = true;
                Vector2 stick = p.leftStick.ReadUnprocessedValue(), hat = p.dpad.ReadValue();
                s.Move = new Vector2(Axis(stick.x, hat.x), -Axis(stick.y, hat.y));
                s.Guard = p.leftShoulder.isPressed;
                Press(p.buttonWest, Fight.PUNCH); Press(p.buttonNorth, Fight.KICK); Press(p.buttonSouth, Fight.LEAP); Press(p.buttonEast, Fight.DASH);
                Press(p.leftTrigger, Fight.QUICK); Press(p.rightTrigger, Fight.LINK); Press(p.rightShoulder, Fight.BURST);
                s.Start = p.startButton.wasPressedThisFrame; s.Accept = p.buttonSouth.wasPressedThisFrame; s.Back = p.buttonEast.wasPressedThisFrame;
                menu = s.Move;
            }
            var k = Keyboard.current;
            if (seat == 0 && k != null)
            {
                float x = Two(k.leftArrowKey, k.aKey, k.rightArrowKey, k.dKey), y = Two(k.upArrowKey, k.wKey, k.downArrowKey, k.sKey);
                if (x != 0 || y != 0) s.Move = menu = new Vector2(x, y);
                s.Guard |= k.uKey.isPressed;
                Press(k.jKey, Fight.PUNCH); Press(k.kKey, Fight.KICK); Press(k.spaceKey, Fight.LEAP); Press(k.lKey, Fight.DASH);
                Press(k.oKey, Fight.QUICK); Press(k.hKey, Fight.LINK); Press(k.iKey, Fight.BURST);
                s.Start |= k.escapeKey.wasPressedThisFrame || k.pKey.wasPressedThisFrame;
                s.Accept |= k.enterKey.wasPressedThisFrame || k.spaceKey.wasPressedThisFrame; s.Back |= k.backspaceKey.wasPressedThisFrame;
            }
            s.StepX = Step(menu.x, last[seat].x); s.StepY = Step(menu.y, last[seat].y); last[seat] = menu;
            return s;
            void Press(ButtonControl b, int move) { if (b.wasPressedThisFrame) s.Pressed |= 1 << move; }
        }
        static int Step(float now, float before) => Mathf.Abs(now) > .55f && Mathf.Abs(before) <= .55f ? now > 0 ? 1 : -1 : 0;
        static float Two(KeyControl a, KeyControl b, KeyControl c, KeyControl d) => (c.isPressed || d.isPressed ? 1 : 0) - (a.isPressed || b.isPressed ? 1 : 0);
        static float Axis(float stick, float hat) =>
            Mathf.Abs(hat) > .5f ? Mathf.Sign(hat) : Mathf.Sign(stick) * Mathf.Clamp01((Mathf.Abs(stick) - .21f) / .79f);
        public void Rumble(int seat, float strength)
        {
            var p = seats[seat]; if (p != null) p.SetMotorSpeeds(strength * .6f, strength);
        }
    }
}
