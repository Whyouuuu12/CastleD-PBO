import {
  DapatDiserang,
  MusuhTarget,
  SeranganEsLambat,
  SeranganMeriamArea,
  SeranganPanah,
  StrategiSerangan,
} from './contracts';

let nextId = 1;

export class ProfilPemain {
  private readonly namaProfil: string;
  private skorTertinggiLokal: number = 0;
  private levelTerbuka: number = 1;

  constructor(namaProfil: string) {
    const bersih = namaProfil.trim();
    if (!bersih) throw new Error('Nama profil tidak boleh kosong');
    this.namaProfil = bersih;
  }

  public getNamaProfil(): string { return this.namaProfil; }
  public getSkorTertinggiLokal(): number { return this.skorTertinggiLokal; }
  public getLevelTerbuka(): number { return this.levelTerbuka; }
  public catatRekorSkorBaru(skor: number): void {
    if (skor > this.skorTertinggiLokal) this.skorTertinggiLokal = skor;
  }
  public bukaLevelBerikutnya(): void { this.levelTerbuka++; }
}

export class KonfigurasiLevel {
  private readonly kodeLevel: string;
  private koinAwal: number;
  private nyawaMarkasAwal: number;
  private jumlahGelombang: number;
  private musuhPerGelombang: number;
  private jedaSpawnDetik: number;

  constructor(
    kodeLevel: string,
    koinAwal: number,
    nyawaMarkasAwal: number,
    jumlahGelombang: number,
    musuhPerGelombang = 5,
    jedaSpawnDetik = 1.35
  ) {
    this.kodeLevel = kodeLevel;
    this.koinAwal = Math.max(50, koinAwal);
    this.nyawaMarkasAwal = Math.max(1, nyawaMarkasAwal);
    this.jumlahGelombang = Math.max(1, jumlahGelombang);
    this.musuhPerGelombang = Math.max(1, musuhPerGelombang);
    this.jedaSpawnDetik = Math.max(0.3, jedaSpawnDetik);
  }

  public getKodeLevel(): string { return this.kodeLevel; }
  public getKoinAwal(): number { return this.koinAwal; }
  public getNyawaMarkasAwal(): number { return this.nyawaMarkasAwal; }
  public getJumlahGelombang(): number { return this.jumlahGelombang; }
  public getMusuhPerGelombang(): number { return this.musuhPerGelombang; }
  public getJedaSpawnDetik(): number { return this.jedaSpawnDetik; }

  public sesuaikanParameterLengkap(
    koinBaru: number,
    nyawaBaru: number,
    gelombangBaru: number,
    musuhBaru: number,
    jedaBaru: number
  ): void {
    if (koinBaru < 50 || nyawaBaru < 1 || gelombangBaru < 1 || musuhBaru < 1 || jedaBaru < 0.3) {
      throw new Error('Parameter konfigurasi kustom tidak valid');
    }
    this.koinAwal = koinBaru;
    this.nyawaMarkasAwal = nyawaBaru;
    this.jumlahGelombang = gelombangBaru;
    this.musuhPerGelombang = musuhBaru;
    this.jedaSpawnDetik = jedaBaru;
  }
}

export class Petak {
  private readonly koordinatX: number;
  private readonly koordinatY: number;
  private readonly jalurMusuh: boolean;
  private terisiUnit = false;

  constructor(x: number, y: number, jalurMusuh: boolean) {
    this.koordinatX = x;
    this.koordinatY = y;
    this.jalurMusuh = jalurMusuh;
  }

  public getKoordinatX(): number { return this.koordinatX; }
  public getKoordinatY(): number { return this.koordinatY; }
  public isJalurMusuh(): boolean { return this.jalurMusuh; }
  public isTerisiUnit(): boolean { return this.terisiUnit; }
  public dapatDibangunMenara(): boolean { return !this.jalurMusuh && !this.terisiUnit; }
  public dapatDitempatkanMelee(): boolean { return this.jalurMusuh && !this.terisiUnit; }
  public tandaiTerisi(): void {
    if (this.terisiUnit) throw new Error('Petak sudah terisi unit');
    this.terisiUnit = true;
  }
  public kosongkanPetak(): void { this.terisiUnit = false; }
}

