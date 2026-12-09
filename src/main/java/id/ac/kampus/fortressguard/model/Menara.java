package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.exception.BatasLevelMaksimumException;
import id.ac.kampus.fortressguard.strategy.StrategiSerangan;

import java.util.List;
import java.util.Objects;

/**
 * Kelas abstrak Menara pertahanan yang mendelegasikan efek serangan ke StrategiSerangan (OCP).
 * Seluruh atribut 100% private.
 */
public abstract class Menara {
    public static final int LEVEL_MAKS = 5;

    private final String nama;
    private final int posisiX;
    private final int posisiY;
    private final int biaya;
    private int totalInvestasi;
    private int dayaRusak;
    private double jangkauan;
    private int level;
    private final double jedaTembakDetik;
    private final double kecepatanProyektil;
    private double sisaCooldown;
    private boolean bonusAwalDiterapkan;
    private final StrategiSerangan strategiSerangan;

    public Menara(String nama, int posisiX, int posisiY, int biaya, int dayaRusak,
                  double jangkauan, double jedaTembakDetik, StrategiSerangan strategiSerangan) {
        this(nama, posisiX, posisiY, biaya, dayaRusak, jangkauan, jedaTembakDetik, 9.5, strategiSerangan);
    }

    public Menara(String nama, int posisiX, int posisiY, int biaya, int dayaRusak,
                  double jangkauan, double jedaTembakDetik, double kecepatanProyektil,
                  StrategiSerangan strategiSerangan) {
        if (strategiSerangan == null) {
            throw new IllegalArgumentException("Strategi serangan wajib diisi");
        }
        this.nama = nama;
        this.posisiX = posisiX;
        this.posisiY = posisiY;
        this.biaya = Math.max(10, biaya);
        this.totalInvestasi = this.biaya;
        this.dayaRusak = Math.max(1, dayaRusak);
        this.jangkauan = Math.max(1.0, jangkauan);
        this.level = 1;
        this.jedaTembakDetik = Math.max(0.2, jedaTembakDetik);
        this.kecepatanProyektil = Math.max(1.0, kecepatanProyektil);
        this.sisaCooldown = 0.0;
        this.strategiSerangan = strategiSerangan;
    }

    public void serang(DapatDiserang targetUtama, List<Musuh> semuaMusuh) {
        this.strategiSerangan.lancarkanSerangan(targetUtama, semuaMusuh, this.dayaRusak);
    }

    public void tingkatkanLevel() {
        if (sudahLevelMaks()) {
            throw new BatasLevelMaksimumException(nama, LEVEL_MAKS);
        }
        int biayaUpgrade = getBiayaUpgrade();
        this.totalInvestasi += biayaUpgrade;
        this.level++;
        this.dayaRusak += 12;
        this.jangkauan += 0.5;
    }

    public boolean sudahLevelMaks() {
        return this.level >= LEVEL_MAKS;
    }

    public void tambahBonusSeranganAwal(int bonusAtt) {
        if (!bonusAwalDiterapkan && bonusAtt > 0) {
            this.dayaRusak += bonusAtt;
            this.bonusAwalDiterapkan = true;
        }
    }

    public void kurangiCooldown(double deltaDetik) {
        if (sisaCooldown > 0) {
            sisaCooldown = Math.max(0.0, sisaCooldown - deltaDetik);
        }
    }

    public boolean siapMenembak() {
        return sisaCooldown <= 0.0;
    }

    public void resetCooldown() {
        this.sisaCooldown = this.jedaTembakDetik;
    }

    public int getBiayaUpgrade() {
        return 35 + (level * 25);
    }

    public int hitungHargaJual() {
        return (int) Math.round(totalInvestasi * 0.65);
    }

    public String getNama() {
        return nama;
    }

    public int getPosisiX() {
        return posisiX;
    }

    public int getPosisiY() {
        return posisiY;
    }

    public int getBiaya() {
        return biaya;
    }

    public int getDayaRusak() {
        return dayaRusak;
    }

    public double getJangkauan() {
        return jangkauan;
    }

    public int getLevel() {
        return level;
    }

    public double getJedaTembakDetik() {
        return jedaTembakDetik;
    }

    public double getKecepatanProyektil() {
        return kecepatanProyektil;
    }

    public double getSisaCooldown() {
        return sisaCooldown;
    }

    public StrategiSerangan getStrategiSerangan() {
        return strategiSerangan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Menara menara = (Menara) o;
        return posisiX == menara.posisiX && posisiY == menara.posisiY;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), posisiX, posisiY);
    }
}
