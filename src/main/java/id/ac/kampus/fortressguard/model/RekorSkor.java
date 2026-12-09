package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.exception.KonfigurasiTidakValidException;

import java.util.Objects;

/**
 * Entitas rekaman skor tertinggi lokal yang dikelola oleh Repository<RekorSkor, String>.
 * Mengimplementasikan equals() dan hashCode() berbasis idRekor imutabel untuk penyimpanan Set/Map.
 */
public class RekorSkor implements Comparable<RekorSkor> {
    private final String idRekor;
    private final String namaProfil;
    private final int skor;
    private final String waktu;

    public RekorSkor(String idRekor, String namaProfil, int skor, String waktu) {
        if (idRekor == null || idRekor.trim().isEmpty()) {
            throw new KonfigurasiTidakValidException("idRekor", "ID rekor skor tidak boleh kosong.");
        }
        if (namaProfil == null || namaProfil.trim().isEmpty()) {
            throw new KonfigurasiTidakValidException("namaProfil", "Nama profil pada rekor skor tidak boleh kosong.");
        }
        if (skor < 0) {
            throw new KonfigurasiTidakValidException("skor", "Nilai skor tidak boleh negatif.");
        }
        this.idRekor = idRekor.trim();
        this.namaProfil = namaProfil.trim();
        this.skor = skor;
        this.waktu = (waktu == null || waktu.trim().isEmpty()) ? "-" : waktu.trim();
    }

    public String getIdRekor() {
        return idRekor;
    }

    public String getNamaProfil() {
        return namaProfil;
    }

    public int getSkor() {
        return skor;
    }

    public String getWaktu() {
        return waktu;
    }

    public String formatBarisRingkas() {
        return namaProfil + "|" + skor + "|" + waktu;
    }

    @Override
    public int compareTo(RekorSkor other) {
        int cmp = Integer.compare(other.skor, this.skor);
        return (cmp != 0) ? cmp : this.idRekor.compareTo(other.idRekor);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RekorSkor)) return false;
        RekorSkor that = (RekorSkor) o;
        return Objects.equals(idRekor, that.idRekor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idRekor);
    }

    @Override
    public String toString() {
        return "RekorSkor{" + idRekor + ", " + namaProfil + "=" + skor + "}";
    }
}
