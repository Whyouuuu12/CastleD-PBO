# FortressGuard (Implementasi & Pengujian PBO v4 - SOLID, Generics, Exception, JUnit 5)

Game Tower Defense luring berbasis Java (JDK 21) dengan arsitektur berlapis (`ui`, `service`, `repository`, `model`, `strategy`, `exception`) sesuai Rancangan v2, Implementasi v3, dan Pengujian v4 (Pertemuan 12).

## Prasyarat
- Java Development Kit (JDK) 21 LTS (`java` dan `javac` tersedia di `PATH`).

## Cara Menjalankan

### 1. Menjalankan Seluruh Tes JUnit 5 (v4)
```powershell
.\gradlew.bat test --no-daemon
```
Laporan hasil pengujian HTML otomatis tersedia di `build/reports/tests/test/index.html`.

### 2. Mode Konsol (Verifikasi Alur Model -> Service -> Repository Generik & Exception lewat `App.java`)
```powershell
.\run.bat --cli-verify
```

### 3. Mode Desktop 2D (Java Swing)
```powershell
.\run.bat
```

### 4. Mode Desktop True 3D (Java LibGDX + `gdx-gltf`)
```powershell
.\run-java-3d.bat
```

### 5. Mode Web 3D (Three.js + Vite)
```powershell
.\run-3d.bat
```

## Pemenuhan Komponen Pertemuan 12 (Rilis v4)

1. **Paket `id.ac.kampus.fortressguard.exception` & Penanganan Tanpa `catch` Kosong**:
   - Induk exception bisnis: `FortressGuardException` (`kodeError`).
   - Tiga turunan spesifik: `SumberDayaTidakCukupException` (`FG-KOIN-KURANG`), `PenempatanTidakValidException` (`FG-PETAK-INVALID`), dan `KonfigurasiTidakValidException` (`FG-KONFIG-INVALID`).
   - Seluruh blok `catch` di lapisan `service`, `repository`, dan `ui` mencatat pesan kesalahan atau menulis log melalui `java.util.logging.Logger` (tanpa blok `catch` kosong).

2. **Generics (`Repository<T, ID>`) & Koleksi (`equals` / `hashCode`)**:
   - Antarmuka generik `Repository<T, ID>` menyatukan `RepositoriLevel` (`Repository<KonfigurasiLevel, String>`) dan `RepositoriSkor` (`Repository<RekorSkor, String>`).
   - Kelas model yang disimpan dalam `Set` atau dijadikan kunci `Map` (`Petak`, `Menara`, `UnitMelee`, `KonfigurasiLevel`, `ProfilPemain`, `RekorSkor`) mengimplementasikan `equals()` dan `hashCode()` berbasis atribut identitas imutabel (`final`).

3. **Rancangan Partisi Ekuivalensi (EP), Nilai Batas (BVA), & Pengujian JUnit 5**:
   - `LayananPermainanExceptionTest`: Uji batas minimum koin (`50` vs `49`/`50 < 70`), validasi medan petak, duplikasi petak, dan batas koordinat luar peta via `@ParameterizedTest`, `assertThrows`, dan `assertAll`.
   - `KonfigurasiDanStrategiParameterizedTest`: `@ParameterizedTest` nilai batas `KonfigurasiLevel` (`koin >= 50`, `nyawa >= 1`, `gelombang >= 1`, `musuh >= 1`, `jeda >= 0.30`), lonjakan kecepatan `Gelombang` kelipatan 3, serta batas radius splash `SeranganMeriamArea` (`1.8`).
   - `GenericsRepositoryDanCollectionTest`: Uji polimorfisme `Repository<T, ID>` serta invarian `Set` dan `HashMap` saat status objek berubah.
   - `FortressGuardIntegrationTest`: 3 uji integrasi lintas modul (`LayananPermainan` + `RepositoriSkorMemori` + `Gelombang` + `Proyektil`, persistensi disk `RepositoriLevelJson` + ekspor CSV `RepositoriSkorJson` dengan `@TempDir`, dan siklus pembersihan `UnitMelee` gugur pada `Set<Petak>`).
   - `FortressGuardV3Test`: Migrasi penuh seluruh skenario fitur v3 ke JUnit 5.

## Alur Kolaborasi Issue, Branch `fix/...`, PR, & Tag Rilis `v4`

1. **ArmandoFirlian** (`fix/custom-exception-handling`):
   - Buat Issue terkait validasi exception domain (termasuk batas maksimum Lv.5) & pembersihan blok `catch` kosong.
   - Upload paket `exception/*` (`FortressGuardException`, `SumberDayaTidakCukupException`, `PenempatanTidakValidException`, `KonfigurasiTidakValidException`, `BatasLevelMaksimumException`), `LayananPermainan.java`, `TemaFortress.java`, `LevelEditorController.java`, `MenuUtamaView.java`, `GamePanel2D.java`, `App.java`, `LayananPermainanExceptionTest.java`, serta UI Java 3D (`App3D.java`, `AssetManagerJava3D.java`, `CrystalFrostVfx3D.java`, `Fortress3DScreen.java`).
   - Buat PR ke `main` dengan Reviewer **Wahyu**.
2. **Muhamad Safiul Rifki** (`fix/generic-repository-equals-hashcode`):
   - Buat Issue terkait kontrak generik `Repository<T, ID>`, level `NORMAL`/`HARD` (2.5x musuh), & konsistensi `equals`/`hashCode` pada `Set`/`Map`.
   - Upload `Repository.java`, `RekorSkor.java`, `RepositoriLevel*.java`, `RepositoriSkor*.java`, `Petak.java`, `PetaPermainan.java`, `KonfigurasiLevel.java`, `ProfilPemain.java`, `Musuh.java`, `SesiPermainan.java`, `LayananLevelKustom.java`, `data/waves_config.json`, `GenericsRepositoryDanCollectionTest.java`, dan `README.md`.
   - Buat PR ke `main` dengan Reviewer **ArmandoFirlian**.
3. **Wahyu** (`fix/junit5-bva-integration-tests`):
   - Buat Issue terkait migrasi JUnit 5, uji nilai batas `@ParameterizedTest`, batas `Lv.5` & `equals`/`hashCode` hierarki `Menara` & `UnitMelee`, serta uji integrasi v4.
   - Upload `build.gradle`, `settings.gradle`, `gradlew.bat`, `gradle/`, `Menara.java`, `MenaraEs.java`, `MenaraMeriam.java`, `UnitMelee.java`, `KonfigurasiDanStrategiParameterizedTest.java`, `FortressGuardIntegrationTest.java`, dan `FortressGuardV3Test.java`.
   - Buat PR ke `main` dengan Reviewer **Muhamad Safiul Rifki**.
4. Setelah ketiga PR di-review dan di-merge ke `main`, jalankan `.\gradlew.bat test` hingga hijau lalu buat tag rilis `v4` (`git tag -a v4 -m "Rilis FortressGuard v4 - Pertemuan 12"`).
