package id.ac.kampus.fortressguard.ui3d;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRTextureAttribute;
import net.mgsx.gltf.scene3d.scene.SceneAsset;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Pengelola aset 3D untuk FortressGuard Java 3D (LibGDX + gdx-gltf).
 * Otomatis memuat model .glb dari assets/models/ bila ada,
 * dan membangun model 3D prosedural sebagai fallback agar langsung dapat dimainkan.
 */
public class AssetManagerJava3D implements Disposable {
    public enum Key {
        FORTRESS("fortress", 9.6f),
        GATE("gate", 2.75f),
        ARCHER("archer", 1.5f),
        CANNON("cannon", 1.4f),
        ICE("ice", 1.5f),
        KNIGHT("knight", 1.15f),
        SHIELD("shield", 1.25f),
        GOBLIN("goblin", 1.0f),
        BOSS("boss", 1.6f);

        public final String fileName;
        public final float targetSize;

        Key(String fileName, float targetSize) {
            this.fileName = fileName;
            this.targetSize = targetSize;
        }
    }

    private static final long ATTRS = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;

    private final Map<Key, Model> models = new EnumMap<>(Key.class);
    private final Map<Key, Float> glbScale = new EnumMap<>(Key.class);
    private final Map<Key, Vector3> glbOffset = new EnumMap<>(Key.class);
    private final List<SceneAsset> loadedGlbAssets = new ArrayList<>();
    private final List<String> customLoadedNames = new ArrayList<>();

    public void loadAll() {
        ModelBuilder mb = new ModelBuilder();
        for (Key key : Key.values()) {
            FileHandle fh = Gdx.files.local("assets/models/" + key.fileName + ".glb");
            if (!fh.exists()) {
                fh = Gdx.files.internal("assets/models/" + key.fileName + ".glb");
            }
            if (fh.exists()) {
                try {
                    SceneAsset asset = new GLBLoader().load(fh);
                    loadedGlbAssets.add(asset);
                    Model model = asset.scene.model;
                    ensureDiffuseMaterials(model);
                    models.put(key, model);
                    computeNormalization(key, model);
                    customLoadedNames.add(key.fileName + ".glb");
                    System.out.println("[AssetManagerJava3D] Berhasil memuat: " + fh.path());
                    continue;
                } catch (Exception ex) {
                    System.err.println("[AssetManagerJava3D] Gagal memuat " + fh.path() + ": " + ex.getMessage());
                    ex.printStackTrace(System.err);
                }
            }
            models.put(key, buildProcedural(mb, key));
            glbScale.put(key, 1f);
            glbOffset.put(key, new Vector3(0, 0, 0));
        }
    }

    private void ensureDiffuseMaterials(Model model) {
        for (Material m : model.materials) {
            PBRTextureAttribute pbrTex = m.get(PBRTextureAttribute.class, PBRTextureAttribute.BaseColorTexture);
            if (pbrTex != null && !m.has(TextureAttribute.Diffuse)) {
                m.set(new TextureAttribute(TextureAttribute.Diffuse, pbrTex.textureDescription));
            }
            if (!m.has(ColorAttribute.Diffuse)) {
                PBRColorAttribute pbr = m.get(PBRColorAttribute.class, PBRColorAttribute.BaseColorFactor);
                Color baseColor;
                if (pbr != null && !(pbr.color.r > 0.92f && pbr.color.g > 0.92f && pbr.color.b > 0.92f && pbrTex == null)) {
                    baseColor = new Color(pbr.color);
                } else {
                    baseColor = (pbrTex != null)
                            ? new Color(1f, 1f, 1f, 1f)
                            : new Color(0.66f, 0.57f, 0.46f, 1f);
                }
                m.set(ColorAttribute.createDiffuse(baseColor));
            }
            m.set(ColorAttribute.createSpecular(0.08f, 0.08f, 0.07f, 1f));
        }
    }

