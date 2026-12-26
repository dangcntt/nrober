package boss.Boss_Manager;

import boss.Android.Android13;
import boss.Android.Android14;
import boss.Android.Android15;
import boss.Android.Android19;
import boss.Android.DrKore;
import boss.Android.KingKong;
import boss.Android.Pic;
import boss.Android.Poc;
import boss.Black_Goku.BlackGoku;
import boss.Boss;
import boss.BossID;
import boss.Boss_mini.AnTrom;
import boss.Boss_mini.Odo;
import boss.Boss_mini.RongNhi;
import boss.Boss_mini.SoiHecQuyn;
import boss.Boss_mini.Virut;
import boss.Broly.Broly;
import boss.Cell.SieuBoHung;
import boss.Cell.XENCON1;
import boss.Cell.XENCON2;
import boss.Cell.XENCON3;
import boss.Cell.XENCON4;
import boss.Cell.XENCON5;
import boss.Cell.XENCON6;
import boss.Cell.XENCON7;
import boss.Cell.XenBoHung;
import boss.Cold.Cooler;
import boss.trai_dat.BIDO;
import boss.trai_dat.BOJACK;
import boss.trai_dat.BUJIN;
import boss.trai_dat.KOGU;
import boss.trai_dat.SUPER_BOJACK;
import boss.trai_dat.ZANGYA;
import boss.Frieza.Fide;
import boss.Golden_fireza.DeathBeam1;
import boss.Golden_fireza.DeathBeam2;
import boss.Golden_fireza.DeathBeam3;
import boss.Golden_fireza.DeathBeam4;
import boss.Golden_fireza.DeathBeam5;
import boss.Golden_fireza.GoldenFrieza;
import boss.MajinBuu_12h.BuiBui;
import boss.MajinBuu_12h.BuiBui2;
import boss.MajinBuu_12h.Cadic;
import boss.MajinBuu_12h.Drabura;
import boss.MajinBuu_12h.Drabura2;
import boss.MajinBuu_12h.Drabura3;
import boss.MajinBuu_12h.Goku;
import boss.MajinBuu_12h.Mabu;
import boss.MajinBuu_12h.Yacon;
import boss.MajinBuu_14h.Mabu2H;
import boss.MajinBuu_14h.SuperBu;
import boss.tieu_doi_sat_thu_namek.SO1_NM;
import boss.tieu_doi_sat_thu_namek.SO2_NM;
import boss.tieu_doi_sat_thu_namek.SO3_NM;
import boss.tieu_doi_sat_thu_namek.SO4_NM;
import boss.tieu_doi_sat_thu_namek.TDT_NM;
import boss.Nappa.Kuku;
import boss.Nappa.MapDauDinh;
import boss.Nappa.Rambo;
import boss.tieu_doi_sat_thu.SO1;
import boss.tieu_doi_sat_thu.SO2;
import boss.tieu_doi_sat_thu.SO3;
import boss.tieu_doi_sat_thu.SO4;
import boss.tieu_doi_sat_thu.TDT;
import boss.Tau_PayPay.TaoPaiPai;
import boss.yardrat.CHIENBINH0;
import boss.yardrat.CHIENBINH1;
import boss.yardrat.CHIENBINH2;
import boss.yardrat.CHIENBINH3;
import boss.yardrat.CHIENBINH4;
import boss.yardrat.CHIENBINH5;
import boss.yardrat.DOITRUONG5;
import boss.yardrat.TANBINH0;
import boss.yardrat.TANBINH1;
import boss.yardrat.TANBINH2;
import boss.yardrat.TANBINH3;
import boss.yardrat.TANBINH4;
import boss.yardrat.TANBINH5;
import boss.yardrat.TAPSU0;
import boss.yardrat.TAPSU1;
import boss.yardrat.TAPSU2;
import boss.yardrat.TAPSU3;
import boss.yardrat.TAPSU4;
import boss.event.Halloween.BiMa;
import boss.event.Halloween.Doi;
import boss.event.Halloween.MaTroi;
import boss.event_hung_vuong.SonTinh;
import boss.event_hung_vuong.ThuyTinh;
import boss.event_trung_thu.KhiDot;
import boss.event_trung_thu.NguyetThan;
import boss.event_trung_thu.NhatThan;
import boss.event_tet.LanCon;
import boss.event_noel.OngGiaNoel;
import player.Player;
import network.Message;
import map.service.MapService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import boss.Baby.Baby;
import boss.Boss_mini.MatTroi;
import boss.Broly.SSJBroly;
import boss.cumber.Cumber;
import boss.cumber.FuNgucTu;
import boss.cay_vu_tru.BossJanemba;
import boss.cay_vu_tru.DarkKingFu;
import boss.expansion.BrolySuperBoss;
import boss.expansion.GogetaUIEgoBoss;
import boss.expansion.UltimateHearts;
import boss.expansion.VegitoUltraEgoBoss;
import boss.heeters.HeeterElec;
import boss.heeters.HeeterGas;
import boss.heeters.HeeterMaki;
import boss.heeters.HeeterOil;
import boss.red_ribbon.BlackFide;
import boss.red_ribbon.CellMax;
import boss.red_ribbon.Gamma1;
import boss.red_ribbon.Gamma2;
import boss.event_noel.ChiChiTuanLoc;
import boss.event_noel.GokuSanta;
import boss.event_trung_thu.ThoDaiCa;
import map.Zone;
import mob_bigboss.GauTuongCuop;
import server.Maintenance;
import server.ServerManager;
import utils.Functions;
import utils.Logger;

