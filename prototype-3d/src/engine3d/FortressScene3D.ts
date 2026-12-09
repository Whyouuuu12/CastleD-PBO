import * as THREE from 'three';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import {
  Menara,
  MenaraEs,
  MenaraMeriam,
  Musuh,
  PetaPermainan,
  Proyektil,
  SesiPermainan,
  UnitMelee,
} from '../domain/entities';
import { AssetManager3D } from './AssetManager3D';
import { CrystalFrostVfxWeb3D } from './CrystalFrostVfxWeb3D';

export type PlacementMode = 'none' | 'archer' | 'cannon' | 'ice' | 'knight' | 'shield';

interface ImpactRing {
  mesh: THREE.Mesh;
  age: number;
  duration: number;
  maxScale: number;
}

const TILE_SIZE = 2.0;

/**
 * Scene Three.js True 3D penuh dengan OrbitControls, pencahayaan sunset,
 * bayangan real-time, raycast pemilihan petak 3D, serta sinkronisasi entitas domain.
 */
export class FortressScene3D {
  private readonly container: HTMLElement;
  private readonly assets: AssetManager3D;
  private readonly scene = new THREE.Scene();
  private readonly camera: THREE.PerspectiveCamera;
  private readonly renderer: THREE.WebGLRenderer;
  private readonly controls: OrbitControls;
  private readonly raycaster = new THREE.Raycaster();
  private readonly pointer = new THREE.Vector2();

  private readonly tileMeshes: THREE.Mesh[] = [];
  private readonly towerMeshes = new Map<number, THREE.Group>();
  private readonly meleeMeshes = new Map<number, { group: THREE.Group; hpFill: THREE.Mesh }>();
  private readonly enemyMeshes = new Map<number, { group: THREE.Group; hpFill: THREE.Mesh }>();
  private readonly projectileMeshes = new Map<number, THREE.Object3D>();
  private readonly impactRings: ImpactRing[] = [];
  private readonly crystalVfx: CrystalFrostVfxWeb3D;

  private readonly hoverHighlight: THREE.Mesh;
  private readonly rangeRing: THREE.Mesh;
  private fortressGroup: THREE.Group | null = null;
  private gateGroup: THREE.Group | null = null;
  private fortressFlash = 0;

  private hoverGrid: { x: number; y: number } | null = null;
  private onTileClick: ((gx: number, gy: number) => void) | null = null;
  private placementMode: PlacementMode = 'none';
  private activeSession: SesiPermainan | null = null;
  private animTime = 0;

  constructor(container: HTMLElement, assets: AssetManager3D) {
    this.container = container;
    this.assets = assets;

    this.scene.background = new THREE.Color(0x2c3430);
    this.scene.fog = new THREE.FogExp2(0x2c3430, 0.018);

    const w = Math.max(300, container.clientWidth);
    const h = Math.max(300, container.clientHeight);
    this.camera = new THREE.PerspectiveCamera(44, w / h, 0.5, 160);
    this.resetCamera();

    this.renderer = new THREE.WebGLRenderer({ antialias: true });
    this.renderer.setSize(w, h);
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    this.renderer.toneMapping = THREE.ACESFilmicToneMapping;
    this.renderer.toneMappingExposure = 1.08;
    container.appendChild(this.renderer.domElement);

    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.enableDamping = true;
    this.controls.dampingFactor = 0.08;
    this.controls.maxPolarAngle = Math.PI / 2.25;
    this.controls.minPolarAngle = 0.35;
    this.controls.minDistance = 12;
    this.controls.maxDistance = 38;
    this.controls.target.set(1.5, 0.6, 0);

    this.setupLighting();
    this.setupEnvironment();
    this.crystalVfx = new CrystalFrostVfxWeb3D(this.scene);

    // Hover highlight & range ring
    this.hoverHighlight = new THREE.Mesh(
      new THREE.BoxGeometry(TILE_SIZE * 0.94, 0.14, TILE_SIZE * 0.94),
      new THREE.MeshBasicMaterial({ color: 0x62d478, transparent: true, opacity: 0.45 })
    );
    this.hoverHighlight.visible = false;
    this.scene.add(this.hoverHighlight);

    this.rangeRing = new THREE.Mesh(
      new THREE.RingGeometry(0.94, 1.0, 48),
      new THREE.MeshBasicMaterial({
        color: 0xf4ebdc,
        transparent: true,
        opacity: 0.65,
        side: THREE.DoubleSide,
      })
    );
    this.rangeRing.rotation.x = -Math.PI / 2;
    this.rangeRing.visible = false;
    this.scene.add(this.rangeRing);

    this.bindEvents();
  }

