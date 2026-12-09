package id.ac.kampus.fortressguard.repository;

import id.ac.kampus.fortressguard.exception.FortressGuardException;
import id.ac.kampus.fortressguard.model.KonfigurasiLevel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementasi RepositoriLevel (Repository<KonfigurasiLevel, String>) berbasis berkas JSON lokal
 * dengan 2 tingkat kesulitan: NORMAL dan HARD.
 */
public class RepositoriLevelJson implements RepositoriLevel {
    private static final Logger LOGGER = Logger.getLogger(RepositoriLevelJson.class.getName());
    private static final Pattern POLA_LEVEL = Pattern.compile(
            "\\{\"kodeLevel\":\"([^\"]+)\",\"koinAwal\":(\\d+),\"nyawaMarkasAwal\":(\\d+),"
                    + "\"jumlahGelombang\":(\\d+),\"musuhPerGelombang\":(\\d+),\"jedaSpawnDetik\":([0-9]+(?:\\.[0-9]+)?)"
                    + "(?:,\"pengaliKekuatanMusuh\":([0-9]+(?:\\.[0-9]+)?))?"
                    + "(?:,\"bonusSeranganAwal\":(\\d+))?\\}");

    private final String namaBerkasLevel;
    private final Map<String, KonfigurasiLevel> cacheLevel;

    public RepositoriLevelJson(String namaBerkasLevel) {
        this.namaBerkasLevel = namaBerkasLevel;
        this.cacheLevel = new LinkedHashMap<>();
        inisialisasiDefault();
        muatDariBerkas();
    }

    public String getNamaBerkasLevel() {
        return namaBerkasLevel;
    }

    private void inisialisasiDefault() {
        cacheLevel.put("NORMAL", new KonfigurasiLevel("NORMAL", 350, 20, 3, 5, 1.40, 1.0, 0));
        cacheLevel.put("HARD", new KonfigurasiLevel("HARD", 450, 20, 4, 6, 1.20, 2.5, 8));
    }

    private void muatDariBerkas() {
        Path path = Paths.get(namaBerkasLevel);
        if (!Files.exists(path)) {
            tulisKeBerkas();
            return;
        }
        try {
            String isi = Files.readString(path, StandardCharsets.UTF_8);
            Matcher m = POLA_LEVEL.matcher(isi);
            Map<String, KonfigurasiLevel> termuat = new LinkedHashMap<>();
            while (m.find()) {
                String kode = m.group(1);
                int koin = Integer.parseInt(m.group(2));
                int nyawa = Integer.parseInt(m.group(3));
                int gelombang = Integer.parseInt(m.group(4));
                int musuhPerGel = Integer.parseInt(m.group(5));
                double jeda = Double.parseDouble(m.group(6));
                double pengali = (m.group(7) != null)
                        ? Double.parseDouble(m.group(7))
                        : ("HARD".equalsIgnoreCase(kode) ? 2.5 : 1.0);
                int bonusAtt = (m.group(8) != null)
                        ? Integer.parseInt(m.group(8))
                        : ("HARD".equalsIgnoreCase(kode) ? 8 : 0);
                termuat.put(kode, new KonfigurasiLevel(
                        kode, koin, nyawa, gelombang, musuhPerGel, jeda, pengali, bonusAtt));
            }
            if (!termuat.isEmpty()) {
                cacheLevel.putAll(termuat);
            }
        } catch (IOException | FortressGuardException | IllegalArgumentException ex) {
            LOGGER.log(Level.WARNING, "Gagal memuat konfigurasi level dari " + namaBerkasLevel + "; menggunakan default.", ex);
        }
    }

    private void tulisKeBerkas() {
        Path path = Paths.get(namaBerkasLevel);
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StringBuilder sb = new StringBuilder();
            sb.append("[\n");
            List<KonfigurasiLevel> daftar = new ArrayList<>(cacheLevel.values());
            for (int i = 0; i < daftar.size(); i++) {
                KonfigurasiLevel k = daftar.get(i);
                sb.append(String.format(Locale.US,
                        "  {\"kodeLevel\":\"%s\",\"koinAwal\":%d,\"nyawaMarkasAwal\":%d,"
                                + "\"jumlahGelombang\":%d,\"musuhPerGelombang\":%d,\"jedaSpawnDetik\":%.2f,"
                                + "\"pengaliKekuatanMusuh\":%.2f,\"bonusSeranganAwal\":%d}",
                        k.getKodeLevel(), k.getKoinAwal(), k.getNyawaMarkasAwal(),
                        k.getJumlahGelombang(), k.getMusuhPerGelombang(), k.getJedaSpawnDetik(),
                        k.getPengaliKekuatanMusuh(), k.getBonusSeranganAwal()));
                if (i < daftar.size() - 1) {
                    sb.append(",");
                }
                sb.append("\n");
            }
            sb.append("]\n");
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING, "Gagal menulis konfigurasi level ke berkas " + namaBerkasLevel, ex);
        }
    }

    @Override
    public void simpan(KonfigurasiLevel konfigurasi) {
        if (konfigurasi != null) {
            cacheLevel.put(konfigurasi.getKodeLevel(), konfigurasi);
            tulisKeBerkas();
        }
    }

    @Override
    public Optional<KonfigurasiLevel> cariBerdasarkanId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(cacheLevel.get(id));
    }

    @Override
    public List<KonfigurasiLevel> ambilSemua() {
        return Collections.unmodifiableList(new ArrayList<>(cacheLevel.values()));
    }

    @Override
    public boolean hapusBerdasarkanId(String id) {
        if (id == null || cacheLevel.remove(id) == null) {
            return false;
        }
        tulisKeBerkas();
        return true;
    }

    @Override
    public KonfigurasiLevel bacaKonfigurasi(String kodeLevel) {
        return cariBerdasarkanId(kodeLevel)
                .orElseGet(() -> "HARD".equalsIgnoreCase(kodeLevel)
                        ? new KonfigurasiLevel("HARD", 450, 20, 4, 6, 1.20, 2.5, 8)
                        : new KonfigurasiLevel(kodeLevel, 350, 20, 3, 5, 1.40, 1.0, 0));
    }
}
