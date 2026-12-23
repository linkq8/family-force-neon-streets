using System.Collections.Generic;
using UnityEngine;

namespace NeonStreets
{
    /// <summary>Arena units to metres. The core works in Neon's 1280 x 720 arena, where a lane
    /// step on screen is foreshortened by 1.55 (the same factor its walk cycle uses).</summary>
    public static class Arena
    {
        public const float Metre = .0074f;
        public const float Depth = 1.55f;
        public const float Middle = 530;
        public const float Width = 1280;
        /// <summary>World scroll of the encounter, so the street itself never moves.</summary>
        public static float Scroll;

        public static Vector3 At(float x, float lane, float height = 0) =>
            new Vector3((Scroll + x) * Metre, height * Metre, (Middle - lane) * Depth * Metre);
        /// <summary>Same mapping for fixed scenery, in panorama coordinates.</summary>
        public static Vector3 Fixed(float x, float lane, float height = 0) =>
            new Vector3(x * Metre, height * Metre, (Middle - lane) * Depth * Metre);
    }

    /// <summary>Placeholder parts: a few generated meshes and three materials. Nothing here is
    /// final art. Meshes are built in code so no collider or physics module is needed.</summary>
    public static class Kit
    {
        static readonly Dictionary<string, Mesh> meshes = new Dictionary<string, Mesh>();
        static readonly Dictionary<string, Material> materials = new Dictionary<string, Material>();
        static readonly int BaseColor = Shader.PropertyToID("_BaseColor");
        static readonly int EmissionColor = Shader.PropertyToID("_EmissionColor");

