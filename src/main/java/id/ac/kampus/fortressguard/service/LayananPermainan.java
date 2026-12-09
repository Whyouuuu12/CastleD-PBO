package id.ac.kampus.fortressguard.service;

import id.ac.kampus.fortressguard.exception.BatasLevelMaksimumException;
import id.ac.kampus.fortressguard.exception.FortressGuardException;
import id.ac.kampus.fortressguard.exception.PenempatanTidakValidException;
import id.ac.kampus.fortressguard.exception.SumberDayaTidakCukupException;
import id.ac.kampus.fortressguard.model.Menara;
import id.ac.kampus.fortressguard.model.Petak;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.SesiPermainan;
import id.ac.kampus.fortressguard.model.UnitMelee;
import id.ac.kampus.fortressguard.repository.RepositoriSkor;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service layer untuk koordinasi logika bisnis sesi permainan (SRP & DIP).
 * Melempar dan menangani hierarki FortressGuardException tanpa blok catch kosong.
 */
public class LayananPermainan {
    private static final Logger LOGGER = Logger.getLogger(LayananPermainan.class.getName());

    private final RepositoriSkor repositoriSkor;
    private String pesanKesalahanTerakhir = "";

    public LayananPermainan(RepositoriSkor repositoriSkor) {
        if (repositoriSkor == null) {
            throw new IllegalArgumentException("RepositoriSkor wajib disuntikkan");
        }
        this.repositoriSkor = repositoriSkor;
    }

    public String getPesanKesalahanTerakhir() {
        return pesanKesalahanTerakhir;
    }

    /**
     * Membangun menara dengan validasi ketat; melempar PenempatanTidakValidException
     * atau SumberDayaTidakCukupException bila aturan bisnis dilanggar.
     */
    public void bangunMenaraWajibValid(SesiPermainan sesi, Menara menara) {
        if (sesi == null || menara == null) {
            throw new IllegalArgumentException("Sesi permainan dan menara wajib diisi");
        }
        Petak petak = sesi.getPetaPermainan().cariPetak(menara.getPosisiX(), menara.getPosisiY());
        if (petak.isJalurMusuh()) {
            throw new PenempatanTidakValidException(
                    menara.getPosisiX(), menara.getPosisiY(),
                    "Menara tidak dapat dibangun di atas jalur musuh.");
        }
        if (petak.isTerisiUnit()) {
            throw new PenempatanTidakValidException(
                    menara.getPosisiX(), menara.getPosisiY(),
                    "Petak sudah ditempati oleh unit lain.");
        }
        if (sesi.getKoin() < menara.getBiaya()) {
            throw new SumberDayaTidakCukupException(
                    "membangun " + menara.getNama(), sesi.getKoin(), menara.getBiaya());
        }
        sesi.kurangiKoin(menara.getBiaya());
        petak.tandaiTerisi();
        sesi.simpanMenara(menara);
        this.pesanKesalahanTerakhir = "";
    }

    /**
     * Menempatkan unit melee di petak jalur dengan validasi ketat; melempar
     * PenempatanTidakValidException atau SumberDayaTidakCukupException bila gagal.
     */
    public void tempatkanUnitMeleeWajibValid(SesiPermainan sesi, UnitMelee unit) {
        if (sesi == null || unit == null) {
            throw new IllegalArgumentException("Sesi permainan dan unit melee wajib diisi");
        }
        Petak petak = sesi.getPetaPermainan().cariPetak(unit.getPosisiX(), unit.getPosisiY());
        if (!petak.isJalurMusuh()) {
            throw new PenempatanTidakValidException(
                    unit.getPosisiX(), unit.getPosisiY(),
                    "Unit melee hanya boleh ditempatkan di petak jalur batu musuh.");
        }
        if (petak.isTerisiUnit()) {
            throw new PenempatanTidakValidException(
                    unit.getPosisiX(), unit.getPosisiY(),
                    "Petak jalur sudah ditempati oleh unit melee lain.");
        }
        if (sesi.getKoin() < unit.getBiaya()) {
            throw new SumberDayaTidakCukupException(
                    "mengerahkan " + unit.getNama(), sesi.getKoin(), unit.getBiaya());
        }
        sesi.kurangiKoin(unit.getBiaya());
        petak.tandaiTerisi();
        sesi.simpanUnitMelee(unit);
        this.pesanKesalahanTerakhir = "";
    }

    public void upgradeMenaraWajibValid(SesiPermainan sesi, Menara menara, int biayaUpgrade) {
        if (sesi == null || menara == null || biayaUpgrade <= 0) {
            throw new IllegalArgumentException("Sesi, menara, dan biaya upgrade positif wajib diisi");
        }
        if (menara.sudahLevelMaks()) {
            throw new BatasLevelMaksimumException(menara.getNama(), Menara.LEVEL_MAKS);
        }
        if (sesi.getKoin() < biayaUpgrade) {
            throw new SumberDayaTidakCukupException(
                    "upgrade " + menara.getNama(), sesi.getKoin(), biayaUpgrade);
        }
        sesi.kurangiKoin(biayaUpgrade);
        menara.tingkatkanLevel();
        this.pesanKesalahanTerakhir = "";
    }

