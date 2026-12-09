import * as THREE from 'three';
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js';

export type AssetKey =
  | 'fortress'
  | 'gate'
  | 'archer'
  | 'cannon'
  | 'cannonball'
  | 'ice'
  | 'knight'
  | 'shield'
  | 'goblin'
  | 'boss';

const ALL_KEYS: AssetKey[] = [
  'fortress',
  'gate',
  'archer',
  'cannon',
  'cannonball',
  'ice',
  'knight',
  'shield',
  'goblin',
  'boss',
];

/**
 * Memuat model 3D kustom (.glb dari Blender di public/models/) secara otomatis.
 * Jika file .glb belum tersedia, otomatis membuat mesh 3D prosedural yang rapi.
 */
export class AssetManager3D {
  private readonly loader = new GLTFLoader();
  private readonly loadedTemplates = new Map<AssetKey, THREE.Group>();
  private readonly loadedFromGlb = new Set<AssetKey>();

  public async preloadCustomGlbAssets(): Promise<AssetKey[]> {
    await Promise.all(
      ALL_KEYS.map(async (key) => {
        const url = `/models/${key}.glb`;
        try {
          const head = await fetch(url, { method: 'HEAD' });
          if (!head.ok) return;
          const ct = head.headers.get('content-type') ?? '';
          if (ct.includes('text/html')) return;
          const gltf = await this.loader.loadAsync(url);
          const group = gltf.scene;
          this.normalizeGlbScale(group, key);
          group.traverse((obj) => {
            if ((obj as THREE.Mesh).isMesh) {
              obj.castShadow = true;
              obj.receiveShadow = true;
              if (key === 'cannonball') {
                (obj as THREE.Mesh).material = new THREE.MeshStandardMaterial({
                  color: 0x111114,
                  roughness: 0.58,
                  metalness: 0.18,
                });
              }
            }
          });
          this.loadedTemplates.set(key, group);
          this.loadedFromGlb.add(key);
        } catch {
          // Gunakan model 3D prosedural bawaan
        }
      })
    );
    return Array.from(this.loadedFromGlb);
  }

  public isCustomGlbLoaded(key: AssetKey): boolean {
    return this.loadedFromGlb.has(key);
  }

  private normalizeGlbScale(group: THREE.Group, key: AssetKey): void {
    const box = new THREE.Box3().setFromObject(group);
    const size = box.getSize(new THREE.Vector3());
    const maxDim = Math.max(size.x, size.y, size.z, 0.001);
    const targetSize =
      key === 'fortress'
        ? 9.6
        : key === 'gate'
        ? 2.75
        : key === 'ice'
        ? 2.55
        : key === 'cannon'
        ? 1.85
        : key === 'cannonball'
        ? 0.48
        : key === 'boss'
        ? 1.55
        : 1.35;
    const scale = targetSize / maxDim;
    group.scale.setScalar(scale);
    const newBox = new THREE.Box3().setFromObject(group);
    const center = newBox.getCenter(new THREE.Vector3());
    group.position.set(-center.x, -newBox.min.y, -center.z);
  }

  public createInstance(key: AssetKey): THREE.Group {
    const custom = this.loadedTemplates.get(key);
    if (custom) {
      const wrapper = new THREE.Group();
      const cloned = custom.clone(true);
      if (key === 'ice') {
        cloned.traverse((obj) => {
          const mesh = obj as THREE.Mesh;
          if (!mesh.isMesh) return;
          const lower = (mesh.name || '').toLowerCase();
          const isMainCrystal = lower.includes('crystal') && !lower.includes('moon');
          if (isMainCrystal) {
            if (Array.isArray(mesh.material)) {
              mesh.material = mesh.material.map((m) => m.clone());
            } else if (mesh.material) {
              mesh.material = mesh.material.clone();
            }
            mesh.userData.isMainIceCrystal = true;
            mesh.userData.baseLocalY = mesh.position.y;
          }
        });
      }
      wrapper.add(cloned);
      return wrapper;
    }
    switch (key) {
      case 'fortress': return this.buildFortressMesh();
      case 'gate': return this.buildGateMesh();
      case 'archer': return this.buildArcherMesh();
      case 'cannon': return this.buildCannonMesh();
      case 'cannonball': return this.buildCannonballMesh();
      case 'ice': return this.buildIceMesh();
      case 'knight': return this.buildKnightMesh();
      case 'shield': return this.buildShieldMesh();
      case 'goblin': return this.buildGoblinMesh();
      case 'boss': return this.buildBossMesh();
    }
  }

