package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.exception.PenempatanTidakValidException;

import java.util.Objects;

/**
 * Merepresentasikan satu petak grid 2D pada PetaPermainan (bagian Komposisi).
 * Mengimplementasikan equals() dan hashCode() berbasis koordinat imutabel (koordinatX, koordinatY)
 * agar aman disimpan dalam Set<Petak> maupun dijadikan kunci Map<Petak, ...>.
 */
public class Petak {
    private final int koordinatX;
    private final int koordinatY;
    private final boolean jalurMusuh;
    private boolean terisiUnit;

    public Petak(int koordinatX, int koordinatY, boolean jalurMusuh) {
        this.koordinatX = koordinatX;
        this.koordinatY = koordinatY;
        this.jalurMusuh = jalurMusuh;
        this.terisiUnit = false;
    }

    public int getKoordinatX() {
        return koordinatX;
    }

    public int getKoordinatY() {
        return koordinatY;
    }

    public boolean isJalurMusuh() {
        return jalurMusuh;
    }

    public boolean isTerisiUnit() {
        return terisiUnit;
    }

    public boolean dapatDibangunMenara() {
        return !jalurMusuh && !terisiUnit;
    }

    public boolean dapatDitempatkanMelee() {
        return jalurMusuh && !terisiUnit;
    }

    public void tandaiTerisi() {
        if (this.terisiUnit) {
            throw new PenempatanTidakValidException(koordinatX, koordinatY, "Petak sudah terisi unit lain.");
        }
        this.terisiUnit = true;
    }

    public void kosongkanPetak() {
        this.terisiUnit = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Petak)) return false;
        Petak petak = (Petak) o;
        return koordinatX == petak.koordinatX && koordinatY == petak.koordinatY;
    }

    @Override
    public int hashCode() {
        return Objects.hash(koordinatX, koordinatY);
    }

    @Override
    public String toString() {
        return "Petak(" + koordinatX + "," + koordinatY + ",jalur=" + jalurMusuh + ",terisi=" + terisiUnit + ")";
    }
}