export class PetaPermainan {
  private readonly lebar: number;
  private readonly tinggi: number;
  private readonly daftarPetak: Petak[] = [];

  constructor(lebar: number, tinggi: number) {
    this.lebar = Math.max(3, lebar);
    this.tinggi = Math.max(3, tinggi);
    const barisJalur = Math.floor(this.tinggi / 2);
    for (let y = 0; y < this.tinggi; y++) {
      for (let x = 0; x < this.lebar; x++) {
        this.daftarPetak.push(new Petak(x, y, y === barisJalur));
      }
    }
  }

  public getLebar(): number { return this.lebar; }
  public getTinggi(): number { return this.tinggi; }
  public getBarisJalur(): number { return Math.floor(this.tinggi / 2); }
  public getDaftarPetak(): readonly Petak[] { return this.daftarPetak; }
  public cariPetak(x: number, y: number): Petak {
    const found = this.daftarPetak.find((p) => p.getKoordinatX() === x && p.getKoordinatY() === y);
    if (!found) throw new Error(`Petak di luar batas: (${x}, ${y})`);
    return found;
  }
}

export abstract class Musuh implements MusuhTarget {
  private readonly id: number = nextId++;
  private posisiX: number;
  private posisiY: number;
  private hp: number;
  private readonly hpMaks: number;
  private kecepatan: number;
  private readonly kecepatanDasar: number;
  private pengaliEvent = 1.0;
  private faktorLambat = 1.0;
  private sisaLambat = 0;
  private readonly hadiahKoin: number;
  private readonly dayaSerangMarkas: number;
  private readonly dayaSerangMelee: number;
  private sisaCooldownSerang = 0;
  private sedangDihadang = false;
  private sudahMencapaiMarkas = false;
  private hadiahDiberikan = false;

  constructor(x: number, y: number, hp: number, kecepatan: number, hadiahKoin: number, dayaMarkas: number) {
    this.posisiX = x;
    this.posisiY = y;
    this.hp = Math.max(1, hp);
    this.hpMaks = this.hp;
    this.kecepatanDasar = Math.max(0.1, kecepatan);
    this.kecepatan = this.kecepatanDasar;
    this.hadiahKoin = hadiahKoin;
    this.dayaSerangMarkas = dayaMarkas;
    this.dayaSerangMelee = Math.max(10, dayaMarkas * 10);
  }

  public getId(): number { return this.id; }
  public getPosisiX(): number { return this.posisiX; }
  public getPosisiY(): number { return this.posisiY; }
  public getHp(): number { return this.hp; }
  public getHpMaks(): number { return this.hpMaks; }
  public isHidup(): boolean { return this.hp > 0; }
  public getKecepatan(): number { return this.kecepatan; }
  public getHadiahKoin(): number { return this.hadiahKoin; }
  public getDayaSerangMarkas(): number { return this.dayaSerangMarkas; }
  public isSedangMelambat(): boolean { return this.sisaLambat > 0; }
  public isEventCepatAktif(): boolean { return this.pengaliEvent > 1.0; }
  public isSudahMencapaiMarkas(): boolean { return this.sudahMencapaiMarkas; }
  public tandaiMencapaiMarkas(): void { this.sudahMencapaiMarkas = true; }
  public isHadiahDiberikan(): boolean { return this.hadiahDiberikan; }
  public tandaiHadiahDiberikan(): void { this.hadiahDiberikan = true; }
  public aturStatusDihadang(status: boolean): void { this.sedangDihadang = status; }

  public bergerakMaju(dt: number): void {
    if (this.isHidup() && !this.sedangDihadang) {
      this.posisiX += this.kecepatan * dt;
    }
  }

