export interface DapatDiserang {
  terimaKerusakan(jumlah: number): void;
  isHidup(): boolean;
  getHp(): number;
}

export interface DapatDiperlambat {
  terapkanEfekLambat(faktorLambat: number, durasiDetik: number): void;
}

export interface MusuhTarget extends DapatDiserang, DapatDiperlambat {
  getPosisiX(): number;
  getPosisiY(): number;
}

export interface StrategiSerangan {
  lancarkanSerangan(targetUtama: DapatDiserang, semuaMusuh: MusuhTarget[], dayaRusak: number): void;
  getDeskripsiStrategi(): string;
}

export class SeranganPanah implements StrategiSerangan {
  private readonly bonusTusukan: number;

  constructor(bonusTusukan: number) {
    this.bonusTusukan = Math.max(0, bonusTusukan);
  }

  public getBonusTusukan(): number {
    return this.bonusTusukan;
  }

  public lancarkanSerangan(targetUtama: DapatDiserang, _semuaMusuh: MusuhTarget[], dayaRusak: number): void {
    if (targetUtama && targetUtama.isHidup()) {
      targetUtama.terimaKerusakan(dayaRusak + this.bonusTusukan);
    }
  }

  public getDeskripsiStrategi(): string {
    return `Panah Tunggal (+Bonus ${this.bonusTusukan})`;
  }
}

export class SeranganMeriamArea implements StrategiSerangan {
  private readonly radiusArea: number;

  constructor(radiusArea: number) {
    this.radiusArea = Math.max(1.0, radiusArea);
  }

  public getRadiusArea(): number {
    return this.radiusArea;
  }

  public lancarkanSerangan(targetUtama: DapatDiserang, semuaMusuh: MusuhTarget[], dayaRusak: number): void {
    if (targetUtama && targetUtama.isHidup()) {
      targetUtama.terimaKerusakan(dayaRusak);
    }
    const splash = Math.max(1, Math.floor(dayaRusak / 2));
    const pusat = targetUtama as Partial<MusuhTarget>;
    const punyaPosisi = typeof pusat.getPosisiX === 'function' && typeof pusat.getPosisiY === 'function';
    const px = punyaPosisi ? pusat.getPosisiX!() : 0;
    const py = punyaPosisi ? pusat.getPosisiY!() : 0;

    for (const m of semuaMusuh) {
      if (m !== targetUtama && m.isHidup()) {
        if (!punyaPosisi || Math.hypot(m.getPosisiX() - px, m.getPosisiY() - py) <= this.radiusArea) {
          m.terimaKerusakan(splash);
        }
      }
    }
  }

  public getDeskripsiStrategi(): string {
    return `Ledakan Area (Radius ${this.radiusArea.toFixed(1)})`;
  }
}

export class SeranganEsLambat implements StrategiSerangan {
  private readonly faktorLambat: number;
  private readonly durasiDetik: number;

  constructor(faktorLambat: number, durasiDetik: number) {
    this.faktorLambat = faktorLambat > 0 && faktorLambat < 1 ? faktorLambat : 0.5;
    this.durasiDetik = Math.max(1, durasiDetik);
  }

  public lancarkanSerangan(targetUtama: DapatDiserang, _semuaMusuh: MusuhTarget[], dayaRusak: number): void {
    if (targetUtama && targetUtama.isHidup()) {
      targetUtama.terimaKerusakan(dayaRusak);
      const lambat = targetUtama as Partial<DapatDiperlambat>;
      if (typeof lambat.terapkanEfekLambat === 'function') {
        lambat.terapkanEfekLambat(this.faktorLambat, this.durasiDetik);
      }
    }
  }

  public getDeskripsiStrategi(): string {
    return `Efek Es Lambat (${Math.round(this.faktorLambat * 100)}%, ${this.durasiDetik}d)`;
  }
}
