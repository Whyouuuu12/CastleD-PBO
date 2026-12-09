import './style.css';
import {
  KonfigurasiLevel,
  KsatriaPedang,
  Menara,
  MenaraEs,
  MenaraMeriam,
  MenaraPemanah,
  Musuh,
  MusuhBiasa,
  MusuhBos,
  PenjagaPerisai,
  ProfilPemain,
  Proyektil,
  SesiPermainan,
  UnitMelee,
} from './domain/entities';
import { RepositoriLevelLokal, RepositoriSkorLokal } from './domain/repositories';
import { LayananLevelKustom, LayananPermainan } from './domain/services';
import { AssetManager3D } from './engine3d/AssetManager3D';
import { FortressScene3D, PlacementMode } from './engine3d/FortressScene3D';

// Composition Root (DIP): rakit repository & service di sini
const repoSkor = new RepositoriSkorLokal();
const repoLevel = new RepositoriLevelLokal();
const layananPermainan = new LayananPermainan(repoSkor);
const layananLevel = new LayananLevelKustom(repoLevel);
const assetManager = new AssetManager3D();

const viewport = document.getElementById('viewport-3d') as HTMLElement;
const scene3d = new FortressScene3D(viewport, assetManager);

// UI References
const hudProfile = document.getElementById('hud-profile')!;
const hudHp = document.getElementById('hud-hp')!;
const hudCoins = document.getElementById('hud-coins')!;
const hudWave = document.getElementById('hud-wave')!;
const hudScore = document.getElementById('hud-score')!;
const hudFastBadge = document.getElementById('hud-fast-badge')!;
const statusMsg = document.getElementById('status-msg')!;
const glbStatus = document.getElementById('glb-status')!;

const btnWave = document.getElementById('btn-wave') as HTMLButtonElement;
const btnPause = document.getElementById('btn-pause') as HTMLButtonElement;
const btnSpeed = document.getElementById('btn-speed') as HTMLButtonElement;
const btnResetCam = document.getElementById('btn-reset-cam') as HTMLButtonElement;
const btnEditor = document.getElementById('btn-editor') as HTMLButtonElement;

const inspTitle = document.getElementById('insp-title')!;
const inspDetail = document.getElementById('insp-detail')!;
const btnUpgrade = document.getElementById('btn-upgrade') as HTMLButtonElement;
const btnSell = document.getElementById('btn-sell') as HTMLButtonElement;

const modalEditor = document.getElementById('modal-editor')!;
const btnCloseEditor = document.getElementById('btn-close-editor')!;
const inpProfile = document.getElementById('inp-profile') as HTMLInputElement;
const inpLevelCode = document.getElementById('inp-level-code') as HTMLSelectElement;
const inpCoins = document.getElementById('inp-coins') as HTMLInputElement;
const inpBonusAtt = document.getElementById('inp-bonus-att') as HTMLInputElement;
const inpHp = document.getElementById('inp-hp') as HTMLInputElement;
const inpWaves = document.getElementById('inp-waves') as HTMLInputElement;
const inpEnemies = document.getElementById('inp-enemies') as HTMLInputElement;
const btnSaveStart = document.getElementById('btn-save-start')!;
const scoreListEl = document.getElementById('score-list')!;
const btnExportCsv = document.getElementById('btn-export-csv')!;
const btnResetScores = document.getElementById('btn-reset-scores')!;

const modalEnd = document.getElementById('modal-end')!;
const endTitle = document.getElementById('end-title')!;
const endSummary = document.getElementById('end-summary')!;
const btnReplay = document.getElementById('btn-replay')!;
const btnEndScores = document.getElementById('btn-end-scores')!;

const unitButtons = Array.from(document.querySelectorAll<HTMLButtonElement>('.unit-btn'));

// Runtime State
let sesi!: SesiPermainan;
let mode: PlacementMode = 'none';
let selectedTower: Menara | null = null;
let selectedMelee: UnitMelee | null = null;
let antreanSpawn: Musuh[] = [];
let musuhAktif: Musuh[] = [];
let proyektilAktif: Proyektil[] = [];
const iceChargeTimers = new Map<number, number>();
const iceFlashTimers = new Map<number, number>();
const iceTowerGlows = new Map<number, number>();
let waveRunning = false;
let paused = false;
let ended = false;
let simSpeed = 1;
let spawnTimer = 0;

function setStatus(msg: string): void {
  statusMsg.textContent = msg;
}