    public void upgradeUnitMeleeWajibValid(SesiPermainan sesi, UnitMelee unit, int biayaUpgrade) {
        if (sesi == null || unit == null || biayaUpgrade <= 0) {
            throw new IllegalArgumentException("Sesi, unit melee, dan biaya upgrade positif wajib diisi");
        }
        if (!unit.isHidup()) {
            throw new PenempatanTidakValidException(
                    unit.getPosisiX(), unit.getPosisiY(),
                    "Unit melee yang sudah gugur tidak dapat di-upgrade.");
        }
        if (unit.sudahLevelMaks()) {
            throw new BatasLevelMaksimumException(unit.getNama(), UnitMelee.LEVEL_MAKS);
        }
        if (sesi.getKoin() < biayaUpgrade) {
            throw new SumberDayaTidakCukupException(
                    "upgrade " + unit.getNama(), sesi.getKoin(), biayaUpgrade);
        }
        sesi.kurangiKoin(biayaUpgrade);
        unit.tingkatkanLevel();
        this.pesanKesalahanTerakhir = "";
    }

    public boolean bangunMenaraPadaPeta(SesiPermainan sesi, Menara menara) {
        if (sesi == null || menara == null) {
            this.pesanKesalahanTerakhir = "Sesi permainan atau menara belum dipilih.";
            return false;
        }
        try {
            bangunMenaraWajibValid(sesi, menara);
            return true;
        } catch (FortressGuardException ex) {
            catatPenolakanBisnis(ex);
            return false;
        }
    }

    public boolean tempatkanUnitMeleePadaJalur(SesiPermainan sesi, UnitMelee unit) {
        if (sesi == null || unit == null) {
            this.pesanKesalahanTerakhir = "Sesi permainan atau unit melee belum dipilih.";
            return false;
        }
        try {
            tempatkanUnitMeleeWajibValid(sesi, unit);
            return true;
        } catch (FortressGuardException ex) {
            catatPenolakanBisnis(ex);
            return false;
        }
    }

    public boolean upgradeMenara(SesiPermainan sesi, Menara menara, int biayaUpgrade) {
        if (sesi == null || menara == null || biayaUpgrade <= 0) {
            this.pesanKesalahanTerakhir = "Parameter upgrade menara tidak valid.";
            return false;
        }
        try {
            upgradeMenaraWajibValid(sesi, menara, biayaUpgrade);
            return true;
        } catch (FortressGuardException ex) {
            catatPenolakanBisnis(ex);
            return false;
        }
    }

    public boolean jualMenara(SesiPermainan sesi, Menara menara) {
        if (sesi == null || menara == null) {
            return false;
        }
        if (!sesi.hapusMenara(menara)) {
            return false;
        }
        int hasilJual = menara.hitungHargaJual();
        sesi.tambahKoin(hasilJual);
        Petak petak = sesi.getPetaPermainan().cariPetak(menara.getPosisiX(), menara.getPosisiY());
        petak.kosongkanPetak();
        return true;
    }

    public boolean upgradeUnitMelee(SesiPermainan sesi, UnitMelee unit, int biayaUpgrade) {
        if (sesi == null || unit == null || biayaUpgrade <= 0) {
            this.pesanKesalahanTerakhir = "Parameter upgrade unit melee tidak valid.";
            return false;
        }
        try {
            upgradeUnitMeleeWajibValid(sesi, unit, biayaUpgrade);
            return true;
        } catch (FortressGuardException ex) {
            catatPenolakanBisnis(ex);
            return false;
        }
    }

    private void catatPenolakanBisnis(FortressGuardException ex) {
        this.pesanKesalahanTerakhir = ex.getMessage();
        LOGGER.log(Level.FINE, "[{0}] {1}", new Object[]{ex.getKodeError(), ex.getMessage()});
    }

    public void bersihkanUnitGugurDariPeta(SesiPermainan sesi) {
        if (sesi == null) {
            return;
        }
        List<UnitMelee> gugur = sesi.bersihkanUnitMeleeGugur();
        for (UnitMelee u : gugur) {
            Petak p = sesi.getPetaPermainan().cariPetak(u.getPosisiX(), u.getPosisiY());
            p.kosongkanPetak();
        }
    }

    public void akhiriSesiDanSimpanSkor(SesiPermainan sesi) {
        if (sesi == null) {
            return;
        }
        int skorAkhir = sesi.hitungSkorAkhir();
        ProfilPemain profil = sesi.getProfilPemain();
        profil.catatRekorSkorBaru(skorAkhir);
        if (!sesi.isKalah() && sesi.isSemuaGelombangSelesai()) {
            profil.bukaLevelBerikutnya();
        }
        repositoriSkor.simpanSkorTertinggi(profil.getNamaProfil(), skorAkhir);
    }

    public List<String> ambilDaftarSkorLokal() {
        return repositoriSkor.ambilDaftarSkor();
    }

    public void resetDaftarSkorLokal() {
        repositoriSkor.resetDaftarSkor();
    }

    public boolean eksporSkorKeCsv(String pathCsv) {
        return repositoriSkor.eksporCsv(pathCsv);
    }
}
