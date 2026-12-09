package id.ac.kampus.fortressguard;

import id.ac.kampus.fortressguard.exception.KonfigurasiTidakValidException;
import id.ac.kampus.fortressguard.model.DapatDiserang;
import id.ac.kampus.fortressguard.model.Gelombang;
import id.ac.kampus.fortressguard.model.KonfigurasiLevel;
import id.ac.kampus.fortressguard.model.KsatriaPedang;
import id.ac.kampus.fortressguard.model.Menara;
import id.ac.kampus.fortressguard.model.MenaraEs;
import id.ac.kampus.fortressguard.model.MenaraMeriam;
import id.ac.kampus.fortressguard.model.MenaraPemanah;
import id.ac.kampus.fortressguard.model.MusuhBiasa;
import id.ac.kampus.fortressguard.model.MusuhBos;
import id.ac.kampus.fortressguard.model.PenjagaPerisai;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.Proyektil;
import id.ac.kampus.fortressguard.model.SesiPermainan;
import id.ac.kampus.fortressguard.model.UnitMelee;
import id.ac.kampus.fortressguard.repository.RepositoriLevel;
import id.ac.kampus.fortressguard.repository.RepositoriLevelMemori;
import id.ac.kampus.fortressguard.repository.RepositoriSkor;
import id.ac.kampus.fortressguard.repository.RepositoriSkorMemori;
import id.ac.kampus.fortressguard.service.LayananLevelKustom;
import id.ac.kampus.fortressguard.service.LayananPermainan;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Migrasi penuh skenario FortressGuardV3Test ke JUnit 5 (tetap mempertahankan seluruh skenario v3).
 */
class FortressGuardV3Test {

    @Test
    @DisplayName("V3-01: Bangun Menara di petak rumput dengan koin cukup")
    void ujiBangunMenaraBerhasil() {
        RepositoriSkor repoSkor = new RepositoriSkorMemori();
        LayananPermainan layanan = new LayananPermainan(repoSkor);
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Armando_FG"), new KonfigurasiLevel("LVL-01", 200, 20, 3));

        boolean ok = layanan.bangunMenaraPadaPeta(sesi, new MenaraPemanah(2, 1));
        assertAll(
                () -> assertTrue(ok),
                () -> assertEquals(150, sesi.getKoin()),
                () -> assertEquals(1, sesi.getDaftarMenara().size())
        );
    }

    @Test
    @DisplayName("V3-02: Bangun Menara di petak jalur musuh ditolak")
    void ujiBangunMenaraDiJalurGagal() {
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Wahyu_FG"), new KonfigurasiLevel("LVL-01", 200, 20, 3));

        boolean ok = layanan.bangunMenaraPadaPeta(sesi, new MenaraMeriam(2, 2));
        assertAll(
                () -> assertFalse(ok),
                () -> assertEquals(200, sesi.getKoin())
        );
    }

    @Test
    @DisplayName("V3-03: Tempatkan UnitMelee saat koin tidak mencukupi ditolak")
    void ujiTempatkanMeleeKoinKurangGagal() {
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Rifki_FG"), new KonfigurasiLevel("LVL-01", 50, 20, 3));

        boolean ok = layanan.tempatkanUnitMeleePadaJalur(sesi, new PenjagaPerisai(3, 2));
        assertAll(
                () -> assertFalse(ok),
                () -> assertEquals(0, sesi.getDaftarUnitMelee().size())
        );
    }

    @Test
    @DisplayName("V3-04: Upgrade & Jual Menara memperbarui level, koin, dan mengosongkan petak")
    void ujiUpgradeDanJualMenaraBerhasil() {
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Armando_FG"), new KonfigurasiLevel("LVL-01", 300, 20, 3));

        Menara pemanah = new MenaraPemanah(1, 1);
        assertTrue(layanan.bangunMenaraPadaPeta(sesi, pemanah));

        int biayaUpgrade = pemanah.getBiayaUpgrade();
        assertTrue(layanan.upgradeMenara(sesi, pemanah, biayaUpgrade));
        assertEquals(2, pemanah.getLevel());

        int koinSebelumJual = sesi.getKoin();
        int hargaJual = pemanah.hitungHargaJual();
        assertTrue(layanan.jualMenara(sesi, pemanah));
        assertAll(
                () -> assertEquals(koinSebelumJual + hargaJual, sesi.getKoin()),
                () -> assertTrue(sesi.getPetaPermainan().cariPetak(1, 1).dapatDibangunMenara())
        );
    }

