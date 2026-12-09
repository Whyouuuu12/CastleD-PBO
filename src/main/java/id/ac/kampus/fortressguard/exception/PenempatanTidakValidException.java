package id.ac.kampus.fortressguard.exception;

/**
 * Dilempar ketika penempatan menara atau unit melee melanggar aturan petak
 * (koordinat di luar batas peta, petak sudah terisi, menara di jalur musuh, atau melee di rumput).
 */
public class PenempatanTidakValidException extends FortressGuardException {
    private final int koordinatX;
    private final int koordinatY;

    public PenempatanTidakValidException(int koordinatX, int koordinatY, String alasan) {
        super("FG-PETAK-INVALID",
                String.format("Penempatan pada petak (%d, %d) ditolak: %s", koordinatX, koordinatY, alasan));
        this.koordinatX = koordinatX;
        this.koordinatY = koordinatY;
    }

    public int getKoordinatX() {
        return koordinatX;
    }

    public int getKoordinatY() {
        return koordinatY;
    }
}