  public perbaruiStatusEfek(dt: number): void {
    if (this.sisaLambat > 0) {
      this.sisaLambat = Math.max(0, this.sisaLambat - dt);
      if (this.sisaLambat === 0) {
        this.faktorLambat = 1.0;
        this.hitungKecepatan();
      }
    }
    if (this.sisaCooldownSerang > 0) {
      this.sisaCooldownSerang = Math.max(0, this.sisaCooldownSerang - dt);
    }
  }

  private hitungKecepatan(): void {
    this.kecepatan = this.kecepatanDasar * this.pengaliEvent * this.faktorLambat;
  }

  public terapkanLonjakanKecepatan(pengali: number): void {
    if (pengali > 1.0) {
      this.pengaliEvent = pengali;
      this.hitungKecepatan();
    }
  }

  public terapkanEfekLambat(faktorLambat: number, durasiDetik: number): void {
    if (faktorLambat > 0 && faktorLambat < 1 && durasiDetik > 0) {
      this.faktorLambat = Math.min(this.faktorLambat, faktorLambat);
      this.sisaLambat = Math.max(this.sisaLambat, durasiDetik);
      this.hitungKecepatan();
    }
  }

  public terimaKerusakan(jumlah: number): void {
    if (jumlah > 0) this.hp = Math.max(0, this.hp - jumlah);
  }

  public serangBalik(target: DapatDiserang): void {
    if (this.isHidup() && this.sisaCooldownSerang <= 0 && target.isHidup()) {
      target.terimaKerusakan(this.dayaSerangMelee);
      this.sisaCooldownSerang = 1.1;
    }
  }

  public abstract getTipeAsset(): 'goblin' | 'boss';
}

export class MusuhBiasa extends Musuh {
  constructor(x: number, y: number, bonusHp = 0) {
    super(x, y, 100 + bonusHp, 1.15, 15, 1);
  }
  public getTipeAsset(): 'goblin' | 'boss' { return 'goblin'; }
}

export class MusuhBos extends Musuh {
  private readonly armorBaja: number;

  constructor(x: number, y: number, armorBaja: number, bonusHp = 0) {
    super(x, y, 300 + bonusHp, 0.68, 50, 3);
    this.armorBaja = Math.max(0, armorBaja);
  }

  public getArmorBaja(): number { return this.armorBaja; }
  public override terimaKerusakan(jumlah: number): void {
    if (jumlah > 0) super.terimaKerusakan(Math.max(1, jumlah - this.armorBaja));
  }
  public getTipeAsset(): 'goblin' | 'boss' { return 'boss'; }
}

export abstract class UnitMelee implements DapatDiserang {
  private readonly id: number = nextId++;
  private readonly nama: string;
  private readonly posisiX: number;
  private readonly posisiY: number;
  private hp: number;
  private hpMaks: number;
  private dayaRusakMelee: number;
  private readonly biaya: number;
  private level = 1;
  private sisaCooldown = 0;
  private readonly jedaSerang: number;

  constructor(nama: string, x: number, y: number, hp: number, dmg: number, biaya: number, jedaSerang: number) {
    this.nama = nama;
    this.posisiX = x;
    this.posisiY = y;
    this.hp = hp;
    this.hpMaks = hp;
    this.dayaRusakMelee = dmg;
    this.biaya = biaya;
    this.jedaSerang = jedaSerang;
  }

  public getId(): number { return this.id; }
  public getNama(): string { return this.nama; }
  public getPosisiX(): number { return this.posisiX; }
  public getPosisiY(): number { return this.posisiY; }
  public getHp(): number { return this.hp; }
  public getHpMaks(): number { return this.hpMaks; }
  public isHidup(): boolean { return this.hp > 0; }
  public getDayaRusakMelee(): number { return this.dayaRusakMelee; }
  public getBiaya(): number { return this.biaya; }
  public getLevel(): number { return this.level; }
  public getBiayaUpgrade(): number { return 40 + this.level * 25; }
  public getKapasitasHadangEfektif(): number { return 1; }

