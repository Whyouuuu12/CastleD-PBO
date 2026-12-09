package id.ac.kampus.fortressguard.repository;

import id.ac.kampus.fortressguard.model.RekorSkor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementasi RepositoriSkor (Repository<RekorSkor, String>) di memori untuk pengujian terisolasi.
 */
public class RepositoriSkorMemori implements RepositoriSkor {
    private final Map<String, RekorSkor> petaRekor = new LinkedHashMap<>();
    private int urutanId = 1;

    @Override
    public void simpan(RekorSkor entitas) {
        if (entitas != null) {
            petaRekor.put(entitas.getIdRekor(), entitas);
        }
    }

    @Override
    public Optional<RekorSkor> cariBerdasarkanId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(petaRekor.get(id));
    }

    @Override
    public List<RekorSkor> ambilSemua() {
        List<RekorSkor> terurut = new ArrayList<>(petaRekor.values());
        Collections.sort(terurut);
        return Collections.unmodifiableList(terurut);
    }

    @Override
    public boolean hapusBerdasarkanId(String id) {
        if (id == null) {
            return false;
        }
        return petaRekor.remove(id) != null;
    }

    @Override
    public void simpanSkorTertinggi(String namaProfil, int skor) {
        String profil = (namaProfil == null || namaProfil.trim().isEmpty()) ? "Pemain" : namaProfil.trim();
        String id = "SKOR-" + (urutanId++);
        String waktu = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        simpan(new RekorSkor(id, profil, Math.max(0, skor), waktu));
    }

    @Override
    public List<String> ambilDaftarSkor() {
        List<String> daftar = new ArrayList<>();
        for (RekorSkor r : ambilSemua()) {
            daftar.add(r.formatBarisRingkas());
        }
        return Collections.unmodifiableList(daftar);
    }

    @Override
    public void resetDaftarSkor() {
        petaRekor.clear();
    }

    @Override
    public boolean eksporCsv(String pathCsv) {
        return pathCsv != null && !pathCsv.trim().isEmpty();
    }
}
