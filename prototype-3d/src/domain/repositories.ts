import { KonfigurasiLevel } from './entities';

export interface EntriSkor {
  profil: string;
  skor: number;
  waktu: string;
}

export interface RepositoriSkor {
  simpanSkorTertinggi(namaProfil: string, skor: number): void;
  ambilDaftarSkor(): EntriSkor[];
  resetDaftarSkor(): void;
  buatCsvSkor(): string;
}

export interface RepositoriLevel {
  simpanKonfigurasi(konfigurasi: KonfigurasiLevel): void;
  bacaKonfigurasi(kodeLevel: string): KonfigurasiLevel;
  ambilSemuaKonfigurasi(): KonfigurasiLevel[];
}

const KEY_SKOR = 'fortressguard_3d_scores_v1';
const KEY_LEVEL = 'fortressguard_3d_levels_v2';

export class RepositoriSkorLokal implements RepositoriSkor {
  public simpanSkorTertinggi(namaProfil: string, skor: number): void {
    const daftar = this.ambilDaftarSkor();
    const waktu = new Date().toISOString().slice(0, 16).replace('T', ' ');
    daftar.push({ profil: namaProfil, skor, waktu });
    daftar.sort((a, b) => b.skor - a.skor);
    localStorage.setItem(KEY_SKOR, JSON.stringify(daftar.slice(0, 10)));
  }

  public ambilDaftarSkor(): EntriSkor[] {
    try {
      const raw = localStorage.getItem(KEY_SKOR);
      if (!raw) return [];
      const parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }

  public resetDaftarSkor(): void {
    localStorage.removeItem(KEY_SKOR);
  }

  public buatCsvSkor(): string {
    const rows = ['Peringkat,Profil,Skor,Waktu'];
    this.ambilDaftarSkor().forEach((e, i) => {
      rows.push(`${i + 1},${e.profil.replace(/,/g, ' ')},${e.skor},${e.waktu}`);
    });
    return rows.join('\n');
  }
}

export class RepositoriLevelLokal implements RepositoriLevel {
  private readonly cache = new Map<string, KonfigurasiLevel>();

  constructor() {
    this.cache.set('NORMAL', new KonfigurasiLevel('NORMAL', 350, 20, 3, 5, 1.4, 1.0, 0));
    this.cache.set('HARD', new KonfigurasiLevel('HARD', 450, 20, 4, 6, 1.2, 2.5, 8));
    this.muat();
  }

  private muat(): void {
    try {
      const raw = localStorage.getItem(KEY_LEVEL);
      if (!raw) return;
      const arr = JSON.parse(raw) as Array<{
        kodeLevel: string;
        koinAwal: number;
        nyawaMarkasAwal: number;
        jumlahGelombang: number;
        musuhPerGelombang: number;
        jedaSpawnDetik: number;
        pengaliKekuatanMusuh?: number;
        bonusSeranganAwal?: number;
      }>;
      for (const item of arr) {
        if (item.kodeLevel !== 'NORMAL' && item.kodeLevel !== 'HARD') continue;
        this.cache.set(
          item.kodeLevel,
          new KonfigurasiLevel(
            item.kodeLevel,
            item.koinAwal,
            item.nyawaMarkasAwal,
            item.jumlahGelombang,
            item.musuhPerGelombang,
            item.jedaSpawnDetik,
            item.pengaliKekuatanMusuh ?? (item.kodeLevel === 'HARD' ? 2.5 : 1.0),
            item.bonusSeranganAwal ?? (item.kodeLevel === 'HARD' ? 8 : 0)
          )
        );
      }
    } catch {
      // Pertahankan konfigurasi default NORMAL & HARD bila localStorage tidak valid
    }
  }

  private tulis(): void {
    const arr = Array.from(this.cache.values()).map((k) => ({
      kodeLevel: k.getKodeLevel(),
      koinAwal: k.getKoinAwal(),
      nyawaMarkasAwal: k.getNyawaMarkasAwal(),
      jumlahGelombang: k.getJumlahGelombang(),
      musuhPerGelombang: k.getMusuhPerGelombang(),
      jedaSpawnDetik: k.getJedaSpawnDetik(),
      pengaliKekuatanMusuh: k.getPengaliKekuatanMusuh(),
      bonusSeranganAwal: k.getBonusSeranganAwal(),
    }));
    localStorage.setItem(KEY_LEVEL, JSON.stringify(arr));
  }

  public simpanKonfigurasi(konfigurasi: KonfigurasiLevel): void {
    this.cache.set(konfigurasi.getKodeLevel(), konfigurasi);
    this.tulis();
  }

  public bacaKonfigurasi(kodeLevel: string): KonfigurasiLevel {
    return (
      this.cache.get(kodeLevel) ??
      (kodeLevel.toUpperCase() === 'HARD'
        ? new KonfigurasiLevel('HARD', 450, 20, 4, 6, 1.2, 2.5, 8)
        : new KonfigurasiLevel('NORMAL', 350, 20, 3, 5, 1.4, 1.0, 0))
    );
  }

  public ambilSemuaKonfigurasi(): KonfigurasiLevel[] {
    return Array.from(this.cache.values());
  }
}