  public kurangiCooldown(dt: number): void {
    if (this.sisaCooldown > 0) this.sisaCooldown = Math.max(0, this.sisaCooldown - dt);
  }
  public siapBertarung(): boolean { return this.isHidup() && this.sisaCooldown <= 0; }
  protected resetCooldown(): void { this.sisaCooldown = this.jedaSerang; }

  public tingkatkanLevel(): void {
    this.level++;
    this.dayaRusakMelee += 10;
    this.hpMaks += 40;
    this.hp = Math.min(this.hpMaks, this.hp + 40);
  }

  public terimaKerusakan(jumlah: number): void {
    if (jumlah > 0) this.hp = Math.max(0, this.hp - jumlah);
  }

  public abstract bertarung(target: Musuh): void;
  public abstract getTipeAsset(): 'knight' | 'shield';
}

export class KsatriaPedang extends UnitMelee {
  private readonly peluangKritikal = 0.3;

  constructor(x: number, y: number) {
    super('Ksatria Pedang', x, y, 160, 30, 60, 0.75);
  }

  public getPeluangKritikal(): number { return this.peluangKritikal; }

  public bertarung(target: Musuh): void {
    if (this.isHidup() && target.isHidup()) {
      const krit = Math.random() < this.peluangKritikal;
      target.terimaKerusakan(krit ? this.getDayaRusakMelee() * 2 : this.getDayaRusakMelee());
      this.resetCooldown();
    }
  }

  public getTipeAsset(): 'knight' | 'shield' { return 'knight'; }
}

export class PenjagaPerisai extends UnitMelee {
  private readonly armorPerisai = 8;
  private readonly kapasitasHadang = 3;

  constructor(x: number, y: number) {
    super('Penjaga Perisai', x, y, 300, 15, 80, 1.0);
  }

  public getArmorPerisai(): number { return this.armorPerisai; }
  public override getKapasitasHadangEfektif(): number { return this.kapasitasHadang; }

  public override terimaKerusakan(jumlah: number): void {
    if (jumlah > 0) super.terimaKerusakan(Math.max(1, jumlah - this.armorPerisai));
  }

  public bertarung(target: Musuh): void {
    if (this.isHidup() && target.isHidup()) {
      target.terimaKerusakan(this.getDayaRusakMelee());
      this.resetCooldown();
    }
  }

  public getTipeAsset(): 'knight' | 'shield' { return 'shield'; }
}

export abstract class Menara {
  private readonly id: number = nextId++;
  private readonly nama: string;
  private readonly posisiX: number;
  private readonly posisiY: number;
  private readonly biaya: number;
  private totalInvestasi: number;
  private dayaRusak: number;
  private jangkauan: number;
  private level = 1;
  private readonly jedaTembak: number;
  private sisaCooldown = 0;
  private readonly strategiSerangan: StrategiSerangan;

  constructor(
    nama: string,
    x: number,
    y: number,
    biaya: number,
    dmg: number,
    rng: number,
    jedaTembak: number,
    strategi: StrategiSerangan
  ) {
    this.nama = nama;
    this.posisiX = x;
    this.posisiY = y;
    this.biaya = biaya;
    this.totalInvestasi = biaya;
    this.dayaRusak = dmg;
    this.jangkauan = rng;
    this.jedaTembak = jedaTembak;
    this.strategiSerangan = strategi;
  }

  public getId(): number { return this.id; }
  public getNama(): string { return this.nama; }
  public getPosisiX(): number { return this.posisiX; }
  public getPosisiY(): number { return this.posisiY; }
  public getBiaya(): number { return this.biaya; }
  public getDayaRusak(): number { return this.dayaRusak; }
  public getJangkauan(): number { return this.jangkauan; }
  public getLevel(): number { return this.level; }
  public getStrategiSerangan(): StrategiSerangan { return this.strategiSerangan; }
  public getBiayaUpgrade(): number { return 35 + this.level * 25; }
  public hitungHargaJual(): number { return Math.round(this.totalInvestasi * 0.65); }

  public kurangiCooldown(dt: number): void {
    if (this.sisaCooldown > 0) this.sisaCooldown = Math.max(0, this.sisaCooldown - dt);
  }
  public siapMenembak(): boolean { return this.sisaCooldown <= 0; }
  public resetCooldown(): void { this.sisaCooldown = this.jedaTembak; }