function setPlacementMode(next: PlacementMode): void {
  if (ended) return;
  mode = mode === next ? 'none' : next;
  selectedTower = null;
  selectedMelee = null;
  scene3d.setPlacementMode(mode);
  unitButtons.forEach((b) => b.classList.toggle('active', b.dataset.mode === mode));
  updateInspector();
  if (mode === 'none') {
    setStatus('Mode penempatan dibatalkan.');
  } else {
    const isRoad = mode === 'knight' || mode === 'shield';
    setStatus(isRoad ? 'Klik jalur batu (tengah) untuk menempatkan unit melee.' : 'Klik dataran tinggi rumput untuk membangun menara.');
  }
}

function updateHud(): void {
  hudProfile.textContent = `${sesi.getProfilPemain().getNamaProfil()} [${sesi.getKonfigurasi().getKodeLevel()}]`;
  hudHp.textContent = `Markas: ${sesi.getNyawaMarkas()}/${sesi.getNyawaMarkasMaks()}`;
  hudCoins.textContent = `Koin: ${sesi.getKoin()}`;
  const waveShown = Math.min(sesi.getDaftarGelombang().length, sesi.getIndeksGelombangAktif() + (waveRunning ? 1 : 0));
  hudWave.textContent = `Gelombang: ${waveShown}/${sesi.getDaftarGelombang().length}`;
  hudScore.textContent = `Skor: ${sesi.getSkor()}`;
}

function updateInspector(): void {
  if (selectedTower) {
    const maks = selectedTower.sudahLevelMaks();
    inspTitle.textContent = `${selectedTower.getNama()} (Lv.${selectedTower.getLevel()}/${Menara.LEVEL_MAKS})`;
    inspDetail.textContent = `Daya Rusak: ${selectedTower.getDayaRusak()} | Jangkauan: ${selectedTower.getJangkauan().toFixed(1)} | Jeda: ${selectedTower.getJedaTembak().toFixed(2)}s | Proyektil: ${selectedTower.getKecepatanProyektil().toFixed(1)} | ${selectedTower.getStrategiSerangan().getDeskripsiStrategi()}`;
    btnUpgrade.disabled = maks;
    btnUpgrade.textContent = maks
      ? `Level Maks (Lv.${Menara.LEVEL_MAKS})`
      : `Upgrade (${selectedTower.getBiayaUpgrade()} Koin)`;
    btnSell.textContent = `Jual Menara (+${selectedTower.hitungHargaJual()} Koin)`;
    btnUpgrade.classList.remove('hidden');
    btnSell.classList.remove('hidden');
  } else if (selectedMelee) {
    const maks = selectedMelee.sudahLevelMaks();
    inspTitle.textContent = `${selectedMelee.getNama()} (Lv.${selectedMelee.getLevel()}/${UnitMelee.LEVEL_MAKS})`;
    inspDetail.textContent = `HP: ${selectedMelee.getHp()}/${selectedMelee.getHpMaks()} | Daya Melee: ${selectedMelee.getDayaRusakMelee()}`;
    btnUpgrade.disabled = maks;
    btnUpgrade.textContent = maks
      ? `Level Maks (Lv.${UnitMelee.LEVEL_MAKS})`
      : `Upgrade (${selectedMelee.getBiayaUpgrade()} Koin)`;
    btnUpgrade.classList.remove('hidden');
    btnSell.classList.add('hidden');
  } else {
    inspTitle.textContent = 'Inspektor Unit (UC-04)';
    inspDetail.textContent = 'Klik menara atau unit melee di arena 3D untuk melihat statistik, upgrade, atau jual.';
    btnUpgrade.classList.add('hidden');
    btnSell.classList.add('hidden');
  }
}

function startSession(profil: ProfilPemain, konfig: KonfigurasiLevel): void {
  sesi = new SesiPermainan(profil, konfig);
  mode = 'none';
  selectedTower = null;
  selectedMelee = null;
  antreanSpawn = [];
  musuhAktif = [];
  proyektilAktif = [];
  iceChargeTimers.clear();
  iceFlashTimers.clear();
  iceTowerGlows.clear();
  waveRunning = false;
  paused = false;
  ended = false;
  simSpeed = 1;
  spawnTimer = 0;

  btnWave.disabled = false;
  btnPause.textContent = 'Jeda';
  btnSpeed.textContent = '1x';
  hudFastBadge.classList.add('hidden');
  modalEnd.classList.add('hidden');
  scene3d.setPlacementMode('none');
  unitButtons.forEach((b) => b.classList.remove('active'));
  scene3d.buildBoard(sesi);
  updateHud();
  updateInspector();
  setStatus(`Sesi 3D dimulai (${konfig.getKodeLevel()}). Bangun menara lalu klik Mulai Gelombang.`);
}

