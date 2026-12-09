package id.ac.kampus.fortressguard;

import id.ac.kampus.fortressguard.model.Gelombang;
import id.ac.kampus.fortressguard.model.KonfigurasiLevel;
import id.ac.kampus.fortressguard.model.KsatriaPedang;
import id.ac.kampus.fortressguard.model.MenaraEs;
import id.ac.kampus.fortressguard.model.MusuhBiasa;
import id.ac.kampus.fortressguard.model.MusuhBos;
import id.ac.kampus.fortressguard.model.PenjagaPerisai;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.Proyektil;
import id.ac.kampus.fortressguard.model.SesiPermainan;
import id.ac.kampus.fortressguard.repository.RepositoriLevelJson;
import id.ac.kampus.fortressguard.repository.RepositoriSkorJson;
import id.ac.kampus.fortressguard.repository.RepositoriSkorMemori;
import id.ac.kampus.fortressguard.service.LayananLevelKustom;
import id.ac.kampus.fortressguard.service.LayananPermainan;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Uji integrasi antarmodul (Service + Repository + Model + Strategy) menggunakan JUnit 5.
 */
class FortressGuardIntegrationTest {

    @Test
    @DisplayName("IT-14: Alur penuh SesiPermainan + Gelombang + MenaraEs + Proyektil + LayananPermainan + RepositoriSkorMemori")
    void integrasiAlurKemenanganGelombangDanSimpanSkor() {
        RepositoriSkorMemori repoSkor = new RepositoriSkorMemori();
        LayananPermainan layanan = new LayananPermainan(repoSkor);
        ProfilPemain profil = new ProfilPemain("Komandan_Integrasi");
        KonfigurasiLevel konfig = new KonfigurasiLevel("IT-WIN", 250, 20, 1, 1, 0.5);
        SesiPermainan sesi = new SesiPermainan(profil, konfig);

        MenaraEs crystalTower = new MenaraEs(4, 1, 60, 3.5, 1.0, 8.0);
        layanan.bangunMenaraWajibValid(sesi, crystalTower);

        Gelombang gel1 = sesi.getDaftarGelombang().get(0);
        MusuhBiasa goblin = new MusuhBiasa(4.0, 2.0);
        gel1.tambahMusuh(goblin);

        // Dua tembakan proyektil (60 + 60 = 120 > 100 HP Goblin)
        for (int tembakan = 0; tembakan < 2 && goblin.isHidup(); tembakan++) {
            Proyektil p = new Proyektil(
                    crystalTower.getPosisiX(), crystalTower.getPosisiY(),
                    crystalTower.getKecepatanProyektil(), crystalTower.getDayaRusak(),
                    goblin, crystalTower);
            for (int tick = 0; tick < 30 && p.isAktif(); tick++) {
                p.perbaruiPosisi(0.05, gel1.getDaftarMusuh());
            }
        }

        sesi.tambahKoinDanSkor(goblin.getHadiahKoin(), goblin.getHadiahKoin() * 5);
        sesi.catatMusuhDikalahkan();
        sesi.majuKeGelombangBerikutnya();
        layanan.akhiriSesiDanSimpanSkor(sesi);

        assertAll("Verifikasi integrasi kemenangan sesi hingga repositori skor",
                () -> assertFalse(goblin.isHidup(), "Goblin harus tumbang setelah 2 proyektil es"),
                () -> assertTrue(sesi.isSemuaGelombangSelesai(), "Seluruh gelombang harus berstatus selesai"),
                () -> assertEquals(2, profil.getLevelTerbuka(), "Kemenangan harus membuka level berikutnya"),
                () -> assertEquals(1, repoSkor.ambilSemua().size(), "Rekor skor harus tersimpan di repositori"),
                () -> assertEquals(sesi.hitungSkorAkhir(), repoSkor.ambilSemua().get(0).getSkor()),
                () -> assertEquals(1, sesi.buatPetaLokasiMenara().size())
        );
    }

