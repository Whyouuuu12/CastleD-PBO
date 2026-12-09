package id.ac.kampus.fortressguard.repository;

import id.ac.kampus.fortressguard.model.KonfigurasiLevel;

import java.util.List;

/**
 * Kontrak abstraksi persistensi konfigurasi level & gelombang kustom lokal yang memperluas Repository generik.
 */
public interface RepositoriLevel extends Repository<KonfigurasiLevel, String> {
    default void simpanKonfigurasi(KonfigurasiLevel konfigurasi) {
        simpan(konfigurasi);
    }

    KonfigurasiLevel bacaKonfigurasi(String kodeLevel);

    default List<KonfigurasiLevel> ambilSemuaKonfigurasi() {
        return ambilSemua();
    }
}
