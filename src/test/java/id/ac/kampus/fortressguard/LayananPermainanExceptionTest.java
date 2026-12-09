package id.ac.kampus.fortressguard;

import id.ac.kampus.fortressguard.exception.BatasLevelMaksimumException;
import id.ac.kampus.fortressguard.exception.PenempatanTidakValidException;
import id.ac.kampus.fortressguard.exception.SumberDayaTidakCukupException;
import id.ac.kampus.fortressguard.model.KonfigurasiLevel;
import id.ac.kampus.fortressguard.model.KsatriaPedang;
import id.ac.kampus.fortressguard.model.Menara;
import id.ac.kampus.fortressguard.model.MenaraEs;
import id.ac.kampus.fortressguard.model.MenaraMeriam;
import id.ac.kampus.fortressguard.model.MenaraPemanah;
import id.ac.kampus.fortressguard.model.PenjagaPerisai;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.SesiPermainan;
import id.ac.kampus.fortressguard.repository.RepositoriSkorMemori;
import id.ac.kampus.fortressguard.service.LayananPermainan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Uji unit JUnit 5 untuk LayananPermainan dan hierarki FortressGuardException
 * berdasarkan Equivalence Partitioning (EP) dan Boundary Value Analysis (BVA).
 */
class LayananPermainanExceptionTest {
    private LayananPermainan layanan;

    @BeforeEach
    void setUp() {
        layanan = new LayananPermainan(new RepositoriSkorMemori());
    }

    @Test
    @DisplayName("BVA-01: Bangun MenaraPemanah tepat pada batas minimum koin (50 koin -> sisa 0)")
    void bangunMenaraTepatBatasMinimumKoinBerhasil() {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Armando_FG"),
                new KonfigurasiLevel("BVA-50", 50, 20, 3));
        Menara pemanah = new MenaraPemanah(0, 0);

        layanan.bangunMenaraWajibValid(sesi, pemanah);

