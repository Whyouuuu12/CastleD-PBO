package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.strategy.SeranganEsLambat;

/**
 * Menara Kristal Es (Crystal Frost Tower): menembakkan pecahan kristal es berputar
 * yang melukai sekaligus memperlambat gerak musuh.
 */
public class MenaraEs extends Menara {
    public static final int DEFAULT_BIAYA = 70;
    public static final int DEFAULT_DAYA_RUSAK = 15;
    public static final double DEFAULT_JANGKAUAN = 3.0;
    public static final double DEFAULT_JEDA_TEMBAK = 1.15;
    public static final double DEFAULT_KECEPATAN_PROYEKTIL = 6.2;
    public static final double DURASI_CHARGE_DETIK = 0.34;

    public MenaraEs(int x, int y) {
        this(x, y, DEFAULT_DAYA_RUSAK, DEFAULT_JANGKAUAN, DEFAULT_JEDA_TEMBAK, DEFAULT_KECEPATAN_PROYEKTIL);
    }

    public MenaraEs(int x, int y, int dayaRusak, double jangkauan,
                    double jedaTembakDetik, double kecepatanProyektil) {
        super("Menara Es", x, y, DEFAULT_BIAYA, dayaRusak, jangkauan,
                jedaTembakDetik, kecepatanProyektil, new SeranganEsLambat(0.5, 3));
    }

    public double getDurasiChargeDetik() {
        return DURASI_CHARGE_DETIK;
    }
}