  private enableShadows(group: THREE.Group): THREE.Group {
    group.traverse((o) => {
      if ((o as THREE.Mesh).isMesh) {
        o.castShadow = true;
        o.receiveShadow = true;
      }
    });
    return group;
  }

  private buildFortressMesh(): THREE.Group {
    const g = new THREE.Group();
    const stone = new THREE.MeshStandardMaterial({ color: 0xb99d7a, roughness: 0.88, metalness: 0.05 });
    const darkStone = new THREE.MeshStandardMaterial({ color: 0x7b6750, roughness: 0.92 });
    const wood = new THREE.MeshStandardMaterial({ color: 0x4c3220, roughness: 0.9 });
    const floorMat = new THREE.MeshStandardMaterial({ color: 0x9b866d, roughness: 0.95 });

    // Courtyard slab
    const floor = new THREE.Mesh(new THREE.BoxGeometry(3.6, 0.35, 3.6), floorMat);
    floor.position.y = 0.175;
    g.add(floor);

    // 4 Curtain walls
    const wallH = 1.45;
    const wallT = 0.35;
    const wallLen = 3.4;
    const wallConfigs: Array<[number, number, number, number]> = [
      [0, -1.7, wallLen, wallT],
      [0, 1.7, wallLen, wallT],
      [-1.7, 0, wallT, wallLen],
      [1.7, 0, wallT, wallLen],
    ];
    for (const [wx, wz, sx, sz] of wallConfigs) {
      const wall = new THREE.Mesh(new THREE.BoxGeometry(sx, wallH, sz), stone);
      wall.position.set(wx, wallH / 2, wz);
      g.add(wall);

      // Crenellations along top
      const steps = 5;
      for (let i = 0; i < steps; i++) {
        const t = -1.2 + (i * 2.4) / (steps - 1);
        const merlon = new THREE.Mesh(new THREE.BoxGeometry(0.28, 0.24, 0.28), stone);
        if (sx > sz) {
          merlon.position.set(t, wallH + 0.12, wz);
        } else {
          merlon.position.set(wx, wallH + 0.12, t);
        }
        g.add(merlon);
      }
    }

    // 4 Cylindrical Corner Towers (matching user's Blender model)
    const corners: Array<[number, number]> = [
      [-1.75, -1.75],
      [1.75, -1.75],
      [-1.75, 1.75],
      [1.75, 1.75],
    ];
    for (const [cx, cz] of corners) {
      const tower = new THREE.Mesh(new THREE.CylinderGeometry(0.46, 0.5, 2.25, 14), stone);
      tower.position.set(cx, 1.125, cz);
      g.add(tower);

      const rim = new THREE.Mesh(new THREE.CylinderGeometry(0.54, 0.48, 0.22, 14), darkStone);
      rim.position.set(cx, 2.22, cz);
      g.add(rim);

      for (let k = 0; k < 6; k++) {
        const ang = (k / 6) * Math.PI * 2;
        const m = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.22, 0.18), stone);
        m.position.set(cx + Math.cos(ang) * 0.42, 2.42, cz + Math.sin(ang) * 0.42);
        g.add(m);
      }
    }

    // Front Gate (facing West / -X towards incoming enemies)
    const gateFrame = new THREE.Mesh(new THREE.BoxGeometry(0.42, 1.05, 1.05), darkStone);
    gateFrame.position.set(-1.76, 0.525, 0);
    g.add(gateFrame);
    const gateDoor = new THREE.Mesh(new THREE.BoxGeometry(0.46, 0.86, 0.78), wood);
    gateDoor.position.set(-1.78, 0.43, 0);
    g.add(gateDoor);

    // 2 Warm Torches flanking the gate
    const flameMat = new THREE.MeshBasicMaterial({ color: 0xffa733 });
    for (const tz of [-0.62, 0.62]) {
      const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.04, 0.05, 0.45, 6), wood);
      pole.position.set(-1.98, 0.85, tz);
      g.add(pole);
      const flame = new THREE.Mesh(new THREE.SphereGeometry(0.09, 8, 8), flameMat);
      flame.position.set(-1.98, 1.12, tz);
      g.add(flame);
    }
    const gateLight = new THREE.PointLight(0xff9b33, 2.2, 5.5);
    gateLight.position.set(-2.3, 1.25, 0);
    g.add(gateLight);

    return this.enableShadows(g);
  }

  private buildGateMesh(): THREE.Group {
    const g = new THREE.Group();
    const gateMat = new THREE.MeshStandardMaterial({ color: 0x6d2c26, roughness: 0.85 });
    for (const dx of [-1.0, 1.0]) {
      const pillar = new THREE.Mesh(new THREE.BoxGeometry(0.48, 2.0, 0.48), gateMat);
      pillar.position.set(dx, 1.0, 0);
      g.add(pillar);
    }
    const beam = new THREE.Mesh(new THREE.BoxGeometry(2.6, 0.48, 0.56), gateMat);
    beam.position.set(0, 2.05, 0);
    g.add(beam);
    return this.enableShadows(g);
  }

  private buildArcherMesh(): THREE.Group {
    const g = new THREE.Group();
    const stone = new THREE.MeshStandardMaterial({ color: 0x7e766b, roughness: 0.9 });
    const wood = new THREE.MeshStandardMaterial({ color: 0x8b5a2b, roughness: 0.85 });
    const gold = new THREE.MeshStandardMaterial({ color: 0xd99b26, metalness: 0.4, roughness: 0.4 });

    const base = new THREE.Mesh(new THREE.CylinderGeometry(0.58, 0.66, 0.25, 8), stone);
    base.position.y = 0.125;
    g.add(base);

    for (const [px, pz] of [[-0.28, -0.28], [0.28, -0.28], [-0.28, 0.28], [0.28, 0.28]]) {
      const leg = new THREE.Mesh(new THREE.BoxGeometry(0.11, 1.15, 0.11), wood);
      leg.position.set(px, 0.75, pz);
      g.add(leg);
    }

    const deck = new THREE.Mesh(new THREE.BoxGeometry(0.86, 0.16, 0.86), wood);
    deck.position.y = 1.32;
    g.add(deck);

    const rail = new THREE.Mesh(new THREE.BoxGeometry(0.88, 0.28, 0.88), wood);
    rail.position.y = 1.52;
    g.add(rail);

    const archerHead = new THREE.Mesh(new THREE.SphereGeometry(0.15, 10, 10), gold);
    archerHead.position.y = 1.82;
    g.add(archerHead);

    return this.enableShadows(g);
  }

  private buildCannonMesh(): THREE.Group {
    const g = new THREE.Group();
    const stone = new THREE.MeshStandardMaterial({ color: 0x6f675e, roughness: 0.9 });
    const iron = new THREE.MeshStandardMaterial({ color: 0x2c2c30, metalness: 0.72, roughness: 0.35 });
    const brass = new THREE.MeshStandardMaterial({ color: 0xd4962a, metalness: 0.6, roughness: 0.3 });

    const plinth = new THREE.Mesh(new THREE.CylinderGeometry(0.62, 0.72, 0.42, 8), stone);
    plinth.position.y = 0.21;
    g.add(plinth);

    const barrel = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.24, 0.92, 12), iron);
    barrel.rotation.z = Math.PI / 2 - 0.18;
    barrel.position.set(-0.1, 0.68, 0);
    g.add(barrel);

    const ring = new THREE.Mesh(new THREE.TorusGeometry(0.2, 0.04, 8, 12), brass);
    ring.rotation.y = Math.PI / 2;
    ring.position.set(-0.48, 0.75, 0);
    g.add(ring);

    return this.enableShadows(g);
  }

  private buildCannonballMesh(): THREE.Group {
    const g = new THREE.Group();
    const iron = new THREE.MeshStandardMaterial({ color: 0x111114, metalness: 0.18, roughness: 0.58 });
    const ball = new THREE.Mesh(new THREE.SphereGeometry(0.24, 12, 12), iron);
    ball.position.y = 0.24;
    g.add(ball);
    return this.enableShadows(g);
  }

  private buildIceMesh(): THREE.Group {
    const g = new THREE.Group();
    const stone = new THREE.MeshStandardMaterial({ color: 0x68727c, roughness: 0.85 });
    const crystal = new THREE.MeshStandardMaterial({
      color: 0x64c8ff,
      emissive: 0x1a6ea8,
      emissiveIntensity: 0.65,
      roughness: 0.18,
      metalness: 0.1,
    });

    const plinth = new THREE.Mesh(new THREE.CylinderGeometry(0.56, 0.66, 0.3, 6), stone);
    plinth.position.y = 0.15;
    g.add(plinth);

    const mainCrystal = new THREE.Mesh(new THREE.OctahedronGeometry(0.42, 0), crystal);
    mainCrystal.scale.set(0.85, 1.85, 0.85);
    mainCrystal.position.y = 1.05;
    g.add(mainCrystal);

    for (const [cx, cz, ry] of [[-0.32, 0.22, 0.4], [0.34, -0.18, -0.5]]) {
      const shard = new THREE.Mesh(new THREE.OctahedronGeometry(0.22, 0), crystal);
      shard.scale.set(0.75, 1.5, 0.75);
      shard.position.set(cx, 0.62, cz);
      shard.rotation.z = ry;
      g.add(shard);
    }

    return this.enableShadows(g);
  }

  private buildKnightMesh(): THREE.Group {
    const g = new THREE.Group();
    const steel = new THREE.MeshStandardMaterial({ color: 0xc2ccd6, metalness: 0.6, roughness: 0.35 });
    const gold = new THREE.MeshStandardMaterial({ color: 0xd99b26, metalness: 0.6, roughness: 0.3 });

    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.22, 0.28, 0.62, 10), steel);
    body.position.y = 0.35;
    g.add(body);
    const head = new THREE.Mesh(new THREE.SphereGeometry(0.18, 10, 10), steel);
    head.position.y = 0.78;
    g.add(head);
    const sword = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.68, 0.08), gold);
    sword.position.set(-0.28, 0.62, 0.12);
    sword.rotation.z = 0.35;
    g.add(sword);

    return this.enableShadows(g);
  }

  private buildShieldMesh(): THREE.Group {
    const g = new THREE.Group();
    const armor = new THREE.MeshStandardMaterial({ color: 0x4b6f94, metalness: 0.5, roughness: 0.4 });
    const gold = new THREE.MeshStandardMaterial({ color: 0xd99b26, metalness: 0.6, roughness: 0.3 });

    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.28, 0.34, 0.68, 10), armor);
    body.position.y = 0.36;
    g.add(body);
    const head = new THREE.Mesh(new THREE.SphereGeometry(0.2, 10, 10), armor);
    head.position.y = 0.84;
    g.add(head);
    const shield = new THREE.Mesh(new THREE.BoxGeometry(0.1, 0.72, 0.54), gold);
    shield.position.set(-0.34, 0.46, 0);
    g.add(shield);

    return this.enableShadows(g);
  }

  private buildGoblinMesh(): THREE.Group {
    const g = new THREE.Group();
    const skin = new THREE.MeshStandardMaterial({ color: 0x5c8f3c, roughness: 0.8 });
    const cloth = new THREE.MeshStandardMaterial({ color: 0x7c362c, roughness: 0.9 });

    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.24, 0.48, 8), cloth);
    body.position.y = 0.26;
    g.add(body);
    const head = new THREE.Mesh(new THREE.SphereGeometry(0.18, 10, 10), skin);
    head.position.y = 0.62;
    g.add(head);

    return this.enableShadows(g);
  }

  private buildBossMesh(): THREE.Group {
    const g = new THREE.Group();
    const darkIron = new THREE.MeshStandardMaterial({ color: 0x3b2c2e, metalness: 0.65, roughness: 0.38 });
    const hornMat = new THREE.MeshStandardMaterial({ color: 0xd9c7a8, roughness: 0.6 });

    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.38, 0.46, 0.92, 10), darkIron);
    body.position.y = 0.48;
    g.add(body);
    const head = new THREE.Mesh(new THREE.SphereGeometry(0.28, 10, 10), darkIron);
    head.position.y = 1.08;
    g.add(head);

    for (const side of [-1, 1]) {
      const horn = new THREE.Mesh(new THREE.ConeGeometry(0.08, 0.34, 6), hornMat);
      horn.position.set(0, 1.32, side * 0.22);
      horn.rotation.x = side * 0.65;
      g.add(horn);
    }

    return this.enableShadows(g);
  }
}
