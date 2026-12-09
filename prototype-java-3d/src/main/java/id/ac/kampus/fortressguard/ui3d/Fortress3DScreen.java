package id.ac.kampus.fortressguard.ui3d;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cubemap;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.RenderableProvider;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.utils.CameraInputController;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Plane;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.utils.Array;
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
import net.mgsx.gltf.scene3d.attributes.FogAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRCubemapAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRTextureAttribute;
import net.mgsx.gltf.scene3d.lights.DirectionalLightEx;
import net.mgsx.gltf.scene3d.lights.DirectionalShadowLight;
import net.mgsx.gltf.scene3d.scene.SceneManager;
import net.mgsx.gltf.scene3d.utils.IBLBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Antarmuka True 3D Java (LibGDX + gdx-gltf PBR SceneManager) yang setara visualnya
 * dengan versi Web Three.js: pencahayaan PBR + IBL, bayangan real-time 2048x2048,
 * kabut lembah (fog), cincin jangkauan 3D, serta Bar HP 3D Billboard langsung di atas unit.
 */
public class Fortress3DScreen extends ApplicationAdapter {
    private static final float TILE_SIZE = 2.0f;
    private static final int SIDEBAR_W = 285;
    private static final int HUD_H = 54;

    private enum Mode {
        NONE, ARCHER, CANNON, ICE, KNIGHT, SHIELD
    }

    private static class Ledakan3D {
        final float wx;
        final float wz;
        final boolean es;
        float usia = 0f;
        final float durasi = 0.38f;

        Ledakan3D(float wx, float wz, boolean es) {
            this.wx = wx;
            this.wz = wz;
            this.es = es;
        }
    }

    private final LayananPermainan layananPermainan;
    private final LayananLevelKustom layananLevel;
    private final String screenshotTestPath;
    private final boolean testModalMode;
    private int testFrameCount = 0;

    private PerspectiveCamera camera;
    private CameraInputController camController;
    private SceneManager sceneManager;
    private DirectionalShadowLight shadowLight;
    private Cubemap diffuseCubemap;
    private Cubemap specularCubemap;
    private Texture brdfLUT;
    private ModelBatch unlitBatch;
    private AssetManagerJava3D assets;
    private CrystalFrostVfx3D crystalVfx;

    private SpriteBatch uiBatch;
    private ShapeRenderer shapeRenderer;
    private BitmapFont font;
    private final Matrix4 hudMatrix = new Matrix4();

    // Model lingkungan & overlay 3D
    private final List<Model> disposableModels = new ArrayList<>();
    private final List<ModelInstance> staticWorld = new ArrayList<>();
    private ModelInstance fortressInstance;
    private ModelInstance gateInstance;
    private Model hoverValidModel;
    private Model hoverInvalidModel;
    private Model rangeRingModel;
    private Model projectileArrowModel;
    private Model projectileCannonGlowModel;
    private Model projectileIceModel;
    private Model blastFireModel;
    private Model blastIceModel;

    // Model 3D Billboard HP Bar (persis seperti versi Web Three.js, bebas bug proyeksi/resize!)
    private Model hpBgModel;
    private Model hpFillEnemyModel;
    private Model hpFillSlowModel;
    private Model hpFillMeleeModel;
    private final Quaternion billboardRot = new Quaternion();

    // State permainan (menggunakan kelas domain Java asli!)
    private SesiPermainan sesi;
    private Mode mode = Mode.NONE;
    private Menara selectedTower;
    private UnitMelee selectedMelee;
    private final List<Musuh> spawnQueue = new ArrayList<>();
    private final List<Musuh> activeEnemies = new ArrayList<>();
    private final List<Proyektil> activeProjectiles = new ArrayList<>();
    private final List<Ledakan3D> activeBlasts = new ArrayList<>();
    private final Map<Menara, Float> turretAngles = new HashMap<>();
    private final Map<Menara, Float> turretRecoils = new HashMap<>();
    private final Map<Menara, Float> iceChargeTimers = new HashMap<>();
    private final Map<Menara, Float> iceFlashTimers = new HashMap<>();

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

    // State Jendela Edit Profil & Pilih Level (NORMAL / HARD)
    private boolean profileModalOpen = true;
    private boolean profileInputFocused = true;
    private String currentProfileName = "Komandan_FG";
    private String currentLevelCode = "NORMAL";
    private String draftProfileName = "Komandan_FG";
    private String draftLevelCode = "NORMAL";
    private int draftKoinAwal = 350;
    private int draftBonusAtt = 0;

    // Area tombol HUD yang dapat diklik
    private final Rectangle rectBtnWave = new Rectangle();
    private final Rectangle rectBtnPause = new Rectangle();
    private final Rectangle rectBtnSpeed = new Rectangle();
    private final Rectangle rectBtnResetCam = new Rectangle();
    private final Rectangle rectBtnProfileLevel = new Rectangle();
    private final Rectangle rectBtnRestart = new Rectangle();
    private final Rectangle[] rectUnitBtns = new Rectangle[5];
    private final Rectangle rectBtnUpgrade = new Rectangle();
    private final Rectangle rectBtnSell = new Rectangle();

    // Area komponen Jendela Modal Edit Profil & Pilih Level
    private final Rectangle rectModalCard = new Rectangle();
    private final Rectangle rectModalClose = new Rectangle();
    private final Rectangle rectModalProfileInput = new Rectangle();
    private final Rectangle rectModalLevelNormal = new Rectangle();
    private final Rectangle rectModalLevelHard = new Rectangle();
    private final Rectangle rectModalCoinMinus = new Rectangle();
    private final Rectangle rectModalCoinPlus = new Rectangle();
    private final Rectangle rectModalAttMinus = new Rectangle();
    private final Rectangle rectModalAttPlus = new Rectangle();
    private final Rectangle rectModalSaveStart = new Rectangle();

    public Fortress3DScreen(LayananPermainan layananPermainan, LayananLevelKustom layananLevel) {
        this(layananPermainan, layananLevel, null, false);
    }

    public Fortress3DScreen(LayananPermainan layananPermainan, LayananLevelKustom layananLevel, String screenshotTestPath) {
        this(layananPermainan, layananLevel, screenshotTestPath, false);
    }

    public Fortress3DScreen(LayananPermainan layananPermainan, LayananLevelKustom layananLevel,
                            String screenshotTestPath, boolean testModalMode) {
        this.layananPermainan = layananPermainan;
        this.layananLevel = layananLevel;
        this.screenshotTestPath = screenshotTestPath;
        this.testModalMode = testModalMode;
        for (int i = 0; i < 5; i++) {
            rectUnitBtns[i] = new Rectangle();
        }
    }

