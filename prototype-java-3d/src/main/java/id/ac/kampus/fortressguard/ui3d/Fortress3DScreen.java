package id.ac.kampus.fortressguard.ui3d;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.CameraInputController;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Plane;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import id.ac.kampus.fortressguard.model.Gelombang;
import id.ac.kampus.fortressguard.model.KonfigurasiLevel;
import id.ac.kampus.fortressguard.model.KsatriaPedang;
import id.ac.kampus.fortressguard.model.Menara;
import id.ac.kampus.fortressguard.model.MenaraEs;
import id.ac.kampus.fortressguard.model.MenaraMeriam;
import id.ac.kampus.fortressguard.model.MenaraPemanah;
import id.ac.kampus.fortressguard.model.Musuh;
import id.ac.kampus.fortressguard.model.MusuhBiasa;
import id.ac.kampus.fortressguard.model.MusuhBos;
import id.ac.kampus.fortressguard.model.PenjagaPerisai;
import id.ac.kampus.fortressguard.model.PetaPermainan;
import id.ac.kampus.fortressguard.model.Petak;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.Proyektil;
import id.ac.kampus.fortressguard.model.SesiPermainan;
import id.ac.kampus.fortressguard.model.UnitMelee;
import id.ac.kampus.fortressguard.service.LayananLevelKustom;
import id.ac.kampus.fortressguard.service.LayananPermainan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Antarmuka True 3D Java (LibGDX) yang terhubung langsung ke package SOLID
 * (model, strategy, repository, service) FortressGuard 2D/3D.
 */
public class Fortress3DScreen extends ApplicationAdapter {
    private static final float TILE_SIZE = 2.0f;
    private static final int SIDEBAR_W = 285;
    private static final int HUD_H = 54;

    private enum Mode {
        NONE, ARCHER, CANNON, ICE, KNIGHT, SHIELD
    }

    private final LayananPermainan layananPermainan;
    private final LayananLevelKustom layananLevel;

    private PerspectiveCamera camera;
    private CameraInputController camController;
    private ModelBatch modelBatch;
    private Environment environment;
    private AssetManagerJava3D assets;

    private SpriteBatch uiBatch;
    private ShapeRenderer shapeRenderer;
    private BitmapFont font;

    // Model lingkungan 3D
    private final List<Model> disposableModels = new ArrayList<>();
    private final List<ModelInstance> staticWorld = new ArrayList<>();
    private ModelInstance fortressInstance;
    private ModelInstance gateInstance;
    private ModelInstance hoverBox;
    private Model projectileArrowModel;
    private Model projectileCannonModel;
    private Model projectileIceModel;

    // State permainan (menggunakan kelas domain Java asli!)
    private SesiPermainan sesi;
    private Mode mode = Mode.NONE;
    private Menara selectedTower;
    private UnitMelee selectedMelee;
    private final List<Musuh> spawnQueue = new ArrayList<>();
    private final List<Musuh> activeEnemies = new ArrayList<>();
    private final List<Proyektil> activeProjectiles = new ArrayList<>();

    private boolean waveRunning = false;
    private boolean paused = false;
    private boolean ended = false;
    private boolean victory = false;
    private int simSpeed = 1;
    private double spawnTimer = 0.0;
    private float animTime = 0f;
    private String statusText = "Pilih menara [1-5] lalu klik petak rumput 3D. Klik kanan + seret untuk putar kamera.";
    private int hoverGx = -1;
    private int hoverGy = -1;

    // Area tombol HUD yang dapat diklik
    private final Rectangle rectBtnWave = new Rectangle();
    private final Rectangle rectBtnPause = new Rectangle();
    private final Rectangle rectBtnSpeed = new Rectangle();
    private final Rectangle rectBtnResetCam = new Rectangle();
    private final Rectangle rectBtnRestart = new Rectangle();
    private final Rectangle[] rectUnitBtns = new Rectangle[5];
    private final Rectangle rectBtnUpgrade = new Rectangle();
    private final Rectangle rectBtnSell = new Rectangle();

    public Fortress3DScreen(LayananPermainan layananPermainan, LayananLevelKustom layananLevel) {
        this.layananPermainan = layananPermainan;
        this.layananLevel = layananLevel;
        for (int i = 0; i < 5; i++) {
            rectUnitBtns[i] = new Rectangle();
        }
    }

