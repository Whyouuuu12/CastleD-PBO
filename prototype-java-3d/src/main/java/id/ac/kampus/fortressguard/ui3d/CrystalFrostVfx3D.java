package id.ac.kampus.fortressguard.ui3d;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Sistem animasi serangan & partikel VFX khusus Crystal Frost Tower (MenaraEs):
 * - Charging aura + partikel es/bunga salju berkumpul ke kristal utama
 * - Proyektil kristal es tajam berputar + 2 kristal kecil mengorbit + jejak bunga salju & sparkle
 * - Impact ledakan pecahan kristal tajam + snowflake flower + kabut es (frost mist) dengan smooth fade-out.
 */
public class CrystalFrostVfx3D implements Disposable {
    private static final int MAX_PARTICLES = 220;
    private static final long ATTRS = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;

    private enum ParticleKind {
        SNOWFLAKE,
        SHARD,
        SPARKLE,
        FROST_MIST,
        CHARGE_MOTE
    }

    private static class IceParticle {
        ParticleKind kind;
        float x, y, z;
        float vx, vy, vz;
        float targetX, targetY, targetZ;
        float startX, startY, startZ;
        float orbitAngle;
        float orbitRadius;
        float age;
        float life;
        float scale;
        float spinSpeed;
        float rotX, rotY, rotZ;
        int paletteIdx; // 0 = cyan, 1 = icy blue, 2 = frost white
        boolean gravity;
    }

    private final List<Model> models = new ArrayList<>();
    private Model projectileShardModel;
    private Model miniOrbitCrystalModel;
    private Model chargeCoreModel;
    private Model flashRingModel;
    private final Model[] snowflakeModels = new Model[3];
    private final Model[] shardFragmentModels = new Model[3];
    private final Model[] sparkleModels = new Model[3];
    private Model frostMistModel;

    private final List<IceParticle> particles = new ArrayList<>();
    private float trailAccum = 0f;
    private float globalTime = 0f;
    private final Vector3 tmpDir = new Vector3();
    private final Quaternion tmpAimRot = new Quaternion();

    public CrystalFrostVfx3D() {
        ModelBuilder mb = new ModelBuilder();

        // Palet fantasy ice magic: 0 = Cyan (#24E0FF), 1 = Icy Blue (#78C8FF), 2 = Frost White (#ECFBFF)
        float[][] cols = {
                {0.14f, 0.88f, 1.00f},
                {0.47f, 0.78f, 1.00f},
                {0.93f, 0.99f, 1.00f}
        };

        // 1. Proyektil Kristal Es Tajam (ujung runcing depan-belakang berfaset heksagonal, mengarah sumbu +Z lokal)
        projectileShardModel = buildSharpCrystalProjectile(mb);
        models.add(projectileShardModel);

        // 2. Kristal kecil pengorbit proyektil
        miniOrbitCrystalModel = buildMiniCrystal(mb, cols[0]);
        models.add(miniOrbitCrystalModel);

        // 3. Inti energi charging & cincin kilat pelepasan
        chargeCoreModel = buildSphereModel(mb, 0.42f, cols[2], 0.72f);
        flashRingModel = buildFlatRing(mb, 0.28f, 0.56f, 24, cols[0], 0.85f);
        models.add(chargeCoreModel);
        models.add(flashRingModel);

        // 4. Partikel Bunga Salju 6-Kelopak (Snowflake / Ice Flower), Pecahan Kristal, & Sparkle
        for (int i = 0; i < 3; i++) {
            snowflakeModels[i] = buildSnowflakeFlowerModel(mb, cols[i]);
            shardFragmentModels[i] = buildMiniCrystal(mb, cols[i]);
            sparkleModels[i] = buildSparkleDiamond(mb, cols[i]);
            models.add(snowflakeModels[i]);
            models.add(shardFragmentModels[i]);
            models.add(sparkleModels[i]);
        }

        // 5. Kabut Es Lembut (Frost Mist)
        frostMistModel = buildFrostMistDisc(mb);
        models.add(frostMistModel);
    }