    public List<String> getCustomLoadedNames() {
        return customLoadedNames;
    }

    private void computeNormalization(Key key, Model model) {
        BoundingBox box = new BoundingBox();
        new ModelInstance(model).calculateBoundingBox(box);
        Vector3 dims = new Vector3();
        box.getDimensions(dims);
        float maxDim = Math.max(Math.max(dims.x, dims.y), Math.max(dims.z, 0.001f));
        float scale = key.targetSize / maxDim;
        Vector3 center = new Vector3();
        box.getCenter(center);
        glbScale.put(key, scale);
        glbOffset.put(key, new Vector3(-center.x * scale, -box.min.y * scale, -center.z * scale));
    }

    public ModelInstance createInstance(Key key, float wx, float wy, float wz, float extraScale) {
        return createInstanceRotated(key, wx, wy, wz, extraScale, 0f);
    }

    public ModelInstance createInstanceRotated(Key key, float wx, float wy, float wz, float extraScale, float rotYDeg) {
        ModelInstance inst = new ModelInstance(models.get(key));
        float s = glbScale.getOrDefault(key, 1f) * extraScale;
        Vector3 off = glbOffset.getOrDefault(key, Vector3.Zero);
        inst.transform.idt()
                .translate(wx, wy, wz)
                .rotate(Vector3.Y, rotYDeg)
                .translate(off.x * extraScale, off.y * extraScale, off.z * extraScale)
                .scale(s, s, s);
        return inst;
    }

    private Model buildProcedural(ModelBuilder mb, Key key) {
        switch (key) {
            case FORTRESS: return buildFortress(mb);
            case GATE: return buildGate(mb);
            case ARCHER: return buildArcher(mb);
            case CANNON: return buildCannon(mb);
            case ICE: return buildIce(mb);
            case KNIGHT: return buildKnight(mb);
            case SHIELD: return buildShield(mb);
            case GOBLIN: return buildGoblin(mb);
            case BOSS: return buildBoss(mb);
            default: return buildGoblin(mb);
        }
    }

    private Material mat(float r, float g, float b) {
        return new Material(ColorAttribute.createDiffuse(new Color(r, g, b, 1f)));
    }

    private void addBox(MeshPartBuilder b, float x, float y, float z, float w, float h, float d) {
        b.setVertexTransform(new Matrix4().setToTranslation(x, y, z));
        BoxShapeBuilder.build(b, w, h, d);
    }

    private void addCyl(MeshPartBuilder b, float x, float y, float z, float w, float h, float d, int div) {
        b.setVertexTransform(new Matrix4().setToTranslation(x, y, z));
        CylinderShapeBuilder.build(b, w, h, d, div);
    }

    private void addSphere(MeshPartBuilder b, float x, float y, float z, float w, float h, float d) {
        b.setVertexTransform(new Matrix4().setToTranslation(x, y, z));
        SphereShapeBuilder.build(b, w, h, d, 10, 10);
    }