    @Test
    @DisplayName("IT-15: Integrasi persistensi berkas JSON & ekspor CSV antar LayananLevelKustom, RepositoriLevelJson, dan RepositoriSkorJson")
    void integrasiPersistensiJsonLevelKustomDanEksporCsvSkor(@TempDir Path folderSementara) throws IOException {
        Path fileLevel = folderSementara.resolve("waves_config.json");
        Path fileSkor = folderSementara.resolve("local_high_scores.json");
        Path fileCsv = folderSementara.resolve("scores_export.csv");

        RepositoriLevelJson repoLevel1 = new RepositoriLevelJson(fileLevel.toString());
        LayananLevelKustom layananLevel1 = new LayananLevelKustom(repoLevel1);
        KonfigurasiLevel kustom = layananLevel1.muatKonfigurasiDefault("KUSTOM");
        layananLevel1.perbaruiKonfigurasiLengkap(kustom, 600, 15, 5, 8, 0.90);

        // Muat ulang dari disk pada instance repositori baru untuk membuktikan persistensi nyata
        RepositoriLevelJson repoLevel2 = new RepositoriLevelJson(fileLevel.toString());
        KonfigurasiLevel kustomDariDisk = repoLevel2.bacaKonfigurasi("KUSTOM");

        RepositoriSkorJson repoSkor = new RepositoriSkorJson(fileSkor.toString());
        LayananPermainan layananPermainan = new LayananPermainan(repoSkor);
        SesiPermainan sesi = new SesiPermainan(new ProfilPemain("Rifki_JSON"), kustomDariDisk);
        sesi.tambahKoinDanSkor(40, 320);
        layananPermainan.akhiriSesiDanSimpanSkor(sesi);
        boolean csvBerhasil = layananPermainan.eksporSkorKeCsv(fileCsv.toString());
        String isiCsv = Files.readString(fileCsv);

        assertAll("Persistensi lintas modul JSON dan CSV",
                () -> assertEquals(600, kustomDariDisk.getKoinAwal()),
                () -> assertEquals(5, kustomDariDisk.getJumlahGelombang()),
                () -> assertTrue(csvBerhasil && Files.exists(fileCsv)),
                () -> assertTrue(isiCsv.contains("Rifki_JSON")),
                () -> assertEquals(1, new RepositoriSkorJson(fileSkor.toString()).ambilSemua().size())
        );
    }

    @Test
    @DisplayName("IT-16: Integrasi pertarungan UnitMelee gugur membebaskan Petak di Set<Petak> untuk pengerahan ulang")
    void integrasiPembersihanUnitMeleeGugurMembebaskanPetakJalur() {
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        SesiPermainan sesi = new SesiPermainan(
                new ProfilPemain("Wahyu_Melee"),
                new KonfigurasiLevel("IT-MELEE", 300, 20, 2));

        PenjagaPerisai penjaga = new PenjagaPerisai(5, 2);
        layanan.tempatkanUnitMeleeWajibValid(sesi, penjaga);
        assertEquals(1, sesi.getPetaPermainan().ambilPetakTerisi().size());

        MusuhBos bos = new MusuhBos(5.0, 2.0, 12);
        for (int putaran = 0; putaran < 30 && penjaga.isHidup(); putaran++) {
            bos.perbaruiStatusEfek(1.2);
            bos.serangBalik(penjaga);
        }
        assertFalse(penjaga.isHidup(), "PenjagaPerisai harus gugur setelah serangan beruntun MusuhBos");
        layanan.bersihkanUnitGugurDariPeta(sesi);

        // Setelah gugur dan dibersihkan, petak (5,2) wajib kosong dan dapat ditempati KsatriaPedang baru
        KsatriaPedang pengganti = new KsatriaPedang(5, 2);
        layanan.tempatkanUnitMeleeWajibValid(sesi, pengganti);

        assertAll(
                () -> assertEquals(1, sesi.getDaftarUnitMelee().size()),
                () -> assertEquals("Ksatria Pedang", sesi.getDaftarUnitMelee().get(0).getNama()),
                () -> assertEquals(1, sesi.getPetaPermainan().ambilPetakTerisi().size())
        );
    }
}
