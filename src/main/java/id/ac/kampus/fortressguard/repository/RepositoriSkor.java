package id.ac.kampus.fortressguard.repository;

import id.ac.kampus.fortressguard.model.RekorSkor;

import java.util.List;

/**
 * Kontrak abstraksi persistensi papan skor lokal yang memperluas Repository<RekorSkor, String>.
 */
public interface RepositoriSkor extends Repository<RekorSkor, String> {
    void simpanSkorTertinggi(String namaProfil, int skor);

    List<String> ambilDaftarSkor();

    void resetDaftarSkor();

    boolean eksporCsv(String pathCsv);
}