    private Model buildFortress(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder stone = mb.part("stone", GL20.GL_TRIANGLES, ATTRS, mat(0.73f, 0.62f, 0.48f));
        // 4 dinding kastil
        addBox(stone, 0f, 0.72f, -1.65f, 3.3f, 1.44f, 0.34f);
        addBox(stone, 0f, 0.72f, 1.65f, 3.3f, 1.44f, 0.34f);
        addBox(stone, -1.65f, 0.72f, 0f, 0.34f, 1.44f, 3.3f);
        addBox(stone, 1.65f, 0.72f, 0f, 0.34f, 1.44f, 3.3f);

        // 4 menara silinder di tiap sudut (mengikuti model Blender)
        float[][] corners = {{-1.7f, -1.7f}, {1.7f, -1.7f}, {-1.7f, 1.7f}, {1.7f, 1.7f}};
        for (float[] c : corners) {
            addCyl(stone, c[0], 1.12f, c[1], 0.96f, 2.24f, 0.96f, 12);
        }

        // Lantai halaman dalam
        MeshPartBuilder floor = mb.part("floor", GL20.GL_TRIANGLES, ATTRS, mat(0.58f, 0.50f, 0.40f));
        addBox(floor, 0f, 0.16f, 0f, 3.2f, 0.32f, 3.2f);

        // Gerbang kayu menghadap barat (-X)
        MeshPartBuilder wood = mb.part("gate", GL20.GL_TRIANGLES, ATTRS, mat(0.32f, 0.21f, 0.13f));
        addBox(wood, -1.74f, 0.46f, 0f, 0.38f, 0.92f, 0.85f);

        // Obor gerbang
        MeshPartBuilder torch = mb.part("torch", GL20.GL_TRIANGLES, ATTRS,
                new Material(ColorAttribute.createDiffuse(Color.ORANGE), ColorAttribute.createEmissive(0.9f, 0.45f, 0.05f, 1f)));
        addSphere(torch, -1.94f, 1.05f, -0.6f, 0.2f, 0.24f, 0.2f);
        addSphere(torch, -1.94f, 1.05f, 0.6f, 0.2f, 0.24f, 0.2f);

        return mb.end();
    }

    private Model buildGate(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder stone = mb.part("gate_stone", GL20.GL_TRIANGLES, ATTRS, mat(0.50f, 0.36f, 0.30f));
        addCyl(stone, -1.2f, 1.1f, 0f, 0.72f, 2.2f, 0.72f, 10);
        addCyl(stone, 1.2f, 1.1f, 0f, 0.72f, 2.2f, 0.72f, 10);
        addBox(stone, 0f, 1.85f, 0f, 2.4f, 0.55f, 0.45f);
        return mb.end();
    }

    private Model buildArcher(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder stone = mb.part("base", GL20.GL_TRIANGLES, ATTRS, mat(0.50f, 0.47f, 0.43f));
        addCyl(stone, 0, 0.14f, 0, 1.25f, 0.28f, 1.25f, 8);
        MeshPartBuilder wood = mb.part("wood", GL20.GL_TRIANGLES, ATTRS, mat(0.55f, 0.36f, 0.18f));
        addBox(wood, -0.28f, 0.75f, -0.28f, 0.12f, 1.1f, 0.12f);
        addBox(wood, 0.28f, 0.75f, -0.28f, 0.12f, 1.1f, 0.12f);
        addBox(wood, -0.28f, 0.75f, 0.28f, 0.12f, 1.1f, 0.12f);
        addBox(wood, 0.28f, 0.75f, 0.28f, 0.12f, 1.1f, 0.12f);
        addBox(wood, 0, 1.38f, 0, 0.9f, 0.32f, 0.9f);
        MeshPartBuilder gold = mb.part("top", GL20.GL_TRIANGLES, ATTRS, mat(0.85f, 0.62f, 0.15f));
        addSphere(gold, 0, 1.72f, 0, 0.32f, 0.32f, 0.32f);
        return mb.end();
    }

    private Model buildCannon(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder stone = mb.part("base", GL20.GL_TRIANGLES, ATTRS, mat(0.46f, 0.43f, 0.40f));
        addCyl(stone, 0, 0.24f, 0, 1.35f, 0.48f, 1.35f, 8);
        MeshPartBuilder iron = mb.part("iron", GL20.GL_TRIANGLES, ATTRS, mat(0.18f, 0.18f, 0.21f));
        iron.setVertexTransform(new Matrix4().setToTranslation(-0.12f, 0.72f, 0).rotate(Vector3.Z, 78f));
        CylinderShapeBuilder.build(iron, 0.42f, 0.95f, 0.42f, 12);
        return mb.end();
    }

