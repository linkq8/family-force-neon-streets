// A small stand-in for the Unity calls this project makes, so the game code can run and be
// looked at on a machine without Unity. It is not Unity: only the parts used here exist.
// Real compatibility is checked separately, by compiling against Unity's own libraries.
using System;
using System.Collections.Generic;
using System.Linq;
using System.Reflection;

namespace UnityEngine
{
    public struct Vector2
    {
        public float x, y; public Vector2(float a, float b) { x = a; y = b; }
        public static Vector2 zero => default; public static Vector2 one => new Vector2(1, 1);
        public float magnitude => MathF.Sqrt(x * x + y * y);
        public static Vector2 operator +(Vector2 a, Vector2 b) => new Vector2(a.x + b.x, a.y + b.y);
        public static Vector2 operator -(Vector2 a, Vector2 b) => new Vector2(a.x - b.x, a.y - b.y);
        public static Vector2 operator *(Vector2 a, float k) => new Vector2(a.x * k, a.y * k);
        public static bool operator ==(Vector2 a, Vector2 b) => (a - b).magnitude < 1e-5f; public static bool operator !=(Vector2 a, Vector2 b) => !(a == b);
        public override bool Equals(object o) => o is Vector2 v && v == this; public override int GetHashCode() => x.GetHashCode() ^ y.GetHashCode();
    }
    public struct Vector3
    {
        public float x, y, z; public Vector3(float a, float b, float c = 0) { x = a; y = b; z = c; }
        public static Vector3 zero => default; public static Vector3 one => new Vector3(1, 1, 1); public static Vector3 up => new Vector3(0, 1, 0); public static Vector3 down => new Vector3(0, -1, 0);
        public static Vector3 right => new Vector3(1, 0, 0); public static Vector3 left => new Vector3(-1, 0, 0); public static Vector3 forward => new Vector3(0, 0, 1); public static Vector3 back => new Vector3(0, 0, -1);
        public float sqrMagnitude => x * x + y * y + z * z; public float magnitude => MathF.Sqrt(sqrMagnitude);
        public Vector3 normalized => magnitude > 1e-6f ? this * (1 / magnitude) : zero;
        public static Vector3 Lerp(Vector3 a, Vector3 b, float t) => a + (b - a) * Mathf.Clamp01(t);
        public static Vector3 Cross(Vector3 a, Vector3 b) => new Vector3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x);
        public static Vector3 operator +(Vector3 a, Vector3 b) => new Vector3(a.x + b.x, a.y + b.y, a.z + b.z);
        public static Vector3 operator -(Vector3 a, Vector3 b) => new Vector3(a.x - b.x, a.y - b.y, a.z - b.z);
        public static Vector3 operator *(Vector3 a, float k) => new Vector3(a.x * k, a.y * k, a.z * k); public static Vector3 operator *(float k, Vector3 a) => a * k;
    }
    public struct Quaternion
    {
        public float x, y, z, w; public Quaternion(float a, float b, float c, float d) { x = a; y = b; z = c; w = d; }
        public static Quaternion identity => new Quaternion(0, 0, 0, 1);
        static Quaternion About(Vector3 v, float degrees) { float h = degrees * Mathf.Deg2Rad / 2, s = MathF.Sin(h); return new Quaternion(v.x * s, v.y * s, v.z * s, MathF.Cos(h)); }
        // Unity's order: roll, then pitch, then yaw.
        public static Quaternion Euler(float a, float b, float c) => About(Vector3.up, b) * About(Vector3.right, a) * About(Vector3.forward, c);
        public static Quaternion Euler(Vector3 e) => Euler(e.x, e.y, e.z);
        public static Quaternion operator *(Quaternion a, Quaternion b) => new Quaternion(
            a.w * b.x + a.x * b.w + a.y * b.z - a.z * b.y, a.w * b.y + a.y * b.w + a.z * b.x - a.x * b.z,
            a.w * b.z + a.z * b.w + a.x * b.y - a.y * b.x, a.w * b.w - a.x * b.x - a.y * b.y - a.z * b.z);
        public static Vector3 operator *(Quaternion q, Vector3 v) { var u = new Vector3(q.x, q.y, q.z); var t = Vector3.Cross(u, v) * 2; return v + t * q.w + Vector3.Cross(u, t); }
        public static Quaternion LookRotation(Vector3 f) { f = f.normalized; return Euler(-MathF.Asin(f.y) * Mathf.Rad2Deg, MathF.Atan2(f.x, f.z) * Mathf.Rad2Deg, 0); }
    }
    public struct Color
    {
        public float r, g, b, a; public Color(float x, float y, float z, float w = 1) { r = x; g = y; b = z; a = w; }
        static float Lin(float c) => c <= .04045f ? c / 12.92f : MathF.Pow((c + .055f) / 1.055f, 2.4f);
        public Color linear => new Color(Lin(r), Lin(g), Lin(b), a);
        public static Color Lerp(Color x, Color y, float t) => new Color(x.r + (y.r - x.r) * t, x.g + (y.g - x.g) * t, x.b + (y.b - x.b) * t, x.a + (y.a - x.a) * t);
        public static Color operator *(Color c, float k) => new Color(c.r * k, c.g * k, c.b * k, c.a * k);
    }
    public struct Rect
    {
        public float x, y, width, height; public Rect(float a, float b, float c, float d) { x = a; y = b; width = c; height = d; }
        public float xMin => x; public float yMin => y; public float xMax => x + width; public float yMax => y + height; public Vector2 center => new Vector2(x + width / 2, y + height / 2);
        public bool Contains(Vector2 p) => p.x >= x && p.x < xMax && p.y >= y && p.y < yMax;
        public static bool operator ==(Rect a, Rect b) => a.x == b.x && a.y == b.y && a.width == b.width && a.height == b.height; public static bool operator !=(Rect a, Rect b) => !(a == b);
        public override bool Equals(object o) => o is Rect r && r == this; public override int GetHashCode() => 0;
    }
    public static class Mathf
    {
        public const float PI = MathF.PI, Deg2Rad = PI / 180, Rad2Deg = 180 / PI;
        public static float Sin(float f) => MathF.Sin(f); public static float Cos(float f) => MathF.Cos(f); public static float Tan(float f) => MathF.Tan(f); public static float Atan(float f) => MathF.Atan(f);
        public static float Sqrt(float f) => MathF.Sqrt(f); public static float Exp(float f) => MathF.Exp(f); public static float Abs(float f) => MathF.Abs(f); public static float Sign(float f) => f >= 0 ? 1 : -1;
        public static float Min(float a, float b) => a < b ? a : b; public static float Max(float a, float b) => a > b ? a : b; public static int Min(int a, int b) => a < b ? a : b; public static int Max(int a, int b) => a > b ? a : b;
        public static float Clamp(float v, float a, float b) => v < a ? a : v > b ? b : v; public static int Clamp(int v, int a, int b) => v < a ? a : v > b ? b : v; public static float Clamp01(float v) => Clamp(v, 0, 1);
        public static float Lerp(float a, float b, float t) => a + (b - a) * Clamp01(t); public static float Repeat(float t, float n) => Clamp(t - MathF.Floor(t / n) * n, 0, n);
        public static float LerpAngle(float a, float b, float t) { float d = Repeat(b - a, 360); if (d > 180) d -= 360; return a + d * Clamp01(t); }
        public static float MoveTowards(float a, float b, float d) => MathF.Abs(b - a) <= d ? b : a + MathF.Sign(b - a) * d; public static int RoundToInt(float f) => (int)MathF.Round(f);
    }

    public class Object { public string name = ""; public static T FindFirstObjectByType<T>() where T : class => null; public static void Destroy(GameObject g) => GameObject.Destroyed(g); }
    public class Component : Object
    {
        public GameObject gameObject; public Transform transform => gameObject.transform; public T GetComponent<T>() where T : Component => gameObject.GetComponent<T>();
    }
    public class Behaviour : Component { public bool enabled = true; }
    public class MonoBehaviour : Behaviour { public bool useGUILayout; }
    public sealed class GameObject : Object
    {
        public static readonly List<GameObject> All = new List<GameObject>();
        public readonly Transform transform; public readonly List<Component> Parts = new List<Component>(); public bool activeSelf { get; private set; } = true;
        public GameObject(string n) { name = n; transform = new Transform { gameObject = this }; All.Add(this); }
        public void SetActive(bool on) => activeSelf = on;
        public bool Active => activeSelf && (transform.parent == null || transform.parent.gameObject.Active);
        public T AddComponent<T>() where T : Component, new()
        {
            var c = new T { gameObject = this }; Parts.Add(c);
            typeof(T).GetMethod("Awake", BindingFlags.Instance | BindingFlags.NonPublic)?.Invoke(c, null);
            return c;
        }
        public T GetComponent<T>() where T : Component => Parts.OfType<T>().FirstOrDefault();
        public static void Destroyed(GameObject g) { All.Remove(g); }
    }
    public sealed class Transform : Component
    {
        public Transform parent { get; private set; }
        public Vector3 localPosition, localScale = Vector3.one; public Quaternion localRotation = Quaternion.identity;
        public void SetParent(Transform p, bool stays) { parent = p; }
        public Quaternion rotation => parent == null ? localRotation : parent.rotation * localRotation;
        public Vector3 TransformPoint(Vector3 v) { var w = World(); return w.x * v.x + w.y * v.y + w.z * v.z + w.p; }
        bool Under(Transform t) => this == t || parent != null && parent.Under(t);
        public T[] GetComponentsInChildren<T>() where T : Component => GameObject.All.Where(g => g.Active && g.transform.Under(this)).Select(g => g.GetComponent<T>()).Where(c => c != null).ToArray();
        /// <summary>Column vectors of the world matrix, then the position.</summary>
        public (Vector3 x, Vector3 y, Vector3 z, Vector3 p) World()
        {
            Vector3 a = localRotation * Vector3.right * localScale.x, b = localRotation * Vector3.up * localScale.y, c = localRotation * Vector3.forward * localScale.z, d = localPosition;
            if (parent == null) return (a, b, c, d);
            var w = parent.World(); Vector3 To(Vector3 v) => w.x * v.x + w.y * v.y + w.z * v.z;
            return (To(a), To(b), To(c), To(d) + w.p);
        }
    }
    public class Mesh : Object
    {
        public List<Vector3> V, N; public List<int> T; public Rendering.IndexFormat indexFormat;
        public void SetVertices(List<Vector3> v) => V = v.ToList(); public void SetNormals(List<Vector3> n) => N = n.ToList(); public void SetTriangles(List<int> t, int sub) => T = t.ToList(); public void RecalculateBounds() { }
        public Vector3[] vertices => V.ToArray(); public Vector3[] normals => N.ToArray(); public int[] triangles => T.ToArray();
    }
    public class Shader : Object { static readonly List<string> ids = new List<string>(); public static int PropertyToID(string n) { int i = ids.IndexOf(n); if (i < 0) { ids.Add(n); i = ids.Count - 1; } return i; } }
    public class Material : Object
    {
        public readonly Dictionary<int, Color> Colors; public Material(string file) { name = file; Colors = new Dictionary<int, Color>(); }
        public Material(Material m) { name = m.name; Colors = new Dictionary<int, Color>(m.Colors); }
        public void SetColor(int id, Color c) => Colors[id] = c;
    }
    public class MeshFilter : Component { public Mesh sharedMesh; }
    public class MeshRenderer : Component { public Material sharedMaterial; public Rendering.ShadowCastingMode shadowCastingMode; public bool receiveShadows = true; }
    public enum CameraClearFlags { SolidColor }
    public class Camera : Behaviour { public float fieldOfView, nearClipPlane, farClipPlane; public CameraClearFlags clearFlags; public Color backgroundColor; }
    public enum LightType { Directional } public enum LightShadows { None, Hard, Soft }
    public class Light : Behaviour { public LightType type; public Color color; public float intensity; public LightShadows shadows; }
    public class AudioListener : Behaviour { }
    public class AudioClip : Object { }
    public class AudioSource : Behaviour
    {
        public static readonly SortedDictionary<string, int> Played = new SortedDictionary<string, int>();
        public AudioClip clip; public float volume, pitch, panStereo, spatialBlend; public bool playOnAwake, loop;
        public void Play() { if (clip == null) throw new Exception("AudioSource without a clip"); Played[clip.name] = Played.GetValueOrDefault(clip.name) + 1; }
        public void PlayScheduled(double t) => Play(); public void Stop() { } public void Pause() { } public void UnPause() { }
    }
    public static class AudioSettings { public static double dspTime; }
    public static class Resources
    {
        public static string Root;
        public static T Load<T>(string path) where T : class
        {
            string dir = System.IO.Path.GetDirectoryName(path), file = System.IO.Path.GetFileName(path);
            var found = System.IO.Directory.GetFiles(System.IO.Path.Combine(Root, dir), file + ".*").Where(f => !f.EndsWith(".meta")).ToArray();
            if (found.Length != 1) throw new Exception("Resource not found once: " + path);
            return typeof(T) == typeof(Material) ? new Material(file) as T : new AudioClip { name = file } as T;
        }
    }
    public enum FogMode { Linear }
    public static class RenderSettings { public static Rendering.AmbientMode ambientMode; public static Color ambientSkyColor, ambientEquatorColor, ambientGroundColor, fogColor; public static bool fog; public static FogMode fogMode; public static float fogStartDistance, fogEndDistance; }
    public static class Application { public static int targetFrameRate; public static bool isEditor; }
    public static class SleepTimeout { public const int NeverSleep = -1; }
    public static class Screen { public static int width = 1280, height = 720, sleepTimeout; public static float dpi; public static Rect safeArea; }
    public static class Time { public static float unscaledDeltaTime, unscaledTime; }
    public static class PlayerPrefs { static readonly Dictionary<string, int> v = new Dictionary<string, int>(); public static int GetInt(string k, int d) => v.TryGetValue(k, out int n) ? n : d; public static void SetInt(string k, int n) => v[k] = n; public static void Save() { } }
    public enum RuntimeInitializeLoadType { SubsystemRegistration, AfterSceneLoad }
    [AttributeUsage(AttributeTargets.Method)] public class RuntimeInitializeOnLoadMethodAttribute : Attribute { public readonly RuntimeInitializeLoadType When; public RuntimeInitializeOnLoadMethodAttribute(RuntimeInitializeLoadType w) { When = w; } }

    public class Texture2D : Object { public static readonly Texture2D whiteTexture = new Texture2D(); }
    public enum ScaleMode { StretchToFill } public enum FontStyle { Bold } public enum TextClipping { Overflow } public enum TextAnchor { MiddleLeft, MiddleCenter, MiddleRight }
    public class GUIStyleState { public Color textColor; }
    public class GUIStyle { public TextAnchor alignment; public FontStyle fontStyle; public TextClipping clipping; public bool wordWrap; public int fontSize; public GUIStyleState normal = new GUIStyleState(); public GUIStyle() { } public GUIStyle(GUIStyle o) { alignment = o.alignment; fontStyle = o.fontStyle; clipping = o.clipping; } }
    public enum EventType { Repaint } public class Event { public static readonly Event current = new Event(); public EventType type; }
    public static class GUI
    {
        public static readonly List<object[]> Commands = new List<object[]>();
        public static void DrawTexture(Rect r, Texture2D t, ScaleMode m, bool blend, float aspect, Color c, float border, float round) => Commands.Add(new object[] { r.x, r.y, r.width, r.height, c.r, c.g, c.b, c.a, border, round });
        public static void Label(Rect r, string s, GUIStyle g) => Commands.Add(new object[] { r.x, r.y, r.width, r.height, g.normal.textColor.r, g.normal.textColor.g, g.normal.textColor.b, g.normal.textColor.a, g.fontSize, (int)g.alignment, s });
    }
}
namespace UnityEngine.Rendering { public enum ShadowCastingMode { Off, On } public enum AmbientMode { Trilight } public enum IndexFormat { UInt16, UInt32 } }