    @Test
    @DisplayName("V3-05: Upgrade Menara saat koin tidak cukup ditolak")
    void ujiUpgradeMenaraKoinKurangGagal() {
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Wahyu_FG"), new KonfigurasiLevel("LVL-01", 60, 20, 3));

        Menara pemanah = new MenaraPemanah(1, 1);
        assertTrue(layanan.bangunMenaraPadaPeta(sesi, pemanah));
        boolean ok = layanan.upgradeMenara(sesi, pemanah, pemanah.getBiayaUpgrade());
        assertAll(
                () -> assertFalse(ok),
                () -> assertEquals(1, pemanah.getLevel())
        );
    }

    @Test
    @DisplayName("V3-06: Polimorfisme StrategiSerangan, Armor Bos, & Efek Lambat")
    void ujiPolimorfismeSeranganBerhasil() {
        Gelombang gel3 = new Gelombang(3);
        MusuhBiasa goblin = new MusuhBiasa(0.0, 2.0);
        MusuhBos bos = new MusuhBos(0.0, 2.0, 10);
        gel3.tambahMusuh(goblin);
        gel3.tambahMusuh(bos);
        gel3.picuEventKecepatan();

        Menara es = new MenaraEs(2, 1);
        DapatDiserang targetBos = bos;
        double spdSebelumEs = bos.getKecepatan();
        es.serang(targetBos, gel3.getDaftarMusuh());

        UnitMelee ksatria = new KsatriaPedang(2, 2);
        int hpGoblinSebelum = goblin.getHp();
        ksatria.bertarung(goblin);

        assertAll(
                () -> assertTrue(bos.getKecepatan() < spdSebelumEs),
                () -> assertEquals(295, bos.getHp()),
                () -> assertTrue(goblin.getHp() < hpGoblinSebelum)
        );
    }

    @Test
    @DisplayName("V3-07: Crystal Frost MenaraEs konfigurasi stat, proyektil, hantaman, & slow")
    void ujiCrystalFrostProyektilDanKonfigurasiBerhasil() {
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Frost_FG"), new KonfigurasiLevel("LVL-01", 250, 20, 3));

        MenaraEs crystal = new MenaraEs(4, 1, 18, 3.2, 1.10, 6.5);
        assertTrue(layanan.bangunMenaraPadaPeta(sesi, crystal));

        Gelombang gel = new Gelombang(1);
        MusuhBiasa goblin = new MusuhBiasa(4.0, 2.0);
        gel.tambahMusuh(goblin);
        int hpAwal = goblin.getHp();
        double spdAwal = goblin.getKecepatan();

        Proyektil proy = new Proyektil(
                crystal.getPosisiX(), crystal.getPosisiY(),
                crystal.getKecepatanProyektil(), crystal.getDayaRusak(), goblin, crystal);
        boolean menghantam = false;
        for (int step = 0; step < 30 && proy.isAktif(); step++) {
            if (proy.perbaruiPosisi(0.05, gel.getDaftarMusuh())) {
                menghantam = true;
            }
        }
        boolean kena = menghantam;
        assertAll(
                () -> assertTrue(kena),
                () -> assertEquals(hpAwal - 18, goblin.getHp()),
                () -> assertTrue(goblin.isSedangMelambat() && goblin.getKecepatan() < spdAwal)
        );
    }

    @Test
    @DisplayName("V3-08: Perbarui Konfigurasi Level Kustom & Simpan Skor")
    void ujiLevelKustomDanSkorBerhasil() {
        RepositoriLevel repoLevel = new RepositoriLevelMemori();
        RepositoriSkor repoSkor = new RepositoriSkorMemori();
        LayananLevelKustom layananLevel = new LayananLevelKustom(repoLevel);
        LayananPermainan layananPermainan = new LayananPermainan(repoSkor);

        KonfigurasiLevel kustom = layananLevel.muatKonfigurasiDefault("KUSTOM");
        layananLevel.perbaruiKonfigurasiKustom(kustom, 500, 5);

        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Rifki_FG"), kustom);
        sesi.tambahKoinDanSkor(15, 200);
        layananPermainan.akhiriSesiDanSimpanSkor(sesi);

        assertAll(
                () -> assertEquals(500, layananLevel.muatKonfigurasiDefault("KUSTOM").getKoinAwal()),
                () -> assertEquals(5, layananLevel.muatKonfigurasiDefault("KUSTOM").getJumlahGelombang()),
                () -> assertEquals(1, layananPermainan.ambilDaftarSkorLokal().size())
        );
    }

    @Test
    @DisplayName("V3-09: Parameter Konfigurasi Level Kustom tidak valid melempar KonfigurasiTidakValidException")
    void ujiLevelKustomParameterInvalidGagal() {
        LayananLevelKustom layananLevel = new LayananLevelKustom(new RepositoriLevelMemori());
        KonfigurasiLevel kustom = layananLevel.muatKonfigurasiDefault("KUSTOM");

        assertThrows(
                KonfigurasiTidakValidException.class,
                () -> layananLevel.perbaruiKonfigurasiKustom(kustom, 20, 0));
    }
}