function startNextWave(): void {
  if (ended || waveRunning || sesi.isSemuaGelombangSelesai()) return;
  const idx = sesi.getIndeksGelombangAktif();
  const gel = sesi.getDaftarGelombang()[idx];
  const konfig = sesi.getKonfigurasi();
  const roadY = sesi.getPetaPermainan().getBarisJalur();
  const baseCount = konfig.getMusuhPerGelombang() + idx;
  const bonusHp = idx * 20;

  for (let i = 0; i < baseCount; i++) {
    const goblin = new MusuhBiasa(-0.5, roadY, bonusHp);
    goblin.terapkanSkalaKesulitan(konfig.getPengaliKekuatanMusuh());
    gel.tambahMusuh(goblin);
  }
  if (gel.getNomorGelombang() >= 2 || idx === sesi.getDaftarGelombang().length - 1) {
    const bossCount = idx === sesi.getDaftarGelombang().length - 1 ? 2 : 1;
    for (let b = 0; b < bossCount; b++) {
      const raja = new MusuhBos(-0.5, roadY, 8 + idx * 2, bonusHp * 2);
      raja.terapkanSkalaKesulitan(konfig.getPengaliKekuatanMusuh());
      gel.tambahMusuh(raja);
    }
  }
  gel.picuEventKecepatan();
  antreanSpawn = [...gel.getDaftarMusuh()];
  waveRunning = true;
  spawnTimer = 0;
  btnWave.disabled = true;
  hudFastBadge.classList.toggle('hidden', !gel.isEventCepatAktif());
  setStatus(
    gel.isEventCepatAktif()
      ? `Gelombang ${gel.getNomorGelombang()} dimulai! EVENT CEPAT 1.5x aktif!`
      : `Gelombang ${gel.getNomorGelombang()} dimulai (${antreanSpawn.length} musuh).`
  );
  updateHud();
}

function finishSession(victory: boolean): void {
  ended = true;
  waveRunning = false;
  btnWave.disabled = true;
  layananPermainan.akhiriSesiDanSimpanSkor(sesi);
  endTitle.textContent = victory ? 'BENTENG BERTAHAN!' : 'MARKAS RUNTUH';
  endSummary.textContent = `Profil ${sesi.getProfilPemain().getNamaProfil()} mengalahkan ${sesi.getMusuhDikalahkan()} musuh dengan sisa markas ${sesi.getNyawaMarkas()} HP. Skor Akhir: ${sesi.hitungSkorAkhir()} (tersimpan di lokal).`;
  modalEnd.classList.remove('hidden');
  updateHud();
}

