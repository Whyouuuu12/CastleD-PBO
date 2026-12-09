package id.ac.kampus.fortressguard.exception;

/**
 * Dilempar ketika koin/sumber daya pemain tidak mencukupi untuk membangun atau meng-upgrade unit.
 */
public class SumberDayaTidakCukupException extends FortressGuardException {
    private final int koinTersedia;
    private final int koinDibutuhkan;

    public SumberDayaTidakCukupException(String aksi, int koinTersedia, int koinDibutuhkan) {
        super("FG-KOIN-KURANG",
                String.format("Koin tidak cukup untuk %s: tersedia %d, dibutuhkan %d (kurang %d).",
                        aksi, koinTersedia, koinDibutuhkan, Math.max(0, koinDibutuhkan - koinTersedia)));
        this.koinTersedia = koinTersedia;
        this.koinDibutuhkan = koinDibutuhkan;
    }

    public int getKoinTersedia() {
        return koinTersedia;
    }

    public int getKoinDibutuhkan() {
        return koinDibutuhkan;
    }

    public int getSelisihKurang() {
        return Math.max(0, koinDibutuhkan - koinTersedia);
    }
}
