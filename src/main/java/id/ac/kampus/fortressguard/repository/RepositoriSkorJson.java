package id.ac.kampus.fortressguard.repository;

import id.ac.kampus.fortressguard.exception.FortressGuardException;
import id.ac.kampus.fortressguard.model.RekorSkor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementasi RepositoriSkor (Repository<RekorSkor, String>) berbasis berkas JSON lokal (dan ekspor CSV).
 * Menyimpan hingga 10 skor tertinggi secara luring tanpa blok catch kosong.
 */
public class RepositoriSkorJson implements RepositoriSkor {
    private static final Logger LOGGER = Logger.getLogger(RepositoriSkorJson.class.getName());
    private static final int MAKS_REKAMAN = 10;
    private static final Pattern POLA_ENTRI = Pattern.compile(
            "\\{(?:\"id\":\"([^\"]+)\",)?\"profil\":\"([^\"]+)\",\"skor\":(\\d+)(?:,\"waktu\":\"([^\"]+)\")?\\}");

    private final String namaBerkasJson;
    private final Map<String, RekorSkor> cacheRekor;
    private int penghitungId = 1;

    public RepositoriSkorJson(String namaBerkasJson) {
        this.namaBerkasJson = namaBerkasJson;
        this.cacheRekor = new LinkedHashMap<>();
        muatDariBerkas();
    }

    public String getNamaBerkasJson() {
        return namaBerkasJson;
    }

    private void muatDariBerkas() {
        cacheRekor.clear();
        Path path = Paths.get(namaBerkasJson);
        if (!Files.exists(path)) {
            return;
        }
        try {
            String isi = Files.readString(path, StandardCharsets.UTF_8);
            Matcher m = POLA_ENTRI.matcher(isi);
            while (m.find()) {
                String id = (m.group(1) != null && !m.group(1).isEmpty())
                        ? m.group(1) : "SKOR-" + (penghitungId++);
                String profil = m.group(2);
                int skor = Integer.parseInt(m.group(3));
                String waktu = (m.group(4) != null) ? m.group(4) : "-";
                cacheRekor.put(id, new RekorSkor(id, profil, skor, waktu));
            }
            urutkanDanPangkas();
        } catch (IOException | NumberFormatException | FortressGuardException ex) {
            LOGGER.log(Level.WARNING, "Gagal memuat berkas skor JSON dari " + namaBerkasJson, ex);
        }
    }

    private void tulisKeBerkas() {
        Path path = Paths.get(namaBerkasJson);
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<RekorSkor> daftar = ambilSemua();
            StringBuilder sb = new StringBuilder();
            sb.append("[\n");
            for (int i = 0; i < daftar.size(); i++) {
                RekorSkor e = daftar.get(i);
                sb.append("  {\"id\":\"")
                        .append(bersihkanJson(e.getIdRekor()))
                        .append("\",\"profil\":\"")
                        .append(bersihkanJson(e.getNamaProfil()))
                        .append("\",\"skor\":")
                        .append(e.getSkor())
                        .append(",\"waktu\":\"")
                        .append(bersihkanJson(e.getWaktu()))
                        .append("\"}");
                if (i < daftar.size() - 1) {
                    sb.append(",");
                }
                sb.append("\n");
            }
            sb.append("]\n");
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING, "Gagal menulis rekaman skor JSON ke " + namaBerkasJson, ex);
        }
    }

    private void urutkanDanPangkas() {
        List<RekorSkor> terurut = new ArrayList<>(cacheRekor.values());
        Collections.sort(terurut);
        cacheRekor.clear();
        int batas = Math.min(MAKS_REKAMAN, terurut.size());
        for (int i = 0; i < batas; i++) {
            RekorSkor r = terurut.get(i);
            cacheRekor.put(r.getIdRekor(), r);
        }
    }

    private String bersihkanJson(String teks) {
        return teks.replace("\\", "").replace("\"", "'").replace("\n", " ").trim();
    }

    @Override
    public void simpan(RekorSkor entitas) {
        if (entitas != null) {
            cacheRekor.put(entitas.getIdRekor(), entitas);
            urutkanDanPangkas();
            tulisKeBerkas();
        }
    }

    @Override
    public Optional<RekorSkor> cariBerdasarkanId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(cacheRekor.get(id));
    }

    @Override
    public List<RekorSkor> ambilSemua() {
        List<RekorSkor> terurut = new ArrayList<>(cacheRekor.values());
        Collections.sort(terurut);
        return Collections.unmodifiableList(terurut);
    }

    @Override
    public boolean hapusBerdasarkanId(String id) {
        if (id == null || cacheRekor.remove(id) == null) {
            return false;
        }
        tulisKeBerkas();
        return true;
    }

    @Override
    public void simpanSkorTertinggi(String namaProfil, int skor) {
        String bersih = (namaProfil == null || namaProfil.trim().isEmpty()) ? "Pemain" : bersihkanJson(namaProfil);
        String waktu = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String id = "SKOR-" + System.nanoTime() + "-" + (penghitungId++);
        simpan(new RekorSkor(id, bersih, Math.max(0, skor), waktu));
    }

    @Override
    public List<String> ambilDaftarSkor() {
        List<String> hasil = new ArrayList<>();
        for (RekorSkor e : ambilSemua()) {
            hasil.add(e.formatBarisRingkas());
        }
        return Collections.unmodifiableList(hasil);
    }

    @Override
    public void resetDaftarSkor() {
        cacheRekor.clear();
        tulisKeBerkas();
    }

    @Override
    public boolean eksporCsv(String pathCsv) {
        if (pathCsv == null || pathCsv.trim().isEmpty()) {
            return false;
        }
        Path path = Paths.get(pathCsv);
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<RekorSkor> daftar = ambilSemua();
            StringBuilder sb = new StringBuilder();
            sb.append("Peringkat,Profil,Skor,Waktu\n");
            for (int i = 0; i < daftar.size(); i++) {
                RekorSkor e = daftar.get(i);
                sb.append(i + 1).append(",")
                        .append(e.getNamaProfil().replace(",", " ")).append(",")
                        .append(e.getSkor()).append(",")
                        .append(e.getWaktu()).append("\n");
            }
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
            return true;
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING, "Gagal mengekspor skor ke CSV: " + pathCsv, ex);
            return false;
        }
    }
}