function updateSimulation(dt: number): void {
  if (ended || paused) return;

  if (waveRunning && antreanSpawn.length > 0) {
    spawnTimer -= dt;
    if (spawnTimer <= 0) {
      musuhAktif.push(antreanSpawn.shift()!);
      spawnTimer = sesi.getKonfigurasi().getJedaSpawnDetik();
    }
  }

  for (const m of musuhAktif) {
    m.aturStatusDihadang(false);
    m.perbaruiStatusEfek(dt);
  }

  for (const u of sesi.getDaftarUnitMelee()) {
    u.kurangiCooldown(dt);
    if (!u.isHidup()) continue;
    let blocked = 0;
    let target: Musuh | null = null;
    for (const m of musuhAktif) {
      if (!m.isHidup() || m.isSudahMencapaiMarkas()) continue;
      if (Math.abs(m.getPosisiX() - u.getPosisiX()) <= 0.5 && blocked < u.getKapasitasHadangEfektif()) {
        m.aturStatusDihadang(true);
        blocked++;
        if (!target) target = m;
        m.serangBalik(u);
      }
    }
    if (target && u.siapBertarung()) {
      u.bertarung(target);
    }
  }
  layananPermainan.bersihkanUnitGugurDariPeta(sesi);
  if (selectedMelee && !selectedMelee.isHidup()) {
    selectedMelee = null;
    updateInspector();
  }

  const peta = sesi.getPetaPermainan();
  for (const m of musuhAktif) {
    if (!m.isHidup() || m.isSudahMencapaiMarkas()) continue;
    m.bergerakMaju(dt);
    if (m.getPosisiX() >= peta.getLebar() - 0.15) {
      m.tandaiMencapaiMarkas();
      sesi.kurangiNyawaMarkas(m.getDayaSerangMarkas());
      scene3d.triggerFortressHit();
    }
  }

  iceTowerGlows.clear();
  for (const tower of sesi.getDaftarMenara()) {
    tower.kurangiCooldown(dt);
    const tid = tower.getId();
    const prevFlash = iceFlashTimers.get(tid) ?? 0;
    if (prevFlash > 0) {
      iceFlashTimers.set(tid, Math.max(0, prevFlash - dt));
    }

    if (!tower.siapMenembak()) {
      if (tower instanceof MenaraEs) {
        iceChargeTimers.set(tid, 0);
        const fl = (iceFlashTimers.get(tid) ?? 0) / 0.2;
        iceTowerGlows.set(tid, fl * 1.35);
      }
      continue;
    }

    let best: Musuh | null = null;
    let maxX = -Infinity;
    for (const m of musuhAktif) {
      if (!m.isHidup() || m.isSudahMencapaiMarkas()) continue;
      const dist = Math.hypot(m.getPosisiX() - tower.getPosisiX(), m.getPosisiY() - tower.getPosisiY());
      if (dist <= tower.getJangkauan() && m.getPosisiX() > maxX) {
        maxX = m.getPosisiX();
        best = m;
      }
    }

    if (tower instanceof MenaraEs) {
      if (best) {
        const nextCharge = (iceChargeTimers.get(tid) ?? 0) + dt;
        scene3d.emitIceCharging(tower.getPosisiX(), tower.getPosisiY(), tower.getLevel(), dt);
        if (nextCharge >= MenaraEs.DURASI_CHARGE) {
          scene3d.emitIceCast(tower.getPosisiX(), tower.getPosisiY(), tower.getLevel());
          proyektilAktif.push(
            new Proyektil(tower.getPosisiX(), tower.getPosisiY(), tower.getKecepatanProyektil(), best, tower)
          );
          iceChargeTimers.set(tid, 0);
          iceFlashTimers.set(tid, 0.2);
          iceTowerGlows.set(tid, 1.35);
          tower.resetCooldown();
        } else {
          iceChargeTimers.set(tid, nextCharge);
          iceTowerGlows.set(tid, Math.min(1, nextCharge / MenaraEs.DURASI_CHARGE));
        }
      } else {
        const decayed = Math.max(0, (iceChargeTimers.get(tid) ?? 0) - dt * 3.0);
        iceChargeTimers.set(tid, decayed);
        const fl = (iceFlashTimers.get(tid) ?? 0) / 0.2;
        iceTowerGlows.set(tid, Math.max(decayed / MenaraEs.DURASI_CHARGE, fl * 1.35));
      }
      continue;
    }

    if (best) {
      const isCannon = tower instanceof MenaraMeriam;
      const spd = tower.getKecepatanProyektil();
      let sx = tower.getPosisiX();
      let sy = tower.getPosisiY();
      if (isCannon) {
        const dx = best.getPosisiX() - sx;
        const dy = best.getPosisiY() - sy;
        const len = Math.max(0.01, Math.hypot(dx, dy));
        sx += (dx / len) * 0.38;
        sy += (dy / len) * 0.38;
      }
      proyektilAktif.push(new Proyektil(sx, sy, spd, best, tower));
      tower.resetCooldown();
    }
  }

  for (let i = proyektilAktif.length - 1; i >= 0; i--) {
    const p = proyektilAktif[i];
    const hit = p.perbarui(dt, musuhAktif);
    if (hit) {
      if (p.getSumber() instanceof MenaraMeriam) {
        scene3d.spawnImpact(p.getX(), p.getY(), 0xff8a2b, 3.6);
      } else if (p.getSumber() instanceof MenaraEs) {
        scene3d.spawnImpact(p.getX(), p.getY(), 0x64c8ff, 2.0);
        scene3d.spawnIceImpactShatter(p.getX(), p.getY());
      }
    }
    if (!p.isAktif()) proyektilAktif.splice(i, 1);
  }

  for (let i = musuhAktif.length - 1; i >= 0; i--) {
    const m = musuhAktif[i];
    if (!m.isHidup()) {
      if (!m.isHadiahDiberikan()) {
        m.tandaiHadiahDiberikan();
        sesi.tambahKoinDanSkor(m.getHadiahKoin(), m.getHadiahKoin() * 5);
        sesi.catatMusuhDikalahkan();
      }
      musuhAktif.splice(i, 1);
    } else if (m.isSudahMencapaiMarkas()) {
      musuhAktif.splice(i, 1);
    }
  }

  if (sesi.isKalah()) {
    finishSession(false);
    return;
  }

  if (waveRunning && antreanSpawn.length === 0 && musuhAktif.length === 0) {
    waveRunning = false;
    hudFastBadge.classList.add('hidden');
    sesi.majuKeGelombangBerikutnya();
    if (sesi.isSemuaGelombangSelesai()) {
      finishSession(true);
      return;
    }
    btnWave.disabled = false;
    setStatus('Gelombang ditahan! Perkuat pertahanan lalu klik Mulai Gelombang berikutnya.');
  }

  updateHud();
}

