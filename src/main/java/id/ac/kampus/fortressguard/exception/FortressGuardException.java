package id.ac.kampus.fortressguard.exception;

/**
 * Induk seluruh exception aturan bisnis pada domain FortressGuard (v4).
 */
public class FortressGuardException extends RuntimeException {
    private final String kodeError;

    public FortressGuardException(String kodeError, String pesan) {
        super(pesan);
        this.kodeError = (kodeError == null || kodeError.trim().isEmpty()) ? "FG-ERR" : kodeError.trim();
    }

    public FortressGuardException(String kodeError, String pesan, Throwable penyebab) {
        super(pesan, penyebab);
        this.kodeError = (kodeError == null || kodeError.trim().isEmpty()) ? "FG-ERR" : kodeError.trim();
    }

    public String getKodeError() {
        return kodeError;
    }
}