  public setTileClickHandler(cb: (gx: number, gy: number) => void): void {
    this.onTileClick = cb;
  }

  public setPlacementMode(mode: PlacementMode): void {
    this.placementMode = mode;
    if (mode === 'none') {
      this.rangeRing.visible = false;
    }
  }

  public resetCamera(): void {
    this.camera.position.set(-7.5, 16.5, 16.8);
    if (this.controls) {
      this.controls.target.set(1.5, 0.6, 0);
      this.controls.update();
    }
  }

  private setupLighting(): void {
    const hemi = new THREE.HemisphereLight(0xffe6c7, 0x3b4d38, 0.72);
    this.scene.add(hemi);

    const sun = new THREE.DirectionalLight(0xffdca8, 2.2);
    sun.position.set(-14, 24, 12);
    sun.castShadow = true;
    sun.shadow.mapSize.set(2048, 2048);
    sun.shadow.camera.left = -22;
    sun.shadow.camera.right = 22;
    sun.shadow.camera.top = 18;
    sun.shadow.camera.bottom = -18;
    sun.shadow.bias = -0.0005;
    this.scene.add(sun);

    const rim = new THREE.DirectionalLight(0x7fa9d9, 0.45);
    rim.position.set(18, 10, -14);
    this.scene.add(rim);
  }

