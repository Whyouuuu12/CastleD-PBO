package id.ac.kampus.fortressguard.ui3d;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import id.ac.kampus.fortressguard.repository.RepositoriLevel;
import id.ac.kampus.fortressguard.repository.RepositoriLevelJson;
import id.ac.kampus.fortressguard.repository.RepositoriSkor;
import id.ac.kampus.fortressguard.repository.RepositoriSkorJson;
import id.ac.kampus.fortressguard.service.LayananLevelKustom;
import id.ac.kampus.fortressguard.service.LayananPermainan;

/**
 * Perakit Aplikasi (Composition Root) untuk FortressGuard Java 3D (LibGDX + gdx-gltf).
 * Menyuntikkan repositori JSON & layanan PBO yang sama dengan versi 2D.
 */
public class App3D {
    public static void main(String[] args) {
        RepositoriSkor repoSkor = new RepositoriSkorJson("../data/local_high_scores.json");
        RepositoriLevel repoLevel = new RepositoriLevelJson("../data/waves_config.json");
        LayananPermainan layananPermainan = new LayananPermainan(repoSkor);
        LayananLevelKustom layananLevel = new LayananLevelKustom(repoLevel);

        String screenshotPath = (args != null && args.length >= 2 && "--screenshot-test".equals(args[0]))
                ? args[1]
                : null;
        boolean testModal = args != null && args.length >= 3 && "--test-modal".equals(args[2]);

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("FortressGuard Java 3D (LibGDX + SOLID)");
        config.setWindowedMode(1280, 720);
        config.setForegroundFPS(60);
        config.setBackBufferConfig(8, 8, 8, 8, 24, 0, 4);

        new Lwjgl3Application(new Fortress3DScreen(layananPermainan, layananLevel, screenshotPath, testModal), config);
    }
}