  public serang(targetUtama: DapatDiserang, semuaMusuh: MusuhTarget[]): void {
    this.strategiSerangan.lancarkanSerangan(targetUtama, semuaMusuh, this.dayaRusak);
  }

  public tingkatkanLevel(): void {
    this.totalInvestasi += this.getBiayaUpgrade();
    this.level++;
    this.dayaRusak += 12;
    this.jangkauan += 0.5;
  }

  public abstract getTipeAsset(): 'archer' | 'cannon' | 'ice';
}

export class MenaraPemanah extends Menara {
  constructor(x: number, y: number) {
    super('Menara Pemanah', x, y, 50, 25, 3.5, 0.75, new SeranganPanah(5));
  }
  public getTipeAsset(): 'archer' | 'cannon' | 'ice' { return 'archer'; }
}

export class MenaraMeriam extends Menara {
  constructor(x: number, y: number) {
    super('Menara Meriam', x, y, 80, 40, 2.5, 1.55, new SeranganMeriamArea(1.8));
  }
  public getTipeAsset(): 'archer' | 'cannon' | 'ice' { return 'cannon'; }
}

export class MenaraEs extends Menara {
  constructor(x: number, y: number) {
    super('Menara Es', x, y, 70, 15, 3.0, 1.15, new SeranganEsLambat(0.5, 3));
  }
  public getTipeAsset(): 'archer' | 'cannon' | 'ice' { return 'ice'; }
}

export class Proyektil {
  private readonly id: number = nextId++;
  private x: number;
  private y: number;
  private readonly spd: number;
  private readonly target: Musuh;
  private readonly sumber: Menara;
  private aktif = true;

  constructor(x: number, y: number, spd: number, target: Musuh, sumber: Menara) {
    this.x = x;
    this.y = y;
    this.spd = spd;
    this.target = target;
    this.sumber = sumber;
  }

  public getId(): number { return this.id; }
  public getX(): number { return this.x; }
  public getY(): number { return this.y; }
  public getSumber(): Menara { return this.sumber; }
  public isAktif(): boolean { return this.aktif; }

  public perbarui(dt: number, semuaMusuh: Musuh[]): boolean {
    if (!this.aktif || !this.target.isHidup()) {
      this.aktif = false;
      return false;
    }
    const dx = this.target.getPosisiX() - this.x;
    const dy = this.target.getPosisiY() - this.y;
    const jarak = Math.hypot(dx, dy);
    const langkah = this.spd * dt;

    if (jarak <= langkah || jarak < 0.25) {
      this.x = this.target.getPosisiX();
      this.y = this.target.getPosisiY();
      this.sumber.serang(this.target, semuaMusuh);
      this.aktif = false;
      return true;
    }
    this.x += (dx / jarak) * langkah;
    this.y += (dy / jarak) * langkah;
    return false;
  }
}

export class Gelombang {
  private readonly nomorGelombang: number;
  private readonly eventCepatAktif: boolean;
  private readonly pengaliKecepatan = 1.5;
  private readonly daftarMusuh: Musuh[] = [];

  constructor(nomor: number) {
    this.nomorGelombang = Math.max(1, nomor);
    this.eventCepatAktif = this.nomorGelombang % 3 === 0;
  }

  public tambahMusuh(m: Musuh): void { this.daftarMusuh.push(m); }
  public picuEventKecepatan(): void {
    if (this.eventCepatAktif) {
      for (const m of this.daftarMusuh) m.terapkanLonjakanKecepatan(this.pengaliKecepatan);
    }
  }
  public getNomorGelombang(): number { return this.nomorGelombang; }
  public isEventCepatAktif(): boolean { return this.eventCepatAktif; }
  public getDaftarMusuh(): readonly Musuh[] { return this.daftarMusuh; }
}

