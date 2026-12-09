package id.ac.kampus.fortressguard;

import id.ac.kampus.fortressguard.exception.KonfigurasiTidakValidException;
import id.ac.kampus.fortressguard.model.Gelombang;
import id.ac.kampus.fortressguard.model.KonfigurasiLevel;
import id.ac.kampus.fortressguard.model.KsatriaPedang;
import id.ac.kampus.fortressguard.model.MenaraEs;
import id.ac.kampus.fortressguard.model.MenaraMeriam;
import id.ac.kampus.fortressguard.model.MenaraPemanah;
import id.ac.kampus.fortressguard.model.Musuh;
import id.ac.kampus.fortressguard.model.MusuhBiasa;
import id.ac.kampus.fortressguard.model.MusuhBos;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.SesiPermainan;
import id.ac.kampus.fortressguard.repository.RepositoriLevelMemori;
import id.ac.kampus.fortressguard.repository.RepositoriSkorMemori;
import id.ac.kampus.fortressguard.service.LayananPermainan;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Uji berparameter (@ParameterizedTest) untuk partisi ekuivalensi & nilai batas
 * pada KonfigurasiLevel, Gelombang, serta polimorfisme StrategiSerangan.
 */
class KonfigurasiDanStrategiParameterizedTest {

    @ParameterizedTest(name = "BVA-07 Valid: kode={0}, koin={1}, nyawa={2}, gel={3}, musuh={4}, jeda={5}")
    @CsvSource({
            "BVA-MIN, 50, 1, 1, 1, 0.30",
            "BVA-MIN-PLUS, 51, 2, 2, 2, 0.31",
            "EP-NORMAL, 350, 20, 3, 5, 1.40"
    })
    void konfigurasiLevelPadaDanDiAtasNilaiBatasValid(String kode, int koin, int nyawa,
                                                      int gelombang, int musuh, double jeda) {
        KonfigurasiLevel konfig = new KonfigurasiLevel(kode, koin, nyawa, gelombang, musuh, jeda);

        assertAll("Atribut KonfigurasiLevel sesuai input valid",
                () -> assertEquals(kode, konfig.getKodeLevel()),
                () -> assertEquals(koin, konfig.getKoinAwal()),
                () -> assertEquals(nyawa, konfig.getNyawaMarkasAwal()),
                () -> assertEquals(gelombang, konfig.getJumlahGelombang()),
                () -> assertEquals(musuh, konfig.getMusuhPerGelombang()),
                () -> assertEquals(jeda, konfig.getJedaSpawnDetik(), 0.0001)
        );
    }

    @ParameterizedTest(name = "BVA-08 Invalid: kode=''{0}'', koin={1}, nyawa={2}, gel={3}, musuh={4}, jeda={5}")
    @CsvSource({
            "'   ', 100, 10, 3, 5, 1.00",
            "K-49, 49, 10, 3, 5, 1.00",
            "HP-0, 100, 0, 3, 5, 1.00",
            "GEL-0, 100, 10, 0, 5, 1.00",
            "MUSUH-0, 100, 10, 3, 0, 1.00",
            "JEDA-029, 100, 10, 3, 5, 0.29"
    })
    void konfigurasiLevelDiBawahNilaiBatasMelemparKonfigurasiTidakValidException(
            String kode, int koin, int nyawa, int gelombang, int musuh, double jeda) {
        KonfigurasiTidakValidException ex = assertThrows(
                KonfigurasiTidakValidException.class,
                () -> new KonfigurasiLevel(kode, koin, nyawa, gelombang, musuh, jeda));

        assertEquals("FG-KONFIG-INVALID", ex.getKodeError());
    }

    @ParameterizedTest(name = "EP-09 Gelombang #{0} -> eventCepat={1}")
    @CsvSource({
            "1, false",
            "2, false",
            "3, true",
            "4, false",
            "6, true"
    })
    void gelombangMemicuLonjakanKecepatanHanyaPadaKelipatanTiga(int nomorGelombang, boolean diharapkanCepat) {
        Gelombang gel = new Gelombang(nomorGelombang);
        MusuhBiasa goblin = new MusuhBiasa(0.0, 2.0);
        double kecepatanDasar = goblin.getKecepatan();
        gel.tambahMusuh(goblin);

        gel.picuEventKecepatan();

        assertAll(
                () -> assertEquals(diharapkanCepat, gel.isEventCepatAktif()),
                () -> assertEquals(diharapkanCepat ? kecepatanDasar * 1.5 : kecepatanDasar,
                        goblin.getKecepatan(), 0.001)
        );
    }