// Tile click handler
scene3d.setTileClickHandler((gx, gy) => {
  if (ended) return;
  if (mode !== 'none') {
    let ok = false;
    if (mode === 'archer') ok = layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraPemanah(gx, gy));
    if (mode === 'cannon') ok = layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraMeriam(gx, gy));
    if (mode === 'ice') ok = layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraEs(gx, gy));
    if (mode === 'knight') ok = layananPermainan.tempatkanUnitMeleePadaJalur(sesi, new KsatriaPedang(gx, gy));
    if (mode === 'shield') ok = layananPermainan.tempatkanUnitMeleePadaJalur(sesi, new PenjagaPerisai(gx, gy));
    setStatus(ok ? `Unit ditempatkan di petak (${gx}, ${gy}).` : 'Tidak bisa menempatkan unit di petak ini (periksa jenis petak atau koin).');
    updateHud();
    return;
  }

  selectedTower = sesi.getDaftarMenara().find((m) => m.getPosisiX() === gx && m.getPosisiY() === gy) ?? null;
  selectedMelee = selectedTower
    ? null
    : sesi.getDaftarUnitMelee().find((u) => u.getPosisiX() === gx && u.getPosisiY() === gy) ?? null;
  updateInspector();
});

// UI Wiring
unitButtons.forEach((btn) => {
  btn.addEventListener('click', () => setPlacementMode((btn.dataset.mode as PlacementMode) ?? 'none'));
});

btnWave.addEventListener('click', startNextWave);
btnPause.addEventListener('click', () => {
  if (ended) return;
  paused = !paused;
  btnPause.textContent = paused ? 'Lanjut' : 'Jeda';
  setStatus(paused ? 'Simulasi 3D dijeda.' : 'Simulasi 3D dilanjutkan.');
});
btnSpeed.addEventListener('click', () => {
  simSpeed = simSpeed === 1 ? 2 : 1;
  btnSpeed.textContent = `${simSpeed}x`;
});
btnResetCam.addEventListener('click', () => scene3d.resetCamera());

btnUpgrade.addEventListener('click', () => {
  if (selectedTower) {
    if (selectedTower.sudahLevelMaks()) {
      setStatus(`${selectedTower.getNama()} sudah mencapai level maksimum (Lv.${Menara.LEVEL_MAKS}).`);
      return;
    }
    const cost = selectedTower.getBiayaUpgrade();
    const ok = layananPermainan.upgradeMenara(sesi, selectedTower, cost);
    setStatus(ok ? `${selectedTower.getNama()} naik ke Level ${selectedTower.getLevel()}/${Menara.LEVEL_MAKS}!` : `Koin tidak cukup (butuh ${cost}).`);
  } else if (selectedMelee) {
    if (selectedMelee.sudahLevelMaks()) {
      setStatus(`${selectedMelee.getNama()} sudah mencapai level maksimum (Lv.${UnitMelee.LEVEL_MAKS}).`);
      return;
    }
    const cost = selectedMelee.getBiayaUpgrade();
    const ok = layananPermainan.upgradeUnitMelee(sesi, selectedMelee, cost);
    setStatus(ok ? `${selectedMelee.getNama()} naik ke Level ${selectedMelee.getLevel()}/${UnitMelee.LEVEL_MAKS}!` : `Koin tidak cukup (butuh ${cost}).`);
  }
  updateHud();
  updateInspector();
});

btnSell.addEventListener('click', () => {
  if (!selectedTower) return;
  const refund = selectedTower.hitungHargaJual();
  const nama = selectedTower.getNama();
  if (layananPermainan.jualMenara(sesi, selectedTower)) {
    selectedTower = null;
    setStatus(`${nama} dijual (+${refund} Koin).`);
    updateHud();
    updateInspector();
  }
});

