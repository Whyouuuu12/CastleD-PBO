package id.ac.kampus.fortressguard;

import id.ac.kampus.fortressguard.model.KonfigurasiLevel;
import id.ac.kampus.fortressguard.model.KsatriaPedang;
import id.ac.kampus.fortressguard.model.Menara;
import id.ac.kampus.fortressguard.model.MenaraEs;
import id.ac.kampus.fortressguard.model.MenaraPemanah;
import id.ac.kampus.fortressguard.model.Petak;
import id.ac.kampus.fortressguard.model.ProfilPemain;
import id.ac.kampus.fortressguard.model.RekorSkor;
import id.ac.kampus.fortressguard.model.UnitMelee;
import id.ac.kampus.fortressguard.repository.RepositoriLevelMemori;
import id.ac.kampus.fortressguard.repository.RepositoriSkorMemori;
import id.ac.kampus.fortressguard.repository.Repository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Uji JUnit 5 untuk kontrak generik Repository<T, ID> serta konsistensi equals() dan hashCode()
 * pada koleksi Set dan Map.
 */
class GenericsRepositoryDanCollectionTest {

    @Test
    @DisplayName("GEN-11: Polimorfisme kontrak generik Repository<KonfigurasiLevel, String>")
    void operasiCrudMelaluiKontrakGenerikRepositoryLevel() {
        Repository<KonfigurasiLevel, String> repo = new RepositoriLevelMemori();
        KonfigurasiLevel levelBaru = new KonfigurasiLevel("LVL-99", 500, 25, 5, 8, 1.0);

        repo.simpan(levelBaru);

        assertAll("CRUD melalui tipe generik Repository<KonfigurasiLevel, String>",
                () -> assertTrue(repo.cariBerdasarkanId("LVL-99").isPresent()),
                () -> assertEquals(500, repo.cariBerdasarkanId("LVL-99").orElseThrow().getKoinAwal()),
                () -> assertEquals(3, repo.ambilSemua().size(), "2 level bawaan (NORMAL & HARD) + 1 level baru"),
                () -> assertTrue(repo.hapusBerdasarkanId("LVL-99")),
                () -> assertFalse(repo.cariBerdasarkanId("LVL-99").isPresent())
        );
    }

    @Test
    @DisplayName("GEN-12: Polimorfisme kontrak generik Repository<RekorSkor, String> dan pengurutan skor menurun")
    void operasiCrudDanUrutanSkorMelaluiKontrakGenerikRepositorySkor() {
        Repository<RekorSkor, String> repoSkor = new RepositoriSkorMemori();
        repoSkor.simpan(new RekorSkor("S-1", "Wahyu", 420, "2026-12-07 20:00"));
        repoSkor.simpan(new RekorSkor("S-2", "Armando", 890, "2026-12-07 20:05"));
        repoSkor.simpan(new RekorSkor("S-3", "Rifki", 650, "2026-12-07 20:10"));

        assertAll("Urutan peringkat dan penghapusan via Repository<RekorSkor, String>",
                () -> assertEquals(3, repoSkor.ambilSemua().size()),
                () -> assertEquals("Armando", repoSkor.ambilSemua().get(0).getNamaProfil(),
                        "Skor tertinggi harus berada di indeks 0"),
                () -> assertTrue(repoSkor.cariBerdasarkanId("S-3").isPresent()),
                () -> assertTrue(repoSkor.hapusBerdasarkanId("S-1")),
                () -> assertEquals(2, repoSkor.ambilSemua().size())
        );
    }

    @Test
    @DisplayName("COL-13: Konsistensi equals() dan hashCode() pada Set<Petak>, Set<Menara>, dan Map<Menara, Double>")
    void konsistensiEqualsDanHashCodePadaSetDanMapMeskiStatusBerubah() {
        Set<Petak> setPetak = new HashSet<>();
        Petak p1 = new Petak(4, 1, false);
        Petak p2Duplikat = new Petak(4, 1, false);
        p1.tandaiTerisi();
        setPetak.add(p1);
        setPetak.add(p2Duplikat);

        Set<ProfilPemain> setProfil = new HashSet<>();
        setProfil.add(new ProfilPemain("Komandan_FG"));
        setProfil.add(new ProfilPemain("Komandan_FG"));

        Set<UnitMelee> setMelee = new HashSet<>();
        setMelee.add(new KsatriaPedang(5, 2));
        setMelee.add(new KsatriaPedang(5, 2));

        MenaraEs menaraAsli = new MenaraEs(4, 1);
        Map<Menara, Double> chargeMap = new HashMap<>();
        chargeMap.put(menaraAsli, 0.25);

        // Mutasi level tidak boleh merusak pencarian kunci di HashMap
        menaraAsli.tingkatkanLevel();
        MenaraEs kunciPencari = new MenaraEs(4, 1);
        MenaraPemanah tipeBerbedaPetakSama = new MenaraPemanah(4, 1);

        assertAll("Invarian Set dan Map berbasis equals/hashCode",
                () -> assertEquals(1, setPetak.size(), "Petak berkoordinat sama harus terdeduplikasi di Set"),
                () -> assertEquals(1, setProfil.size(), "Profil bernama sama harus terdeduplikasi di Set"),
                () -> assertEquals(1, setMelee.size(), "UnitMelee sejenis di petak sama harus terdeduplikasi"),
                () -> assertEquals(0.25, chargeMap.get(kunciPencari),
                        "Pencarian HashMap harus tetap menemukan MenaraEs setelah naik level"),
                () -> assertFalse(chargeMap.containsKey(tipeBerbedaPetakSama),
                        "Subkelas menara berbeda tidak boleh dianggap sama")
        );
    }
}