    @Override
    public void create() {
        modelBatch = new ModelBatch();
        uiBatch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        font = new BitmapFont();
        font.getData().setScale(1.05f);

        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.52f, 0.49f, 0.45f, 1f));
        environment.add(new DirectionalLight().set(1.0f, 0.91f, 0.76f, -0.55f, -0.85f, -0.45f));
        environment.add(new DirectionalLight().set(0.35f, 0.45f, 0.60f, 0.6f, -0.4f, 0.5f));

        camera = new PerspectiveCamera(46f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        resetCamera();

        assets = new AssetManagerJava3D();
        assets.loadAll();

        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        projectileArrowModel = mb.createSphere(0.24f, 0.24f, 0.24f, 8, 8,
                new Material(ColorAttribute.createDiffuse(0.96f, 0.92f, 0.85f, 1f)), attrs);
        projectileCannonModel = mb.createSphere(0.38f, 0.38f, 0.38f, 8, 8,
                new Material(ColorAttribute.createDiffuse(0.16f, 0.15f, 0.15f, 1f)), attrs);
        projectileIceModel = mb.createSphere(0.30f, 0.30f, 0.30f, 8, 8,
                new Material(ColorAttribute.createDiffuse(0.38f, 0.80f, 0.98f, 1f)), attrs);
        disposableModels.add(projectileArrowModel);
        disposableModels.add(projectileCannonModel);
        disposableModels.add(projectileIceModel);

        Model hoverModel = mb.createBox(TILE_SIZE * 0.94f, 0.14f, TILE_SIZE * 0.94f,
                new Material(ColorAttribute.createDiffuse(0.90f, 0.72f, 0.20f, 1f)), attrs);
        disposableModels.add(hoverModel);
        hoverBox = new ModelInstance(hoverModel);

        mulaiSesiBaru();
        bangunDunia3D();

        camController = new CameraInputController(camera);
        camController.rotateButton = Input.Buttons.RIGHT;
        camController.translateButton = Input.Buttons.MIDDLE;
        camController.target.set(1.2f, 0.5f, 0f);

        Gdx.input.setInputProcessor(new InputMultiplexer(new GameInputHandler(), camController));
    }

    private void resetCamera() {
        camera.position.set(-8.5f, 18.5f, 19.5f);
        camera.lookAt(2.2f, 0.8f, 0f);
        camera.near = 1.5f;
        camera.far = 110f;
        camera.update();
    }

    private void mulaiSesiBaru() {
        ProfilPemain profil = new ProfilPemain("Komandan_FG");
        KonfigurasiLevel konfig = layananLevel.muatKonfigurasiDefault("LVL-01");
        this.sesi = new SesiPermainan(profil, konfig);
        this.mode = Mode.NONE;
        this.selectedTower = null;
        this.selectedMelee = null;
        this.spawnQueue.clear();
        this.activeEnemies.clear();
        this.activeProjectiles.clear();
        this.waveRunning = false;
        this.paused = false;
        this.ended = false;
        this.victory = false;
        this.simSpeed = 1;
        this.spawnTimer = 0.0;
        String glbInfo = assets.getCustomLoadedNames().isEmpty()
                ? "Model prosedural 3D aktif (taruh .glb di assets/models/)."
                : "Model Blender termuat: " + String.join(", ", assets.getCustomLoadedNames());
        statusText = "Sesi Java 3D dimulai (" + konfig.getKodeLevel() + "). " + glbInfo;
    }

    private void bangunDunia3D() {
        staticWorld.clear();
        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;

        // Lembah tanah hijau gelap
        Model ground = mb.createBox(90f, 0.2f, 90f,
                new Material(ColorAttribute.createDiffuse(0.24f, 0.34f, 0.20f, 1f)), attrs);
        disposableModels.add(ground);
        ModelInstance groundInst = new ModelInstance(ground);
        groundInst.transform.setToTranslation(0, -0.1f, 0);
        staticWorld.add(groundInst);

        // Petak 10x5 (rumput high-ground vs jalan batu low-ground)
        Model grassA = mb.createBox(TILE_SIZE * 0.96f, 0.62f, TILE_SIZE * 0.96f,
                new Material(ColorAttribute.createDiffuse(0.34f, 0.46f, 0.26f, 1f)), attrs);
        Model grassB = mb.createBox(TILE_SIZE * 0.96f, 0.62f, TILE_SIZE * 0.96f,
                new Material(ColorAttribute.createDiffuse(0.38f, 0.51f, 0.30f, 1f)), attrs);
        Model roadA = mb.createBox(TILE_SIZE * 0.96f, 0.22f, TILE_SIZE * 0.96f,
                new Material(ColorAttribute.createDiffuse(0.64f, 0.53f, 0.39f, 1f)), attrs);
        Model roadB = mb.createBox(TILE_SIZE * 0.96f, 0.22f, TILE_SIZE * 0.96f,
                new Material(ColorAttribute.createDiffuse(0.59f, 0.49f, 0.36f, 1f)), attrs);
        disposableModels.add(grassA);
        disposableModels.add(grassB);
        disposableModels.add(roadA);
        disposableModels.add(roadB);

        PetaPermainan peta = sesi.getPetaPermainan();
        for (Petak p : peta.getDaftarPetak()) {
            Vector3 pos = gridToWorld(p.getKoordinatX(), p.getKoordinatY());
            boolean even = (p.getKoordinatX() + p.getKoordinatY()) % 2 == 0;
            Model m = p.isJalurMusuh() ? (even ? roadA : roadB) : (even ? grassA : grassB);
            float h = p.isJalurMusuh() ? 0.11f : 0.31f;
            ModelInstance inst = new ModelInstance(m);
            inst.transform.setToTranslation(pos.x, h, pos.z);
            staticWorld.add(inst);
        }

        // Gerbang Spawn Barat (tepat di tengah jalan tanah)
        Vector3 spawnPos = gridToWorld(0, peta.getBarisJalur());
        gateInstance = assets.createInstanceRotated(
                AssetManagerJava3D.Key.GATE,
                spawnPos.x - TILE_SIZE * 0.65f, 0.22f, spawnPos.z, 1f, 90f);

        // Pohon pinus dekoratif di sekitar lembah
        Model treeModel = mb.createCone(2.0f, 3.6f, 2.0f, 7,
                new Material(ColorAttribute.createDiffuse(0.18f, 0.32f, 0.17f, 1f)), attrs);
        disposableModels.add(treeModel);
        float[][] trees = {{-12, -9}, {-5, -10}, {4, -10}, {13, -10}, {-11, 9}, {0, 10}, {11, 10}, {21, 0}};
        for (float[] t : trees) {
            ModelInstance ti = new ModelInstance(treeModel);
            ti.transform.setToTranslation(t[0], 1.8f, t[1]);
            staticWorld.add(ti);
        }

        // Benteng 3D Markas Utama megah di sisi timur (selaras lebar 5 baris arena)
        Vector3 endPos = gridToWorld(peta.getLebar() - 1, peta.getBarisJalur());
        fortressInstance = assets.createInstance(
                AssetManagerJava3D.Key.FORTRESS,
                endPos.x + TILE_SIZE * 2.95f, 0.08f, endPos.z, 1f);
    }

    private Vector3 gridToWorld(double gx, double gy) {
        PetaPermainan peta = sesi.getPetaPermainan();
        float startX = -((peta.getLebar() - 1) * TILE_SIZE) / 2f - 1.5f;
        float startZ = -((peta.getTinggi() - 1) * TILE_SIZE) / 2f;
        return new Vector3((float) (startX + gx * TILE_SIZE), 0f, (float) (startZ + gy * TILE_SIZE));
    }

    private void mulaiGelombang() {
        if (ended || waveRunning || sesi.isSemuaGelombangSelesai()) return;
        int idx = sesi.getIndeksGelombangAktif();
        Gelombang gel = sesi.getDaftarGelombang().get(idx);
        KonfigurasiLevel konfig = sesi.getKonfigurasiLevel();
        int roadY = sesi.getPetaPermainan().getBarisJalur();
        int count = konfig.getMusuhPerGelombang() + idx;
        int bonusHp = idx * 20;

        for (int i = 0; i < count; i++) {
            gel.tambahMusuh(new MusuhBiasa(-0.5, roadY, bonusHp));
        }
        if (gel.getNomorGelombang() >= 2 || idx == sesi.getDaftarGelombang().size() - 1) {
            int bos = (idx == sesi.getDaftarGelombang().size() - 1) ? 2 : 1;
            for (int b = 0; b < bos; b++) {
                gel.tambahMusuh(new MusuhBos(-0.5, roadY, 8 + idx * 2, bonusHp * 2));
            }
        }
        gel.picuEventKecepatan();
        spawnQueue.clear();
        spawnQueue.addAll(gel.getDaftarMusuh());
        waveRunning = true;
        spawnTimer = 0.0;
        statusText = gel.isEventCepatAktif()
                ? "Gelombang " + gel.getNomorGelombang() + " dimulai! EVENT CEPAT 1.5x AKTIF!"
                : "Gelombang " + gel.getNomorGelombang() + " dimulai (" + spawnQueue.size() + " musuh).";
    }

    private void updateSimulation(double dt) {
        if (ended || paused) return;

        if (waveRunning && !spawnQueue.isEmpty()) {
            spawnTimer -= dt;
            if (spawnTimer <= 0.0) {
                activeEnemies.add(spawnQueue.remove(0));
                spawnTimer = sesi.getKonfigurasiLevel().getJedaSpawnDetik();
            }
        }

        for (Musuh m : activeEnemies) {
            m.aturStatusDihadang(false);
            m.perbaruiStatusEfek(dt);
        }

        for (UnitMelee u : sesi.getDaftarUnitMelee()) {
            u.kurangiCooldown(dt);
            if (!u.isHidup()) continue;
            int blocked = 0;
            Musuh target = null;
            for (Musuh m : activeEnemies) {
                if (!m.isHidup() || m.isSudahMencapaiMarkas()) continue;
                if (Math.abs(m.getPosisiX() - u.getPosisiX()) <= 0.5 && blocked < u.getKapasitasHadangEfektif()) {
                    m.aturStatusDihadang(true);
                    blocked++;
                    if (target == null) target = m;
                    if (m.siapSerangBalik()) m.serangBalik(u);
                }
            }
            if (target != null && u.siapBertarung()) {
                u.bertarung(target);
            }
        }
        layananPermainan.bersihkanUnitGugurDariPeta(sesi);
        if (selectedMelee != null && !selectedMelee.isHidup()) {
            selectedMelee = null;
        }

        PetaPermainan peta = sesi.getPetaPermainan();
        for (Musuh m : activeEnemies) {
            if (!m.isHidup() || m.isSudahMencapaiMarkas()) continue;
            m.bergerakMaju(dt);
            if (m.getPosisiX() >= peta.getLebar() - 0.15) {
                m.tandaiMencapaiMarkas();
                sesi.kurangiNyawaMarkas(m.getDayaSerangMarkas());
            }
        }

        for (Menara tower : sesi.getDaftarMenara()) {
            tower.kurangiCooldown(dt);
            if (!tower.siapMenembak()) continue;
            Musuh best = null;
            double maxX = -Double.MAX_VALUE;
            for (Musuh m : activeEnemies) {
                if (!m.isHidup() || m.isSudahMencapaiMarkas()) continue;
                double d = Math.hypot(m.getPosisiX() - tower.getPosisiX(), m.getPosisiY() - tower.getPosisiY());
                if (d <= tower.getJangkauan() && m.getPosisiX() > maxX) {
                    maxX = m.getPosisiX();
                    best = m;
                }
            }
            if (best != null) {
                double spd = (tower instanceof MenaraMeriam) ? 7.0 : 11.0;
                activeProjectiles.add(new Proyektil(
                        tower.getPosisiX(), tower.getPosisiY(), spd, tower.getDayaRusak(), best, tower));
                tower.resetCooldown();
            }
        }

        Iterator<Proyektil> itP = activeProjectiles.iterator();
        while (itP.hasNext()) {
            Proyektil p = itP.next();
            p.perbaruiPosisi(dt, activeEnemies);
            if (!p.isAktif()) itP.remove();
        }

        Iterator<Musuh> itM = activeEnemies.iterator();
        while (itM.hasNext()) {
            Musuh m = itM.next();
            if (!m.isHidup()) {
                if (!m.isHadiahSudahDiberikan()) {
                    m.tandaiHadiahDiberikan();
                    sesi.tambahKoinDanSkor(m.getHadiahKoin(), m.getHadiahKoin() * 5);
                    sesi.catatMusuhDikalahkan();
                }
                itM.remove();
            } else if (m.isSudahMencapaiMarkas()) {
                itM.remove();
            }
        }

        if (sesi.isKalah()) {
            akhiriSesi(false);
            return;
        }
        if (waveRunning && spawnQueue.isEmpty() && activeEnemies.isEmpty()) {
            waveRunning = false;
            sesi.majuKeGelombangBerikutnya();
            if (sesi.isSemuaGelombangSelesai()) {
                akhiriSesi(true);
                return;
            }
            statusText = "Gelombang ditahan! Perkuat menara lalu tekan [Spasi] / Mulai Gelombang.";
        }
    }

    private void akhiriSesi(boolean menang) {
        ended = true;
        victory = menang;
        waveRunning = false;
        layananPermainan.akhiriSesiDanSimpanSkor(sesi);
        statusText = (menang ? "KEMENANGAN! " : "MARKAS RUNTUH! ")
                + "Skor Akhir: " + sesi.hitungSkorAkhir() + " (tersimpan di data/local_high_scores.json).";
    }

    @Override
    public void render() {
        float rawDt = Math.min(0.05f, Gdx.graphics.getDeltaTime());
        animTime += rawDt;
        updateSimulation(rawDt * simSpeed);
        updateHoverFromMouse();
        camController.update();

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(0.17f, 0.21f, 0.19f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        // 1. Render Dunia 3D
        modelBatch.begin(camera);
        for (ModelInstance inst : staticWorld) {
            modelBatch.render(inst, environment);
        }
        if (fortressInstance != null) {
            modelBatch.render(fortressInstance, environment);
        }
        if (gateInstance != null) {
            modelBatch.render(gateInstance, environment);
        }
        if (hoverGx >= 0 && hoverGy >= 0) {
            Vector3 hp = gridToWorld(hoverGx, hoverGy);
            boolean isRoad = sesi.getPetaPermainan().cariPetak(hoverGx, hoverGy).isJalurMusuh();
            hoverBox.transform.setToTranslation(hp.x, isRoad ? 0.28f : 0.68f, hp.z);
            modelBatch.render(hoverBox, environment);
        }

        // Menara 3D
        for (Menara m : sesi.getDaftarMenara()) {
            AssetManagerJava3D.Key k = (m instanceof MenaraPemanah) ? AssetManagerJava3D.Key.ARCHER
                    : (m instanceof MenaraMeriam) ? AssetManagerJava3D.Key.CANNON
                    : AssetManagerJava3D.Key.ICE;
            Vector3 pos = gridToWorld(m.getPosisiX(), m.getPosisiY());
            float scale = 1f + (m.getLevel() - 1) * 0.08f;
            modelBatch.render(assets.createInstance(k, pos.x, 0.62f, pos.z, scale), environment);
        }

        // Unit Melee 3D
        for (UnitMelee u : sesi.getDaftarUnitMelee()) {
            if (!u.isHidup()) continue;
            AssetManagerJava3D.Key k = (u instanceof KsatriaPedang)
                    ? AssetManagerJava3D.Key.KNIGHT : AssetManagerJava3D.Key.SHIELD;
            Vector3 pos = gridToWorld(u.getPosisiX(), u.getPosisiY());
            modelBatch.render(assets.createInstance(k, pos.x, 0.22f, pos.z, 1f), environment);
        }

        // Musuh 3D
        for (Musuh m : activeEnemies) {
            if (!m.isHidup()) continue;
            AssetManagerJava3D.Key k = (m instanceof MusuhBos)
                    ? AssetManagerJava3D.Key.BOSS : AssetManagerJava3D.Key.GOBLIN;
            Vector3 pos = gridToWorld(m.getPosisiX(), m.getPosisiY());
            float bob = (float) Math.abs(Math.sin(animTime * 9.0 + m.getPosisiX())) * 0.1f;
            modelBatch.render(assets.createInstance(k, pos.x, 0.22f + bob, pos.z, 1f), environment);
        }

        // Proyektil 3D
        for (Proyektil p : activeProjectiles) {
            if (!p.isAktif()) continue;
            Model pm = (p.getSumberMenara() instanceof MenaraMeriam) ? projectileCannonModel
                    : (p.getSumberMenara() instanceof MenaraEs) ? projectileIceModel
                    : projectileArrowModel;
            Vector3 pos = gridToWorld(p.getKoordinatX(), p.getKoordinatY());
            ModelInstance pi = new ModelInstance(pm);
            pi.transform.setToTranslation(pos.x, 1.25f, pos.z);
            modelBatch.render(pi, environment);
        }
        modelBatch.end();

        // 2. Render HUD 2D (Batu Obsidian + Emas Heraldik)
        renderHud();
    }

    private void renderHud() {
        int w = Gdx.graphics.getWidth();
        int h = Gdx.graphics.getHeight();

        // Layout tombol HUD
        rectBtnWave.set(w - SIDEBAR_W - 445, h - 44, 145, 34);
        rectBtnPause.set(w - SIDEBAR_W - 290, h - 44, 72, 34);
        rectBtnSpeed.set(w - SIDEBAR_W - 210, h - 44, 52, 34);
        rectBtnResetCam.set(w - SIDEBAR_W - 150, h - 44, 138, 34);
        rectBtnRestart.set(w - SIDEBAR_W + 16, 48, SIDEBAR_W - 32, 36);

        int sx = w - SIDEBAR_W + 14;
        int sw = SIDEBAR_W - 28;
        for (int i = 0; i < 5; i++) {
            rectUnitBtns[i].set(sx, h - HUD_H - 74 - i * 54, sw, 46);
        }
        rectBtnUpgrade.set(sx, h - HUD_H - 445, sw, 36);
        rectBtnSell.set(sx, h - HUD_H - 488, sw, 36);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapeRenderer.getProjectionMatrix().setToOrtho2D(0, 0, w, h);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Top HUD bar
        shapeRenderer.setColor(0.17f, 0.15f, 0.13f, 0.96f);
        shapeRenderer.rect(0, h - HUD_H, w, HUD_H);
        // Right sidebar
        shapeRenderer.rect(w - SIDEBAR_W, 0, SIDEBAR_W, h - HUD_H);
        // Bottom status bar
        shapeRenderer.setColor(0.12f, 0.11f, 0.09f, 0.96f);
        shapeRenderer.rect(0, 0, w - SIDEBAR_W, 32);

        // Top buttons
        drawRectBtn(rectBtnWave, waveRunning || ended ? new Color(0.35f, 0.31f, 0.25f, 1f) : new Color(0.85f, 0.61f, 0.15f, 1f));
        drawRectBtn(rectBtnPause, new Color(0.24f, 0.21f, 0.18f, 1f));
        drawRectBtn(rectBtnSpeed, new Color(0.24f, 0.21f, 0.18f, 1f));
        drawRectBtn(rectBtnResetCam, new Color(0.24f, 0.21f, 0.18f, 1f));

        // Sidebar unit buttons
        Mode[] modes = {Mode.ARCHER, Mode.CANNON, Mode.ICE, Mode.KNIGHT, Mode.SHIELD};
        for (int i = 0; i < 5; i++) {
            boolean active = (mode == modes[i]);
            drawRectBtn(rectUnitBtns[i], active ? new Color(0.42f, 0.33f, 0.16f, 1f) : new Color(0.22f, 0.19f, 0.16f, 1f));
        }

        // Inspector panel
        shapeRenderer.setColor(0.22f, 0.19f, 0.16f, 1f);
        shapeRenderer.rect(sx, h - HUD_H - 500, sw, 155);

        if (selectedTower != null || selectedMelee != null) {
            drawRectBtn(rectBtnUpgrade, new Color(0.85f, 0.61f, 0.15f, 1f));
        }
        if (selectedTower != null) {
            drawRectBtn(rectBtnSell, new Color(0.72f, 0.23f, 0.18f, 1f));
        }
        if (ended) {
            drawRectBtn(rectBtnRestart, new Color(0.85f, 0.61f, 0.15f, 1f));
        }
        shapeRenderer.end();

        // Teks HUD
        uiBatch.getProjectionMatrix().setToOrtho2D(0, 0, w, h);
        uiBatch.begin();
        font.setColor(0.85f, 0.61f, 0.15f, 1f);
        font.draw(uiBatch, "FORTRESSGUARD JAVA 3D", 16, h - 20);

        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        int waveShown = Math.min(sesi.getDaftarGelombang().size(),
                sesi.getIndeksGelombangAktif() + (waveRunning ? 1 : 0));
        font.draw(uiBatch,
                "Markas: " + sesi.getNyawaMarkas() + "/" + sesi.getNyawaMarkasMaks()
                        + "   |   Koin: " + sesi.getKoin()
                        + "   |   Gelombang: " + waveShown + "/" + sesi.getDaftarGelombang().size()
                        + "   |   Skor: " + sesi.getSkor(),
                220, h - 20);

        font.setColor(0.12f, 0.11f, 0.09f, 1f);
        font.draw(uiBatch, "Mulai Gelombang", rectBtnWave.x + 12, rectBtnWave.y + 22);
        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        font.draw(uiBatch, paused ? "Lanjut" : "Jeda", rectBtnPause.x + 16, rectBtnPause.y + 22);
        font.draw(uiBatch, simSpeed + "x", rectBtnSpeed.x + 16, rectBtnSpeed.y + 22);
        font.draw(uiBatch, "Reset Kamera", rectBtnResetCam.x + 18, rectBtnResetCam.y + 22);

        font.setColor(0.85f, 0.61f, 0.15f, 1f);
        font.draw(uiBatch, "Bangun & Kerahkan (UC-03)", sx, h - HUD_H - 14);

        String[] labels = {
                "[1] Menara Pemanah (50 Koin)",
                "[2] Menara Meriam (80 Koin)",
                "[3] Menara Es (70 Koin)",
                "[4] Ksatria Pedang (60 Koin)",
                "[5] Penjaga Perisai (80 Koin)"
        };
        String[] subs = {
                "Lahan Rumput | Panah Cepat",
                "Lahan Rumput | Ledakan Area",
                "Lahan Rumput | Efek Lambat 50%",
                "Jalur Batu | Kritikal 2x",
                "Jalur Batu | Hadang 3 Musuh"
        };
        for (int i = 0; i < 5; i++) {
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, labels[i], rectUnitBtns[i].x + 10, rectUnitBtns[i].y + 38);
            font.setColor(0.77f, 0.71f, 0.63f, 1f);
            font.draw(uiBatch, subs[i], rectUnitBtns[i].x + 10, rectUnitBtns[i].y + 18);
        }

        // Inspektor
        font.setColor(0.85f, 0.61f, 0.15f, 1f);
        if (selectedTower != null) {
            font.draw(uiBatch, selectedTower.getNama() + " Lv." + selectedTower.getLevel(), sx + 10, h - HUD_H - 356);
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, "DMG: " + selectedTower.getDayaRusak() + " | RNG: " + selectedTower.getJangkauan(),
                    sx + 10, h - HUD_H - 380);
            font.setColor(0.12f, 0.11f, 0.09f, 1f);
            font.draw(uiBatch, "Upgrade (" + selectedTower.getBiayaUpgrade() + " Koin)", rectBtnUpgrade.x + 16, rectBtnUpgrade.y + 23);
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, "Jual Menara (+" + selectedTower.hitungHargaJual() + " Koin)", rectBtnSell.x + 16, rectBtnSell.y + 23);
        } else if (selectedMelee != null) {
            font.draw(uiBatch, selectedMelee.getNama() + " Lv." + selectedMelee.getLevel(), sx + 10, h - HUD_H - 356);
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, "HP: " + selectedMelee.getHp() + "/" + selectedMelee.getHpMaks()
                    + " | DMG: " + selectedMelee.getDayaRusakMelee(), sx + 10, h - HUD_H - 380);
            font.setColor(0.12f, 0.11f, 0.09f, 1f);
            font.draw(uiBatch, "Upgrade (" + selectedMelee.getBiayaUpgrade() + " Koin)", rectBtnUpgrade.x + 16, rectBtnUpgrade.y + 23);
        } else {
            font.draw(uiBatch, "Inspektor Unit (UC-04)", sx + 10, h - HUD_H - 356);
            font.setColor(0.77f, 0.71f, 0.63f, 1f);
            font.draw(uiBatch, "Klik menara / melee di peta 3D", sx + 10, h - HUD_H - 382);
            font.draw(uiBatch, "untuk Upgrade atau Jual.", sx + 10, h - HUD_H - 402);
        }

        if (ended) {
            font.setColor(0.12f, 0.11f, 0.09f, 1f);
            font.draw(uiBatch, victory ? "MENANG! Main Lagi" : "KALAH! Main Lagi", rectBtnRestart.x + 48, rectBtnRestart.y + 23);
        }

        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        font.draw(uiBatch, statusText, 14, 21);
        uiBatch.end();
    }

    private void drawRectBtn(Rectangle r, Color c) {
        shapeRenderer.setColor(c);
        shapeRenderer.rect(r.x, r.y, r.width, r.height);
    }

    private void updateHoverFromMouse() {
        int mx = Gdx.input.getX();
        int my = Gdx.input.getY();
        if (mx > Gdx.graphics.getWidth() - SIDEBAR_W || my < HUD_H) {
            hoverGx = -1;
            hoverGy = -1;
            return;
        }
        Ray ray = camera.getPickRay(mx, my);
        Plane groundPlane = new Plane(Vector3.Y, -0.45f);
        Vector3 hit = new Vector3();
        if (Intersector.intersectRayPlane(ray, groundPlane, hit)) {
            PetaPermainan peta = sesi.getPetaPermainan();
            float startX = -((peta.getLebar() - 1) * TILE_SIZE) / 2f - 1.5f;
            float startZ = -((peta.getTinggi() - 1) * TILE_SIZE) / 2f;
            int gx = Math.round((hit.x - startX) / TILE_SIZE);
            int gy = Math.round((hit.z - startZ) / TILE_SIZE);
            if (gx >= 0 && gx < peta.getLebar() && gy >= 0 && gy < peta.getTinggi()) {
                hoverGx = gx;
                hoverGy = gy;
                return;
            }
        }
        hoverGx = -1;
        hoverGy = -1;
    }

    private void handleGridClick(int gx, int gy) {
        if (ended) return;
        if (mode != Mode.NONE) {
            boolean ok = false;
            switch (mode) {
                case ARCHER: ok = layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraPemanah(gx, gy)); break;
                case CANNON: ok = layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraMeriam(gx, gy)); break;
                case ICE: ok = layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraEs(gx, gy)); break;
                case KNIGHT: ok = layananPermainan.tempatkanUnitMeleePadaJalur(sesi, new KsatriaPedang(gx, gy)); break;
                case SHIELD: ok = layananPermainan.tempatkanUnitMeleePadaJalur(sesi, new PenjagaPerisai(gx, gy)); break;
                default: break;
            }
            statusText = ok
                    ? "Unit berhasil ditempatkan di petak (" + gx + ", " + gy + ")."
                    : "Gagal menempatkan unit di petak ini (periksa jenis petak / koin).";
            return;
        }
        selectedTower = null;
        selectedMelee = null;
        for (Menara m : sesi.getDaftarMenara()) {
            if (m.getPosisiX() == gx && m.getPosisiY() == gy) {
                selectedTower = m;
                return;
            }
        }
        for (UnitMelee u : sesi.getDaftarUnitMelee()) {
            if (u.getPosisiX() == gx && u.getPosisiY() == gy) {
                selectedMelee = u;
                return;
            }
        }
    }

    private class GameInputHandler extends InputAdapter {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (button != Input.Buttons.LEFT) return false;
            float uiY = Gdx.graphics.getHeight() - screenY;

            if (rectBtnWave.contains(screenX, uiY)) { mulaiGelombang(); return true; }
            if (rectBtnPause.contains(screenX, uiY)) { paused = !paused; return true; }
            if (rectBtnSpeed.contains(screenX, uiY)) { simSpeed = (simSpeed == 1) ? 2 : 1; return true; }
            if (rectBtnResetCam.contains(screenX, uiY)) { resetCamera(); return true; }
            if (ended && rectBtnRestart.contains(screenX, uiY)) { mulaiSesiBaru(); return true; }

            Mode[] modes = {Mode.ARCHER, Mode.CANNON, Mode.ICE, Mode.KNIGHT, Mode.SHIELD};
            for (int i = 0; i < 5; i++) {
                if (rectUnitBtns[i].contains(screenX, uiY)) {
                    mode = (mode == modes[i]) ? Mode.NONE : modes[i];
                    selectedTower = null;
                    selectedMelee = null;
                    return true;
                }
            }
            if ((selectedTower != null || selectedMelee != null) && rectBtnUpgrade.contains(screenX, uiY)) {
                if (selectedTower != null) {
                    layananPermainan.upgradeMenara(sesi, selectedTower, selectedTower.getBiayaUpgrade());
                } else if (selectedMelee != null) {
                    layananPermainan.upgradeUnitMelee(sesi, selectedMelee, selectedMelee.getBiayaUpgrade());
                }
                return true;
            }
            if (selectedTower != null && rectBtnSell.contains(screenX, uiY)) {
                layananPermainan.jualMenara(sesi, selectedTower);
                selectedTower = null;
                return true;
            }

            if (hoverGx >= 0 && hoverGy >= 0) {
                handleGridClick(hoverGx, hoverGy);
                return true;
            }
            return false;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.NUM_1) { mode = Mode.ARCHER; return true; }
            if (keycode == Input.Keys.NUM_2) { mode = Mode.CANNON; return true; }
            if (keycode == Input.Keys.NUM_3) { mode = Mode.ICE; return true; }
            if (keycode == Input.Keys.NUM_4) { mode = Mode.KNIGHT; return true; }
            if (keycode == Input.Keys.NUM_5) { mode = Mode.SHIELD; return true; }
            if (keycode == Input.Keys.ESCAPE) { mode = Mode.NONE; selectedTower = null; selectedMelee = null; return true; }
            if (keycode == Input.Keys.SPACE) {
                if (!waveRunning && !ended) mulaiGelombang();
                else paused = !paused;
                return true;
            }
            if (keycode == Input.Keys.R) { resetCamera(); return true; }
            return false;
        }
    }

    @Override
    public void resize(int width, int height) {
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
    }

    @Override
    public void dispose() {
        modelBatch.dispose();
        uiBatch.dispose();
        shapeRenderer.dispose();
        font.dispose();
        assets.dispose();
        for (Model m : disposableModels) {
            m.dispose();
        }
    }
}