public class BossManager implements Runnable {

    private static BossManager instance;
    public static byte ratioReward = 10;

    public static BossManager gI() {
        if (instance == null) {
            instance = new BossManager();
        }
        return instance;
    }

    public BossManager() {
        this.bosses = new CopyOnWriteArrayList<>();
    }

    protected final List<Boss> bosses;

    public List<Boss> getBosses() {
        return this.bosses;
    }

    public void addBoss(Boss boss) {
        this.bosses.add(boss);
    }

    public void removeBoss(Boss boss) {
        this.bosses.remove(boss);
    }

    public void loadBoss() {
        this.createBoss(BossID.TIEU_DOI_TRUONG);
        this.createBoss(BossID.TIEU_DOI_TRUONG_NM);
        this.createBoss(BossID.BOJACK);
        this.createBoss(BossID.SUPER_BOJACK);
        this.createBoss(BossID.KING_KONG);
        this.createBoss(BossID.XEN_BO_HUNG, 1);
        this.createBoss(BossID.SIEU_BO_HUNG, 1);
        this.createBoss(BossID.KUKU, 5);
        this.createBoss(BossID.MAP_DAU_DINH, 5);
        this.createBoss(BossID.RAMBO, 5);
        this.createBoss(BossID.FIDE);
        this.createBoss(BossID.ANDROID_14);
        this.createBoss(BossID.DR_KORE);
        this.createBoss(BossID.CUMBER);
        this.createBoss(BossID.SSJ_BROLY, 1);
        this.createBoss(BossID.FU_NGUC_TU, 1);
        this.createBoss(BossID.HEETER_ELEC, 1);
        this.createBoss(BossID.GAMMA_1, 1);
        this.createBoss(BossID.CELL_MAX, 1);
        this.createBoss(BossID.BLACK_FIDE, 1);
        this.createBoss(BossID.JANEMBA_BOSS, 1);
        this.createBoss(BossID.DARK_KING_FU, 1);
        this.createBoss(BossID.COOLER, 1);
        this.createBoss(BossID.BLACK_GOKU, 2);
        this.createBoss(BossID.GOLDEN_FRIEZA, 1);
        this.createBoss(BossID.BABY, 2);
        // Boss MAT_TROI (SUMMER_EVENT) va Mini Boss (MINI_BOSS_EVENT) duoc quan ly boi EventManager.syncRuntime()
        // Boss Maps 193/197/200 (FEATURE_NEW_MAPS_193_200) duoc quan ly boi EventManager.syncRuntime()

    }

    public void createBoss(int bossID, int total) {
        for (int i = 0; i < total; i++) {
            createBoss(bossID);
        }
    }