    @Test
    @DisplayName("EP-10: Polimorfisme StrategiSerangan (Panah, Area Meriam batas radius 1.8, Es Lambat + Armor Bos)")
    void polimorfismeStrategiSeranganDanBatasRadiusSplashMeriam() {
        MenaraPemanah pemanah = new MenaraPemanah(1, 1);
        MenaraMeriam meriam = new MenaraMeriam(3, 1);
        MenaraEs es = new MenaraEs(5, 1);

        MusuhBiasa targetPusat = new MusuhBiasa(3.0, 2.0);
        MusuhBiasa musuhDalamRadius = new MusuhBiasa(4.8, 2.0); // jarak tepat 1.8 (batas dalam)
        MusuhBiasa musuhLuarRadius = new MusuhBiasa(4.85, 2.0); // jarak 1.85 (di luar batas)
        MusuhBos bosBaja = new MusuhBos(5.0, 2.0, 10);
        List<Musuh> semua = Arrays.asList(targetPusat, musuhDalamRadius, musuhLuarRadius, bosBaja);

        meriam.serang(targetPusat, semua);
        pemanah.serang(musuhLuarRadius, semua);
        double spdBosSebelum = bosBaja.getKecepatan();
        es.serang(bosBaja, semua);

        assertAll("Efek ketiga implementasi StrategiSerangan",
                () -> assertEquals(60, targetPusat.getHp(), "Target utama terkena 40 damage penuh meriam"),
                () -> assertEquals(80, musuhDalamRadius.getHp(), "Musuh tepat pada batas radius 1.8 terkena 50% splash (20 damage)"),
                () -> assertEquals(70, musuhLuarRadius.getHp(), "Musuh di luar radius splash hanya terkena panah (25+5=30)"),
                () -> assertEquals(295, bosBaja.getHp(), "Bos armor 10 mereduksi 15 damage es menjadi 5"),
                () -> assertTrue(bosBaja.isSedangMelambat() && bosBaja.getKecepatan() < spdBosSebelum)
        );
    }

    @Test
    @DisplayName("EP-11: Perbandingan Level NORMAL vs HARD (Musuh 2.5x HP & Damage, Extra Koin Awal & Bonus ATT Base)")
    void perbandinganLevelNormalDanHardSkalaMusuhDanBonusAtt() {
        RepositoriLevelMemori repoLevel = new RepositoriLevelMemori();
        KonfigurasiLevel normal = repoLevel.bacaKonfigurasi("NORMAL");
        KonfigurasiLevel hard = repoLevel.bacaKonfigurasi("HARD");

        MusuhBiasa goblinNormal = new MusuhBiasa(0, 2);
        goblinNormal.terapkanSkalaKesulitan(normal.getPengaliKekuatanMusuh());

        MusuhBiasa goblinHard = new MusuhBiasa(0, 2);
        goblinHard.terapkanSkalaKesulitan(hard.getPengaliKekuatanMusuh());

        SesiPermainan sesiHard = new SesiPermainan(new ProfilPemain("Komandan_Hard"), hard);
        LayananPermainan layanan = new LayananPermainan(new RepositoriSkorMemori());
        MenaraPemanah pemanah = new MenaraPemanah(2, 1);
        KsatriaPedang ksatria = new KsatriaPedang(2, 2);
        layanan.bangunMenaraWajibValid(sesiHard, pemanah);
        layanan.tempatkanUnitMeleeWajibValid(sesiHard, ksatria);

        assertAll("Aturan 2 level NORMAL dan HARD",
                () -> assertEquals(2, repoLevel.ambilSemua().size(), "Hanya ada 2 level: NORMAL dan HARD"),
                () -> assertTrue(hard.getKoinAwal() > normal.getKoinAwal(), "Koin awal HARD lebih tinggi dari NORMAL"),
                () -> assertEquals(250, goblinHard.getHpMaks(), "HP Goblin HARD 2.5x Normal (100 -> 250)"),
                () -> assertTrue(goblinHard.getDayaSerangMelee() >= goblinNormal.getDayaSerangMelee() * 2,
                        "Damage melee musuh HARD 2.5x Normal"),
                () -> assertTrue(goblinHard.getDayaSerangMarkas() >= goblinNormal.getDayaSerangMarkas() * 2,
                        "Damage markas musuh HARD 2.5x Normal"),
                () -> assertEquals(25 + hard.getBonusSeranganAwal(), pemanah.getDayaRusak(),
                        "Menara di sesi HARD mendapat tambahan bonus ATT awal"),
                () -> assertEquals(30 + hard.getBonusSeranganAwal(), ksatria.getDayaRusakMelee(),
                        "Tentara di sesi HARD mendapat tambahan bonus ATT awal")
        );
    }
}