        assertAll("Status sesi setelah pembangunan tepat batas koin",
                () -> assertEquals(0, sesi.getKoin(), "Sisa koin harus tepat 0"),
                () -> assertEquals(1, sesi.getDaftarMenara().size(), "Menara harus terdaftar"),
                () -> assertTrue(sesi.getPetaPermainan().cariPetak(0, 0).isTerisiUnit(), "Petak (0,0) harus terisi")
        );
    }

    @Test
    @DisplayName("BVA-02: Bangun MenaraEs saat koin kurang (50 < 70) melempar SumberDayaTidakCukupException")
    void bangunMenaraKoinKurangMelemparSumberDayaTidakCukupException() {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Wahyu_FG"),
                new KonfigurasiLevel("BVA-KURANG", 50, 20, 3));
        MenaraEs menaraEs = new MenaraEs(2, 1);

        SumberDayaTidakCukupException ex = assertThrows(
                SumberDayaTidakCukupException.class,
                () -> layanan.bangunMenaraWajibValid(sesi, menaraEs));

        assertAll("Detail SumberDayaTidakCukupException",
                () -> assertEquals("FG-KOIN-KURANG", ex.getKodeError()),
                () -> assertEquals(50, ex.getKoinTersedia()),
                () -> assertEquals(70, ex.getKoinDibutuhkan()),
                () -> assertEquals(20, ex.getSelisihKurang()),
                () -> assertEquals(50, sesi.getKoin(), "Saldo koin tidak boleh berkurang")
        );
    }

    @Test
    @DisplayName("EP-03: Penempatan menara di jalur musuh dan melee di rumput melempar PenempatanTidakValidException")
    void penempatanSalahJenisMedanMelemparPenempatanTidakValidException() {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Rifki_FG"),
                new KonfigurasiLevel("LVL-MEDAN", 300, 20, 3));

        PenempatanTidakValidException exMenara = assertThrows(
                PenempatanTidakValidException.class,
                () -> layanan.bangunMenaraWajibValid(sesi, new MenaraMeriam(4, 2)));

        PenempatanTidakValidException exMelee = assertThrows(
                PenempatanTidakValidException.class,
                () -> layanan.tempatkanUnitMeleeWajibValid(sesi, new KsatriaPedang(4, 1)));

        assertAll("Detail koordinat penolakan medan",
                () -> assertEquals("FG-PETAK-INVALID", exMenara.getKodeError()),
                () -> assertEquals(2, exMenara.getKoordinatY()),
                () -> assertEquals(1, exMelee.getKoordinatY()),
                () -> assertTrue(sesi.getDaftarMenara().isEmpty()),
                () -> assertTrue(sesi.getDaftarUnitMelee().isEmpty())
        );
    }

    @Test
    @DisplayName("EP-04: Menempatkan menara kedua pada petak yang sudah terisi melempar PenempatanTidakValidException")
    void penempatanPetakSudahTerisiMelemparException() {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Armando_FG"),
                new KonfigurasiLevel("LVL-TERISI", 300, 20, 3));
        layanan.bangunMenaraWajibValid(sesi, new MenaraPemanah(3, 1));

        assertThrows(
                PenempatanTidakValidException.class,
                () -> layanan.bangunMenaraWajibValid(sesi, new MenaraEs(3, 1)));
    }

    @ParameterizedTest(name = "BVA-05: Koordinat di luar batas peta ({0}, {1}) ditolak")
    @CsvSource({
            "-1, 1",
            "10, 1",
            "5, -1",
            "5, 5"
    })
    void koordinatDiLuarBatasPetaMelemparPenempatanTidakValidException(int x, int y) {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Rifki_FG"),
                new KonfigurasiLevel("LVL-BATAS", 300, 20, 3));

        PenempatanTidakValidException ex = assertThrows(
                PenempatanTidakValidException.class,
                () -> layanan.bangunMenaraWajibValid(sesi, new MenaraPemanah(x, y)));

        assertAll(
                () -> assertEquals(x, ex.getKoordinatX()),
                () -> assertEquals(y, ex.getKoordinatY())
        );
    }

    @Test
    @DisplayName("EP-06: Wrapper boolean menangkap FortressGuardException tanpa catch kosong dan menyimpan pesan")
    void wrapperBooleanMenanganiExceptionDanMencatatPesanKesalahan() {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Wahyu_FG"),
                new KonfigurasiLevel("LVL-WRAP", 60, 20, 3));

        boolean hasil = layanan.tempatkanUnitMeleePadaJalur(sesi, new PenjagaPerisai(3, 2));

        assertAll(
                () -> assertFalse(hasil, "Wrapper harus mengembalikan false saat koin kurang"),
                () -> assertFalse(layanan.getPesanKesalahanTerakhir().isEmpty(),
                        "Blok catch wajib mencatat pesan kesalahan yang bermakna"),
                () -> assertTrue(layanan.getPesanKesalahanTerakhir().contains("dibutuhkan 80"))
        );
    }

    @Test
    @DisplayName("BVA-07: Batas maksimum upgrade Menara dan UnitMelee tepat pada Level 5")
    void upgradeMenaraDanTentaraMaksimalPadaLevelLima() {
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Komandan_Maks"),
                new KonfigurasiLevel("LVL-MAKS", 2500, 20, 3));
        MenaraPemanah menara = new MenaraPemanah(2, 1);
        KsatriaPedang ksatria = new KsatriaPedang(2, 2);
        layanan.bangunMenaraWajibValid(sesi, menara);
        layanan.tempatkanUnitMeleeWajibValid(sesi, ksatria);

        for (int lv = 1; lv < Menara.LEVEL_MAKS; lv++) {
            layanan.upgradeMenaraWajibValid(sesi, menara, menara.getBiayaUpgrade());
            layanan.upgradeUnitMeleeWajibValid(sesi, ksatria, ksatria.getBiayaUpgrade());
        }

        int koinSaatLevelLima = sesi.getKoin();
        BatasLevelMaksimumException exMenara = assertThrows(
                BatasLevelMaksimumException.class,
                () -> layanan.upgradeMenaraWajibValid(sesi, menara, menara.getBiayaUpgrade()));
        BatasLevelMaksimumException exTentara = assertThrows(
                BatasLevelMaksimumException.class,
                () -> layanan.upgradeUnitMeleeWajibValid(sesi, ksatria, ksatria.getBiayaUpgrade()));

        assertAll("Verifikasi batas maksimum Level 5 untuk tower dan tentara",
                () -> assertEquals(5, menara.getLevel()),
                () -> assertTrue(menara.sudahLevelMaks()),
                () -> assertEquals(5, ksatria.getLevel()),
                () -> assertTrue(ksatria.sudahLevelMaks()),
                () -> assertEquals("FG-LEVEL-MAKS", exMenara.getKodeError()),
                () -> assertEquals(5, exTentara.getLevelMaksimum()),
                () -> assertEquals(koinSaatLevelLima, sesi.getKoin(),
                        "Koin tidak boleh berkurang saat upgrade di Level 5 ditolak")
        );
    }
}