    public Boss createBoss(int bossID) {
        try {
            return switch (bossID) {               
                case BossID.BROLY ->
                    new Broly();
                case BossID.TAP_SU_0 ->
                    new TAPSU0();
                case BossID.TAP_SU_1 ->
                    new TAPSU1();
                case BossID.TAP_SU_2 ->
                    new TAPSU2();
                case BossID.TAP_SU_3 ->
                    new TAPSU3();
                case BossID.TAP_SU_4 ->
                    new TAPSU4();
                case BossID.TAN_BINH_5 ->
                    new TANBINH5();
                case BossID.TAN_BINH_0 ->
                    new TANBINH0();
                case BossID.TAN_BINH_1 ->
                    new TANBINH1();
                case BossID.TAN_BINH_2 ->
                    new TANBINH2();
                case BossID.TAN_BINH_3 ->
                    new TANBINH3();
                case BossID.TAN_BINH_4 ->
                    new TANBINH4();
                case BossID.CHIEN_BINH_5 ->
                    new CHIENBINH5();
                case BossID.CHIEN_BINH_0 ->
                    new CHIENBINH0();
                case BossID.CHIEN_BINH_1 ->
                    new CHIENBINH1();
                case BossID.CHIEN_BINH_2 ->
                    new CHIENBINH2();
                case BossID.CHIEN_BINH_3 ->
                    new CHIENBINH3();
                case BossID.CHIEN_BINH_4 ->
                    new CHIENBINH4();
                case BossID.DOI_TRUONG_5 ->
                    new DOITRUONG5();
                case BossID.SO_4 ->
                    new SO4();
                case BossID.SO_3 ->
                    new SO3();
                case BossID.SO_2 ->
                    new SO2();
                case BossID.SO_1 ->
                    new SO1();
                case BossID.TIEU_DOI_TRUONG ->
                    new TDT();
                case BossID.SO_4_NM ->
                    new SO4_NM();
                case BossID.SO_3_NM ->
                    new SO3_NM();
                case BossID.SO_2_NM ->
                    new SO2_NM();
                case BossID.SO_1_NM ->
                    new SO1_NM();
                case BossID.TIEU_DOI_TRUONG_NM ->
                    new TDT_NM();
                case BossID.BUJIN ->
                    new BUJIN();
                case BossID.KOGU ->
                    new KOGU();
                case BossID.ZANGYA ->
                    new ZANGYA();
                case BossID.BIDO ->
                    new BIDO();
                case BossID.BOJACK ->
                    new BOJACK();
                case BossID.SUPER_BOJACK ->
                    new SUPER_BOJACK();
                case BossID.KUKU ->
                    new Kuku();
                case BossID.MAP_DAU_DINH ->
                    new MapDauDinh();
                case BossID.RAMBO ->
                    new Rambo();
                case BossID.TAU_PAY_PAY_DONG_NAM_KARIN ->
                    new TaoPaiPai();
                case BossID.DRABURA ->
                    new Drabura();
                case BossID.BUI_BUI ->
                    new BuiBui();
                case BossID.BUI_BUI_2 ->
                    new BuiBui2();
                case BossID.YA_CON ->
                    new Yacon();
                case BossID.DRABURA_2 ->
                    new Drabura2();
                case BossID.GOKU ->
                    new Goku();
                case BossID.CADIC ->
                    new Cadic();
                case BossID.MABU_12H ->
                    new Mabu();
                case BossID.DRABURA_3 ->
                    new Drabura3();
                case BossID.MABU ->
                    new Mabu2H();
                case BossID.SUPERBU ->
                    new SuperBu();
                case BossID.FIDE ->
                    new Fide();
                case BossID.DR_KORE ->
                    new DrKore();
                case BossID.ANDROID_19 ->
                    new Android19();
                case BossID.ANDROID_13 ->
                    new Android13();
                case BossID.ANDROID_14 ->
                    new Android14();
                case BossID.ANDROID_15 ->
                    new Android15();
                case BossID.PIC ->
                    new Pic();
                case BossID.POC ->
                    new Poc();
                case BossID.KING_KONG ->
                    new KingKong();
                case BossID.XEN_BO_HUNG ->
                    new XenBoHung();
                case BossID.SIEU_BO_HUNG ->
                    new SieuBoHung();
                case BossID.XEN_CON_1 ->
                    new XENCON1();
                case BossID.XEN_CON_2 ->
                    new XENCON2();
                case BossID.XEN_CON_3 ->
                    new XENCON3();
                case BossID.XEN_CON_4 ->
                    new XENCON4();
                case BossID.XEN_CON_5 ->
                    new XENCON5();
                case BossID.XEN_CON_6 ->
                    new XENCON6();
                case BossID.XEN_CON_7 ->
                    new XENCON7();
                case BossID.COOLER ->
                    new Cooler();
                case BossID.KHIDOT ->
                    new KhiDot();
                case BossID.NGUYETTHAN ->
                    new NguyetThan();
                case BossID.NHATTHAN ->
                    new NhatThan();
                case BossID.GOLDEN_FRIEZA ->
                    new GoldenFrieza();
                case BossID.DEATH_BEAM_1 ->
                    new DeathBeam1();
                case BossID.DEATH_BEAM_2 ->
                    new DeathBeam2();
                case BossID.DEATH_BEAM_3 ->
                    new DeathBeam3();
                case BossID.DEATH_BEAM_4 ->
                    new DeathBeam4();
                case BossID.DEATH_BEAM_5 ->
                    new DeathBeam5();
                case BossID.BIMA ->
                    new BiMa();
                case BossID.MATROI ->
                    new MaTroi();
                case BossID.DOI ->
                    new Doi();
                case BossID.ONG_GIA_NOEL ->
                    new OngGiaNoel();
                case BossID.SON_TINH ->
                    new SonTinh();
                case BossID.THUY_TINH ->
                    new ThuyTinh();
                case BossID.LAN_CON ->
                    new LanCon();
                case BossID.SOI_HEC_QUYN1 ->
                    new SoiHecQuyn();
                case BossID.O_DO1 ->
                    new Odo();
                case BossID.Virut ->
                    new Virut();
                case BossID.MAT_TROI ->
                    new MatTroi();
                case BossID.BLACK_GOKU ->
                    new BlackGoku();
                case BossID.CUMBER ->
                    new Cumber();
                case BossID.SSJ_BROLY ->
                    new SSJBroly();
                case BossID.FU_NGUC_TU ->
                    new FuNgucTu();
                case BossID.HEETER_ELEC ->
                    new HeeterElec();
                case BossID.HEETER_OIL ->
                    new HeeterOil();
                case BossID.HEETER_MAKI ->
                    new HeeterMaki();
                case BossID.HEETER_GAS ->
                    new HeeterGas();
                case BossID.GAMMA_1 ->
                    new Gamma1();
                case BossID.GAMMA_2 ->
                    new Gamma2();
                case BossID.CELL_MAX ->
                    new CellMax();
                case BossID.BLACK_FIDE ->
                    new BlackFide();
                case BossID.JANEMBA_BOSS ->
                    new BossJanemba();
                case BossID.DARK_KING_FU ->
                    new DarkKingFu();
                case BossID.ULTIMATE_HEARTS ->
                    new UltimateHearts();
                case BossID.BROLY_SUPER_BOSS ->
                    new BrolySuperBoss();
                case BossID.GOGETA_UI_EGO ->
                    new GogetaUIEgoBoss();
                case BossID.VEGITO_ULTRA_EGO ->
                    new VegitoUltraEgoBoss();
                case BossID.GOKU_SANTA ->
                    new GokuSanta();
                case BossID.CHI_CHI_TUAN_LOC ->
                    new ChiChiTuanLoc();
                case BossID.THO_DAI_CA_BOSS ->
                    new ThoDaiCa();
                case BossID.AN_TROM ->
                    new AnTrom();
                case BossID.RONG_NHI ->
                    new RongNhi();
                case BossID.BABY ->
                    new Baby();
                default ->
                    null;
            };
        } catch (Exception e) {
            Logger.error(e + "\n");
            return null;
        }
    }

