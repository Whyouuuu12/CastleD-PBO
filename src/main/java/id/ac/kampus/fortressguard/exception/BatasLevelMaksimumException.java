package id.ac.kampus.fortressguard.exception;

/**
 * Dilempar ketika menara atau unit tentara (melee) sudah mencapai batas level maksimum (Lv.5).
 */
public class BatasLevelMaksimumException extends FortressGuardException {
    private final String namaUnit;
    private final int levelMaksimum;

    public BatasLevelMaksimumException(String namaUnit, int levelMaksimum) {
        super("FG-LEVEL-MAKS",
                String.format("%s sudah mencapai level maksimum (Lv.%d).", namaUnit, levelMaksimum));
        this.namaUnit = namaUnit;
        this.levelMaksimum = levelMaksimum;
    }

    public String getNamaUnit() {
        return namaUnit;
    }

    public int getLevelMaksimum() {
        return levelMaksimum;
    }
}