// Editor & Scores Modal
function renderScoreList(): void {
  const scores = layananPermainan.ambilDaftarSkor();
  if (scores.length === 0) {
    scoreListEl.innerHTML = '<p class="muted small">Belum ada skor lokal tersimpan. Selesaikan satu sesi untuk mencatat rekor.</p>';
    return;
  }
  scoreListEl.innerHTML = scores
    .map(
      (s, i) =>
        `<div class="score-row"><strong>#${i + 1} ${s.profil}</strong><span>${s.skor} poin (${s.waktu})</span></div>`
    )
    .join('');
}

function loadLevelToEditor(): void {
  const k = layananLevel.muatKonfigurasiDefault(inpLevelCode.value);
  inpCoins.value = String(k.getKoinAwal());
  inpBonusAtt.value = String(k.getBonusSeranganAwal());
  inpHp.value = String(k.getNyawaMarkasAwal());
  inpWaves.value = String(k.getJumlahGelombang());
  inpEnemies.value = String(k.getMusuhPerGelombang());
}

btnEditor.addEventListener('click', () => {
  loadLevelToEditor();
  renderScoreList();
  modalEditor.classList.remove('hidden');
});
btnCloseEditor.addEventListener('click', () => modalEditor.classList.add('hidden'));
inpLevelCode.addEventListener('change', loadLevelToEditor);

btnSaveStart.addEventListener('click', () => {
  const nama = inpProfile.value.trim() || 'Komandan_FG';
  const konfig = layananLevel.muatKonfigurasiDefault(inpLevelCode.value);
  layananLevel.perbaruiKonfigurasiLengkap(
    konfig,
    Math.max(50, Number(inpCoins.value) || 350),
    Math.max(1, Number(inpHp.value) || 20),
    Math.max(1, Number(inpWaves.value) || 3),
    Math.max(1, Number(inpEnemies.value) || konfig.getMusuhPerGelombang()),
    konfig.getJedaSpawnDetik(),
    Math.max(0, Number(inpBonusAtt.value) || 0)
  );
  modalEditor.classList.add('hidden');
  startSession(new ProfilPemain(nama), konfig);
});

btnExportCsv.addEventListener('click', () => {
  const blob = new Blob([layananPermainan.buatCsvSkor()], { type: 'text/csv;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = 'local_high_scores.csv';
  a.click();
});

btnResetScores.addEventListener('click', () => {
  layananPermainan.resetDaftarSkor();
  renderScoreList();
});

btnReplay.addEventListener('click', () => {
  startSession(sesi.getProfilPemain(), sesi.getKonfigurasi());
});
btnEndScores.addEventListener('click', () => {
  modalEnd.classList.add('hidden');
  renderScoreList();
  modalEditor.classList.remove('hidden');
});

window.addEventListener('keydown', (ev) => {
  if (ev.target instanceof HTMLInputElement || ev.target instanceof HTMLSelectElement) return;
  if (ev.key === '1') setPlacementMode('archer');
  if (ev.key === '2') setPlacementMode('cannon');
  if (ev.key === '3') setPlacementMode('ice');
  if (ev.key === '4') setPlacementMode('knight');
  if (ev.key === '5') setPlacementMode('shield');
  if (ev.key === 'Escape') {
    setPlacementMode('none');
    modalEditor.classList.add('hidden');
  }
  if (ev.key === ' ') {
    ev.preventDefault();
    if (!waveRunning && !ended) startNextWave();
    else if (!ended) btnPause.click();
  }
});

// Boot Prototype 3D
async function boot(): Promise<void> {
  const loadedGlb = await assetManager.preloadCustomGlbAssets();
  if (loadedGlb.length > 0) {
    glbStatus.textContent = `Model Blender (.glb) termuat: ${loadedGlb.join(', ')}.`;
  }
  startSession(new ProfilPemain('Komandan_FG'), layananLevel.muatKonfigurasiDefault('NORMAL'));

  let last = performance.now();
  const loop = (now: number) => {
    const rawDt = Math.min(0.05, (now - last) / 1000);
    last = now;
    updateSimulation(rawDt * simSpeed);
    scene3d.syncAndRender(rawDt, sesi, musuhAktif, proyektilAktif, selectedTower, iceTowerGlows);
    requestAnimationFrame(loop);
  };
  requestAnimationFrame(loop);
}

boot();
