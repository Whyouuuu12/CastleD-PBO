package id.ac.kampus.fortressguard.model;

import id.ac.kampus.fortressguard.exception.KonfigurasiTidakValidException;

import java.util.Objects;

/**
 * Menyimpan parameter konfigurasi level (NORMAL / HARD), pengali kekuatan musuh (HP & Damage),
 * koin awal, serta bonus serangan awal (ATT) untuk menara dan tentara pemain.
 */
public class KonfigurasiLevel {
    private final String kodeLevel;
    private int koinAwal;
    private int nyawaMarkasAwal;
    private int jumlahGelombang;
    private int musuhPerGelombang;
    private double jedaSpawnDetik;
    private double pengaliKekuatanMusuh;
    private int bonusSeranganAwal;

    public KonfigurasiLevel(String kodeLevel, int koinAwal, int nyawaMarkasAwal, int jumlahGelombang) {
        this(kodeLevel, koinAwal, nyawaMarkasAwal, jumlahGelombang, 5, 1.4);
    }

    public KonfigurasiLevel(String kodeLevel, int koinAwal, int nyawaMarkasAwal,
                            int jumlahGelombang, int musuhPerGelombang, double jedaSpawnDetik) {
        this(kodeLevel, koinAwal, nyawaMarkasAwal, jumlahGelombang, musuhPerGelombang, jedaSpawnDetik,
                "HARD".equalsIgnoreCase(kodeLevel != null ? kodeLevel.trim() : "") ? 2.5 : 1.0,
                "HARD".equalsIgnoreCase(kodeLevel != null ? kodeLevel.trim() : "") ? 8 : 0);
    }

    public KonfigurasiLevel(String kodeLevel, int koinAwal, int nyawaMarkasAwal,
                            int jumlahGelombang, int musuhPerGelombang, double jedaSpawnDetik,
                            double pengaliKekuatanMusuh, int bonusSeranganAwal) {
        if (kodeLevel == null || kodeLevel.trim().isEmpty()) {
            throw new KonfigurasiTidakValidException("kodeLevel", "Kode level tidak boleh kosong.");
        }
        if (koinAwal < 50) {
            throw new KonfigurasiTidakValidException("koinAwal", "Koin awal minimal adalah 50.");
        }
        if (nyawaMarkasAwal < 1 || jumlahGelombang < 1) {
            throw new KonfigurasiTidakValidException("gelombang/nyawa", "Nyawa markas dan jumlah gelombang minimal 1.");
        }
        if (musuhPerGelombang < 1 || jedaSpawnDetik < 0.3) {
            throw new KonfigurasiTidakValidException("spawn", "Jumlah musuh minimal 1 dan jeda spawn minimal 0.3 detik.");
        }
        if (pengaliKekuatanMusuh < 0.5 || bonusSeranganAwal < 0) {
            throw new KonfigurasiTidakValidException("kesulitan", "Pengali musuh minimal 0.5 dan bonus ATT tidak boleh negatif.");
        }
        this.kodeLevel = kodeLevel.trim();
        this.koinAwal = koinAwal;
        this.nyawaMarkasAwal = nyawaMarkasAwal;
        this.jumlahGelombang = jumlahGelombang;
        this.musuhPerGelombang = musuhPerGelombang;
        this.jedaSpawnDetik = jedaSpawnDetik;
        this.pengaliKekuatanMusuh = pengaliKekuatanMusuh;
        this.bonusSeranganAwal = bonusSeranganAwal;
    }

    public String getKodeLevel() {
        return kodeLevel;
    }

    public int getKoinAwal() {
        return koinAwal;
    }

    public int getNyawaMarkasAwal() {
        return nyawaMarkasAwal;
    }

    public int getJumlahGelombang() {
        return jumlahGelombang;
    }

    public int getMusuhPerGelombang() {
        return musuhPerGelombang;
    }

    public double getJedaSpawnDetik() {
        return jedaSpawnDetik;
    }

    public double getPengaliKekuatanMusuh() {
        return pengaliKekuatanMusuh;
    }

    public int getBonusSeranganAwal() {
        return bonusSeranganAwal;
    }

    public void sesuaikanParameterKustom(int koinAwalBaru, int jumlahGelombangBaru) {
        if (koinAwalBaru < 50 || jumlahGelombangBaru < 1) {
            throw new KonfigurasiTidakValidException(
                    "parameterKustom", "Koin awal minimal 50 dan jumlah gelombang minimal 1.");
        }
        this.koinAwal = koinAwalBaru;
        this.jumlahGelombang = jumlahGelombangBaru;
    }

    public void sesuaikanKoinDanBonusSerangan(int koinAwalBaru, int bonusSeranganAwalBaru) {
        if (koinAwalBaru < 50 || bonusSeranganAwalBaru < 0) {
            throw new KonfigurasiTidakValidException(
                    "koinDanAtt", "Koin awal minimal 50 dan bonus ATT awal minimal 0.");
        }
        this.koinAwal = koinAwalBaru;
        this.bonusSeranganAwal = bonusSeranganAwalBaru;
    }

    public void sesuaikanParameterLengkap(int koinAwalBaru, int nyawaMarkasBaru,
                                          int jumlahGelombangBaru, int musuhPerGelombangBaru,
                                          double jedaSpawnBaru) {
        sesuaikanParameterLengkap(koinAwalBaru, nyawaMarkasBaru, jumlahGelombangBaru,
                musuhPerGelombangBaru, jedaSpawnBaru, this.bonusSeranganAwal);
    }

    public void sesuaikanParameterLengkap(int koinAwalBaru, int nyawaMarkasBaru,
                                          int jumlahGelombangBaru, int musuhPerGelombangBaru,
                                          double jedaSpawnBaru, int bonusSeranganAwalBaru) {
        if (koinAwalBaru < 50 || nyawaMarkasBaru < 1 || jumlahGelombangBaru < 1
                || musuhPerGelombangBaru < 1 || jedaSpawnBaru < 0.3 || bonusSeranganAwalBaru < 0) {
            throw new KonfigurasiTidakValidException(
                    "parameterLengkap", "Parameter konfigurasi kustom berada di bawah nilai batas minimum.");
        }
        this.koinAwal = koinAwalBaru;
        this.nyawaMarkasAwal = nyawaMarkasBaru;
        this.jumlahGelombang = jumlahGelombangBaru;
        this.musuhPerGelombang = musuhPerGelombangBaru;
        this.jedaSpawnDetik = jedaSpawnBaru;
        this.bonusSeranganAwal = bonusSeranganAwalBaru;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof KonfigurasiLevel)) return false;
        KonfigurasiLevel that = (KonfigurasiLevel) o;
        return Objects.equals(kodeLevel, that.kodeLevel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kodeLevel);
    }
}
