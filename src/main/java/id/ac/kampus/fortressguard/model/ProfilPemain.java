package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.exception.KonfigurasiTidakValidException;

import java.util.Objects;

/**
 * Menyimpan identitas profil pemain lokal, rekor skor tertinggi, dan progres level.
 * Mengimplementasikan equals() dan hashCode() berbasis namaProfil imutabel.
 */
public class ProfilPemain {
    private final String namaProfil;
    private int skorTertinggiLokal;
    private int levelTerbuka;

    public ProfilPemain(String namaProfil) {
        if (namaProfil == null || namaProfil.trim().isEmpty()) {
            throw new KonfigurasiTidakValidException("namaProfil", "Nama profil tidak boleh kosong.");
        }
        this.namaProfil = namaProfil.trim();
        this.skorTertinggiLokal = 0;
        this.levelTerbuka = 1;
    }

    public String getNamaProfil() {
        return namaProfil;
    }

    public int getSkorTertinggiLokal() {
        return skorTertinggiLokal;
    }

    public int getLevelTerbuka() {
        return levelTerbuka;
    }

    public void catatRekorSkorBaru(int skorBaru) {
        if (skorBaru > this.skorTertinggiLokal) {
            this.skorTertinggiLokal = skorBaru;
        }
    }

    public void bukaLevelBerikutnya() {
        this.levelTerbuka++;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProfilPemain)) return false;
        ProfilPemain that = (ProfilPemain) o;
        return Objects.equals(namaProfil, that.namaProfil);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namaProfil);
    }
}