    private Material glowMat(float r, float g, float b, float alpha) {
        return new Material(
                ColorAttribute.createDiffuse(r, g, b, alpha),
                ColorAttribute.createEmissive(r, g, b, 1f),
                new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, alpha),
                new DepthTestAttribute(GL20.GL_LEQUAL, false),
                IntAttribute.createCullFace(GL20.GL_NONE)
        );
    }

    private Model buildSharpCrystalProjectile(ModelBuilder mb) {
        mb.begin();
        Material outer = glowMat(0.28f, 0.90f, 1.0f, 0.94f);
        MeshPartBuilder p = mb.part("crystal_proj", GL20.GL_TRIANGLES, ATTRS, outer);
        // Ujung depan runcing memanjang ke +Z
        p.setVertexTransform(new Matrix4().setToTranslation(0f, 0f, 0.24f).rotate(Vector3.X, 90f));
        ConeShapeBuilder.build(p, 0.30f, 0.62f, 0.30f, 6);
        // Ekor kristal runcing ke -Z
        p.setVertexTransform(new Matrix4().setToTranslation(0f, 0f, -0.16f).rotate(Vector3.X, -90f));
        ConeShapeBuilder.build(p, 0.30f, 0.34f, 0.30f, 6);

        // Inti putih terang di dalam kristal
        Material core = glowMat(0.95f, 0.99f, 1.0f, 0.95f);
        MeshPartBuilder c = mb.part("crystal_core", GL20.GL_TRIANGLES, ATTRS, core);
        c.setVertexTransform(new Matrix4().scale(0.16f, 0.16f, 0.42f));
        SphereShapeBuilder.build(c, 1f, 1f, 1f, 6, 6);
        return mb.end();
    }

    private Model buildMiniCrystal(ModelBuilder mb, float[] col) {
        mb.begin();
        MeshPartBuilder p = mb.part("mini_crystal", GL20.GL_TRIANGLES, ATTRS, glowMat(col[0], col[1], col[2], 0.92f));
        p.setVertexTransform(new Matrix4().setToTranslation(0f, 0.08f, 0f));
        ConeShapeBuilder.build(p, 0.16f, 0.20f, 0.16f, 5);
        p.setVertexTransform(new Matrix4().setToTranslation(0f, -0.08f, 0f).rotate(Vector3.X, 180f));
        ConeShapeBuilder.build(p, 0.16f, 0.20f, 0.16f, 5);
        return mb.end();
    }

    /**
     * Membangun geometri Bunga Salju 6-Kelopak (Snowflake / Ice Flower):
     * 3 bilah kristal berlian tipis bersilangan 60 derajat + kelopak cabang mikro.
     */
    private Model buildSnowflakeFlowerModel(ModelBuilder mb, float[] col) {
        mb.begin();
        MeshPartBuilder part = mb.part("snowflake", GL20.GL_TRIANGLES, ATTRS, glowMat(col[0], col[1], col[2], 0.92f));
        Vector3 n = new Vector3(0, 0, 1);
        float armLen = 0.26f;
        float armHalfW = 0.048f;
        for (int k = 0; k < 3; k++) {
            float ang = k * 60f * MathUtils.degreesToRadians;
            float cos = MathUtils.cos(ang);
            float sin = MathUtils.sin(ang);
            float px = -sin * armHalfW;
            float py = cos * armHalfW;

            // Bilah berlian utama sepanjang sumbu k
            short vTop = part.vertex(cos * armLen, sin * armLen, 0f, n.x, n.y, n.z);
            short vBottom = part.vertex(-cos * armLen, -sin * armLen, 0f, n.x, n.y, n.z);
            short vLeft = part.vertex(px, py, 0f, n.x, n.y, n.z);
            short vRight = part.vertex(-px, -py, 0f, n.x, n.y, n.z);
            part.triangle(vTop, vLeft, vRight);
            part.triangle(vBottom, vRight, vLeft);

            // Cabang kelopak bunga es di kedua ujung lengan
            for (int dir : new int[]{-1, 1}) {
                float baseR = dir * armLen * 0.52f;
                for (int side : new int[]{-1, 1}) {
                    float branchAng = ang + side * 42f * MathUtils.degreesToRadians;
                    float bx = cos * baseR + MathUtils.cos(branchAng) * (dir * 0.11f);
                    float by = sin * baseR + MathUtils.sin(branchAng) * (dir * 0.11f);
                    short b0 = part.vertex(cos * baseR, sin * baseR, 0f, n.x, n.y, n.z);
                    short b1 = part.vertex(bx, by, 0f, n.x, n.y, n.z);
                    short b2 = part.vertex(cos * (baseR + dir * 0.05f), sin * (baseR + dir * 0.05f), 0f, n.x, n.y, n.z);
                    part.triangle(b0, b1, b2);
                }
            }
        }
        return mb.end();
    }

    private Model buildSparkleDiamond(ModelBuilder mb, float[] col) {
        mb.begin();
        MeshPartBuilder part = mb.part("sparkle", GL20.GL_TRIANGLES, ATTRS, glowMat(col[0], col[1], col[2], 0.95f));
        SphereShapeBuilder.build(part, 0.12f, 0.12f, 0.12f, 4, 3);
        return mb.end();
    }

    private Model buildSphereModel(ModelBuilder mb, float diameter, float[] col, float alpha) {
        mb.begin();
        MeshPartBuilder part = mb.part("sphere", GL20.GL_TRIANGLES, ATTRS, glowMat(col[0], col[1], col[2], alpha));
        SphereShapeBuilder.build(part, diameter, diameter, diameter, 12, 10);
        return mb.end();
    }

    private Model buildFrostMistDisc(ModelBuilder mb) {
        mb.begin();
        MeshPartBuilder part = mb.part("mist", GL20.GL_TRIANGLES, ATTRS, glowMat(0.66f, 0.92f, 1.0f, 0.36f));
        CylinderShapeBuilder.build(part, 1.0f, 0.16f, 1.0f, 16);
        return mb.end();
    }

    private Model buildFlatRing(ModelBuilder mb, float innerR, float outerR, int segs, float[] col, float alpha) {
        mb.begin();
        MeshPartBuilder part = mb.part("ring", GL20.GL_TRIANGLES, ATTRS, glowMat(col[0], col[1], col[2], alpha));
        Vector3 n = new Vector3(0, 1, 0);
        for (int i = 0; i < segs; i++) {
            float a0 = (i / (float) segs) * MathUtils.PI2;
            float a1 = ((i + 1) / (float) segs) * MathUtils.PI2;
            short i0 = part.vertex(MathUtils.cos(a0) * innerR, 0f, MathUtils.sin(a0) * innerR, n.x, n.y, n.z);
            short i1 = part.vertex(MathUtils.cos(a0) * outerR, 0f, MathUtils.sin(a0) * outerR, n.x, n.y, n.z);
            short i2 = part.vertex(MathUtils.cos(a1) * outerR, 0f, MathUtils.sin(a1) * outerR, n.x, n.y, n.z);
            short i3 = part.vertex(MathUtils.cos(a1) * innerR, 0f, MathUtils.sin(a1) * innerR, n.x, n.y, n.z);
            part.triangle(i0, i1, i2);
            part.triangle(i0, i2, i3);
        }
        return mb.end();
    }

    public void clear() {
        particles.clear();
    }

    private IceParticle addParticle() {
        if (particles.size() >= MAX_PARTICLES) {
            particles.remove(0);
        }
        IceParticle p = new IceParticle();
        particles.add(p);
        return p;
    }

    /**
     * Step 1-2: Spawns spiraling frost energy & snowflake sparkles converging into the tower's main crystal.
     */
    public void emitChargingEnergy(float crystalX, float crystalY, float crystalZ, float dt) {
        if (MathUtils.random() > dt * 26f) return;
        IceParticle p = addParticle();
        p.kind = (MathUtils.random() < 0.35f) ? ParticleKind.SNOWFLAKE : ParticleKind.CHARGE_MOTE;
        float angle = MathUtils.random(0f, MathUtils.PI2);
        float radius = MathUtils.random(0.48f, 0.82f);
        float yOff = MathUtils.random(-0.32f, 0.36f);
        p.startX = crystalX + MathUtils.cos(angle) * radius;
        p.startY = crystalY + yOff;
        p.startZ = crystalZ + MathUtils.sin(angle) * radius;
        p.x = p.startX;
        p.y = p.startY;
        p.z = p.startZ;
        p.targetX = crystalX;
        p.targetY = crystalY;
        p.targetZ = crystalZ;
        p.orbitAngle = angle;
        p.orbitRadius = radius;
        p.age = 0f;
        p.life = 0.28f;
        p.scale = (p.kind == ParticleKind.SNOWFLAKE) ? 0.55f : 0.85f;
        p.spinSpeed = MathUtils.random(160f, 300f);
        p.paletteIdx = MathUtils.random(0, 2);
        p.gravity = false;
    }

    /**
     * Step 3: Flash burst at the main crystal right when launching the Crystal Frost projectile.
     */
    public void emitCastBurst(float crystalX, float crystalY, float crystalZ) {
        for (int i = 0; i < 6; i++) {
            IceParticle p = addParticle();
            p.kind = (i % 2 == 0) ? ParticleKind.SNOWFLAKE : ParticleKind.SPARKLE;
            p.x = crystalX;
            p.y = crystalY;
            p.z = crystalZ;
            float ang = (i / 6f) * MathUtils.PI2 + MathUtils.random(-0.2f, 0.2f);
            float spd = MathUtils.random(0.8f, 1.5f);
            p.vx = MathUtils.cos(ang) * spd;
            p.vy = MathUtils.random(0.2f, 0.8f);
            p.vz = MathUtils.sin(ang) * spd;
            p.age = 0f;
            p.life = 0.36f;
            p.scale = (p.kind == ParticleKind.SNOWFLAKE) ? 0.65f : 0.95f;
            p.spinSpeed = MathUtils.random(140f, 260f);
            p.paletteIdx = i % 3;
            p.gravity = false;
        }
    }

    /**
     * Step 5: Emits icy-blue, cyan, and white snowflake flower & sparkle trail behind a flying Crystal Frost projectile.
     */
    public void emitProjectileTrail(float px, float py, float pz, float dt) {
        trailAccum += dt;
        while (trailAccum >= 0.028f) {
            trailAccum -= 0.028f;
            IceParticle p = addParticle();
            p.kind = (MathUtils.random() < 0.45f) ? ParticleKind.SNOWFLAKE : ParticleKind.SPARKLE;
            p.x = px + MathUtils.random(-0.10f, 0.10f);
            p.y = py + MathUtils.random(-0.10f, 0.10f);
            p.z = pz + MathUtils.random(-0.10f, 0.10f);
            p.vx = MathUtils.random(-0.35f, 0.35f);
            p.vy = MathUtils.random(-0.18f, 0.28f);
            p.vz = MathUtils.random(-0.35f, 0.35f);
            p.age = 0f;
            p.life = MathUtils.random(0.38f, 0.58f);
            p.scale = (p.kind == ParticleKind.SNOWFLAKE) ? MathUtils.random(0.55f, 0.85f) : MathUtils.random(0.75f, 1.15f);
            p.spinSpeed = MathUtils.random(-220f, 220f);
            p.rotZ = MathUtils.random(0f, 360f);
            p.paletteIdx = MathUtils.random(0, 2);
            p.gravity = false;
        }
    }

    /**
     * Step 6: Impact explosion of shattered crystal fragments, 6-pointed snowflake flowers, and soft frost mist.
     */
    public void emitImpactShatter(float hitX, float hitY, float hitZ) {
        // 8 pecahan kristal tajam berhamburan
        for (int i = 0; i < 8; i++) {
            IceParticle s = addParticle();
            s.kind = ParticleKind.SHARD;
            s.x = hitX;
            s.y = hitY;
            s.z = hitZ;
            float ang = (i / 8f) * MathUtils.PI2 + MathUtils.random(-0.25f, 0.25f);
            float spd = MathUtils.random(1.8f, 3.4f);
            s.vx = MathUtils.cos(ang) * spd;
            s.vy = MathUtils.random(1.6f, 3.2f);
            s.vz = MathUtils.sin(ang) * spd;
            s.age = 0f;
            s.life = MathUtils.random(0.45f, 0.68f);
            s.scale = MathUtils.random(0.75f, 1.15f);
            s.spinSpeed = MathUtils.random(280f, 480f);
            s.rotX = MathUtils.random(0f, 360f);
            s.rotY = MathUtils.random(0f, 360f);
            s.paletteIdx = i % 3;
            s.gravity = true;
        }

        // 7 bunga salju (Snowflake Flowers) mekar lembut
        for (int i = 0; i < 7; i++) {
            IceParticle f = addParticle();
            f.kind = ParticleKind.SNOWFLAKE;
            f.x = hitX + MathUtils.random(-0.15f, 0.15f);
            f.y = hitY + MathUtils.random(0.05f, 0.35f);
            f.z = hitZ + MathUtils.random(-0.15f, 0.15f);
            float ang = (i / 7f) * MathUtils.PI2 + MathUtils.random(-0.2f, 0.2f);
            float spd = MathUtils.random(0.9f, 2.0f);
            f.vx = MathUtils.cos(ang) * spd;
            f.vy = MathUtils.random(0.45f, 1.25f);
            f.vz = MathUtils.sin(ang) * spd;
            f.age = 0f;
            f.life = MathUtils.random(0.55f, 0.82f);
            f.scale = MathUtils.random(0.85f, 1.25f);
            f.spinSpeed = MathUtils.random(-180f, 180f);
            f.rotZ = MathUtils.random(0f, 360f);
            f.paletteIdx = i % 3;
            f.gravity = false;
        }

        // 3 lapis kabut es lembut (Frost Mist) yang mengembang dan memudar halus
        for (int i = 0; i < 3; i++) {
            IceParticle m = addParticle();
            m.kind = ParticleKind.FROST_MIST;
            m.x = hitX + MathUtils.random(-0.25f, 0.25f);
            m.y = 0.32f + i * 0.14f;
            m.z = hitZ + MathUtils.random(-0.25f, 0.25f);
            m.vx = MathUtils.random(-0.25f, 0.25f);
            m.vy = 0.18f;
            m.vz = MathUtils.random(-0.25f, 0.25f);
            m.age = 0f;
            m.life = 0.72f + i * 0.12f;
            m.scale = 1.35f + i * 0.45f;
            m.paletteIdx = 1;
            m.gravity = false;
        }
    }

    public void update(float dt) {
        globalTime += dt;
        Iterator<IceParticle> it = particles.iterator();
        while (it.hasNext()) {
            IceParticle p = it.next();
            p.age += dt;
            if (p.age >= p.life) {
                it.remove();
                continue;
            }
            if (p.kind == ParticleKind.CHARGE_MOTE) {
                float t = p.age / p.life;
                float r = p.orbitRadius * (1f - t);
                float a = p.orbitAngle + t * 5.2f;
                p.x = p.targetX + MathUtils.cos(a) * r;
                p.z = p.targetZ + MathUtils.sin(a) * r;
                p.y = MathUtils.lerp(p.startY, p.targetY, t);
            } else {
                if (p.gravity) {
                    p.vy -= 9.2f * dt;
                } else {
                    p.vx *= (1f - Math.min(0.9f, dt * 1.8f));
                    p.vz *= (1f - Math.min(0.9f, dt * 1.8f));
                }
                p.x += p.vx * dt;
                p.y = Math.max(0.24f, p.y + p.vy * dt);
                p.z += p.vz * dt;
                p.rotX += p.spinSpeed * dt;
                p.rotY += p.spinSpeed * 0.8f * dt;
                p.rotZ += p.spinSpeed * dt;
            }
        }
    }

    /**
     * Merender aura inti charging pada kristal utama MenaraEs ketika sedang mengumpulkan energi es.
     */
    public void renderTowerChargeAura(ModelBatch unlitBatch, float cx, float cy, float cz, float chargeProgress) {
        if (chargeProgress <= 0.02f) return;
        float pulse = 0.55f + 0.65f * chargeProgress + 0.12f * MathUtils.sin(globalTime * 24f);
        ModelInstance core = new ModelInstance(chargeCoreModel);
        core.transform.setToTranslation(cx, cy, cz).scale(pulse, pulse, pulse);
        setAlpha(core, MathUtils.clamp(chargeProgress * 0.72f, 0.05f, 0.78f));
        unlitBatch.render(core);

        ModelInstance ring = new ModelInstance(flashRingModel);
        float ringScale = 1.35f - chargeProgress * 0.75f;
        ring.transform.setToTranslation(cx, cy, cz)
                .rotate(Vector3.Y, globalTime * 220f)
                .rotate(Vector3.X, 25f)
                .scale(ringScale, 1f, ringScale);
        setAlpha(ring, MathUtils.clamp(chargeProgress * 0.68f, 0.05f, 0.75f));
        unlitBatch.render(ring);
    }

    /**
     * Merender proyektil Kristal Es tajam yang berputar sepanjang lintasan + 2 kristal pengorbit.
     */
    public void renderIceProjectile(ModelBatch unlitBatch, float px, float py, float pz,
                                    float targetX, float targetY, float targetZ, int seed) {
        tmpDir.set(targetX - px, targetY - py, targetZ - pz);
        if (tmpDir.len2() < 0.0001f) {
            tmpDir.set(1f, 0f, 0f);
        } else {
            tmpDir.nor();
        }
        tmpAimRot.setFromCross(Vector3.Z, tmpDir);

        float spinDeg = (globalTime * 540f + seed * 77f) % 360f;
        ModelInstance shard = new ModelInstance(projectileShardModel);
        shard.transform.idt()
                .translate(px, py, pz)
                .rotate(tmpAimRot)
                .rotate(Vector3.Z, spinDeg);
        unlitBatch.render(shard);

        // 2 kristal kecil berputar mengelilingi proyektil
        for (int k = 0; k < 2; k++) {
            float orbitAng = globalTime * 9.5f + seed + k * MathUtils.PI;
            float ox = MathUtils.cos(orbitAng) * 0.28f;
            float oy = MathUtils.sin(orbitAng) * 0.28f;
            ModelInstance mini = new ModelInstance(miniOrbitCrystalModel);
            mini.transform.idt()
                    .translate(px, py, pz)
                    .rotate(tmpAimRot)
                    .translate(ox, oy, 0f)
                    .rotate(Vector3.Y, spinDeg * 1.3f);
            unlitBatch.render(mini);
        }
    }

    /**
     * Merender seluruh partikel aktif (Snowflake Flowers, Shards, Sparkles, Charge Motes, Frost Mist)
     * dengan smooth fade-out.
     */
    public void renderParticles(ModelBatch unlitBatch, Quaternion billboardRot) {
        for (IceParticle p : particles) {
            float t = MathUtils.clamp(p.age / p.life, 0f, 1f);
            float fade = 1f - t * t; // smooth quadratic fade-out

            if (p.kind == ParticleKind.FROST_MIST) {
                ModelInstance mist = new ModelInstance(frostMistModel);
                float s = p.scale * (0.55f + 0.85f * t);
                mist.transform.setToTranslation(p.x, p.y, p.z).scale(s, 1f, s);
                setAlpha(mist, fade * 0.34f);
                unlitBatch.render(mist);
            } else if (p.kind == ParticleKind.SNOWFLAKE) {
                ModelInstance sf = new ModelInstance(snowflakeModels[p.paletteIdx]);
                float s = p.scale * (1.05f - 0.35f * t);
                sf.transform.idt()
                        .translate(p.x, p.y, p.z)
                        .rotate(billboardRot)
                        .rotate(Vector3.Z, p.rotZ)
                        .scale(s, s, s);
                setAlpha(sf, fade * 0.92f);
                unlitBatch.render(sf);
            } else if (p.kind == ParticleKind.SHARD) {
                ModelInstance sh = new ModelInstance(shardFragmentModels[p.paletteIdx]);
                float s = p.scale * (1f - 0.30f * t);
                sh.transform.idt()
                        .translate(p.x, p.y, p.z)
                        .rotate(Vector3.X, p.rotX)
                        .rotate(Vector3.Y, p.rotY)
                        .scale(s, s, s);
                setAlpha(sh, fade * 0.95f);
                unlitBatch.render(sh);
            } else {
                // SPARKLE & CHARGE_MOTE
                ModelInstance sp = new ModelInstance(sparkleModels[p.paletteIdx]);
                float twinkle = 0.75f + 0.35f * MathUtils.sin(globalTime * 28f + p.orbitAngle * 5f);
                float s = p.scale * twinkle * (1f - 0.4f * t);
                sp.transform.setToTranslation(p.x, p.y, p.z).scale(s, s, s);
                setAlpha(sp, fade * 0.95f);
                unlitBatch.render(sp);
            }
        }
    }

    private void setAlpha(ModelInstance inst, float alpha) {
        for (Material m : inst.materials) {
            BlendingAttribute ba = m.get(BlendingAttribute.class, BlendingAttribute.Type);
            if (ba != null) {
                ba.opacity = MathUtils.clamp(alpha, 0f, 1f);
            }
        }
    }

    @Override
    public void dispose() {
        for (Model m : models) {
            m.dispose();
        }
    }
}
