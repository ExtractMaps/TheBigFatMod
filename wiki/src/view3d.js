// Draws a layout in 3D. Drag it sideways to turn it, and point at a block to see its name.
let LAYOUTS = null, ATLAS = null;
const layoutsReady = fetch('layouts.json').then(r => r.json()).then(d => (LAYOUTS = d));

class View3D {
  constructor(canvas, name, {outline = true, onPick, onPoint, zoom = 1} = {}) {
    Object.assign(this, {canvas, outline, zoom, yaw: .62, pitch: .5, layout: LAYOUTS.layouts[name]});
    this.renderer = new THREE.WebGLRenderer({canvas, antialias: true, alpha: true});
    this.renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
    this.scene = new THREE.Scene();
    this.camera = new THREE.OrthographicCamera(-1, 1, 1, -1, -100, 100);
    if (!ATLAS) {
      ATLAS = new THREE.TextureLoader().load('img/blocks.png', () => View3D.all.forEach(v => v.draw()));
      ATLAS.magFilter = ATLAS.minFilter = THREE.NearestFilter;
      ATLAS.generateMipmaps = false;
    }
    const all = this.layout.steps.flatMap(s => s[1]);
    const low = [0, 1, 2].map(i => Math.min(...all.map(b => b[i]))), high = [0, 1, 2].map(i => Math.max(...all.map(b => b[i])) + 1);
    this.centre = low.map((v, i) => (v + high[i]) / 2);
    this.size = low.map((v, i) => high[i] - v);
    this.show(this.layout.steps.length - 1);
    let from = null, moved = 0;
    canvas.addEventListener('pointerdown', e => { from = [e.clientX, e.clientY]; moved = 0; });
    canvas.addEventListener('pointermove', e => {
      if (from && e.buttons) {
        const dx = e.clientX - from[0], dy = e.clientY - from[1];
        moved += Math.abs(dx) + Math.abs(dy);
        if (moved > 6 && !canvas.hasPointerCapture(e.pointerId)) canvas.setPointerCapture(e.pointerId);
        this.turn(-dx * .01, e.pointerType === 'mouse' ? dy * .008 : 0);
        from = [e.clientX, e.clientY];
      } else onPoint?.(this.at(e));
    });
    canvas.addEventListener('pointerup', e => { from = null; if (moved < 6) onPick?.(this.at(e), e); });
    canvas.addEventListener('pointercancel', () => (from = null));
    canvas.addEventListener('pointerleave', () => onPoint?.(null));
    this.watch = new ResizeObserver(() => this.draw());
    this.watch.observe(canvas);
    View3D.all.add(this);
  }
  turn(yaw, pitch = 0) {
    this.yaw += yaw;
    this.pitch = Math.max(.1, Math.min(1.35, this.pitch + pitch));
    this.draw();
  }
  show(step) {
    const last = step === this.layout.steps.length - 1, blocks = new Map();
    this.layout.steps.slice(0, step + 1).forEach(([, list], i) => list.forEach(b => blocks.set(b.slice(0, 3).join(), [...b, i])));
    this.blocks = [...blocks.values()];
    const solid = {p: [], u: [], c: []}, clear = {p: [], u: [], c: []};
    for (const b of this.blocks) {
      for (const [shade, c, uv, glass] of LAYOUTS.shapes[last ? b[4] : b[3]]) {
        const to = glass ? clear : solid;
        for (const k of [0, 1, 2, 0, 2, 3]) {
          to.p.push(c[k * 3] + b[0], c[k * 3 + 1] + b[1], c[k * 3 + 2] + b[2]);
          to.u.push(uv[k * 2], uv[k * 2 + 1]);
          to.c.push(shade, shade, shade);
        }
      }
    }
    this.empty();
    [solid, clear].forEach((g, i) => {
      if (!g.p.length) return;
      const geo = new THREE.BufferGeometry();
      geo.setAttribute('position', new THREE.Float32BufferAttribute(g.p, 3));
      geo.setAttribute('uv', new THREE.Float32BufferAttribute(g.u, 2));
      geo.setAttribute('color', new THREE.Float32BufferAttribute(g.c, 3));
      const mesh = new THREE.Mesh(geo, new THREE.MeshBasicMaterial({map: ATLAS, vertexColors: true, side: THREE.DoubleSide, alphaTest: .05, transparent: i === 1, depthWrite: i === 0}));
      mesh.renderOrder = i;
      this.scene.add(mesh);
    });
    if (this.outline && step > 0) {
      const p = [], e = .01;
      for (const b of this.blocks.filter(b => b[6] === step)) {
        const q = (x, y, z) => [b[0] + (x ? 1 + e : -e), b[1] + (y ? 1 + e : -e), b[2] + (z ? 1 + e : -e)];
        for (const [i, j] of [[0, 0], [0, 1], [1, 0], [1, 1]]) p.push(...q(0, i, j), ...q(1, i, j), ...q(i, 0, j), ...q(i, 1, j), ...q(i, j, 0), ...q(i, j, 1));
      }
      const geo = new THREE.BufferGeometry();
      geo.setAttribute('position', new THREE.Float32BufferAttribute(p, 3));
      this.scene.add(new THREE.LineSegments(geo, new THREE.LineBasicMaterial({color: 0xd2521f})));
    }
    this.draw();
  }
  empty() {
    for (const m of [...this.scene.children]) { this.scene.remove(m); m.geometry.dispose(); m.material.dispose(); }
  }
  draw() {
    const w = this.canvas.clientWidth, h = this.canvas.clientHeight;
    if (!w || !h) return;
    this.renderer.setSize(w, h, false);
    const [sx, sy, sz] = this.size, flat = Math.hypot(sx, sz);
    const tall = sy * Math.cos(this.pitch) + flat * Math.sin(this.pitch);
    const half = Math.max(tall / 2, flat / 2 * h / w) * 1.14 / this.zoom;
    Object.assign(this.camera, {left: -half * w / h, right: half * w / h, top: half, bottom: -half});
    this.camera.updateProjectionMatrix();
    const c = new THREE.Vector3(...this.centre);
    this.camera.position.set(Math.sin(this.yaw) * Math.cos(this.pitch), Math.sin(this.pitch), Math.cos(this.yaw) * Math.cos(this.pitch)).multiplyScalar(20).add(c);
    this.camera.lookAt(c);
    this.camera.updateMatrixWorld();
    this.renderer.render(this.scene, this.camera);
  }
  at(e) {
    const r = this.canvas.getBoundingClientRect(), ray = new THREE.Raycaster(), hit = new THREE.Vector3();
    ray.setFromCamera({x: (e.clientX - r.left) / r.width * 2 - 1, y: 1 - (e.clientY - r.top) / r.height * 2}, this.camera);
    let best = null, near = Infinity;
    for (const b of this.blocks) {
      const box = new THREE.Box3(new THREE.Vector3(b[0], b[1], b[2]), new THREE.Vector3(b[0] + 1, b[1] + 1, b[2] + 1));
      if (ray.ray.intersectBox(box, hit)) {
        const d = hit.distanceTo(ray.ray.origin);
        if (d < near) { near = d; best = b[5]; }
      }
    }
    return best;
  }
  stop() {
    this.watch.disconnect();
    this.empty();
    this.renderer.dispose();
    this.renderer.forceContextLoss();
    View3D.all.delete(this);
  }
}
View3D.all = new Set();
