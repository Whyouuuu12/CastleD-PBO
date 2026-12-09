import { KonfigurasiLevel, Menara, SesiPermainan, UnitMelee } from './entities';
import { EntriSkor, RepositoriLevel, RepositoriSkor } from './repositories';

export class LayananPermainan {
  private readonly repositoriSkor: RepositoriSkor;

  constructor(repositoriSkor: RepositoriSkor) {
    this.repositoriSkor = repositoriSkor;
  }

  public bangunMenaraPadaPeta(sesi: SesiPermainan, menara: Menara): boolean {
    const petak = sesi.getPetaPermainan().cariPetak(menara.getPosisiX(), menara.getPosisiY());
    if (!petak.dapatDibangunMenara() || sesi.getKoin() < menara.getBiaya()) return false;
    sesi.kurangiKoin(menara.getBiaya());
    petak.tandaiTerisi();
    sesi.simpanMenara(menara);
    return true;
  }

  public tempatkanUnitMeleePadaJalur(sesi: SesiPermainan, unit: UnitMelee): boolean {
    const petak = sesi.getPetaPermainan().cariPetak(unit.getPosisiX(), unit.getPosisiY());
    if (!petak.dapatDitempatkanMelee() || sesi.getKoin() < unit.getBiaya()) return false;
    sesi.kurangiKoin(unit.getBiaya());
    petak.tandaiTerisi();
    sesi.simpanUnitMelee(unit);
    return true;
  }

  public upgradeMenara(sesi: SesiPermainan, menara: Menara, biayaUpgrade: number): boolean {
    if (menara.sudahLevelMaks() || sesi.getKoin() < biayaUpgrade) return false;
    sesi.kurangiKoin(biayaUpgrade);
    menara.tingkatkanLevel();
    return true;
  }

  public jualMenara(sesi: SesiPermainan, menara: Menara): boolean {
    if (!sesi.hapusMenara(menara)) return false;
    sesi.tambahKoin(menara.hitungHargaJual());
    sesi.getPetaPermainan().cariPetak(menara.getPosisiX(), menara.getPosisiY()).kosongkanPetak();
    return true;
  }

  public upgradeUnitMelee(sesi: SesiPermainan, unit: UnitMelee, biayaUpgrade: number): boolean {
    if (!unit.isHidup() || unit.sudahLevelMaks() || sesi.getKoin() < biayaUpgrade) return false;
    sesi.kurangiKoin(biayaUpgrade);
    unit.tingkatkanLevel();
    return true;
  }

  public bersihkanUnitGugurDariPeta(sesi: SesiPermainan): void {
    const gugur = sesi.bersihkanUnitMeleeGugur();
    for (const u of gugur) {
      sesi.getPetaPermainan().cariPetak(u.getPosisiX(), u.getPosisiY()).kosongkanPetak();
    }
  }

  public akhiriSesiDanSimpanSkor(sesi: SesiPermainan): void {
    const skorAkhir = sesi.hitungSkorAkhir();
    sesi.getProfilPemain().catatRekorSkorBaru(skorAkhir);
    this.repositoriSkor.simpanSkorTertinggi(sesi.getProfilPemain().getNamaProfil(), skorAkhir);
  }

  public ambilDaftarSkor(): EntriSkor[] { return this.repositoriSkor.ambilDaftarSkor(); }
  public resetDaftarSkor(): void { this.repositoriSkor.resetDaftarSkor(); }
  public buatCsvSkor(): string { return this.repositoriSkor.buatCsvSkor(); }
}

export class LayananLevelKustom {
  private readonly repositoriLevel: RepositoriLevel;

  constructor(repositoriLevel: RepositoriLevel) {
    this.repositoriLevel = repositoriLevel;
  }

  public muatKonfigurasiDefault(kode: string): KonfigurasiLevel {
    return this.repositoriLevel.bacaKonfigurasi(kode);
  }

  public ambilSemuaLevel(): KonfigurasiLevel[] {
    return this.repositoriLevel.ambilSemuaKonfigurasi();
  }

  public perbaruiKonfigurasiLengkap(
    konfig: KonfigurasiLevel,
    koin: number,
    nyawa: number,
    gelombang: number,
    musuhPerGel: number,
    jeda: number,
    bonusAttAwal = konfig.getBonusSeranganAwal()
  ): void {
    konfig.sesuaikanParameterLengkap(koin, nyawa, gelombang, musuhPerGel, jeda, bonusAttAwal);
    this.repositoriLevel.simpanKonfigurasi(konfig);
  }
}
