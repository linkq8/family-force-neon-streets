// Draws the frames written by Preview.cs with three.js in headless Chromium.
// Usage: node view.js three.module.js framesDir outDir [scale] [shard shards]
// This is a stand-in for Unity's renderer: framing, shapes and motion are exact, light is close.
const fs = require('fs'), path = require('path'), http = require('http');
const { chromium } = require('playwright');
const [three, dir, out, scale = '1', shard = '0', shards = '1'] = process.argv.slice(2);

const page = `<!doctype html><style>body{margin:0;background:#000}canvas{position:absolute;left:0;top:0}</style><canvas id=a></canvas><canvas id=b></canvas>
<script type=module>
import * as T from '/three.js';
const list = await (await fetch('/meshes.json')).json();
const geo = list.map(m => { const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(m.v, 3)); g.setAttribute('normal', new T.Float32BufferAttribute(m.n, 3)); g.setIndex(m.t); return g; });
const gl = new T.WebGLRenderer({ canvas: document.getElementById('a'), antialias: true, preserveDrawingBuffer: true });
gl.toneMapping = T.NoToneMapping; gl.shadowMap.enabled = true; gl.shadowMap.type = T.PCFShadowMap;
const mats = new Map(), scene = new T.Scene(), world = new T.Group(); world.scale.z = -1; scene.add(world);   // Unity is left-handed.
const tint = c => new T.Color().setRGB(c[0], c[1], c[2], T.SRGBColorSpace);
function material(i) {
  const key = i.kind + i.color + i.glow; let m = mats.get(key); if (m) return m;
  if (i.kind === 'Clear') m = new T.MeshBasicMaterial({ color: tint(i.color), transparent: true, opacity: i.color[3], depthWrite: false, side: T.DoubleSide });
  else { m = new T.MeshStandardMaterial({ color: tint(i.color), roughness: .72, metalness: 0 }); if (i.glow) m.emissive = new T.Color(i.glow[0], i.glow[1], i.glow[2]); }
  mats.set(key, m); return m;
}
window.draw = async name => {
  const f = await (await fetch('/' + name + '.json')).json(), k = ${scale};
  gl.setPixelRatio(k); gl.setSize(f.width, f.height);
  world.clear(); for (const l of scene.children.filter(x => x !== world)) scene.remove(l);
  scene.background = tint(f.camera.back); scene.fog = new T.Fog(tint(f.fog), f.fogFrom, f.fogTo);
  for (const i of f.items) {
    const m = new T.Mesh(geo[i.mesh], material(i)), a = i.at; m.matrixAutoUpdate = false;
    m.matrix.set(a[0], a[3], a[6], a[9], a[1], a[4], a[7], a[10], a[2], a[5], a[8], a[11], 0, 0, 0, 1);
    m.castShadow = i.shadow && i.kind !== 'Clear'; m.receiveShadow = i.kind !== 'Clear'; world.add(m);
  }
  const c = f.camera, cam = new T.PerspectiveCamera(c.fov, f.width / f.height, c.near, c.far);
  cam.position.set(c.at[0], c.at[1], -c.at[2]); cam.up.set(c.up[0], c.up[1], -c.up[2]); cam.lookAt(c.at[0] + c.look[0], c.at[1] + c.look[1], -c.at[2] - c.look[2]);
  scene.add(new T.HemisphereLight(tint(f.sky), tint(f.ground), Math.PI));
  for (const l of f.lights) {
    const d = new T.DirectionalLight(tint(l.color), l.power * Math.PI); d.target.position.set(c.at[0], 0, 0);
    d.position.set(c.at[0] - l.look[0] * 15, -l.look[1] * 15, l.look[2] * 15);
    if (l.shadow) { d.castShadow = true; d.shadow.mapSize.set(2048, 2048); const s = d.shadow.camera; s.left = -8; s.right = 8; s.top = 6; s.bottom = -6; s.far = 40; d.shadow.bias = -.0008; d.shadow.normalBias = .015; }
    scene.add(d, d.target);
  }
  gl.render(scene, cam);
  if (gl.getContext().isContextLost()) throw new Error('graphics context lost: use fewer PREVIEW_SHARDS');
  const b = document.getElementById('b'); b.width = f.width * k; b.height = f.height * k; b.style.width = f.width + 'px'; const g = b.getContext('2d'); g.scale(k, k);
  const css = (q, n) => 'rgba(' + [0, 1, 2].map(j => Math.round(q[n + j] * 255)) + ',' + q[n + 3] + ')';
  for (const q of f.gui) {
    if (q.length === 10) {
      const [x, y, w, h] = q, border = q[8]; g.beginPath(); g.roundRect(x, y, w, h, Math.max(0, Math.min(q[9], w / 2, h / 2)));
      if (border > 0) { g.save(); g.clip(); g.lineWidth = border * 2; g.strokeStyle = css(q, 4); g.stroke(); g.restore(); } else { g.fillStyle = css(q, 4); g.fill(); }
    } else {
      g.font = 'bold ' + q[8] + 'px Arial, Liberation Sans, sans-serif'; g.textBaseline = 'middle'; g.textAlign = ['left', 'center', 'right'][q[9]]; g.fillStyle = css(q, 4);
      g.fillText(q[10], q[0] + [0, q[2] / 2, q[2]][q[9]], q[1] + q[3] / 2);
    }
  }
  return gl.info.render.calls;
};
window.ready = true;
</script>`;
(async () => {
  fs.mkdirSync(out, { recursive: true });
  const server = http.createServer((q, r) => {
    const n = path.basename(q.url);
    if (q.url === '/') { r.setHeader('content-type', 'text/html'); r.end(page); }
    else if (q.url === '/three.js') { r.setHeader('content-type', 'text/javascript'); r.end(fs.readFileSync(three)); }
    else if (n.endsWith('.json') && fs.existsSync(path.join(dir, n))) r.end(fs.readFileSync(path.join(dir, n)));
    else { r.statusCode = 404; r.end(); }
  }).listen(0, '127.0.0.1', async () => {
    const stop = e => { console.error(String(e.message || e)); process.exit(1); }; process.on('unhandledRejection', stop);
    const b = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
    const names = fs.readdirSync(dir).filter(n => n.endsWith('.json') && n !== 'meshes.json').sort().map(n => n.slice(0, -5)).filter((_, i) => i % shards == shard);
    const first = JSON.parse(fs.readFileSync(path.join(dir, names[0] + '.json')));
    const p = await b.newPage({ viewport: { width: first.width, height: first.height }, deviceScaleFactor: +scale });
    p.on('pageerror', e => { console.error('PAGE', e.message); process.exitCode = 1; });
    await p.goto('http://127.0.0.1:' + server.address().port + '/'); await p.waitForFunction('window.ready', null, { timeout: 60000 });
    for (const n of names) { const calls = await p.evaluate(x => draw(x), n); await p.screenshot(names.length < 60 ? { path: path.join(out, n + '.png') } : { path: path.join(out, n + '.jpg'), type: 'jpeg', quality: 93 }); if (names.length < 40) console.log(n, 'drawCalls', calls); }
    await b.close(); server.close();
  });
})();
