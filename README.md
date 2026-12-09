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

