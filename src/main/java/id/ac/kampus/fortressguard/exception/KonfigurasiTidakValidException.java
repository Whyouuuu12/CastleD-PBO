package id.ac.kampus.fortressguard.exception;

/**
 * Dilempar ketika parameter konfigurasi level kustom atau profil pemain melanggar batas aturan bisnis.
 */
public class KonfigurasiTidakValidException extends FortressGuardException {
    private final String namaParameter;

    public KonfigurasiTidakValidException(String namaParameter, String pesan) {
        super("FG-KONFIG-INVALID", pesan);
        this.namaParameter = (namaParameter == null || namaParameter.trim().isEmpty())
                ? "konfigurasi" : namaParameter.trim();
    }

    public String getNamaParameter() {
        return namaParameter;
    }
}
