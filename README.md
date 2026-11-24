# FortressGuard (Implementasi PBO v3 - SOLID)

Game Tower Defense luring berbasis Java (JDK 21) yang mengimplementasikan arsitektur berlapis 4 tingkat (`ui`, `service`, `repository`, `model` + `strategy`) sesuai Rancangan v2 & Implementasi v3.

## Prasyarat
- Java Development Kit (JDK) 17 atau 21 LTS (`java` & `javac` tersedia di `PATH`).

## Cara Menjalankan

### 1. Mode Konsol (Verifikasi Alur Model -> Service lewat `App.java`)
```powershell
.\run.bat --cli-verify
```

### 2. Menjalankan Kode Uji Skenario v3 (Berhasil & Gagal per Fitur)
```powershell
New-Item -ItemType Directory -Force -Path "out", "out-test" | Out-Null
$mainFiles = Get-ChildItem -Path "src\main\java" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $mainFiles
javac -encoding UTF-8 -cp out -d out-test "src\test\java\id\ac\kampus\fortressguard\FortressGuardV3Test.java"
java -cp "out;out-test" id.ac.kampus.fortressguard.FortressGuardV3Test
```

### 3. Mode Desktop 2D (Java Swing)
```powershell
.\run.bat
```

### 4. Mode Desktop True 3D (Java LibGDX + `gdx-gltf`)
```powershell
.\run-java-3d.bat
```

## Struktur Package Utama
- `id.ac.kampus.fortressguard.model`: Entitas domain (`SesiPermainan`, `PetaPermainan`, `Petak`, `Gelombang`, `Menara` + 3 subkelas, `UnitMelee` + 2 subkelas, `Musuh` + 2 subkelas, `Proyektil`, `DapatDiserang`, `DapatDiperlambat`).
- `id.ac.kampus.fortressguard.strategy`: Pola Strategy (`StrategiSerangan`, `SeranganPanah`, `SeranganMeriamArea`, `SeranganEsLambat`).
- `id.ac.kampus.fortressguard.repository`: Abstraksi & implementasi penyimpanan lokal JSON/CSV dan Memori (`RepositoriSkor`, `RepositoriLevel`).
- `id.ac.kampus.fortressguard.service`: Logika bisnis (`LayananPermainan`, `LayananLevelKustom`).
- `id.ac.kampus.fortressguard.ui`: Antarmuka Swing 2D (`MenuUtamaView`, `GamePanel2D`, `LevelEditorController`).
- `id.ac.kampus.fortressguard.App`: Composition Root (Dependency Injection & titik masuk konsol/GUI).
