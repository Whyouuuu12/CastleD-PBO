package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.exception.PenempatanTidakValidException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Peta grid 2D yang memiliki hubungan Komposisi kuat terhadap daftar Petak.
 */
public class PetaPermainan {
    private final int lebar;
    private final int tinggi;
    private final List<Petak> daftarPetak;

    public PetaPermainan(int lebar, int tinggi) {
        this.lebar = Math.max(3, lebar);
        this.tinggi = Math.max(3, tinggi);
        this.daftarPetak = new ArrayList<>();
        for (int y = 0; y < this.tinggi; y++) {
            for (int x = 0; x < this.lebar; x++) {
                this.daftarPetak.add(new Petak(x, y, (y == this.tinggi / 2)));
            }
        }
    }

    public int getLebar() {
        return lebar;
    }

    public int getTinggi() {
        return tinggi;
    }

    public int getBarisJalur() {
        return tinggi / 2;
    }

    public List<Petak> getDaftarPetak() {
        return Collections.unmodifiableList(daftarPetak);
    }

    /**
     * Mengembalikan himpunan unik seluruh Petak yang saat ini sedang ditempati unit.
     */
    public Set<Petak> ambilPetakTerisi() {
        Set<Petak> terisi = new LinkedHashSet<>();
        for (Petak p : daftarPetak) {
            if (p.isTerisiUnit()) {
                terisi.add(p);
            }
        }
        return Collections.unmodifiableSet(terisi);
    }

    public Petak cariPetak(int x, int y) {
        if (x < 0 || x >= lebar || y < 0 || y >= tinggi) {
            throw new PenempatanTidakValidException(x, y, "Koordinat petak berada di luar batas peta.");
        }
        for (Petak p : daftarPetak) {
            if (p.getKoordinatX() == x && p.getKoordinatY() == y) {
                return p;
            }
        }
        throw new PenempatanTidakValidException(x, y, "Petak tidak ditemukan pada peta.");
    }
}