  private setupEnvironment(): void {
    // Ground valley
    const ground = new THREE.Mesh(
      new THREE.PlaneGeometry(110, 110),
      new THREE.MeshStandardMaterial({ color: 0x3e5534, roughness: 0.95 })
    );
    ground.rotation.x = -Math.PI / 2;
    ground.position.y = -0.02;
    ground.receiveShadow = true;
    this.scene.add(ground);

    // Decorative 3D pine trees & boulders around the valley perimeter
    const trunkMat = new THREE.MeshStandardMaterial({ color: 0x5c4028, roughness: 0.9 });
    const leafMat = new THREE.MeshStandardMaterial({ color: 0x2d4e2a, roughness: 0.85 });
    const rockMat = new THREE.MeshStandardMaterial({ color: 0x6f6c66, roughness: 0.92 });

    const treeCoords: Array<[number, number]> = [
      [-13, -9], [-9, -10], [-4, -10], [3, -10], [10, -9], [18, -9],
      [-13, 9], [-7, 10], [0, 10], [8, 10], [17, 9], [22, 1],
    ];
    for (const [tx, tz] of treeCoords) {
      const tree = new THREE.Group();
      const trunk = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.26, 1.0, 6), trunkMat);
      trunk.position.y = 0.5;
      trunk.castShadow = true;
      tree.add(trunk);
      const cone1 = new THREE.Mesh(new THREE.ConeGeometry(1.05, 2.0, 7), leafMat);
      cone1.position.y = 1.7;
      cone1.castShadow = true;
      tree.add(cone1);
      const cone2 = new THREE.Mesh(new THREE.ConeGeometry(0.76, 1.5, 7), leafMat);
      cone2.position.y = 2.65;
      cone2.castShadow = true;
      tree.add(cone2);
      tree.position.set(tx, 0, tz);
      this.scene.add(tree);
    }

    for (const [rx, rz, s] of [[-12, -5, 1.1], [15, -5, 0.9], [-12, 6, 0.85], [14, 6, 1.2]]) {
      const rock = new THREE.Mesh(new THREE.DodecahedronGeometry(s, 0), rockMat);
      rock.position.set(rx, s * 0.45, rz);
      rock.scale.set(1.2, 0.7, 1.0);
      rock.castShadow = true;
      rock.receiveShadow = true;
      this.scene.add(rock);
    }
  }

  public gridToWorld(gx: number, gy: number, peta: PetaPermainan): THREE.Vector3 {
    const startX = -((peta.getLebar() - 1) * TILE_SIZE) / 2 - 1.5;
    const startZ = -((peta.getTinggi() - 1) * TILE_SIZE) / 2;
    return new THREE.Vector3(startX + gx * TILE_SIZE, 0, startZ + gy * TILE_SIZE);
  }

  public buildBoard(sesi: SesiPermainan): void {
    this.activeSession = sesi;
    this.clearDynamicEntities();
    for (const m of this.tileMeshes) this.scene.remove(m);
    this.tileMeshes.length = 0;

    if (this.fortressGroup) {
      this.scene.remove(this.fortressGroup);
      this.fortressGroup = null;
    }
    if (this.gateGroup) {
      this.scene.remove(this.gateGroup);
      this.gateGroup = null;
    }

    const peta = sesi.getPetaPermainan();
    const grassA = new THREE.MeshStandardMaterial({ color: 0x567643, roughness: 0.88 });
    const grassB = new THREE.MeshStandardMaterial({ color: 0x62844c, roughness: 0.88 });
    const roadA = new THREE.MeshStandardMaterial({ color: 0xa48864, roughness: 0.92 });
    const roadB = new THREE.MeshStandardMaterial({ color: 0x977c5a, roughness: 0.92 });

    for (const petak of peta.getDaftarPetak()) {
      const gx = petak.getKoordinatX();
      const gy = petak.getKoordinatY();
      const even = (gx + gy) % 2 === 0;
      const isRoad = petak.isJalurMusuh();
      const tileH = isRoad ? 0.22 : 0.62;
      const mesh = new THREE.Mesh(
        new THREE.BoxGeometry(TILE_SIZE * 0.96, tileH, TILE_SIZE * 0.96),
        isRoad ? (even ? roadA : roadB) : even ? grassA : grassB
      );
      const pos = this.gridToWorld(gx, gy, peta);
      mesh.position.set(pos.x, tileH / 2, pos.z);
      mesh.receiveShadow = true;
      mesh.castShadow = !isRoad;
      mesh.userData = { gx, gy, isRoad };
      this.scene.add(mesh);
      this.tileMeshes.push(mesh);
    }

    // Spawn Gate at West End (centered directly on the dirt road)
    const spawnPos = this.gridToWorld(0, peta.getBarisJalur(), peta);
    const gate = this.assets.createInstance('gate');
    gate.rotation.y = Math.PI / 2;
    gate.position.set(spawnPos.x - TILE_SIZE * 0.65, 0.22, spawnPos.z);
    this.scene.add(gate);
    this.gateGroup = gate;

    // 3D Fortress at East End (grand scale spanning the 5-row arena)
    const endPos = this.gridToWorld(peta.getLebar() - 1, peta.getBarisJalur(), peta);
    const fortress = this.assets.createInstance('fortress');
    fortress.position.set(endPos.x + TILE_SIZE * 2.95, 0.08, endPos.z);
    this.scene.add(fortress);
    this.fortressGroup = fortress;
  }

  public clearDynamicEntities(): void {
    for (const g of this.towerMeshes.values()) this.scene.remove(g);
    this.towerMeshes.clear();
    for (const u of this.meleeMeshes.values()) this.scene.remove(u.group);
    this.meleeMeshes.clear();
    for (const e of this.enemyMeshes.values()) this.scene.remove(e.group);
    this.enemyMeshes.clear();
    for (const p of this.projectileMeshes.values()) this.scene.remove(p);
    this.projectileMeshes.clear();
    if (this.crystalVfx) {
      this.crystalVfx.clear();
    }
  }

  public emitIceCharging(gx: number, gy: number, level: number, dt: number): void {
    if (!this.activeSession) return;
    const pos = this.gridToWorld(gx, gy, this.activeSession.getPetaPermainan());
    const scaleBonus = 1 + (level - 1) * 0.08;
    const crownY = 0.62 + 2.15 * scaleBonus;
    this.crystalVfx.emitChargingEnergy(pos.x, crownY, pos.z, dt);
  }

  public emitIceCast(gx: number, gy: number, level: number): void {
    if (!this.activeSession) return;
    const pos = this.gridToWorld(gx, gy, this.activeSession.getPetaPermainan());
    const scaleBonus = 1 + (level - 1) * 0.08;
    const crownY = 0.62 + 2.15 * scaleBonus;
    this.crystalVfx.emitCastBurst(pos.x, crownY, pos.z);
  }

  public spawnIceImpactShatter(gx: number, gy: number): void {
    if (!this.activeSession) return;
    const pos = this.gridToWorld(gx, gy, this.activeSession.getPetaPermainan());
    this.crystalVfx.emitImpactShatter(pos.x, 0.85, pos.z);
  }

  public triggerFortressHit(): void {
    this.fortressFlash = 0.3;
  }

  public spawnImpact(gx: number, gy: number, colorHex: number, maxScale: number): void {
    if (!this.activeSession) return;
    const pos = this.gridToWorld(gx, gy, this.activeSession.getPetaPermainan());
    const mesh = new THREE.Mesh(
      new THREE.RingGeometry(0.2, 0.45, 24),
      new THREE.MeshBasicMaterial({ color: colorHex, transparent: true, opacity: 0.85, side: THREE.DoubleSide })
    );
    mesh.rotation.x = -Math.PI / 2;
    mesh.position.set(pos.x, 0.35, pos.z);
    this.scene.add(mesh);
    this.impactRings.push({ mesh, age: 0, duration: 0.36, maxScale });
  }

  public syncAndRender(
    dt: number,
    sesi: SesiPermainan,
    musuhAktif: readonly Musuh[],
    proyektilAktif: readonly Proyektil[],
    selectedTower: Menara | null,
    iceTowerGlows?: ReadonlyMap<number, number>
  ): void {
    this.animTime += dt;
    const peta = sesi.getPetaPermainan();

    // 1. Sync Towers
    const activeTowerIds = new Set<number>();
    for (const m of sesi.getDaftarMenara()) {
      activeTowerIds.add(m.getId());
      if (!this.towerMeshes.has(m.getId())) {
        const mesh = this.assets.createInstance(m.getTipeAsset());
        const pos = this.gridToWorld(m.getPosisiX(), m.getPosisiY(), peta);
        mesh.position.set(pos.x, 0.62, pos.z);
        this.scene.add(mesh);
        this.towerMeshes.set(m.getId(), mesh);
      }
      const mesh = this.towerMeshes.get(m.getId())!;
      const scaleBonus = 1 + (m.getLevel() - 1) * 0.08;
      mesh.scale.setScalar(scaleBonus);
      if (m instanceof MenaraEs) {
        const pos = this.gridToWorld(m.getPosisiX(), m.getPosisiY(), peta);
        const glow = iceTowerGlows?.get(m.getId()) ?? 0;
        const crownY = 0.62 + 2.15 * scaleBonus;
        this.crystalVfx.syncTowerCharge(m.getId(), mesh, pos.x, crownY, pos.z, glow);
      } else if (m instanceof MenaraMeriam) {
        const pos = this.gridToWorld(m.getPosisiX(), m.getPosisiY(), peta);
        const roadY = peta.getBarisJalur();
        const defaultAngle = m.getPosisiY() < roadY ? 0.75 : -0.75;
        let aimTarget: Musuh | null = null;
        let bestX = -Infinity;
        for (const e of musuhAktif) {
          if (!e.isHidup() || e.isSudahMencapaiMarkas()) continue;
          const d = Math.hypot(e.getPosisiX() - m.getPosisiX(), e.getPosisiY() - m.getPosisiY());
          if (d <= m.getJangkauan() + 1.8 && e.getPosisiX() > bestX) {
            bestX = e.getPosisiX();
            aimTarget = e;
          }
        }
        const targetAngle = aimTarget
          ? (() => {
              const tPos = this.gridToWorld(aimTarget.getPosisiX(), aimTarget.getPosisiY(), peta);
              return Math.atan2(tPos.z - pos.z, -(tPos.x - pos.x));
            })()
          : defaultAngle;
        const speed = aimTarget ? Math.min(1, dt * 9.0) : Math.min(1, dt * 2.5);
        let diff = ((targetAngle - mesh.rotation.y + Math.PI) % (Math.PI * 2)) - Math.PI;
        if (diff < -Math.PI) diff += Math.PI * 2;
        mesh.rotation.y += diff * speed;
      }
    }
    for (const [id, mesh] of this.towerMeshes) {
      if (!activeTowerIds.has(id)) {
        this.scene.remove(mesh);
        this.towerMeshes.delete(id);
      }
    }
    this.crystalVfx.pruneRemovedTowers(activeTowerIds);

    // 2. Sync Melee Units (with overhead emerald-green HP bar)
    const activeMeleeIds = new Set<number>();
    for (const u of sesi.getDaftarUnitMelee()) {
      if (!u.isHidup()) continue;
      activeMeleeIds.add(u.getId());
      if (!this.meleeMeshes.has(u.getId())) {
        const group = this.assets.createInstance(u.getTipeAsset());
        const hpBg = new THREE.Mesh(
          new THREE.PlaneGeometry(0.95, 0.14),
          new THREE.MeshBasicMaterial({ color: 0x1e1b18, side: THREE.DoubleSide })
        );
        const hpFill = new THREE.Mesh(
          new THREE.PlaneGeometry(0.9, 0.1),
          new THREE.MeshBasicMaterial({ color: 0x2ecc71, side: THREE.DoubleSide })
        );
        hpFill.position.z = 0.01;
        hpBg.add(hpFill);
        hpBg.position.y = 1.45;
        group.add(hpBg);
        const pos = this.gridToWorld(u.getPosisiX(), u.getPosisiY(), peta);
        group.position.set(pos.x, 0.22, pos.z);
        this.scene.add(group);
        this.meleeMeshes.set(u.getId(), { group, hpFill });
      }
      const entry = this.meleeMeshes.get(u.getId())!;
      const ratio = Math.max(0.01, u.getHp() / Math.max(1, u.getHpMaks()));
      entry.hpFill.scale.x = ratio;
      entry.hpFill.position.x = -(1 - ratio) * 0.45;
      entry.hpFill.parent!.lookAt(this.camera.position);
    }
    for (const [id, entry] of this.meleeMeshes) {
      if (!activeMeleeIds.has(id)) {
        this.scene.remove(entry.group);
        this.meleeMeshes.delete(id);
      }
    }

    // 3. Sync Enemies
    const activeEnemyIds = new Set<number>();
    for (const e of musuhAktif) {
      if (!e.isHidup()) continue;
      activeEnemyIds.add(e.getId());
      if (!this.enemyMeshes.has(e.getId())) {
        const group = this.assets.createInstance(e.getTipeAsset());
        const hpBg = new THREE.Mesh(
          new THREE.PlaneGeometry(0.95, 0.14),
          new THREE.MeshBasicMaterial({ color: 0x1e1b18, side: THREE.DoubleSide })
        );
        const hpFill = new THREE.Mesh(
          new THREE.PlaneGeometry(0.9, 0.1),
          new THREE.MeshBasicMaterial({ color: 0xd9483b, side: THREE.DoubleSide })
        );
        hpFill.position.z = 0.01;
        hpBg.add(hpFill);
        hpBg.position.y = e.getTipeAsset() === 'boss' ? 1.85 : 1.25;
        group.add(hpBg);
        this.scene.add(group);
        this.enemyMeshes.set(e.getId(), { group, hpFill });
      }
      const entry = this.enemyMeshes.get(e.getId())!;
      const pos = this.gridToWorld(e.getPosisiX(), e.getPosisiY(), peta);
      const bob = Math.abs(Math.sin(this.animTime * 9 + e.getId())) * 0.09;
      entry.group.position.set(pos.x, 0.22 + bob, pos.z);

      const ratio = Math.max(0.01, e.getHp() / Math.max(1, e.getHpMaks()));
      entry.hpFill.scale.x = ratio;
      entry.hpFill.position.x = -(1 - ratio) * 0.45;
      (entry.hpFill.material as THREE.MeshBasicMaterial).color.setHex(
        e.isSedangMelambat() ? 0x62c8ff : 0xd9483b
      );
      entry.hpFill.parent!.lookAt(this.camera.position);
    }
    for (const [id, entry] of this.enemyMeshes) {
      if (!activeEnemyIds.has(id)) {
        this.scene.remove(entry.group);
        this.enemyMeshes.delete(id);
      }
    }

    // 4. Sync Projectiles
    const activeProjIds = new Set<number>();
    for (const p of proyektilAktif) {
      if (!p.isAktif()) continue;
      activeProjIds.add(p.getId());
      const isCannon = p.getSumber() instanceof MenaraMeriam;
      const isIce = p.getSumber() instanceof MenaraEs;
      if (!this.projectileMeshes.has(p.getId())) {
        let obj: THREE.Object3D;
        if (isCannon) {
          obj = this.assets.createInstance('cannonball');
        } else if (isIce) {
          obj = this.crystalVfx.createIceProjectileGroup();
        } else {
          obj = new THREE.Mesh(
            new THREE.SphereGeometry(0.14, 8, 8),
            new THREE.MeshBasicMaterial({ color: 0xf4ebdc })
          );
        }
        this.scene.add(obj);
        this.projectileMeshes.set(p.getId(), obj);
      }
      const mesh = this.projectileMeshes.get(p.getId())!;
      const pos = this.gridToWorld(p.getX(), p.getY(), peta);
      if (isIce) {
        const scaleBonus = 1 + (p.getSumber().getLevel() - 1) * 0.08;
        const startY = 0.62 + 2.15 * scaleBonus;
        const prog = p.getProgresTerbang();
        const py = startY + (0.85 - startY) * prog;
        const tPos = this.gridToWorld(p.getTarget().getPosisiX(), p.getTarget().getPosisiY(), peta);
        this.crystalVfx.updateIceProjectile(
          mesh as THREE.Group,
          pos.x,
          py,
          pos.z,
          tPos.x,
          0.85,
          tPos.z,
          dt,
          p.getId()
        );
      } else if (isCannon) {
        const straightY = 1.12 + (0.68 - 1.12) * p.getProgresTerbang();
        mesh.position.set(pos.x, straightY, pos.z);
      } else {
        mesh.position.set(pos.x, 1.25, pos.z);
      }
    }
    for (const [id, mesh] of this.projectileMeshes) {
      if (!activeProjIds.has(id)) {
        this.scene.remove(mesh);
        this.projectileMeshes.delete(id);
      }
    }

    this.crystalVfx.updateAndBillboard(dt, this.camera);

    // 5. Impact Rings
    for (let i = this.impactRings.length - 1; i >= 0; i--) {
      const ring = this.impactRings[i];
      ring.age += dt;
      const t = ring.age / ring.duration;
      if (t >= 1) {
        this.scene.remove(ring.mesh);
        this.impactRings.splice(i, 1);
      } else {
        ring.mesh.scale.setScalar(1 + t * ring.maxScale);
        (ring.mesh.material as THREE.MeshBasicMaterial).opacity = (1 - t) * 0.85;
      }
    }

    // 6. Fortress Hit Shake
    if (this.fortressFlash > 0 && this.fortressGroup) {
      this.fortressFlash = Math.max(0, this.fortressFlash - dt);
      const shake = Math.sin(this.fortressFlash * 55) * 0.12;
      this.fortressGroup.position.y = 0.12 + Math.abs(shake);
    }

    // 7. Range ring for selected tower
    if (selectedTower && this.placementMode === 'none') {
      const pos = this.gridToWorld(selectedTower.getPosisiX(), selectedTower.getPosisiY(), peta);
      const r = selectedTower.getJangkauan() * TILE_SIZE;
      this.rangeRing.position.set(pos.x, 0.68, pos.z);
      this.rangeRing.scale.set(r, r, 1);
      this.rangeRing.visible = true;
    } else if (this.placementMode === 'none') {
      this.rangeRing.visible = false;
    }

    this.controls.update();
    this.renderer.render(this.scene, this.camera);
  }

  private bindEvents(): void {
    const dom = this.renderer.domElement;

    const updatePointer = (ev: MouseEvent) => {
      const rect = dom.getBoundingClientRect();
      this.pointer.x = ((ev.clientX - rect.left) / rect.width) * 2 - 1;
      this.pointer.y = -((ev.clientY - rect.top) / rect.height) * 2 + 1;
    };

    dom.addEventListener('pointermove', (ev) => {
      if (!this.activeSession) return;
      updatePointer(ev);
      this.raycaster.setFromCamera(this.pointer, this.camera);
      const hits = this.raycaster.intersectObjects(this.tileMeshes);
      if (hits.length > 0 && typeof hits[0].object.userData.gx === 'number') {
        const { gx, gy, isRoad } = hits[0].object.userData as { gx: number; gy: number; isRoad: boolean };
        this.hoverGrid = { x: gx, y: gy };
        const pos = this.gridToWorld(gx, gy, this.activeSession.getPetaPermainan());
        this.hoverHighlight.position.set(pos.x, isRoad ? 0.28 : 0.68, pos.z);
        this.hoverHighlight.visible = true;

        const petak = this.activeSession.getPetaPermainan().cariPetak(gx, gy);
        const needsRoad = this.placementMode === 'knight' || this.placementMode === 'shield';
        const valid =
          this.placementMode === 'none'
            ? true
            : needsRoad
            ? petak.dapatDitempatkanMelee()
            : petak.dapatDibangunMenara();
        (this.hoverHighlight.material as THREE.MeshBasicMaterial).color.setHex(valid ? 0x62d478 : 0xd9483b);

        if (this.placementMode !== 'none' && !needsRoad) {
          const r = (this.placementMode === 'archer' ? 3.5 : this.placementMode === 'cannon' ? 2.5 : 3.0) * TILE_SIZE;
          this.rangeRing.position.set(pos.x, 0.72, pos.z);
          this.rangeRing.scale.set(r, r, 1);
          this.rangeRing.visible = true;
        } else if (this.placementMode !== 'none') {
          this.rangeRing.visible = false;
        }
      } else {
        this.hoverGrid = null;
        this.hoverHighlight.visible = false;
      }
    });

    let downX = 0;
    let downY = 0;
    dom.addEventListener('pointerdown', (ev) => {
      downX = ev.clientX;
      downY = ev.clientY;
    });

    dom.addEventListener('pointerup', (ev) => {
      if (ev.button !== 0) return;
      if (Math.hypot(ev.clientX - downX, ev.clientY - downY) > 6) return; // Ignore camera orbit drags
      if (this.hoverGrid && this.onTileClick) {
        this.onTileClick(this.hoverGrid.x, this.hoverGrid.y);
      }
    });

    window.addEventListener('resize', () => {
      const w = Math.max(300, this.container.clientWidth);
      const h = Math.max(300, this.container.clientHeight);
      this.camera.aspect = w / h;
      this.camera.updateProjectionMatrix();
      this.renderer.setSize(w, h);
    });
  }
}
