import * as THREE from 'three';

type ParticleKind = 'snowflake' | 'shard' | 'sparkle' | 'frost_mist' | 'charge_mote';

interface IceParticle {
  kind: ParticleKind;
  mesh: THREE.Mesh;
  vx: number;
  vy: number;
  vz: number;
  startX: number;
  startY: number;
  startZ: number;
  targetX: number;
  targetY: number;
  targetZ: number;
  orbitAngle: number;
  orbitRadius: number;
  age: number;
  life: number;
  baseScale: number;
  spinSpeed: number;
  gravity: boolean;
  baseOpacity: number;
}

interface TowerChargeVisual {
  core: THREE.Mesh;
  ring: THREE.Mesh;
  light: THREE.PointLight;
}

const MAX_PARTICLES = 240;
const PALETTE_HEX = [0x24e0ff, 0x78c8ff, 0xecfbff] as const;

/**
 * Sistem animasi serangan & VFX bertema Fantasy Ice Magic untuk Crystal Frost Tower (Web Three.js):
 * - Emissive charging glow & energy motes berkumpul ke kristal utama hanya saat menyerang
 * - Proyektil kristal es tajam berputar + 2 kristal kecil pengorbit + jejak bunga salju & sparkle
 * - Ledakan pecahan kristal + bunga salju 6-kelopak + frost mist lembut dengan smooth fade-out.
 */
export class CrystalFrostVfxWeb3D {
  private readonly scene: THREE.Scene;
  private readonly snowflakeGeo: THREE.BufferGeometry;
  private readonly shardGeo: THREE.BufferGeometry;
  private readonly sparkleGeo: THREE.BufferGeometry;
  private readonly mistGeo: THREE.PlaneGeometry;
  private readonly mistTexture: THREE.CanvasTexture;
  private readonly projOuterMat: THREE.MeshBasicMaterial;
  private readonly projCoreMat: THREE.MeshBasicMaterial;
  private readonly orbitMiniMat: THREE.MeshBasicMaterial;

  private readonly particles: IceParticle[] = [];
  private readonly towerAuras = new Map<number, TowerChargeVisual>();
  private trailAccum = 0;
  private globalTime = 0;

  constructor(scene: THREE.Scene) {
    this.scene = scene;
    this.snowflakeGeo = this.buildSnowflakeFlowerGeometry();
    this.shardGeo = new THREE.OctahedronGeometry(0.11, 0);
    this.shardGeo.scale(0.68, 1.65, 0.68);
    this.sparkleGeo = new THREE.OctahedronGeometry(0.065, 0);
    this.mistGeo = new THREE.PlaneGeometry(1.0, 1.0);
    this.mistTexture = this.createSoftMistTexture();

    this.projOuterMat = new THREE.MeshBasicMaterial({
      color: 0x3be6ff,
      transparent: true,
      opacity: 0.92,
      blending: THREE.AdditiveBlending,
      depthWrite: false,
    });
    this.projCoreMat = new THREE.MeshBasicMaterial({
      color: 0xf2fdff,
      transparent: true,
      opacity: 0.98,
    });
    this.orbitMiniMat = new THREE.MeshBasicMaterial({
      color: 0x8ae8ff,
      transparent: true,
      opacity: 0.92,
      blending: THREE.AdditiveBlending,
      depthWrite: false,
    });
  }