    @Override
    public void create() {
        camera = new PerspectiveCamera(44f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        resetCamera();

        // Setup PBR SceneManager + Real-Time Shadow Map + Valley Fog (identik dengan Web Three.js)
        sceneManager = new SceneManager();
        sceneManager.setCamera(camera);

        shadowLight = new DirectionalShadowLight(2048, 2048, 44f, 44f, 1f, 95f);
        shadowLight.set(new Color(1.0f, 0.86f, 0.66f, 1f), new Vector3(14f, -24f, -12f).nor(), 3.1f);
        shadowLight.setCenter(2.0f, 0.5f, 0f);
        sceneManager.environment.add(shadowLight);
        sceneManager.environment.shadowMap = shadowLight;

        DirectionalLightEx rimLight = new DirectionalLightEx();
        rimLight.set(new Color(0.45f, 0.62f, 0.85f, 1f), new Vector3(-18f, -10f, 14f).nor(), 0.55f);
        sceneManager.environment.add(rimLight);

        IBLBuilder iblBuilder = IBLBuilder.createOutdoor(shadowLight);
        diffuseCubemap = iblBuilder.buildIrradianceMap(256);
        specularCubemap = iblBuilder.buildRadianceMap(10);
        iblBuilder.dispose();

        brdfLUT = new Texture(Gdx.files.classpath("net/mgsx/gltf/shaders/brdfLUT.png"));
        sceneManager.setAmbientLight(0.32f);
        sceneManager.environment.set(new PBRTextureAttribute(PBRTextureAttribute.BRDFLUTTexture, brdfLUT));
        sceneManager.environment.set(PBRCubemapAttribute.createSpecularEnv(specularCubemap));
        sceneManager.environment.set(PBRCubemapAttribute.createDiffuseEnv(diffuseCubemap));
        sceneManager.environment.set(new ColorAttribute(ColorAttribute.Fog, 0.13f, 0.16f, 0.14f, 1f));
        sceneManager.environment.set(FogAttribute.createFog(20f, 65f, 1.35f));

        unlitBatch = new ModelBatch();
        uiBatch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        font = new BitmapFont();
        font.getData().setScale(1.05f);

        assets = new AssetManagerJava3D();
        assets.loadAll();
        crystalVfx = new CrystalFrostVfx3D();

        bangunModelEfekDanOverlay();
        mulaiSesiBaru();
        bukaModalProfilDanLevel();
        bangunDunia3D();

        camController = new CameraInputController(camera);
        camController.rotateButton = Input.Buttons.RIGHT;
        camController.translateButton = Input.Buttons.MIDDLE;
        camController.target.set(1.5f, 0.6f, 0f);

        Gdx.input.setInputProcessor(new InputMultiplexer(new GameInputHandler(), camController));

        if (screenshotTestPath != null) {
            if (testModalMode) {
                pilihDraftLevelModal("HARD");
            } else {
                profileModalOpen = false;
                sesi.tambahKoinDanSkor(150, 0);
                layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraEs(4, 1));
                layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraMeriam(5, 3));
                layananPermainan.bangunMenaraPadaPeta(sesi, new MenaraEs(7, 1));
                layananPermainan.tempatkanUnitMeleePadaJalur(sesi, new KsatriaPedang(6, 2));
                selectedTower = sesi.getDaftarMenara().get(0);
                mulaiGelombang();
                for (int i = 0; i < 164; i++) {
                    animTime += 0.03f;
                    updateSimulation(0.03);
                }
            }
        }
    }

    private void bangunModelEfekDanOverlay() {
        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position
                | VertexAttributes.Usage.Normal
                | VertexAttributes.Usage.TextureCoordinates;

        projectileArrowModel = mb.createSphere(0.28f, 0.28f, 0.28f, 8, 8,
                unlitMat(0.98f, 0.94f, 0.85f, 1f), attrs);
        projectileCannonGlowModel = mb.createSphere(0.72f, 0.72f, 0.72f, 10, 10,
                unlitMat(1.0f, 0.56f, 0.10f, 0.68f), attrs);
        projectileIceModel = mb.createSphere(0.32f, 0.32f, 0.32f, 8, 8,
                unlitMat(0.40f, 0.82f, 1.0f, 1f), attrs);

        blastFireModel = createRingModel(mb, 0.45f, 0.95f, 28, unlitMat(1.0f, 0.54f, 0.14f, 0.82f));
        blastIceModel = createRingModel(mb, 0.35f, 0.85f, 28, unlitMat(0.40f, 0.82f, 1.0f, 0.82f));

        hoverValidModel = mb.createBox(TILE_SIZE * 0.94f, 0.12f, TILE_SIZE * 0.94f,
                unlitMat(0.38f, 0.83f, 0.47f, 0.46f), attrs);
        hoverInvalidModel = mb.createBox(TILE_SIZE * 0.94f, 0.12f, TILE_SIZE * 0.94f,
                unlitMat(0.85f, 0.28f, 0.23f, 0.48f), attrs);
        rangeRingModel = createRingModel(mb, 0.94f, 1.0f, 52, unlitMat(0.96f, 0.92f, 0.86f, 0.68f));

        // 3D Billboard HP Bar Planes (1.0 x 0.15, persis seperti Web Three.js)
        hpBgModel = mb.createBox(1.02f, 0.16f, 0.01f, unlitMat(0.12f, 0.11f, 0.09f, 0.95f), attrs);
        hpFillEnemyModel = mb.createBox(0.94f, 0.11f, 0.015f, unlitMat(0.85f, 0.28f, 0.23f, 1f), attrs);
        hpFillSlowModel = mb.createBox(0.94f, 0.11f, 0.015f, unlitMat(0.38f, 0.78f, 0.98f, 1f), attrs);
        hpFillMeleeModel = mb.createBox(0.94f, 0.11f, 0.015f, unlitMat(0.18f, 0.80f, 0.44f, 1f), attrs);

        disposableModels.add(projectileArrowModel);
        disposableModels.add(projectileCannonGlowModel);
        disposableModels.add(projectileIceModel);
        disposableModels.add(blastFireModel);
        disposableModels.add(blastIceModel);
        disposableModels.add(hoverValidModel);
        disposableModels.add(hoverInvalidModel);
        disposableModels.add(rangeRingModel);
        disposableModels.add(hpBgModel);
        disposableModels.add(hpFillEnemyModel);
        disposableModels.add(hpFillSlowModel);
        disposableModels.add(hpFillMeleeModel);
    }

    private Material unlitMat(float r, float g, float b, float a) {
        Material m = new Material(
                ColorAttribute.createDiffuse(r, g, b, a),
                ColorAttribute.createEmissive(r, g, b, 1f),
                IntAttribute.createCullFace(GL20.GL_NONE)
        );
        if (a < 0.999f) {
            m.set(new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, a));
        }
        return m;
    }

    private Model createRingModel(ModelBuilder mb, float innerR, float outerR, int segments, Material mat) {
        mb.begin();
        MeshPartBuilder part = mb.part("ring", GL20.GL_TRIANGLES,
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal, mat);
        Vector3 n = new Vector3(0, 1, 0);
        for (int i = 0; i < segments; i++) {
            float a0 = (i / (float) segments) * MathUtils.PI2;
            float a1 = ((i + 1) / (float) segments) * MathUtils.PI2;
            float c0 = MathUtils.cos(a0), s0 = MathUtils.sin(a0);
            float c1 = MathUtils.cos(a1), s1 = MathUtils.sin(a1);
            short i0 = part.vertex(c0 * innerR, 0f, s0 * innerR, n.x, n.y, n.z);
            short i1 = part.vertex(c0 * outerR, 0f, s0 * outerR, n.x, n.y, n.z);
            short i2 = part.vertex(c1 * outerR, 0f, s1 * outerR, n.x, n.y, n.z);
            short i3 = part.vertex(c1 * innerR, 0f, s1 * innerR, n.x, n.y, n.z);
            part.triangle(i0, i1, i2);
            part.triangle(i0, i2, i3);
        }
        return mb.end();
    }

    private void resetCamera() {
        camera.position.set(-7.5f, 16.5f, 16.8f);
        camera.lookAt(1.5f, 0.6f, 0f);
        camera.up.set(Vector3.Y);
        camera.near = 1.5f;
        camera.far = 110f;
        camera.update();
    }

    private void bukaModalProfilDanLevel() {
        this.draftProfileName = this.currentProfileName;
        pilihDraftLevelModal(this.currentLevelCode);
        this.profileModalOpen = true;
        this.profileInputFocused = true;
        this.hoverGx = -1;
        this.hoverGy = -1;
    }

    private void pilihDraftLevelModal(String kodeLevel) {
        this.draftLevelCode = "HARD".equalsIgnoreCase(kodeLevel) ? "HARD" : "NORMAL";
        KonfigurasiLevel k = layananLevel.muatKonfigurasiDefault(this.draftLevelCode);
        this.draftKoinAwal = k.getKoinAwal();
        this.draftBonusAtt = k.getBonusSeranganAwal();
    }

    private void terapkanModalDanMulaiSesi() {
        String bersih = (draftProfileName == null || draftProfileName.trim().isEmpty())
                ? "Komandan_FG" : draftProfileName.trim();
        this.currentProfileName = bersih;
        this.draftProfileName = bersih;
        this.currentLevelCode = "HARD".equalsIgnoreCase(draftLevelCode) ? "HARD" : "NORMAL";

        KonfigurasiLevel konfig = layananLevel.muatKonfigurasiDefault(this.currentLevelCode);
        layananLevel.perbaruiKoinDanBonusSerangan(konfig, draftKoinAwal, draftBonusAtt);
        this.profileModalOpen = false;
        this.profileInputFocused = false;
        mulaiSesiBaru();
    }

    private void mulaiSesiBaru() {
        ProfilPemain profil = new ProfilPemain(currentProfileName);
        KonfigurasiLevel konfig = layananLevel.muatKonfigurasiDefault(currentLevelCode);
        this.sesi = new SesiPermainan(profil, konfig);
        this.mode = Mode.NONE;
        this.selectedTower = null;
        this.selectedMelee = null;
        this.spawnQueue.clear();
        this.activeEnemies.clear();
        this.activeProjectiles.clear();
        this.activeBlasts.clear();
        this.turretAngles.clear();
        this.turretRecoils.clear();
        this.iceChargeTimers.clear();
        this.iceFlashTimers.clear();
        if (this.crystalVfx != null) {
            this.crystalVfx.clear();
        }
        this.waveRunning = false;
        this.paused = false;
        this.ended = false;
        this.victory = false;
        this.simSpeed = 1;
        this.spawnTimer = 0.0;
        String infoBonus = konfig.getBonusSeranganAwal() > 0
                ? " | Bonus ATT Base +" + konfig.getBonusSeranganAwal()
                : "";
        statusText = "Profil " + currentProfileName + " [" + konfig.getKodeLevel()
                + ", Musuh " + String.format("%.1fx", konfig.getPengaliKekuatanMusuh())
                + infoBonus + "]. Pilih unit [1-5] lalu klik Mulai Gelombang.";
    }

    private void bangunDunia3D() {
        staticWorld.clear();
        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position
                | VertexAttributes.Usage.Normal
                | VertexAttributes.Usage.TextureCoordinates;

        // Lembah tanah hijau gelap (sama persis dengan Web Three.js 0x3e5534)
        Model ground = mb.createBox(110f, 0.2f, 110f,
                AssetManagerJava3D.pbrMat(0.243f, 0.333f, 0.204f, 0.95f, 0.0f), attrs);
        disposableModels.add(ground);
        ModelInstance groundInst = new ModelInstance(ground);
        groundInst.transform.setToTranslation(0, -0.11f, 0);
        staticWorld.add(groundInst);

        // Petak 10x5 PBR (rumput high-ground vs jalan batu low-ground)
        Model grassA = mb.createBox(TILE_SIZE * 0.96f, 0.62f, TILE_SIZE * 0.96f,
                AssetManagerJava3D.pbrMat(0.337f, 0.463f, 0.263f, 0.88f, 0.0f), attrs);
        Model grassB = mb.createBox(TILE_SIZE * 0.96f, 0.62f, TILE_SIZE * 0.96f,
                AssetManagerJava3D.pbrMat(0.384f, 0.518f, 0.298f, 0.88f, 0.0f), attrs);
        Model roadA = mb.createBox(TILE_SIZE * 0.96f, 0.22f, TILE_SIZE * 0.96f,
                AssetManagerJava3D.pbrMat(0.643f, 0.533f, 0.392f, 0.92f, 0.0f), attrs);
        Model roadB = mb.createBox(TILE_SIZE * 0.96f, 0.22f, TILE_SIZE * 0.96f,
                AssetManagerJava3D.pbrMat(0.592f, 0.486f, 0.353f, 0.92f, 0.0f), attrs);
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

        // Pohon pinus bertingkat 2 + batang kayu & batu besar (persis Web Three.js!)
        Model treeModel = buildDetailedPineTree(mb, attrs);
        Model rockModel = buildDetailedRock(mb, attrs);
        disposableModels.add(treeModel);
        disposableModels.add(rockModel);

        float[][] trees = {
                {-13, -9}, {-9, -10}, {-4, -10}, {3, -10}, {10, -9}, {18, -9},
                {-13, 9}, {-7, 10}, {0, 10}, {8, 10}, {17, 9}, {22, 1}
        };
        for (float[] t : trees) {
            ModelInstance ti = new ModelInstance(treeModel);
            ti.transform.setToTranslation(t[0], 0f, t[1]);
            staticWorld.add(ti);
        }

        float[][] rocks = {{-12, -5, 1.1f}, {15, -5, 0.9f}, {-12, 6, 0.85f}, {14, 6, 1.2f}};
        for (float[] r : rocks) {
            ModelInstance ri = new ModelInstance(rockModel);
            ri.transform.setToTranslation(r[0], r[2] * 0.42f, r[1]).scale(r[2] * 1.2f, r[2] * 0.7f, r[2]);
            staticWorld.add(ri);
        }

        // Gerbang Spawn Barat & Benteng 3D Markas Utama Timur
        Vector3 spawnPos = gridToWorld(0, peta.getBarisJalur());
        gateInstance = assets.createInstanceRotated(
                AssetManagerJava3D.Key.GATE,
                spawnPos.x - TILE_SIZE * 0.65f, 0.22f, spawnPos.z, 1f, 90f);

        Vector3 endPos = gridToWorld(peta.getLebar() - 1, peta.getBarisJalur());
        fortressInstance = assets.createInstance(
                AssetManagerJava3D.Key.FORTRESS,
                endPos.x + TILE_SIZE * 2.95f, 0.08f, endPos.z, 1f);
    }

    private Model buildDetailedPineTree(ModelBuilder mb, long attrs) {
        mb.begin();
        MeshPartBuilder trunk = mb.part("trunk", GL20.GL_TRIANGLES, attrs,
                AssetManagerJava3D.pbrMat(0.36f, 0.25f, 0.16f, 0.9f, 0.0f));
        trunk.setVertexTransform(new Matrix4().setToTranslation(0f, 0.5f, 0f));
        CylinderShapeBuilder.build(trunk, 0.44f, 1.0f, 0.44f, 6);

        MeshPartBuilder leaves = mb.part("leaves", GL20.GL_TRIANGLES, attrs,
                AssetManagerJava3D.pbrMat(0.176f, 0.306f, 0.165f, 0.85f, 0.0f));
        leaves.setVertexTransform(new Matrix4().setToTranslation(0f, 1.7f, 0f));
        ConeShapeBuilder.build(leaves, 2.1f, 2.0f, 2.1f, 7);
        leaves.setVertexTransform(new Matrix4().setToTranslation(0f, 2.65f, 0f));
        ConeShapeBuilder.build(leaves, 1.52f, 1.5f, 1.52f, 7);
        return mb.end();
    }

    private Model buildDetailedRock(ModelBuilder mb, long attrs) {
        mb.begin();
        MeshPartBuilder rock = mb.part("rock", GL20.GL_TRIANGLES, attrs,
                AssetManagerJava3D.pbrMat(0.435f, 0.424f, 0.400f, 0.92f, 0.02f));
        SphereShapeBuilder.build(rock, 1.8f, 1.6f, 1.8f, 6, 5);
        return mb.end();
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
            MusuhBiasa goblin = new MusuhBiasa(-0.5, roadY, bonusHp);
            goblin.terapkanSkalaKesulitan(konfig.getPengaliKekuatanMusuh());
            gel.tambahMusuh(goblin);
        }
        if (gel.getNomorGelombang() >= 2 || idx == sesi.getDaftarGelombang().size() - 1) {
            int bos = (idx == sesi.getDaftarGelombang().size() - 1) ? 2 : 1;
            for (int b = 0; b < bos; b++) {
                MusuhBos raja = new MusuhBos(-0.5, roadY, 8 + idx * 2, bonusHp * 2);
                raja.terapkanSkalaKesulitan(konfig.getPengaliKekuatanMusuh());
                gel.tambahMusuh(raja);
            }
        }
        gel.picuEventKecepatan();
        spawnQueue.clear();
        spawnQueue.addAll(gel.getDaftarMusuh());
        waveRunning = true;
        spawnTimer = 0.0;
        statusText = gel.isEventCepatAktif()
                ? "Gelombang " + gel.getNomorGelombang() + " [" + konfig.getKodeLevel() + "] dimulai! EVENT CEPAT 1.5x AKTIF!"
                : "Gelombang " + gel.getNomorGelombang() + " [" + konfig.getKodeLevel() + "] dimulai (" + spawnQueue.size() + " musuh).";
    }

    private void updateSimulation(double dt) {
        if (ended || paused || profileModalOpen) return;

        crystalVfx.update((float) dt);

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
            float flash = iceFlashTimers.getOrDefault(tower, 0f);
            if (flash > 0f) {
                iceFlashTimers.put(tower, Math.max(0f, flash - (float) dt));
            }

            if (!tower.siapMenembak()) {
                if (tower instanceof MenaraEs) {
                    iceChargeTimers.put(tower, 0f);
                }
                continue;
            }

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

            if (tower instanceof MenaraEs) {
                MenaraEs menaraEs = (MenaraEs) tower;
                if (best != null) {
                    float scale = 1f + (tower.getLevel() - 1) * 0.08f;
                    Vector3 tPos = gridToWorld(tower.getPosisiX(), tower.getPosisiY());
                    float crownY = 0.62f + 2.15f * scale;
                    float charge = iceChargeTimers.getOrDefault(tower, 0f) + (float) dt;
                    crystalVfx.emitChargingEnergy(tPos.x, crownY, tPos.z, (float) dt);
                    if (charge >= (float) menaraEs.getDurasiChargeDetik()) {
                        crystalVfx.emitCastBurst(tPos.x, crownY, tPos.z);
                        activeProjectiles.add(new Proyektil(
                                tower.getPosisiX(), tower.getPosisiY(),
                                tower.getKecepatanProyektil(), tower.getDayaRusak(), best, tower));
                        iceChargeTimers.put(tower, 0f);
                        iceFlashTimers.put(tower, 0.20f);
                        tower.resetCooldown();
                    } else {
                        iceChargeTimers.put(tower, charge);
                    }
                } else {
                    float prev = iceChargeTimers.getOrDefault(tower, 0f);
                    if (prev > 0f) {
                        iceChargeTimers.put(tower, Math.max(0f, prev - (float) dt * 3.0f));
                    }
                }
                continue;
            }

            if (best != null) {
                boolean isMeriam = (tower instanceof MenaraMeriam);
                double spd = tower.getKecepatanProyektil();
                double spawnX = tower.getPosisiX();
                double spawnY = tower.getPosisiY();
                if (isMeriam) {
                    double dx = best.getPosisiX() - spawnX;
                    double dy = best.getPosisiY() - spawnY;
                    double len = Math.max(0.01, Math.hypot(dx, dy));
                    spawnX += (dx / len) * 0.38;
                    spawnY += (dy / len) * 0.38;
                    turretRecoils.put(tower, 0.22f);
                }
                activeProjectiles.add(new Proyektil(
                        spawnX, spawnY, spd, tower.getDayaRusak(), best, tower));
                tower.resetCooldown();
            }
        }

        Iterator<Proyektil> itP = activeProjectiles.iterator();
        while (itP.hasNext()) {
            Proyektil p = itP.next();
            boolean kena = p.perbaruiPosisi(dt, activeEnemies);
            if (p.isAktif() && p.getSumberMenara() instanceof MenaraEs) {
                Vector3 pPos = gridToWorld(p.getKoordinatX(), p.getKoordinatY());
                float scale = 1f + (p.getSumberMenara().getLevel() - 1) * 0.08f;
                float startY = 0.62f + 2.15f * scale;
                float py = MathUtils.lerp(startY, 0.85f, (float) p.getProgresTerbang());
                crystalVfx.emitProjectileTrail(pPos.x, py, pPos.z, (float) dt);
            }
            if (kena && (p.getSumberMenara() instanceof MenaraMeriam || p.getSumberMenara() instanceof MenaraEs)) {
                Vector3 hitPos = gridToWorld(p.getKoordinatX(), p.getKoordinatY());
                boolean isIce = p.getSumberMenara() instanceof MenaraEs;
                activeBlasts.add(new Ledakan3D(hitPos.x, hitPos.z, isIce));
                if (isIce) {
                    crystalVfx.emitImpactShatter(hitPos.x, 0.85f, hitPos.z);
                }
            }
            if (!p.isAktif()) itP.remove();
        }

        Iterator<Ledakan3D> itB = activeBlasts.iterator();
        while (itB.hasNext()) {
            Ledakan3D b = itB.next();
            b.usia += (float) dt;
            if (b.usia >= b.durasi) itB.remove();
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

        int w = Gdx.graphics.getWidth();
        int h = Gdx.graphics.getHeight();
        Gdx.gl.glViewport(0, 0, w, h);
        Gdx.gl.glClearColor(0.13f, 0.16f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        // 1. Kumpulkan seluruh ModelInstance PBR untuk dirender oleh SceneManager (termasuk Shadow Map!)
        Array<RenderableProvider> providers = sceneManager.getRenderableProviders();
        providers.clear();
        for (ModelInstance inst : staticWorld) {
            providers.add(inst);
        }
        if (fortressInstance != null) providers.add(fortressInstance);
        if (gateInstance != null) providers.add(gateInstance);

        // Menara 3D (smooth tracking + recoil + Crystal Frost dynamic charging glow)
        for (Menara m : sesi.getDaftarMenara()) {
            Vector3 pos = gridToWorld(m.getPosisiX(), m.getPosisiY());
            float scale = 1f + (m.getLevel() - 1) * 0.08f;
            if (m instanceof MenaraEs) {
                MenaraEs menaraEs = (MenaraEs) m;
                float chargeRatio = iceChargeTimers.getOrDefault(m, 0f) / (float) menaraEs.getDurasiChargeDetik();
                float flashRatio = iceFlashTimers.getOrDefault(m, 0f) / 0.20f;
                float glow = Math.max(MathUtils.clamp(chargeRatio, 0f, 1f), flashRatio * 1.35f);
                float spinAngleDeg = (animTime * 68f + m.getPosisiX() * 35f) % 360f;
                providers.add(assets.createIceTowerInstance(pos.x, 0.62f, pos.z, scale, glow, spinAngleDeg));
                continue;
            }
            AssetManagerJava3D.Key k = (m instanceof MenaraPemanah) ? AssetManagerJava3D.Key.ARCHER
                    : AssetManagerJava3D.Key.CANNON;
            float rotY = 0f;
            float recoilX = 0f;
            float recoilZ = 0f;
            if (m instanceof MenaraMeriam) {
                int roadY = sesi.getPetaPermainan().getBarisJalur();
                float defaultAngle = (m.getPosisiY() < roadY) ? 45f : -45f;
                float currentAngle = turretAngles.getOrDefault(m, defaultAngle);

                Musuh aimTarget = null;
                double bestX = -Double.MAX_VALUE;
                for (Musuh enemy : activeEnemies) {
                    if (!enemy.isHidup() || enemy.isSudahMencapaiMarkas()) continue;
                    double d = Math.hypot(enemy.getPosisiX() - m.getPosisiX(), enemy.getPosisiY() - m.getPosisiY());
                    if (d <= m.getJangkauan() + 1.8 && enemy.getPosisiX() > bestX) {
                        bestX = enemy.getPosisiX();
                        aimTarget = enemy;
                    }
                }

                float targetAngle;
                float turnRate;
                if (aimTarget != null) {
                    Vector3 tPos = gridToWorld(aimTarget.getPosisiX(), aimTarget.getPosisiY());
                    targetAngle = (float) Math.toDegrees(Math.atan2(tPos.z - pos.z, -(tPos.x - pos.x)));
                    turnRate = Math.min(1f, rawDt * 9.0f);
                } else {
                    targetAngle = defaultAngle;
                    turnRate = Math.min(1f, rawDt * 2.5f);
                }

                rotY = MathUtils.lerpAngleDeg(currentAngle, targetAngle, turnRate);
                turretAngles.put(m, rotY);

                float rec = turretRecoils.getOrDefault(m, 0f);
                if (rec > 0f) {
                    float rad = (float) Math.toRadians(rotY);
                    recoilX = (float) Math.cos(rad) * rec;
                    recoilZ = (float) -Math.sin(rad) * rec;
                    turretRecoils.put(m, Math.max(0f, rec - rawDt * 1.1f));
                }
            }
            providers.add(assets.createInstanceRotated(k, pos.x + recoilX, 0.62f, pos.z + recoilZ, scale, rotY));
        }

        // Unit Melee 3D
        for (UnitMelee u : sesi.getDaftarUnitMelee()) {
            if (!u.isHidup()) continue;
            AssetManagerJava3D.Key k = (u instanceof KsatriaPedang)
                    ? AssetManagerJava3D.Key.KNIGHT : AssetManagerJava3D.Key.SHIELD;
            Vector3 pos = gridToWorld(u.getPosisiX(), u.getPosisiY());
            providers.add(assets.createInstance(k, pos.x, 0.22f, pos.z, 1f));
        }

        // Musuh 3D
        for (Musuh m : activeEnemies) {
            if (!m.isHidup()) continue;
            AssetManagerJava3D.Key k = (m instanceof MusuhBos)
                    ? AssetManagerJava3D.Key.BOSS : AssetManagerJava3D.Key.GOBLIN;
            Vector3 pos = gridToWorld(m.getPosisiX(), m.getPosisiY());
            float bob = (float) Math.abs(Math.sin(animTime * 9.0 + m.getPosisiX())) * 0.09f;
            providers.add(assets.createInstance(k, pos.x, 0.22f + bob, pos.z, 1f));
        }

        // Bola Peluru Meriam Hitam (tembakan lurus langsung ke arah target, bukan parabolik mortar)
        for (Proyektil p : activeProjectiles) {
            if (!p.isAktif()) continue;
            if (p.getSumberMenara() instanceof MenaraMeriam) {
                Vector3 pos = gridToWorld(p.getKoordinatX(), p.getKoordinatY());
                float straightY = MathUtils.lerp(1.12f, 0.68f, (float) p.getProgresTerbang());
                providers.add(assets.createInstance(AssetManagerJava3D.Key.CANNONBALL, pos.x, straightY, pos.z, 1.0f));
            }
        }

        sceneManager.update(rawDt);
        sceneManager.render();

        // 2. Render Elemen 3D Unlit: Hover Transparan, Cincin Jangkauan, Proyektil Pijar, Ledakan, & Bar HP 3D Billboard!
        renderUnlit3DOverlays();

        // 3. Render HUD 2D (menggunakan setProjectionMatrix eksplisit agar 100% aman saat resize/maximize!)
        renderHud(w, h);

        if (screenshotTestPath != null) {
            testFrameCount++;
            if (testFrameCount == 4) {
                Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, w, h);
                PixmapIO.writePNG(Gdx.files.absolute(screenshotTestPath), pm, 6, true);
                pm.dispose();
                Gdx.app.exit();
            }
        }
    }

    private void renderUnlit3DOverlays() {
        // Hitung rotasi billboard agar Bar HP 3D selalu menghadap tegak ke arah kamera (persis Three.js!)
        Matrix4 invView = new Matrix4(camera.view).inv();
        invView.getRotation(billboardRot, true);

        unlitBatch.begin(camera);

        // Hover petak transparan + Cincin jangkauan putih
        if (hoverGx >= 0 && hoverGy >= 0) {
            Petak petak = sesi.getPetaPermainan().cariPetak(hoverGx, hoverGy);
            boolean needsRoad = (mode == Mode.KNIGHT || mode == Mode.SHIELD);
            boolean valid = (mode == Mode.NONE)
                    || (needsRoad ? petak.dapatDitempatkanMelee() : petak.dapatDibangunMenara());
            Vector3 hp = gridToWorld(hoverGx, hoverGy);
            ModelInstance hi = new ModelInstance(valid ? hoverValidModel : hoverInvalidModel);
            hi.transform.setToTranslation(hp.x, petak.isJalurMusuh() ? 0.28f : 0.68f, hp.z);
            unlitBatch.render(hi);

            if (mode == Mode.ARCHER || mode == Mode.CANNON || mode == Mode.ICE) {
                float r = (mode == Mode.ARCHER ? 3.5f : mode == Mode.CANNON ? 2.5f : 3.0f) * TILE_SIZE;
                ModelInstance ring = new ModelInstance(rangeRingModel);
                ring.transform.setToTranslation(hp.x, 0.72f, hp.z).scale(r, 1f, r);
                unlitBatch.render(ring);
            }
        } else if (selectedTower != null && mode == Mode.NONE) {
            Vector3 tp = gridToWorld(selectedTower.getPosisiX(), selectedTower.getPosisiY());
            float r = (float) selectedTower.getJangkauan() * TILE_SIZE;
            ModelInstance ring = new ModelInstance(rangeRingModel);
            ring.transform.setToTranslation(tp.x, 0.70f, tp.z).scale(r, 1f, r);
            unlitBatch.render(ring);
        }

        // Aura charging kristal es (hanya aktif ketika MenaraEs sedang mengisi serangan ke target)
        for (Menara m : sesi.getDaftarMenara()) {
            if (m instanceof MenaraEs) {
                MenaraEs menaraEs = (MenaraEs) m;
                float chargeRatio = iceChargeTimers.getOrDefault(m, 0f) / (float) menaraEs.getDurasiChargeDetik();
                float flashRatio = iceFlashTimers.getOrDefault(m, 0f) / 0.20f;
                float aura = Math.max(MathUtils.clamp(chargeRatio, 0f, 1f), flashRatio);
                if (aura > 0.02f) {
                    float scale = 1f + (m.getLevel() - 1) * 0.08f;
                    Vector3 pos = gridToWorld(m.getPosisiX(), m.getPosisiY());
                    crystalVfx.renderTowerChargeAura(unlitBatch, pos.x, 0.62f + 2.15f * scale, pos.z, aura);
                }
            }
        }

        // Pijar proyektil, Proyektil Kristal Es Tajam Berputar + Pengorbit, & Cincin ledakan
        int projIdx = 0;
        for (Proyektil p : activeProjectiles) {
            projIdx++;
            if (!p.isAktif()) continue;
            Vector3 pos = gridToWorld(p.getKoordinatX(), p.getKoordinatY());
            if (p.getSumberMenara() instanceof MenaraMeriam) {
                // Bola meriam hitam dirender sebagai mesh PBR hitam utuh tanpa selubung kuning/oranye
                continue;
            } else if (p.getSumberMenara() instanceof MenaraEs) {
                float scale = 1f + (p.getSumberMenara().getLevel() - 1) * 0.08f;
                float startY = 0.62f + 2.15f * scale;
                float py = MathUtils.lerp(startY, 0.85f, (float) p.getProgresTerbang());
                float tx = pos.x + 1f;
                float tz = pos.z;
                if (p.getTarget() instanceof Musuh) {
                    Musuh tm = (Musuh) p.getTarget();
                    Vector3 tPos = gridToWorld(tm.getPosisiX(), tm.getPosisiY());
                    tx = tPos.x;
                    tz = tPos.z;
                }
                crystalVfx.renderIceProjectile(unlitBatch, pos.x, py, pos.z, tx, 0.85f, tz, projIdx);
            } else {
                ModelInstance pi = new ModelInstance(projectileArrowModel);
                pi.transform.setToTranslation(pos.x, 1.28f, pos.z);
                unlitBatch.render(pi);
            }
        }

        for (Ledakan3D b : activeBlasts) {
            float t = b.usia / b.durasi;
            float radius = (b.es ? 2.0f : 3.6f) * (0.25f + 0.75f * t);
            ModelInstance bi = new ModelInstance(b.es ? blastIceModel : blastFireModel);
            bi.transform.setToTranslation(b.wx, 0.32f, b.wz).scale(radius, 1f, radius);
            unlitBatch.render(bi);
        }

        // Partikel Crystal Frost: Bunga Salju (Snowflake Flowers), Pecahan Kristal, Sparkle, & Frost Mist
        crystalVfx.renderParticles(unlitBatch, billboardRot);

        // Bar HP 3D Billboard di atas kepala setiap UnitMelee (Hijau Zamrud)
        for (UnitMelee u : sesi.getDaftarUnitMelee()) {
            if (!u.isHidup()) continue;
            Vector3 pos = gridToWorld(u.getPosisiX(), u.getPosisiY());
            float ratio = MathUtils.clamp((float) u.getHp() / Math.max(1, u.getHpMaks()), 0.01f, 1f);
            draw3DBillboardHpBar(pos.x, 1.65f, pos.z, 1.0f, ratio, hpFillMeleeModel);
        }

        // Bar HP 3D Billboard di atas kepala setiap Musuh (Merah / Biru saat melambat)
        for (Musuh m : activeEnemies) {
            if (!m.isHidup()) continue;
            boolean bos = (m instanceof MusuhBos);
            Vector3 pos = gridToWorld(m.getPosisiX(), m.getPosisiY());
            float bob = (float) Math.abs(Math.sin(animTime * 9.0 + m.getPosisiX())) * 0.09f;
            float ratio = MathUtils.clamp((float) m.getHp() / Math.max(1, m.getHpMaks()), 0.01f, 1f);
            float barScale = bos ? 1.38f : 1.0f;
            float headY = (bos ? 2.05f : 1.45f) + bob;
            Model fillMod = m.isSedangMelambat() ? hpFillSlowModel : hpFillEnemyModel;
            draw3DBillboardHpBar(pos.x, headY, pos.z, barScale, ratio, fillMod);
        }

        unlitBatch.end();
    }

    private void draw3DBillboardHpBar(float wx, float wy, float wz, float barScale, float ratio, Model fillModel) {
        ModelInstance bg = new ModelInstance(hpBgModel);
        bg.transform.idt()
                .translate(wx, wy, wz)
                .rotate(billboardRot)
                .scale(barScale, barScale, 1f);
        unlitBatch.render(bg);

        ModelInstance fill = new ModelInstance(fillModel);
        float shiftLeft = -(1f - ratio) * 0.47f * barScale;
        fill.transform.idt()
                .translate(wx, wy, wz)
                .rotate(billboardRot)
                .translate(shiftLeft, 0f, 0.02f)
                .scale(barScale * ratio, barScale, 1f);
        unlitBatch.render(fill);
    }

    private void renderHud(int w, int h) {
        hudMatrix.setToOrtho2D(0, 0, w, h);
        shapeRenderer.setProjectionMatrix(hudMatrix);
        uiBatch.setProjectionMatrix(hudMatrix);

        // Layout tombol HUD di sepanjang bar atas penuh (0..w) agar sangat lega dan tidak pernah menabrak statistik
        rectBtnProfileLevel.set(w - 144, h - 44, 130, 34);
        rectBtnResetCam.set(w - 268, h - 44, 116, 34);
        rectBtnSpeed.set(w - 322, h - 44, 46, 34);
        rectBtnPause.set(w - 394, h - 44, 64, 34);
        rectBtnWave.set(w - 542, h - 44, 140, 34);
        rectBtnRestart.set(w - SIDEBAR_W + 16, 48, SIDEBAR_W - 32, 36);

        int sx = w - SIDEBAR_W + 14;
        int sw = SIDEBAR_W - 28;
        for (int i = 0; i < 5; i++) {
            rectUnitBtns[i].set(sx, h - HUD_H - 74 - i * 54, sw, 46);
        }
        rectBtnUpgrade.set(sx, h - HUD_H - 445, sw, 36);
        rectBtnSell.set(sx, h - HUD_H - 488, sw, 36);

        Gdx.gl.glEnable(GL20.GL_BLEND);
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
        drawRectBtn(rectBtnProfileLevel, profileModalOpen
                ? new Color(0.85f, 0.61f, 0.15f, 1f)
                : new Color(0.30f, 0.25f, 0.18f, 1f));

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
            boolean maks = (selectedTower != null && selectedTower.sudahLevelMaks())
                    || (selectedMelee != null && selectedMelee.sudahLevelMaks());
            drawRectBtn(rectBtnUpgrade, maks
                    ? new Color(0.35f, 0.31f, 0.25f, 1f)
                    : new Color(0.85f, 0.61f, 0.15f, 1f));
        }
        if (selectedTower != null) {
            drawRectBtn(rectBtnSell, new Color(0.72f, 0.23f, 0.18f, 1f));
        }
        if (ended) {
            drawRectBtn(rectBtnRestart, new Color(0.85f, 0.61f, 0.15f, 1f));
        }
        shapeRenderer.end();

        // Teks HUD
        uiBatch.begin();
        font.setColor(0.85f, 0.61f, 0.15f, 1f);
        font.draw(uiBatch, "FORTRESSGUARD 3D", 14, h - 20);

        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        int waveShown = Math.min(sesi.getDaftarGelombang().size(),
                sesi.getIndeksGelombangAktif() + (waveRunning ? 1 : 0));
        String kodeLvl = sesi.getKonfigurasiLevel().getKodeLevel();
        font.draw(uiBatch,
                sesi.getProfilPemain().getNamaProfil() + " [" + kodeLvl + "]"
                        + "  |  HP: " + sesi.getNyawaMarkas() + "/" + sesi.getNyawaMarkasMaks()
                        + "  |  Koin: " + sesi.getKoin()
                        + "  |  Gel: " + waveShown + "/" + sesi.getDaftarGelombang().size()
                        + "  |  Skor: " + sesi.getSkor(),
                194, h - 20);

        font.setColor(waveRunning || ended ? new Color(0.85f, 0.82f, 0.76f, 1f) : new Color(0.12f, 0.11f, 0.09f, 1f));
        font.draw(uiBatch, "Mulai Gelombang", rectBtnWave.x + 11, rectBtnWave.y + 22);
        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        font.draw(uiBatch, paused ? "Lanjut" : "Jeda", rectBtnPause.x + 14, rectBtnPause.y + 22);
        font.draw(uiBatch, simSpeed + "x", rectBtnSpeed.x + 14, rectBtnSpeed.y + 22);
        font.draw(uiBatch, "Reset Kamera", rectBtnResetCam.x + 11, rectBtnResetCam.y + 22);
        font.setColor(profileModalOpen ? new Color(0.12f, 0.11f, 0.09f, 1f) : new Color(0.96f, 0.86f, 0.55f, 1f));
        font.draw(uiBatch, "Profil & Level", rectBtnProfileLevel.x + 14, rectBtnProfileLevel.y + 22);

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
            font.draw(uiBatch, selectedTower.getNama() + " Lv." + selectedTower.getLevel() + "/" + Menara.LEVEL_MAKS,
                    sx + 10, h - HUD_H - 348);
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, "DMG: " + selectedTower.getDayaRusak() + " | RNG: " + selectedTower.getJangkauan(),
                    sx + 10, h - HUD_H - 367);
            font.setColor(0.77f, 0.71f, 0.63f, 1f);
            font.draw(uiBatch, String.format("Jeda: %.2fs | Proyektil: %.1f",
                    selectedTower.getJedaTembakDetik(), selectedTower.getKecepatanProyektil()),
                    sx + 10, h - HUD_H - 386);
            boolean maks = selectedTower.sudahLevelMaks();
            font.setColor(maks ? new Color(0.88f, 0.84f, 0.78f, 1f) : new Color(0.12f, 0.11f, 0.09f, 1f));
            font.draw(uiBatch, maks
                            ? "Level Maks (Lv." + Menara.LEVEL_MAKS + ")"
                            : "Upgrade (" + selectedTower.getBiayaUpgrade() + " Koin)",
                    rectBtnUpgrade.x + 16, rectBtnUpgrade.y + 23);
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, "Jual Menara (+" + selectedTower.hitungHargaJual() + " Koin)", rectBtnSell.x + 16, rectBtnSell.y + 23);
        } else if (selectedMelee != null) {
            font.draw(uiBatch, selectedMelee.getNama() + " Lv." + selectedMelee.getLevel() + "/" + UnitMelee.LEVEL_MAKS,
                    sx + 10, h - HUD_H - 356);
            font.setColor(0.96f, 0.92f, 0.86f, 1f);
            font.draw(uiBatch, "HP: " + selectedMelee.getHp() + "/" + selectedMelee.getHpMaks()
                    + " | DMG: " + selectedMelee.getDayaRusakMelee(), sx + 10, h - HUD_H - 380);
            boolean maks = selectedMelee.sudahLevelMaks();
            font.setColor(maks ? new Color(0.88f, 0.84f, 0.78f, 1f) : new Color(0.12f, 0.11f, 0.09f, 1f));
            font.draw(uiBatch, maks
                            ? "Level Maks (Lv." + UnitMelee.LEVEL_MAKS + ")"
                            : "Upgrade (" + selectedMelee.getBiayaUpgrade() + " Koin)",
                    rectBtnUpgrade.x + 16, rectBtnUpgrade.y + 23);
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

        if (profileModalOpen) {
            renderProfileLevelModal(w, h);
        }
    }

    private void renderProfileLevelModal(int w, int h) {
        float mw = 576f;
        float mh = 432f;
        float mx = (w - mw) * 0.5f;
        float my = (h - mh) * 0.5f;

        rectModalCard.set(mx, my, mw, mh);
        rectModalClose.set(mx + mw - 92f, my + mh - 48f, 70f, 32f);
        rectModalProfileInput.set(mx + 24f, my + mh - 118f, mw - 48f, 38f);

        float cardW = (mw - 60f) * 0.5f;
        rectModalLevelNormal.set(mx + 24f, my + mh - 246f, cardW, 92f);
        rectModalLevelHard.set(mx + 36f + cardW, my + mh - 246f, cardW, 92f);

        float adjustY = my + mh - 332f;
        rectModalCoinMinus.set(mx + 24f, adjustY, 44f, 34f);
        rectModalCoinPlus.set(mx + 226f, adjustY, 44f, 34f);
        rectModalAttMinus.set(mx + 306f, adjustY, 44f, 34f);
        rectModalAttPlus.set(mx + 508f, adjustY, 44f, 34f);

        rectModalSaveStart.set(mx + 24f, my + 20f, mw - 48f, 44f);

        boolean isHard = "HARD".equalsIgnoreCase(draftLevelCode);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Backdrop gelap transparan di belakang jendela modal
        shapeRenderer.setColor(0.05f, 0.05f, 0.04f, 0.74f);
        shapeRenderer.rect(0, 0, w, h);

        // Bingkai luar emas batu & kartu utama modal
        shapeRenderer.setColor(0.52f, 0.43f, 0.31f, 1f);
        shapeRenderer.rect(mx - 2f, my - 2f, mw + 4f, mh + 4f);
        shapeRenderer.setColor(0.16f, 0.14f, 0.12f, 0.99f);
        shapeRenderer.rect(mx, my, mw, mh);

        // Header strip
        shapeRenderer.setColor(0.12f, 0.10f, 0.09f, 1f);
        shapeRenderer.rect(mx, my + mh - 56f, mw, 56f);
        drawRectBtn(rectModalClose, new Color(0.28f, 0.24f, 0.20f, 1f));

        // Kotak input nama profil
        shapeRenderer.setColor(profileInputFocused
                ? new Color(0.85f, 0.61f, 0.15f, 1f)
                : new Color(0.42f, 0.36f, 0.29f, 1f));
        shapeRenderer.rect(rectModalProfileInput.x - 1.5f, rectModalProfileInput.y - 1.5f,
                rectModalProfileInput.width + 3f, rectModalProfileInput.height + 3f);
        shapeRenderer.setColor(0.11f, 0.10f, 0.08f, 1f);
        shapeRenderer.rect(rectModalProfileInput.x, rectModalProfileInput.y,
                rectModalProfileInput.width, rectModalProfileInput.height);

        // Kartu pilihan level NORMAL vs HARD
        shapeRenderer.setColor(!isHard ? new Color(0.85f, 0.61f, 0.15f, 1f) : new Color(0.36f, 0.31f, 0.25f, 1f));
        shapeRenderer.rect(rectModalLevelNormal.x - 2f, rectModalLevelNormal.y - 2f,
                rectModalLevelNormal.width + 4f, rectModalLevelNormal.height + 4f);
        drawRectBtn(rectModalLevelNormal, !isHard
                ? new Color(0.28f, 0.24f, 0.15f, 1f)
                : new Color(0.20f, 0.18f, 0.15f, 1f));

        shapeRenderer.setColor(isHard ? new Color(0.88f, 0.34f, 0.24f, 1f) : new Color(0.36f, 0.31f, 0.25f, 1f));
        shapeRenderer.rect(rectModalLevelHard.x - 2f, rectModalLevelHard.y - 2f,
                rectModalLevelHard.width + 4f, rectModalLevelHard.height + 4f);
        drawRectBtn(rectModalLevelHard, isHard
                ? new Color(0.33f, 0.17f, 0.14f, 1f)
                : new Color(0.20f, 0.18f, 0.15f, 1f));

        // Kotak nilai Koin Awal & Bonus ATT Awal + tombol - / +
        shapeRenderer.setColor(0.11f, 0.10f, 0.08f, 1f);
        shapeRenderer.rect(mx + 72f, adjustY, 150f, 34f);
        shapeRenderer.rect(mx + 354f, adjustY, 150f, 34f);
        drawRectBtn(rectModalCoinMinus, new Color(0.28f, 0.24f, 0.20f, 1f));
        drawRectBtn(rectModalCoinPlus, new Color(0.28f, 0.24f, 0.20f, 1f));
        drawRectBtn(rectModalAttMinus, new Color(0.28f, 0.24f, 0.20f, 1f));
        drawRectBtn(rectModalAttPlus, new Color(0.28f, 0.24f, 0.20f, 1f));

        // Tombol utama Simpan & Mulai Permainan
        drawRectBtn(rectModalSaveStart, new Color(0.85f, 0.61f, 0.15f, 1f));
        shapeRenderer.end();

        uiBatch.begin();
        font.setColor(0.85f, 0.61f, 0.15f, 1f);
        font.draw(uiBatch, "EDIT PROFIL & PILIH LEVEL", mx + 24f, my + mh - 20f);
        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        font.draw(uiBatch, "Tutup", rectModalClose.x + 15f, rectModalClose.y + 21f);

        // Label & isi input profil
        font.setColor(0.85f, 0.80f, 0.72f, 1f);
        font.draw(uiBatch, "Nama Profil Pemain (klik lalu ketik):", mx + 24f, my + mh - 64f);
        String cursor = (profileInputFocused && ((int) (animTime * 2.5f) % 2 == 0)) ? "|" : "";
        font.setColor(0.98f, 0.95f, 0.88f, 1f);
        font.draw(uiBatch, draftProfileName + cursor, rectModalProfileInput.x + 12f, rectModalProfileInput.y + 25f);

        // Label pilihan level
        font.setColor(0.85f, 0.80f, 0.72f, 1f);
        font.draw(uiBatch, "Pilih Tingkat Kesulitan:", mx + 24f, my + mh - 134f);

        // Teks Kartu NORMAL
        font.setColor(!isHard ? new Color(0.96f, 0.78f, 0.30f, 1f) : new Color(0.92f, 0.88f, 0.82f, 1f));
        font.draw(uiBatch, !isHard ? "[AKTIF] NORMAL" : "NORMAL",
                rectModalLevelNormal.x + 14f, rectModalLevelNormal.y + 74f);
        font.setColor(0.82f, 0.77f, 0.70f, 1f);
        font.draw(uiBatch, "HP & Damage Musuh: 1.0x",
                rectModalLevelNormal.x + 14f, rectModalLevelNormal.y + 48f);
        font.draw(uiBatch, "3 Gelombang | Koin Standar",
                rectModalLevelNormal.x + 14f, rectModalLevelNormal.y + 24f);

        // Teks Kartu HARD
        font.setColor(isHard ? new Color(1.0f, 0.56f, 0.44f, 1f) : new Color(0.92f, 0.88f, 0.82f, 1f));
        font.draw(uiBatch, isHard ? "[AKTIF] HARD (2.5x)" : "HARD (2.5x)",
                rectModalLevelHard.x + 14f, rectModalLevelHard.y + 74f);
        font.setColor(0.86f, 0.78f, 0.72f, 1f);
        font.draw(uiBatch, "HP & DMG Musuh: 2.5x Normal",
                rectModalLevelHard.x + 14f, rectModalLevelHard.y + 48f);
        font.draw(uiBatch, "4 Gelombang | +Koin & +ATT",
                rectModalLevelHard.x + 14f, rectModalLevelHard.y + 24f);

        // Pengatur Koin Awal & Bonus ATT Awal Base
        font.setColor(0.85f, 0.80f, 0.72f, 1f);
        font.draw(uiBatch, "Koin Awal Sesi:", mx + 24f, adjustY + 54f);
        font.draw(uiBatch, "Bonus ATT Awal (Base Unit):", mx + 306f, adjustY + 54f);

        font.setColor(0.96f, 0.92f, 0.86f, 1f);
        font.draw(uiBatch, "-25", rectModalCoinMinus.x + 9f, rectModalCoinMinus.y + 22f);
        font.draw(uiBatch, "+25", rectModalCoinPlus.x + 8f, rectModalCoinPlus.y + 22f);
        font.draw(uiBatch, "-2", rectModalAttMinus.x + 14f, rectModalAttMinus.y + 22f);
        font.draw(uiBatch, "+2", rectModalAttPlus.x + 13f, rectModalAttPlus.y + 22f);

        font.setColor(0.95f, 0.76f, 0.28f, 1f);
        font.draw(uiBatch, draftKoinAwal + " Koin", mx + 108f, adjustY + 23f);
        font.setColor(0.48f, 0.88f, 0.98f, 1f);
        font.draw(uiBatch, "+" + draftBonusAtt + " ATT", mx + 398f, adjustY + 23f);

        font.setColor(0.74f, 0.69f, 0.61f, 1f);
        String ringkasan = isHard
                ? "HARD: HP & DMG musuh 2.5x Normal | Tower & Tentara dapat +" + draftBonusAtt + " ATT."
                : "NORMAL: Kekuatan musuh 1.0x | Tower & Tentara dapat +" + draftBonusAtt + " ATT.";
        font.draw(uiBatch, ringkasan, mx + 24f, my + 84f);

        font.setColor(0.12f, 0.11f, 0.09f, 1f);
        font.draw(uiBatch, "Simpan Profil & Mulai Permainan (" + draftLevelCode + ")",
                rectModalSaveStart.x + 115f, rectModalSaveStart.y + 28f);
        uiBatch.end();
    }

    private void drawRectBtn(Rectangle r, Color c) {
        shapeRenderer.setColor(c);
        shapeRenderer.rect(r.x, r.y, r.width, r.height);
    }

    private void updateHoverFromMouse() {
        if (profileModalOpen) {
            hoverGx = -1;
            hoverGy = -1;
            return;
        }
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

            if (rectBtnProfileLevel.contains(screenX, uiY)) {
                if (profileModalOpen) {
                    profileModalOpen = false;
                } else {
                    bukaModalProfilDanLevel();
                }
                return true;
            }

            if (profileModalOpen) {
                if (rectModalClose.contains(screenX, uiY)) {
                    profileModalOpen = false;
                    return true;
                }
                profileInputFocused = rectModalProfileInput.contains(screenX, uiY);
                if (rectModalLevelNormal.contains(screenX, uiY)) {
                    pilihDraftLevelModal("NORMAL");
                    return true;
                }
                if (rectModalLevelHard.contains(screenX, uiY)) {
                    pilihDraftLevelModal("HARD");
                    return true;
                }
                if (rectModalCoinMinus.contains(screenX, uiY)) {
                    draftKoinAwal = Math.max(50, draftKoinAwal - 25);
                    return true;
                }
                if (rectModalCoinPlus.contains(screenX, uiY)) {
                    draftKoinAwal = Math.min(2500, draftKoinAwal + 25);
                    return true;
                }
                if (rectModalAttMinus.contains(screenX, uiY)) {
                    draftBonusAtt = Math.max(0, draftBonusAtt - 2);
                    return true;
                }
                if (rectModalAttPlus.contains(screenX, uiY)) {
                    draftBonusAtt = Math.min(50, draftBonusAtt + 2);
                    return true;
                }
                if (rectModalSaveStart.contains(screenX, uiY)) {
                    terapkanModalDanMulaiSesi();
                    return true;
                }
                return true;
            }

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
                    boolean ok = layananPermainan.upgradeMenara(sesi, selectedTower, selectedTower.getBiayaUpgrade());
                    statusText = ok
                            ? selectedTower.getNama() + " naik ke Lv." + selectedTower.getLevel() + "/" + Menara.LEVEL_MAKS + "!"
                            : layananPermainan.getPesanKesalahanTerakhir();
                } else if (selectedMelee != null) {
                    boolean ok = layananPermainan.upgradeUnitMelee(sesi, selectedMelee, selectedMelee.getBiayaUpgrade());
                    statusText = ok
                            ? selectedMelee.getNama() + " naik ke Lv." + selectedMelee.getLevel() + "/" + UnitMelee.LEVEL_MAKS + "!"
                            : layananPermainan.getPesanKesalahanTerakhir();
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
            if (profileModalOpen) {
                if (keycode == Input.Keys.ESCAPE) {
                    profileModalOpen = false;
                    return true;
                }
                if (keycode == Input.Keys.ENTER) {
                    terapkanModalDanMulaiSesi();
                    return true;
                }
                if (profileInputFocused && keycode == Input.Keys.BACKSPACE && !draftProfileName.isEmpty()) {
                    draftProfileName = draftProfileName.substring(0, draftProfileName.length() - 1);
                    return true;
                }
                return true;
            }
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

        @Override
        public boolean keyTyped(char character) {
            if (!profileModalOpen || !profileInputFocused) return false;
            if (character >= 32 && character < 127 && draftProfileName.length() < 20) {
                draftProfileName += character;
                return true;
            }
            return false;
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
        sceneManager.updateViewport(width, height);
    }

    @Override
    public void dispose() {
        sceneManager.dispose();
        shadowLight.dispose();
        diffuseCubemap.dispose();
        specularCubemap.dispose();
        brdfLUT.dispose();
        unlitBatch.dispose();
        uiBatch.dispose();
        shapeRenderer.dispose();
        font.dispose();
        assets.dispose();
        if (crystalVfx != null) {
            crystalVfx.dispose();
        }
        for (Model m : disposableModels) {
            m.dispose();
        }
    }
}
