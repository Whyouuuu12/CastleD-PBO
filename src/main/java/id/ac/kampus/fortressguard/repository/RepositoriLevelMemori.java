package id.ac.kampus.fortressguard.repository;

import id.ac.kampus.fortressguard.model.KonfigurasiLevel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementasi RepositoriLevel (Repository<KonfigurasiLevel, String>) di memori
 * dengan 2 tingkat kesulitan standar: NORMAL (1.0x musuh) dan HARD (2.5x HP & Damage musuh).
 */
public class RepositoriLevelMemori implements RepositoriLevel {
    private final Map<String, KonfigurasiLevel> dataTersimpan = new LinkedHashMap<>();

    public RepositoriLevelMemori() {
        simpan(new KonfigurasiLevel("NORMAL", 350, 20, 3, 5, 1.40, 1.0, 0));
        simpan(new KonfigurasiLevel("HARD", 450, 20, 4, 6, 1.20, 2.5, 8));
    }

    @Override
    public void simpan(KonfigurasiLevel entitas) {
        if (entitas != null) {
            dataTersimpan.put(entitas.getKodeLevel(), entitas);
        }
    }

    @Override
    public Optional<KonfigurasiLevel> cariBerdasarkanId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(dataTersimpan.get(id));
    }

    @Override
    public List<KonfigurasiLevel> ambilSemua() {
        return Collections.unmodifiableList(new ArrayList<>(dataTersimpan.values()));
    }

    @Override
    public boolean hapusBerdasarkanId(String id) {
        if (id == null) {
            return false;
        }
        return dataTersimpan.remove(id) != null;
    }

    @Override
    public KonfigurasiLevel bacaKonfigurasi(String kodeLevel) {
        return cariBerdasarkanId(kodeLevel)
                .orElseGet(() -> "HARD".equalsIgnoreCase(kodeLevel)
                        ? new KonfigurasiLevel("HARD", 450, 20, 4, 6, 1.20, 2.5, 8)
                        : new KonfigurasiLevel(kodeLevel, 350, 20, 3, 5, 1.40, 1.0, 0));
    }
}