  /**
   * Membangun geometri Bunga Salju 6-Kelopak (Snowflake / Ice Flower):
   * 3 bilah berlian bersilangan 60 derajat + cabang kelopak es di tiap lengan.
   */
  private buildSnowflakeFlowerGeometry(): THREE.BufferGeometry {
    const positions: number[] = [];
    const pushTri = (
      ax: number, ay: number,
      bx: number, by: number,
      cx: number, cy: number
    ) => {
      positions.push(ax, ay, 0, bx, by, 0, cx, cy, 0);
    };

    const armLen = 0.25;
    const armHalfW = 0.046;
    for (let k = 0; k < 3; k++) {
      const ang = (k * Math.PI) / 3;
      const cos = Math.cos(ang);
      const sin = Math.sin(ang);
      const px = -sin * armHalfW;
      const py = cos * armHalfW;

      pushTri(cos * armLen, sin * armLen, px, py, -px, -py);
      pushTri(-cos * armLen, -sin * armLen, -px, -py, px, py);

      for (const dir of [-1, 1]) {
        const baseR = dir * armLen * 0.52;
        for (const side of [-1, 1]) {
          const branchAng = ang + side * ((42 * Math.PI) / 180);
          const bx = cos * baseR + Math.cos(branchAng) * (dir * 0.11);
          const by = sin * baseR + Math.sin(branchAng) * (dir * 0.11);
          pushTri(
            cos * baseR,
            sin * baseR,
            bx,
            by,
            cos * (baseR + dir * 0.052),
            sin * (baseR + dir * 0.052)
          );
        }
      }
    }

    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.Float32BufferAttribute(positions, 3));
    geo.computeVertexNormals();
    return geo;
  }

  private createSoftMistTexture(): THREE.CanvasTexture {
    const canvas = document.createElement('canvas');
    canvas.width = 64;
    canvas.height = 64;
    const ctx = canvas.getContext('2d')!;
    const grad = ctx.createRadialGradient(32, 32, 2, 32, 32, 31);
    grad.addColorStop(0.0, 'rgba(220, 250, 255, 0.90)');
    grad.addColorStop(0.45, 'rgba(110, 215, 255, 0.52)');
    grad.addColorStop(1.0, 'rgba(60, 180, 255, 0.0)');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 64, 64);
    const tex = new THREE.CanvasTexture(canvas);
    tex.needsUpdate = true;
    return tex;
  }

  public clear(): void {
    for (const p of this.particles) {
      this.scene.remove(p.mesh);
      (p.mesh.material as THREE.Material).dispose();
    }
    this.particles.length = 0;
    for (const aura of this.towerAuras.values()) {
      this.scene.remove(aura.core);
      this.scene.remove(aura.ring);
      this.scene.remove(aura.light);
    }
    this.towerAuras.clear();
  }

  private spawnParticle(p: IceParticle): void {
    if (this.particles.length >= MAX_PARTICLES) {
      const oldest = this.particles.shift()!;
      this.scene.remove(oldest.mesh);
      (oldest.mesh.material as THREE.Material).dispose();
    }
    this.scene.add(p.mesh);
    this.particles.push(p);
  }

  /**
   * Mengatur glow emissive cyan-putih pada mesh kristal utama tower_crystal.blend
   * serta menampilkan aura inti charging HANYA saat tower sedang menyerang (glow > 0).
   */
  public syncTowerCharge(
    towerId: number,
    towerGroup: THREE.Group,
    wx: number,
    crownY: number,
    wz: number,
    chargeGlow: number
  ): void {
    const g = Math.max(0, Math.min(1.4, chargeGlow));
    towerGroup.traverse((obj) => {
      const mesh = obj as THREE.Mesh;
      if (!mesh.isMesh || !mesh.userData.isMainIceCrystal) return;
      const mats = Array.isArray(mesh.material) ? mesh.material : [mesh.material];
      for (const m of mats) {
        const std = m as THREE.MeshStandardMaterial;
        if (std && std.emissive) {
          // Diam: emissive lembut; Charging/Menembak: bersinar biru cyan dan putih terang
          std.emissive.setRGB(
            Math.min(1, 0.08 + 0.78 * g),
            Math.min(1, 0.42 + 0.56 * g),
            Math.min(1, 0.62 + 0.38 * g)
          );
          std.emissiveIntensity = 0.42 + g * 2.15;
        }
      }
      // Kristal hanya berputar mulus di tempat tanpa loncat vertikal
      if (typeof mesh.userData.baseLocalY === 'number') {
        mesh.position.y = mesh.userData.baseLocalY;
      }
      mesh.rotation.set(0, this.globalTime * 1.2 + towerId * 0.7, 0);
    });

    if (g <= 0.02) {
      const existing = this.towerAuras.get(towerId);
      if (existing) {
        existing.core.visible = false;
        existing.ring.visible = false;
        existing.light.intensity = 0;
      }
      return;
    }

    let aura = this.towerAuras.get(towerId);
    if (!aura) {
      const core = new THREE.Mesh(
        new THREE.SphereGeometry(0.24, 12, 10),
        new THREE.MeshBasicMaterial({
          color: 0xdffbff,
          transparent: true,
          opacity: 0.75,
          blending: THREE.AdditiveBlending,
          depthWrite: false,
        })
      );
      const ring = new THREE.Mesh(
        new THREE.RingGeometry(0.28, 0.48, 24),
        new THREE.MeshBasicMaterial({
          color: 0x3be6ff,
          transparent: true,
          opacity: 0.75,
          side: THREE.DoubleSide,
          blending: THREE.AdditiveBlending,
          depthWrite: false,
        })
      );
      const light = new THREE.PointLight(0x4be8ff, 0, 5.2);
      this.scene.add(core);
      this.scene.add(ring);
      this.scene.add(light);
      aura = { core, ring, light };
      this.towerAuras.set(towerId, aura);
    }

    aura.core.visible = true;
    aura.ring.visible = true;
    const pulse = 0.65 + 0.65 * Math.min(1, g) + 0.12 * Math.sin(this.globalTime * 24);
    aura.core.position.set(wx, crownY, wz);
    aura.core.scale.setScalar(pulse);
    (aura.core.material as THREE.MeshBasicMaterial).opacity = Math.min(0.85, g * 0.75);

    const ringScale = Math.max(0.45, 1.35 - Math.min(1, g) * 0.75);
    aura.ring.position.set(wx, crownY, wz);
    aura.ring.rotation.set(Math.PI / 2.6, this.globalTime * 4.2, 0);
    aura.ring.scale.setScalar(ringScale);
    (aura.ring.material as THREE.MeshBasicMaterial).opacity = Math.min(0.82, g * 0.7);

    aura.light.position.set(wx, crownY + 0.15, wz);
    aura.light.intensity = g * 2.6;
  }

  public pruneRemovedTowers(activeIds: Set<number>): void {
    for (const [id, aura] of this.towerAuras) {
      if (!activeIds.has(id)) {
        this.scene.remove(aura.core);
        this.scene.remove(aura.ring);
        this.scene.remove(aura.light);
        (aura.core.material as THREE.Material).dispose();
        (aura.ring.material as THREE.Material).dispose();
        this.towerAuras.delete(id);
      }
    }
  }

  /**
   * Step 1-2: Energi es berkumpul ke kristal utama selama charging.
   */
  public emitChargingEnergy(cx: number, cy: number, cz: number, dt: number): void {
    if (Math.random() > dt * 26) return;
    const isFlake = Math.random() < 0.36;
    const color = PALETTE_HEX[Math.floor(Math.random() * PALETTE_HEX.length)];
    const mat = new THREE.MeshBasicMaterial({
      color,
      transparent: true,
      opacity: 0.9,
      side: THREE.DoubleSide,
      blending: THREE.AdditiveBlending,
      depthWrite: false,
    });
    const mesh = new THREE.Mesh(isFlake ? this.snowflakeGeo : this.sparkleGeo, mat);
    const angle = Math.random() * Math.PI * 2;
    const radius = 0.48 + Math.random() * 0.36;
    const sy = cy + (Math.random() - 0.45) * 0.65;
    const sx = cx + Math.cos(angle) * radius;
    const sz = cz + Math.sin(angle) * radius;
    mesh.position.set(sx, sy, sz);

    this.spawnParticle({
      kind: 'charge_mote',
      mesh,
      vx: 0,
      vy: 0,
      vz: 0,
      startX: sx,
      startY: sy,
      startZ: sz,
      targetX: cx,
      targetY: cy,
      targetZ: cz,
      orbitAngle: angle,
      orbitRadius: radius,
      age: 0,
      life: 0.28,
      baseScale: isFlake ? 0.58 : 0.95,
      spinSpeed: 3.5 + Math.random() * 2.5,
      gravity: false,
      baseOpacity: 0.92,
    });
  }

  /**
   * Step 3: Kilatan partikel cyan & putih saat kristal menembakkan proyektil es.
   */
  public emitCastBurst(cx: number, cy: number, cz: number): void {
    for (let i = 0; i < 6; i++) {
      const isFlake = i % 2 === 0;
      const color = PALETTE_HEX[i % PALETTE_HEX.length];
      const mat = new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.95,
        side: THREE.DoubleSide,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
      });
      const mesh = new THREE.Mesh(isFlake ? this.snowflakeGeo : this.sparkleGeo, mat);
      mesh.position.set(cx, cy, cz);
      const ang = (i / 6) * Math.PI * 2 + (Math.random() - 0.5) * 0.35;
      const spd = 0.8 + Math.random() * 0.8;
      this.spawnParticle({
        kind: isFlake ? 'snowflake' : 'sparkle',
        mesh,
        vx: Math.cos(ang) * spd,
        vy: 0.2 + Math.random() * 0.65,
        vz: Math.sin(ang) * spd,
        startX: cx,
        startY: cy,
        startZ: cz,
        targetX: cx,
        targetY: cy,
        targetZ: cz,
        orbitAngle: ang,
        orbitRadius: 0,
        age: 0,
        life: 0.36,
        baseScale: isFlake ? 0.68 : 1.0,
        spinSpeed: (Math.random() - 0.5) * 6,
        gravity: false,
        baseOpacity: 0.95,
      });
    }
  }

  /**
   * Step 4: Membuat objek proyektil berbentuk kristal es tajam + 2 kristal kecil pengorbit.
   */
  public createIceProjectileGroup(): THREE.Group {
    const root = new THREE.Group();
    const spinBody = new THREE.Group();
    spinBody.name = 'spinBody';

    const frontTip = new THREE.Mesh(new THREE.ConeGeometry(0.15, 0.60, 6), this.projOuterMat);
    frontTip.rotation.x = Math.PI / 2;
    frontTip.position.z = 0.24;
    spinBody.add(frontTip);

    const backTail = new THREE.Mesh(new THREE.ConeGeometry(0.15, 0.34, 6), this.projOuterMat);
    backTail.rotation.x = -Math.PI / 2;
    backTail.position.z = -0.16;
    spinBody.add(backTail);

    const innerCore = new THREE.Mesh(new THREE.OctahedronGeometry(0.09, 0), this.projCoreMat);
    innerCore.scale.set(0.85, 0.85, 2.2);
    spinBody.add(innerCore);

    root.add(spinBody);

    const orbitRing = new THREE.Group();
    orbitRing.name = 'orbitRing';
    for (let k = 0; k < 2; k++) {
      const mini = new THREE.Mesh(this.shardGeo, this.orbitMiniMat);
      const ang = k * Math.PI;
      mini.position.set(Math.cos(ang) * 0.28, Math.sin(ang) * 0.28, 0);
      mini.scale.setScalar(0.85);
      orbitRing.add(mini);
    }
    root.add(orbitRing);

    return root;
  }

  /**
   * Step 5: Memutar proyektil kristal es & kristal pengorbit serta meninggalkan jejak partikel es.
   */
  public updateIceProjectile(
    group: THREE.Group,
    px: number,
    py: number,
    pz: number,
    tx: number,
    ty: number,
    tz: number,
    dt: number,
    seed: number
  ): void {
    group.position.set(px, py, pz);
    group.lookAt(tx, ty, tz);

    const spinBody = group.getObjectByName('spinBody');
    if (spinBody) {
      spinBody.rotation.z = this.globalTime * 9.5 + seed;
    }
    const orbitRing = group.getObjectByName('orbitRing');
    if (orbitRing) {
      orbitRing.rotation.z = -this.globalTime * 8.2 + seed;
      for (const child of orbitRing.children) {
        child.rotation.x += dt * 7.0;
        child.rotation.y += dt * 5.5;
      }
    }

    this.trailAccum += dt;
    while (this.trailAccum >= 0.028) {
      this.trailAccum -= 0.028;
      const isFlake = Math.random() < 0.46;
      const color = PALETTE_HEX[Math.floor(Math.random() * PALETTE_HEX.length)];
      const mat = new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.92,
        side: THREE.DoubleSide,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
      });
      const mesh = new THREE.Mesh(isFlake ? this.snowflakeGeo : this.sparkleGeo, mat);
      mesh.position.set(
        px + (Math.random() - 0.5) * 0.18,
        py + (Math.random() - 0.5) * 0.18,
        pz + (Math.random() - 0.5) * 0.18
      );
      mesh.rotation.z = Math.random() * Math.PI * 2;
      this.spawnParticle({
        kind: isFlake ? 'snowflake' : 'sparkle',
        mesh,
        vx: (Math.random() - 0.5) * 0.65,
        vy: -0.15 + Math.random() * 0.42,
        vz: (Math.random() - 0.5) * 0.65,
        startX: px,
        startY: py,
        startZ: pz,
        targetX: px,
        targetY: py,
        targetZ: pz,
        orbitAngle: Math.random() * Math.PI * 2,
        orbitRadius: 0,
        age: 0,
        life: 0.38 + Math.random() * 0.22,
        baseScale: isFlake ? 0.58 + Math.random() * 0.3 : 0.8 + Math.random() * 0.35,
        spinSpeed: (Math.random() - 0.5) * 5.0,
        gravity: false,
        baseOpacity: 0.92,
      });
    }
  }

  /**
   * Step 6: Pecahan kristal tajam + bunga salju + kabut es (frost mist) saat menghantam target.
   */
  public emitImpactShatter(hx: number, hy: number, hz: number): void {
    // 8 pecahan kristal tajam berhamburan
    for (let i = 0; i < 8; i++) {
      const color = PALETTE_HEX[i % PALETTE_HEX.length];
      const mat = new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.96,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
      });
      const mesh = new THREE.Mesh(this.shardGeo, mat);
      mesh.position.set(hx, hy, hz);
      mesh.rotation.set(Math.random() * 6, Math.random() * 6, Math.random() * 6);
      const ang = (i / 8) * Math.PI * 2 + (Math.random() - 0.5) * 0.4;
      const spd = 1.8 + Math.random() * 1.6;
      this.spawnParticle({
        kind: 'shard',
        mesh,
        vx: Math.cos(ang) * spd,
        vy: 1.6 + Math.random() * 1.6,
        vz: Math.sin(ang) * spd,
        startX: hx,
        startY: hy,
        startZ: hz,
        targetX: hx,
        targetY: hy,
        targetZ: hz,
        orbitAngle: ang,
        orbitRadius: 0,
        age: 0,
        life: 0.46 + Math.random() * 0.22,
        baseScale: 0.85 + Math.random() * 0.38,
        spinSpeed: 6 + Math.random() * 5,
        gravity: true,
        baseOpacity: 0.96,
      });
    }

    // 7 bunga salju 6-kelopak mekar di udara
    for (let i = 0; i < 7; i++) {
      const color = PALETTE_HEX[i % PALETTE_HEX.length];
      const mat = new THREE.MeshBasicMaterial({
        color,
        transparent: true,
        opacity: 0.94,
        side: THREE.DoubleSide,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
      });
      const mesh = new THREE.Mesh(this.snowflakeGeo, mat);
      mesh.position.set(
        hx + (Math.random() - 0.5) * 0.25,
        hy + 0.08 + Math.random() * 0.28,
        hz + (Math.random() - 0.5) * 0.25
      );
      mesh.rotation.z = Math.random() * Math.PI * 2;
      const ang = (i / 7) * Math.PI * 2 + (Math.random() - 0.5) * 0.35;
      const spd = 0.9 + Math.random() * 1.1;
      this.spawnParticle({
        kind: 'snowflake',
        mesh,
        vx: Math.cos(ang) * spd,
        vy: 0.45 + Math.random() * 0.8,
        vz: Math.sin(ang) * spd,
        startX: hx,
        startY: hy,
        startZ: hz,
        targetX: hx,
        targetY: hy,
        targetZ: hz,
        orbitAngle: ang,
        orbitRadius: 0,
        age: 0,
        life: 0.55 + Math.random() * 0.26,
        baseScale: 0.9 + Math.random() * 0.35,
        spinSpeed: (Math.random() - 0.5) * 4.2,
        gravity: false,
        baseOpacity: 0.94,
      });
    }

    // 4 lapis kabut es (Frost Mist) yang mengembang lembut dengan smooth fade-out
    for (let i = 0; i < 4; i++) {
      const mat = new THREE.MeshBasicMaterial({
        map: this.mistTexture,
        color: 0xaef0ff,
        transparent: true,
        opacity: 0.48,
        side: THREE.DoubleSide,
        depthWrite: false,
      });
      const mesh = new THREE.Mesh(this.mistGeo, mat);
      mesh.position.set(
        hx + (Math.random() - 0.5) * 0.42,
        0.48 + i * 0.14,
        hz + (Math.random() - 0.5) * 0.42
      );
      this.spawnParticle({
        kind: 'frost_mist',
        mesh,
        vx: (Math.random() - 0.5) * 0.45,
        vy: 0.22 + Math.random() * 0.15,
        vz: (Math.random() - 0.5) * 0.45,
        startX: hx,
        startY: hy,
        startZ: hz,
        targetX: hx,
        targetY: hy,
        targetZ: hz,
        orbitAngle: 0,
        orbitRadius: 0,
        age: 0,
        life: 0.72 + i * 0.12,
        baseScale: 1.45 + i * 0.42,
        spinSpeed: (Math.random() - 0.5) * 0.8,
        gravity: false,
        baseOpacity: 0.46,
      });
    }
  }

  public updateAndBillboard(dt: number, camera: THREE.Camera): void {
    this.globalTime += dt;
    for (let i = this.particles.length - 1; i >= 0; i--) {
      const p = this.particles[i];
      p.age += dt;
      if (p.age >= p.life) {
        this.scene.remove(p.mesh);
        (p.mesh.material as THREE.Material).dispose();
        this.particles.splice(i, 1);
        continue;
      }

      const t = Math.max(0, Math.min(1, p.age / p.life));
      const smoothFade = 1 - t * t;
      const mat = p.mesh.material as THREE.MeshBasicMaterial;
      mat.opacity = p.baseOpacity * smoothFade;

      if (p.kind === 'charge_mote') {
        const r = p.orbitRadius * (1 - t);
        const a = p.orbitAngle + t * 5.2;
        p.mesh.position.set(
          p.targetX + Math.cos(a) * r,
          p.startY + (p.targetY - p.startY) * t,
          p.targetZ + Math.sin(a) * r
        );
        p.mesh.lookAt(camera.position);
        p.mesh.scale.setScalar(p.baseScale * (1 - 0.35 * t));
      } else if (p.kind === 'frost_mist') {
        p.mesh.position.x += p.vx * dt;
        p.mesh.position.y += p.vy * dt;
        p.mesh.position.z += p.vz * dt;
        p.mesh.lookAt(camera.position);
        p.mesh.scale.setScalar(p.baseScale * (0.62 + 0.85 * t));
      } else if (p.kind === 'snowflake') {
        p.vx *= 1 - Math.min(0.9, dt * 1.8);
        p.vz *= 1 - Math.min(0.9, dt * 1.8);
        p.mesh.position.x += p.vx * dt;
        p.mesh.position.y = Math.max(0.24, p.mesh.position.y + p.vy * dt);
        p.mesh.position.z += p.vz * dt;
        const spinZ = p.orbitAngle + p.age * p.spinSpeed;
        p.mesh.lookAt(camera.position);
        p.mesh.rotateZ(spinZ);
        p.mesh.scale.setScalar(p.baseScale * (1.05 - 0.35 * t));
      } else if (p.kind === 'shard') {
        if (p.gravity) p.vy -= 9.2 * dt;
        p.mesh.position.x += p.vx * dt;
        p.mesh.position.y = Math.max(0.22, p.mesh.position.y + p.vy * dt);
        p.mesh.position.z += p.vz * dt;
        p.mesh.rotation.x += p.spinSpeed * dt;
        p.mesh.rotation.y += p.spinSpeed * 0.8 * dt;
        p.mesh.scale.setScalar(p.baseScale * (1 - 0.3 * t));
      } else {
        // sparkle
        p.vx *= 1 - Math.min(0.9, dt * 1.8);
        p.vz *= 1 - Math.min(0.9, dt * 1.8);
        p.mesh.position.x += p.vx * dt;
        p.mesh.position.y = Math.max(0.24, p.mesh.position.y + p.vy * dt);
        p.mesh.position.z += p.vz * dt;
        const twinkle = 0.75 + 0.35 * Math.sin(this.globalTime * 28 + p.orbitAngle * 5);
        p.mesh.scale.setScalar(p.baseScale * twinkle * (1 - 0.4 * t));
      }
    }
  }
}