    public Boss getBoss(int id) {
        Boss fallback = null;
        for (Boss boss : this.bosses) {
            if (boss != null && boss.id == id) {
                if (boss.zone != null) {
                    return boss;
                }
                if (fallback == null) {
                    fallback = boss;
                }
            }
        }
        return fallback;
    }

    public void showListBoss(Player player) {
        if (player == null || !player.isAdmin() || player.getSession() == null) {
            return;
        }
        player.idMark.setMenuType(3);
        Message msg = null;
        try {
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Boss");
            List<Boss> bossesSnapshot = new ArrayList<>(this.bosses);
            List<Boss> eligibleBosses = new ArrayList<>();
            for (Boss boss : bossesSnapshot) {
                if (eligibleBosses.size() >= 127) {
                    break;
                }
                if (boss == null || boss.data == null || boss.data.length == 0 || boss.data[0] == null) {
                    continue;
                }
                int[] mapJoin = boss.data[0].getMapJoin();
                short[] outfit = boss.data[0].getOutfit();
                if (mapJoin == null || mapJoin.length == 0 || outfit == null || outfit.length < 3) {
                    continue;
                }
                int mapJoin0 = mapJoin[0];
                if (MapService.gI().isMapBossFinal(mapJoin0) || MapService.gI().isMapCadic(mapJoin0) || MapService.gI().isMapYardart(mapJoin0) || MapService.gI().isMapHuyDiet(mapJoin0) || MapService.gI().isMapMaBu(mapJoin0) || MapService.gI().isMapBlackBallWar(mapJoin0)) {
                    continue;
                }
                eligibleBosses.add(boss);
            }
            msg.writer().writeByte(eligibleBosses.size());
            for (Boss boss : eligibleBosses) {
                short[] outfit = boss.data[0].getOutfit();
                int bossIdInt = (int) boss.id;
                msg.writer().writeInt(bossIdInt);
                msg.writer().writeInt(bossIdInt);
                msg.writer().writeShort(outfit[0]);
                if (player.getSession().version >= 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(outfit[1]);
                msg.writer().writeShort(outfit[2]);
                msg.writer().writeUTF(boss.data[0].getName() != null ? boss.data[0].getName() : "");
                String statusStr = boss.bossStatus != null ? boss.bossStatus.toString() : "";
                if (boss.zone != null && boss.zone.map != null) {
                    msg.writer().writeUTF(statusStr);
                    msg.writer().writeUTF(boss.zone.map.mapName + "(" + boss.zone.map.mapId + ") khu " + boss.zone.zoneId + "");
                } else {
                    msg.writer().writeUTF(statusStr);
                    msg.writer().writeUTF("=))");
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(BossManager.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public Boss getBossById(int bossId) {
        return this.bosses.stream().filter(boss -> boss.id == bossId && !boss.isDie()).findFirst().orElse(null);
    }

    public boolean checkBosses(Zone zone, int BossID) {
        return this.bosses.stream().filter(boss -> boss.id == BossID && boss.zone != null && boss.zone.equals(zone) && !boss.isDie()).findFirst().orElse(null) != null;
    }

    public Player findBossClone(Player player) {
        if (player == null || player.zone == null) {
            return null;
        }
        return player.zone.getBosses().stream().filter(boss -> boss.id < -100_000_000 && !boss.isDie()).findFirst().orElse(null);
    }

    public Boss getBossById(int bossId, int mapId, int zoneId) {
        return this.bosses.stream().filter(boss -> boss.id == bossId && boss.zone != null && boss.zone.map.mapId == mapId && boss.zone.zoneId == zoneId && !boss.isDie()).findFirst().orElse(null);
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (Boss boss : this.bosses) {
                    if (boss == null) {
                        continue;
                    }
                    try {
                        boss.update();
                    } catch (Exception e) {
                        Logger.logException(BossManager.class, e);
                    }
                }
                long sleep = 1500 - (System.currentTimeMillis() - st);
                Thread.sleep(Math.max(10L, sleep));
            } catch (Exception e) {
                Logger.logException(BossManager.class, e);
            }
        }
    }
}