export class SesiPermainan {
  private readonly profilPemain: ProfilPemain;
  private readonly konfigurasi: KonfigurasiLevel;
  private readonly petaPermainan: PetaPermainan;
  private readonly daftarGelombang: Gelombang[] = [];
  private readonly daftarMenara: Menara[] = [];
  private readonly daftarUnitMelee: UnitMelee[] = [];
  private koin: number;
  private nyawaMarkas: number;
  private readonly nyawaMarkasMaks: number;
  private skor = 0;
  private musuhDikalahkan = 0;
  private indeksGelombangAktif = 0;

  constructor(profil: ProfilPemain, konfig: KonfigurasiLevel) {
    this.profilPemain = profil;
    this.konfigurasi = konfig;
    this.koin = konfig.getKoinAwal();
    this.nyawaMarkas = konfig.getNyawaMarkasAwal();
    this.nyawaMarkasMaks = konfig.getNyawaMarkasAwal();
    this.petaPermainan = new PetaPermainan(10, 5);
    for (let i = 1; i <= konfig.getJumlahGelombang(); i++) {
      this.daftarGelombang.push(new Gelombang(i));
    }
  }

  public kurangiKoin(jml: number): void {
    if (jml <= 0 || this.koin < jml) throw new Error('Koin tidak mencukupi');
    this.koin -= jml;
  }
  public tambahKoin(jml: number): void { if (jml > 0) this.koin += jml; }
  public tambahKoinDanSkor(koin: number, skor: number): void {
    if (koin > 0) this.koin += koin;
    if (skor > 0) this.skor += skor;
  }
  public catatMusuhDikalahkan(): void { this.musuhDikalahkan++; }
  public kurangiNyawaMarkas(daya: number): void {
    if (daya > 0) this.nyawaMarkas = Math.max(0, this.nyawaMarkas - daya);
  }
  public simpanMenara(m: Menara): void { this.daftarMenara.push(m); }
  public hapusMenara(m: Menara): boolean {
    const idx = this.daftarMenara.indexOf(m);
    if (idx < 0) return false;
    this.daftarMenara.splice(idx, 1);
    return true;
  }
  public simpanUnitMelee(u: UnitMelee): void { this.daftarUnitMelee.push(u); }
  public bersihkanUnitMeleeGugur(): UnitMelee[] {
    const gugur: UnitMelee[] = [];
    for (let i = this.daftarUnitMelee.length - 1; i >= 0; i--) {
      if (!this.daftarUnitMelee[i].isHidup()) {
        gugur.push(this.daftarUnitMelee[i]);
        this.daftarUnitMelee.splice(i, 1);
      }
    }
    return gugur;
  }
  public majuKeGelombangBerikutnya(): void {
    if (this.indeksGelombangAktif < this.daftarGelombang.length) this.indeksGelombangAktif++;
  }
  public isKalah(): boolean { return this.nyawaMarkas <= 0; }
  public isSemuaGelombangSelesai(): boolean { return this.indeksGelombangAktif >= this.daftarGelombang.length; }
  public hitungSkorAkhir(): number { return this.skor + this.nyawaMarkas * 25 + Math.floor(this.koin / 2); }

  public getProfilPemain(): ProfilPemain { return this.profilPemain; }
  public getKonfigurasi(): KonfigurasiLevel { return this.konfigurasi; }
  public getPetaPermainan(): PetaPermainan { return this.petaPermainan; }
  public getDaftarGelombang(): readonly Gelombang[] { return this.daftarGelombang; }
  public getDaftarMenara(): readonly Menara[] { return this.daftarMenara; }
  public getDaftarUnitMelee(): readonly UnitMelee[] { return this.daftarUnitMelee; }
  public getKoin(): number { return this.koin; }
  public getNyawaMarkas(): number { return this.nyawaMarkas; }
  public getNyawaMarkasMaks(): number { return this.nyawaMarkasMaks; }
  public getSkor(): number { return this.skor; }
  public getMusuhDikalahkan(): number { return this.musuhDikalahkan; }
  public getIndeksGelombangAktif(): number { return this.indeksGelombangAktif; }
}