        // The caches outlive a play session when domain reload is off.
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.SubsystemRegistration)]
        static void Reset() { meshes.Clear(); materials.Clear(); }

        public static Color Hex(uint rgb, float alpha = 1) =>
            new Color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha);

        static Material Copy(string file, Color color)
        {
            var m = new Material(Resources.Load<Material>("Materials/" + file));
            m.SetColor(BaseColor, color);
            return m;
        }
        public static Material Solid(uint rgb) => Shared("s" + rgb, () => Copy("Solid", Hex(rgb)));
        /// <summary>Lit surface that also shines in the dark, for lamps, visors and signs.</summary>
        public static Material Glow(uint rgb, float power = 1.4f) => Shared("g" + rgb + "/" + power, () =>
        {
            var m = Copy("Glow", Hex(rgb));
            var c = Hex(rgb).linear * power; c.a = 1;
            m.SetColor(EmissionColor, c);
            return m;
        });
        public static Material Clear(uint rgb, float alpha) => Shared("c" + rgb + "/" + alpha, () => Copy("Clear", Hex(rgb, alpha)));
        /// <summary>An effect owns its material, because it fades.</summary>
        public static Material OwnClear(uint rgb) => Copy("Clear", Hex(rgb));
        public static void Tint(Material m, Color c) => m.SetColor(BaseColor, c);

        static Material Shared(string key, System.Func<Material> make)
        {
            if (!materials.TryGetValue(key, out var m) || m == null) materials[key] = m = make();
            return m;
        }

        public static Transform Group(string name, Transform parent)
        {
            var t = new GameObject(name).transform;
            t.SetParent(parent, false);
            return t;
        }
        public static Transform Part(string name, Transform parent, Mesh mesh, Material material,
            Vector3 position, Vector3 scale, Vector3 euler = default, bool shadow = true)
        {
            var go = new GameObject(name);
            var t = go.transform;
            t.SetParent(parent, false);
            t.localPosition = position; t.localScale = scale; t.localRotation = Quaternion.Euler(euler);
            go.AddComponent<MeshFilter>().sharedMesh = mesh;
            var r = go.AddComponent<MeshRenderer>();
            r.sharedMaterial = material;
            r.shadowCastingMode = shadow ? UnityEngine.Rendering.ShadowCastingMode.On : UnityEngine.Rendering.ShadowCastingMode.Off;
            return t;
        }
        public static Transform Box(string name, Transform parent, Material m, Vector3 at, Vector3 size, Vector3 euler = default) =>
            Part(name, parent, Cube, m, at, size, euler);
        public static Transform Ball(string name, Transform parent, Material m, Vector3 at, Vector3 size) =>
            Part(name, parent, Sphere, m, at, size);

        /// <summary>Merges still scenery into one mesh per material, which saves a phone about a
        /// hundred draw calls in each of the picture and shadow passes.</summary>
        public static void Bake(Transform root)
        {
            var groups = new Dictionary<Material, Builder>();
            foreach (var r in root.GetComponentsInChildren<MeshRenderer>())
            {
                if (!groups.TryGetValue(r.sharedMaterial, out var b)) groups[r.sharedMaterial] = b = new Builder();
                b.Append(r.GetComponent<MeshFilter>().sharedMesh, r.transform);
                r.gameObject.SetActive(false); Object.Destroy(r.gameObject);
            }
            foreach (var g in groups)
            {
                var go = new GameObject("Baked"); go.transform.SetParent(root, false);
                go.AddComponent<MeshFilter>().sharedMesh = g.Value.Make("Baked");
                go.AddComponent<MeshRenderer>().sharedMaterial = g.Key;
            }
        }

        // ---- meshes ----
        sealed class Builder
        {
            readonly List<Vector3> v = new List<Vector3>(), n = new List<Vector3>();
            readonly List<int> t = new List<int>();
            public int Add(Vector3 p, Vector3 normal) { v.Add(p); n.Add(normal); return v.Count - 1; }
            public void Append(Mesh mesh, Transform at)
            {
                int start = v.Count; var s = at.localScale; var turn = at.rotation;
                foreach (var p in mesh.vertices) v.Add(at.TransformPoint(p));
                // Only leaf parts are scaled, so a normal needs the inverse of its own scale.
                foreach (var d in mesh.normals) n.Add((turn * new Vector3(d.x / s.x, d.y / s.y, d.z / s.z)).normalized);
                foreach (int i in mesh.triangles) t.Add(start + i);
            }
            public void Face(int a, int b, int c) { t.Add(a); t.Add(b); t.Add(c); }
            public void Quad(Vector3 a, Vector3 b, Vector3 c, Vector3 d, Vector3 normal)
            {
                int i = Add(a, normal); Add(b, normal); Add(c, normal); Add(d, normal);
                Face(i, i + 1, i + 2); Face(i, i + 2, i + 3);
            }
            /// <summary>Rings of points from bottom to top, each (radius, height, normal slope).</summary>
            public void Lathe(IList<Vector3> profile, int sides)
            {
                int start = v.Count;
                foreach (var p in profile)
                    for (int i = 0; i <= sides; i++)
                    {
                        float a = i * Mathf.PI * 2 / sides, c = Mathf.Cos(a), s = Mathf.Sin(a);
                        float flat = Mathf.Sqrt(Mathf.Max(0, 1 - p.z * p.z));
                        Add(new Vector3(c * p.x, p.y, s * p.x), new Vector3(c * flat, p.z, s * flat));
                    }
                for (int r = 0; r + 1 < profile.Count; r++)
                    for (int i = 0; i < sides; i++)
                    {
                        int a = start + r * (sides + 1) + i, b = a + sides + 1;
                        Face(a, b, a + 1); Face(a + 1, b, b + 1);
                    }
            }
            public Mesh Make(string name)
            {
                var m = new Mesh { name = name };
                if (v.Count > 65535) m.indexFormat = UnityEngine.Rendering.IndexFormat.UInt32;
                m.SetVertices(v); m.SetNormals(n); m.SetTriangles(t, 0);
                m.RecalculateBounds();
                return m;
            }
        }
        static Mesh Get(string key, System.Action<Builder> fill)
        {
            if (meshes.TryGetValue(key, out var m) && m != null) return m;
            var b = new Builder(); fill(b);
            return meshes[key] = b.Make(key);
        }

        public static Mesh Cube => Get("cube", b =>
        {
            float h = .5f;
            b.Quad(new Vector3(-h, -h, -h), new Vector3(-h, h, -h), new Vector3(h, h, -h), new Vector3(h, -h, -h), Vector3.back);
            b.Quad(new Vector3(h, -h, h), new Vector3(h, h, h), new Vector3(-h, h, h), new Vector3(-h, -h, h), Vector3.forward);
            b.Quad(new Vector3(-h, h, -h), new Vector3(-h, h, h), new Vector3(h, h, h), new Vector3(h, h, -h), Vector3.up);
            b.Quad(new Vector3(-h, -h, h), new Vector3(-h, -h, -h), new Vector3(h, -h, -h), new Vector3(h, -h, h), Vector3.down);
            b.Quad(new Vector3(h, -h, -h), new Vector3(h, h, -h), new Vector3(h, h, h), new Vector3(h, -h, h), Vector3.right);
            b.Quad(new Vector3(-h, -h, h), new Vector3(-h, h, h), new Vector3(-h, h, -h), new Vector3(-h, -h, -h), Vector3.left);
        });
        public static Mesh Sphere => Capsule(.5f, 0);
        /// <summary>Standing capsule centred on the origin. Length excludes the caps.</summary>
        public static Mesh Capsule(float radius, float length) => Get($"capsule{radius:0.000}/{length:0.000}", b =>
        {
            var p = new List<Vector3>();
            const int caps = 5;
            for (int i = 0; i <= caps; i++)
            {
                float a = (i / (float)caps - 1) * Mathf.PI / 2;
                p.Add(new Vector3(Mathf.Cos(a) * radius, Mathf.Sin(a) * radius - length / 2, Mathf.Sin(a)));
            }
            for (int i = 0; i <= caps; i++)
            {
                float a = i / (float)caps * Mathf.PI / 2;
                p.Add(new Vector3(Mathf.Cos(a) * radius, Mathf.Sin(a) * radius + length / 2, Mathf.Sin(a)));
            }
            b.Lathe(p, 14);
        });
        /// <summary>Unit cylinder or cone frustum: height 1, bottom diameter 1.</summary>
        public static Mesh Tube(float top = 1) => Get($"tube{top:0.00}", b =>
        {
            b.Lathe(new[] { new Vector3(0, -.5f, -1), new Vector3(.5f, -.5f, -1) }, 18);
            b.Lathe(new[] { new Vector3(.5f, -.5f, 0), new Vector3(.5f * top, .5f, 0) }, 18);
            if (top > 0) b.Lathe(new[] { new Vector3(.5f * top, .5f, 1), new Vector3(0, .5f, 1) }, 18);
        });
        /// <summary>Flat ring on the ground, outer diameter 1.</summary>
        public static Mesh Ring(float inner) => Get($"ring{inner:0.00}", b =>
            b.Lathe(new[] { new Vector3(.5f, 0, 1), new Vector3(.5f * inner, 0, 1) }, 36));
        public static Mesh Disc => Ring(0);
    }
}
