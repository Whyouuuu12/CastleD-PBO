package id.ac.kampus.fortressguard.repository;

import java.util.List;
import java.util.Optional;

/**
 * Kontrak repositori generik untuk menyatukan abstraksi persistensi entitas domain (v4).
 *
 * @param <T>  tipe entitas domain yang dikelola
 * @param <ID> tipe kunci identitas unik entitas
 */
public interface Repository<T, ID> {
    void simpan(T entitas);

    Optional<T> cariBerdasarkanId(ID id);

    List<T> ambilSemua();

    boolean hapusBerdasarkanId(ID id);
}