    private Model buildIce(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder stone = mb.part("base", GL20.GL_TRIANGLES, ATTRS, mat(0.42f, 0.47f, 0.52f));
        addCyl(stone, 0, 0.16f, 0, 1.25f, 0.32f, 1.25f, 6);
        MeshPartBuilder ice = mb.part("ice", GL20.GL_TRIANGLES, ATTRS,
                new Material(ColorAttribute.createDiffuse(0.38f, 0.78f, 0.98f, 1f),
                        ColorAttribute.createEmissive(0.12f, 0.35f, 0.55f, 1f)));
        ice.setVertexTransform(new Matrix4().setToTranslation(0, 1.0f, 0));
        ConeShapeBuilder.build(ice, 0.72f, 1.45f, 0.72f, 6);
        return mb.end();
    }

    private Model buildKnight(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder steel = mb.part("steel", GL20.GL_TRIANGLES, ATTRS, mat(0.76f, 0.80f, 0.84f));
        addCyl(steel, 0, 0.38f, 0, 0.52f, 0.72f, 0.52f, 10);
        addSphere(steel, 0, 0.88f, 0, 0.38f, 0.38f, 0.38f);
        MeshPartBuilder gold = mb.part("sword", GL20.GL_TRIANGLES, ATTRS, mat(0.86f, 0.63f, 0.16f));
        addBox(gold, -0.32f, 0.65f, 0.12f, 0.08f, 0.75f, 0.1f);
        return mb.end();
    }

    private Model buildShield(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder blue = mb.part("armor", GL20.GL_TRIANGLES, ATTRS, mat(0.28f, 0.44f, 0.60f));
        addCyl(blue, 0, 0.40f, 0, 0.62f, 0.76f, 0.62f, 10);
        addSphere(blue, 0, 0.92f, 0, 0.42f, 0.42f, 0.42f);
        MeshPartBuilder gold = mb.part("shield", GL20.GL_TRIANGLES, ATTRS, mat(0.86f, 0.63f, 0.16f));
        addBox(gold, -0.36f, 0.52f, 0, 0.12f, 0.76f, 0.56f);
        return mb.end();
    }

    private Model buildGoblin(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder cloth = mb.part("body", GL20.GL_TRIANGLES, ATTRS, mat(0.55f, 0.22f, 0.18f));
        addCyl(cloth, 0, 0.28f, 0, 0.46f, 0.52f, 0.46f, 8);
        MeshPartBuilder skin = mb.part("head", GL20.GL_TRIANGLES, ATTRS, mat(0.36f, 0.58f, 0.24f));
        addSphere(skin, 0, 0.66f, 0, 0.38f, 0.38f, 0.38f);
        return mb.end();
    }

    private Model buildBoss(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder iron = mb.part("body", GL20.GL_TRIANGLES, ATTRS, mat(0.24f, 0.18f, 0.20f));
        addCyl(iron, 0, 0.52f, 0, 0.86f, 0.98f, 0.86f, 10);
        addSphere(iron, 0, 1.18f, 0, 0.58f, 0.58f, 0.58f);
        MeshPartBuilder horns = mb.part("horns", GL20.GL_TRIANGLES, ATTRS, mat(0.85f, 0.78f, 0.64f));
        addBox(horns, 0, 1.46f, -0.26f, 0.12f, 0.36f, 0.12f);
        addBox(horns, 0, 1.46f, 0.26f, 0.12f, 0.36f, 0.12f);
        return mb.end();
    }

    @Override
    public void dispose() {
        for (SceneAsset sa : loadedGlbAssets) {
            sa.dispose();
        }
        for (Map.Entry<Key, Model> e : models.entrySet()) {
            boolean fromGlb = false;
            for (SceneAsset sa : loadedGlbAssets) {
                if (sa.scene.model == e.getValue()) {
                    fromGlb = true;
                    break;
                }
            }
            if (!fromGlb && e.getValue() != null) {
                e.getValue().dispose();
            }
        }
    }
}
