package npc;

import npc_list.Whis;
import npc_list.LinhCanh;
import npc_list.Bulma;
import npc_list.Cargo;
import npc_list.ThanVuTru;
import npc_list.Tapion;
import npc_list.DocNhan;
import npc_list.TruongLaoGuru;
import npc_list.Rong5Sao;
import npc_list.Santa;
import npc_list.Cui;
import npc_list.ToSuKaio;
import npc_list.Kibit;
import npc_list.Appule;
import npc_list.QuaTrung;
import npc_list.KyGui;
import npc_list.Rong7Sao;
import npc_list.Potage;
import npc_list.Babiday;
import npc_list.OngGohan;
import npc_list.DrDrief;
import npc_list.Karin;
import npc_list.LyTieuNuong;
import npc_list.Rong1Sao;
import npc_list.MrPoPo;
import npc_list.Bill;
import npc_list.Rong6Sao;
import npc_list.Bardock;
import npc_list.GranolaNpc;
import npc_list.Uron;
import npc_list.VuaVegeta;
import npc_list.GokuSSJ;
import npc_list.RongOmega;
import npc_list.BulmaTuongLai;
import npc_list.GhiDanh;
import npc_list.QuyLaoKame;
import npc_list.Calick;
import npc_list.Rong2Sao;
import npc_list.BaHatMit;
import npc_list.RuongDo;
import npc_list.ThuongDe;
import npc_list.OngParagus;
import npc_list.GiuMaDauBo;
import npc_list.Vados;
import npc_list.TrongTai;
import npc_list.Rong4Sao;
import npc_list.Rong3Sao;
import npc_list.BoMong;
import npc_list.Dende;
import npc_list.Jaco;
import npc_list.QuocVuong;
import npc_list.Osin;
import npc_list.DauThan;
import npc_list.OngMoori;
import npc_list.DaiThienSu;
import npc_list.GokuSSJ2;
import map.phoban.BanDoKhoBau;
import map.phoban.DestronGas;
import map.phoban.GiaiCuuMiNuong;
import map.phoban.RedRibbonHQ;
import map.phoban.SnakeWay;
import services.ClanService;
import services.ItemTimeService;
import services.Service;
import services.ItemService;
import services_dungeon.NgocRongNamecService;
import services.IntrinsicService;
import services.InventoryService;
import map.service.NpcService;
import services.PetService;
import services.PlayerService;
import services.FriendAndEnemyService;
import consts.ConstNpc;
import boss.Boss_Manager.BossManager;
import clan.Clan;
import event.VuaHung;
import event.NoiBanh;
import java.util.concurrent.ConcurrentHashMap;
import map.service.ChangeMapService;
import player.Player;
import item.Item;
import matches.PVPService;
import server.Client;
import server.Maintenance;
import server.Manager;
import services_func.Input;
import utils.Logger;
import utils.Util;
import services_dungeon.SuperDivineWaterService;
import services.SubMenuService;
import services.shenron.Shenron_Service;
import java.util.List;
import event.XeNuocMia;
import npc_list.CayThongNoelNpc;
import npc_list.DuongTangEventNpc;
import npc_list.SuKienTongHopNpc;
import npc_list.ChiChi;
import npc_list.DrMyuu;
import npc_list.DuaHau;
import npc_list.OngGiaNoelNpc;
import npc_list.ThoDaiCaNpc;
import npc_list.ToriBot;
import npc_list.TrungThuNpc;
import services.shenron.SummonDragon;
import static services.shenron.SummonDragon.SHENRON_1_STAR_WISHES_1;
import static services.shenron.SummonDragon.SHENRON_1_STAR_WISHES_2;
import static services.shenron.SummonDragon.SHENRON_SAY;
import services.shenron.SummonDragonNamek;
import shop_ky_gui.ConsignShopService;

public class NpcFactory {

    public static final java.util.Map<Long, Object> PLAYERID_OBJECT = new ConcurrentHashMap<>();

    private static int findNpcAvatar(int tempId) {
        if (Manager.NPC_TEMPLATES != null) {
            for (player_system.Template.NpcTemplate t : Manager.NPC_TEMPLATES) {
                if (t != null && t.id == tempId) {
                    return t.avatar;
                }
            }
            if (tempId >= 0 && tempId < Manager.NPC_TEMPLATES.size() && Manager.NPC_TEMPLATES.get(tempId) != null) {
                return Manager.NPC_TEMPLATES.get(tempId).avatar;
            }
        }
        return 0;
    }

    public static Npc createNPC(int mapId, int status, int cx, int cy, int tempId) {
        int avatar = findNpcAvatar(tempId);
        try {
            return switch (tempId) {
                case ConstNpc.GHI_DANH ->
                    new GhiDanh(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.TRONG_TAI ->
                    new TrongTai(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.POTAGE ->
                    new Potage(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.MR_POPO ->
                    new MrPoPo(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.QUY_LAO_KAME ->
                    new QuyLaoKame(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.TRUONG_LAO_GURU ->
                    new TruongLaoGuru(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.VUA_VEGETA ->
                    new VuaVegeta(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.CUA_HANG_KY_GUI ->
                    new KyGui(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.ONG_GOHAN ->
                    new OngGohan(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.ONG_MOORI ->
                    new OngMoori(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.ONG_PARAGUS ->
                    new OngParagus(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BUNMA ->
                    new Bulma(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DENDE ->
                    new Dende(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.APPULE ->
                    new Appule(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DR_DRIEF ->
                    new DrDrief(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.CARGO ->
                    new Cargo(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.CUI ->
                    new Cui(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.SANTA ->
                    new Santa(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.URON ->
                    new Uron(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BA_HAT_MIT ->
                    new BaHatMit(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RUONG_DO ->
                    new RuongDo(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DR_MYUU ->
                    new DrMyuu(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DAU_THAN ->
                    new DauThan(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.CALICK ->
                    new Calick(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.JACO ->
                    new Jaco(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.THUONG_DE ->
                    new ThuongDe(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.VADOS ->
                    new Vados(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.THAN_VU_TRU ->
                    new ThanVuTru(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.KIBIT ->
                    new Kibit(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.OSIN ->
                    new Osin(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.TORIBOT ->
                    new ToriBot(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BABIDAY ->
                    new Babiday(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.LY_TIEU_NUONG ->
                    new LyTieuNuong(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.LINH_CANH ->
                    new LinhCanh(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.QUA_TRUNG ->
                    new QuaTrung(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.QUOC_VUONG ->
                    new QuocVuong(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BUNMA_TL ->
                    new BulmaTuongLai(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_OMEGA ->
                    new RongOmega(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_1S ->
                    new Rong1Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_2S ->
                    new Rong2Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_3S ->
                    new Rong3Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_4S ->
                    new Rong4Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_5S ->
                    new Rong5Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_6S ->
                    new Rong6Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.RONG_7S ->
                    new Rong7Sao(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DAI_THIEN_SU ->
                    new DaiThienSu(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.WHIS ->
                    new Whis(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BILL ->
                    new Bill(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BO_MONG ->
                    new BoMong(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.THAN_MEO_KARIN ->
                    new Karin(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.GOKU_SSJ ->
                    new GokuSSJ(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.GOKU_SSJ_2 ->
                    new GokuSSJ2(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.TAPION ->
                    new Tapion(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DOC_NHAN ->
                    new DocNhan(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.GIUMA_DAU_BO ->
                    new GiuMaDauBo(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.TO_SU_KAIO ->
                    new ToSuKaio(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.CHI_CHI ->
                    new ChiChi(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.HUNG_VUONG ->
                    new VuaHung(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DUA_HAU ->
                    new DuaHau(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.NOI_BANH ->
                    new NoiBanh(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.XE_NUOC_MIA ->
                    new XeNuocMia(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.BARDOCK ->
                    new Bardock(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.TRUNG_THU ->
                    new TrungThuNpc(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.THO_DAI_CA ->
                    new ThoDaiCaNpc(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.ONG_GIA_NOEL ->
                    new OngGiaNoelNpc(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.CAY_THONG_NOEL ->
                    new CayThongNoelNpc(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.GRANOLA ->
                    new GranolaNpc(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.DUONG_TANG ->
                    new DuongTangEventNpc(mapId, status, cx, cy, tempId, avatar);
                case ConstNpc.EVENT ->
                    new SuKienTongHopNpc(mapId, status, cx, cy, tempId, avatar);
                default ->
                    new Npc(mapId, status, cx, cy, tempId, avatar) {
                        @Override
                        public void openBaseMenu(Player player) {
                            if (canOpenNpc(player)) {
                                super.openBaseMenu(player);
                            }
                        }

                        @Override
                        public void confirmMenu(Player player, int select) {
                            if (canOpenNpc(player)) {
                            }
                        }
                    };
            };
        } catch (Exception e) {
            Logger.logException(NpcFactory.class,
                    e, "Lỗi load npc");
            return null;
        }
    }

    public static void createNpcRongThieng() {
        new Npc(-1, -1, -1, -1, ConstNpc.RONG_THIENG, -1) {
            @Override
            public void confirmMenu(Player player, int select) {
                switch (player.idMark.getIndexMenu()) {
                    case ConstNpc.IGNORE_MENU:
                        break;
                    case ConstNpc.SHOW_SHENRON_NAMEK_CONFIRM:
                        SummonDragonNamek.gI().showConfirmShenron(player, player.idMark.getIndexMenu(), (byte) select);
                        break;
                    case ConstNpc.SHENRON_NAMEK_CONFIRM:
                        if (select == 0) {
                            SummonDragonNamek.gI().confirmWish();
                        } else if (select == 1) {
                            SummonDragonNamek.gI().sendBlackGokuhesNamec(player);
                        }
                        break;
                    case ConstNpc.SHOW_SHENRON_EVENT_CONFIRM:
                        if (player.shenronEvent != null) {
                            player.shenronEvent.showConfirmShenron((byte) select);
                        }
                        break;
                    case ConstNpc.SHENRON_EVENT_CONFIRM:
                        if (player.shenronEvent != null) {
                            if (select == 0) {
                                player.shenronEvent.confirmWish();
                            } else if (select == 1) {
                                player.shenronEvent.sendBlackGokuhesShenron();
                            }
                        }
                        break;
                    case ConstNpc.SHENRON_CONFIRM:
                        if (select == 0) {
                            SummonDragon.gI().confirmWish();
                        } else if (select == 1) {
                            SummonDragon.gI().reOpenShenronWishes(player);
                        }
                        break;
                    case ConstNpc.SHENRON_1_1:
                        if (player.idMark.getIndexMenu() == ConstNpc.SHENRON_1_1 && select == SHENRON_1_STAR_WISHES_1.length - 1) {
                            NpcService.gI().createMenuRongThieng(player, ConstNpc.SHENRON_1_2, SHENRON_SAY, SHENRON_1_STAR_WISHES_2);
                            break;
                        }
                    case ConstNpc.SHENRON_1_2:
                        if (player.idMark.getIndexMenu() == ConstNpc.SHENRON_1_2 && select == SHENRON_1_STAR_WISHES_2.length - 1) {
                            NpcService.gI().createMenuRongThieng(player, ConstNpc.SHENRON_1_1, SHENRON_SAY, SHENRON_1_STAR_WISHES_1);
                            break;
                        }
                    case ConstNpc.SHENRON_1_3:
                        if (player.idMark.getIndexMenu() == ConstNpc.SHENRON_1_3 && select == SHENRON_1_STAR_WISHES_2.length - 1) {
                            NpcService.gI().createMenuRongThieng(player, ConstNpc.SHENRON_1_1, SHENRON_SAY, SHENRON_1_STAR_WISHES_1);
                            break;
                        }
                        SummonDragon.gI().showConfirmShenron(player, player.idMark.getIndexMenu(), (byte) select);
                        break;
                    default:
                        SummonDragon.gI().showConfirmShenron(player, player.idMark.getIndexMenu(), (byte) select);
                        break;
                }
            }
        };
    }

    public static void createNpcConMeo() {
        new Npc(-1, -1, -1, -1, ConstNpc.CON_MEO, 351) {
            @Override
            public void confirmMenu(Player player, int select) {
                switch (player.idMark.getIndexMenu()) {
                    case ConstNpc.IGNORE_MENU -> {
                        // Không làm gì
                    }

                    case ConstNpc.SUMMON_SHENRON_EVENT -> {
                        if (select == 0) {
                            Shenron_Service.gI().summonShenron(player);
                        }
                    }
                    case ConstNpc.MAKE_MATCH_PVP -> {
                        if (Maintenance.isRunning) {
                        }
                        PVPService.gI().sendInvitePVP(player, (byte) select);
                    }
                    case ConstNpc.MAKE_FRIEND -> {
                        if (select == 0) {
                            Object playerId = PLAYERID_OBJECT.get(player.id);
                            if (playerId != null) {
                                try {
                                    FriendAndEnemyService.gI().acceptMakeFriend(player,
                                            Integer.parseInt(String.valueOf(playerId)));
                                } catch (NumberFormatException e) {
                                }
                            }
                        }
                    }
                    case 206783 -> {
                        switch (select) {
                            case 0 ->
                                Input.gI().createFormBotQuai(player);
                            case 1 ->
                                Input.gI().createFormBotItem(player);
                            case 2 ->
                                Input.gI().createFormBotBoss(player);
                            case 3 ->
                                Input.gI().createFormBotAttackPlayer(player);
                            default ->
                                Service.gI().sendThongBao(player, "Lựa chọn không hợp lệ.");
                        }
                    }
                    case ConstNpc.CAPSULE_KICH_HOAT -> {
                        try {
                            switch (select) {
                                case 0: // Áo
                                    ItemService.gI().OpenSKH(player, 1655, 0);
                                    break;
                                case 1: // Quần
                                    ItemService.gI().OpenSKH(player, 1655, 1);
                                    break;
                                case 2: // Găng
                                    ItemService.gI().OpenSKH(player, 1655, 2);
                                    break;
                                case 3: // Giày
                                    ItemService.gI().OpenSKH(player, 1655, 3);
                                    break;
                                case 4: // Rada
                                    ItemService.gI().OpenSKH(player, 1655, 4);
                                    break;
                                default:
                                    Service.gI().sendThongBao(player, "Lựa chọn không hợp lệ.");
                                    break;
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    case 900 -> {
                        if (select == 0) {
                            Input.gI().createFormFindPlayer1(player);
                        }
                    }
                    case ConstNpc.REVENGE -> {
                        if (select == 0) {
                            PVPService.gI().acceptRevenge(player);
                        }
                    }
                    case ConstNpc.TUTORIAL_SUMMON_DRAGON -> {
                        if (select == 0) {
                            NpcService.gI().createTutorial(player, -1, SummonDragon.SUMMON_SHENRON_TUTORIAL);
                        }
                    }
                    case ConstNpc.SUMMON_SHENRON -> {
                        if (select == 0) {
                            NpcService.gI().createTutorial(player, -1, SummonDragon.SUMMON_SHENRON_TUTORIAL);
                        } else if (select == 1) {
                            SummonDragon.gI().summonShenron(player);
                        }
                    }

                    case ConstNpc.MENU_OPTION_USE_ITEM726 -> {
                        if (select == 0) {
                            SuperDivineWaterService.gI().joinMapThanhThuy(player);
                        }
                    }
                    case ConstNpc.MENU_SIEU_THAN_THUY -> {
                        if (select == 0) {
                            ChangeMapService.gI().changeMap(player, 46, -1, Util.nextInt(300, 400), 408);
                        }
                    }
                    case ConstNpc.TAP_TU_DONG_CONFIRM -> {
                        if (select == 0) {
                            ChangeMapService.gI().changeMapBySpaceShip(player, player.lastMapOffline, player.lastZoneOffline, player.lastXOffline);
                        }
                    }
                    case ConstNpc.INTRINSIC -> {
                        switch (select) {
                            case 0 ->
                                IntrinsicService.gI().showAllIntrinsic(player);
                            case 1 ->
                                IntrinsicService.gI().showConfirmOpen(player);
                            case 2 ->
                                IntrinsicService.gI().showConfirmOpenVip(player);
                            default -> {
                            }
                        }
                    }
                    case ConstNpc.CONFIRM_OPEN_INTRINSIC -> {
                        if (select == 0) {
                            IntrinsicService.gI().open(player);
                        }
                    }
                    case ConstNpc.CONFIRM_OPEN_INTRINSIC_VIP -> {
                        if (select == 0) {
                            IntrinsicService.gI().openVip(player);
                        }
                    }
                    case ConstNpc.CONFIRM_LEAVE_CLAN -> {
                        if (select == 0) {
                            ClanService.gI().leaveClan(player);
                        }
                    }
                    case ConstNpc.CONFIRM_NHUONG_PC -> {
                        if (select == 0) {
                            Object targetObj = PLAYERID_OBJECT.get(player.id);
                            if (targetObj instanceof Number num) {
                                ClanService.gI().phongPc(player, num.intValue());
                            } else if (targetObj instanceof String s) {
                                try {
                                    ClanService.gI().phongPc(player, Integer.parseInt(s.trim()));
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        }
                    }

                    case ConstNpc.BAN_PLAYER -> {
                        if (!player.isAdmin()) {
                            return;
                        }
                        if (select == 0) {
                            Object obj = PLAYERID_OBJECT.get(player.id);
                            if (obj instanceof Player target) {
                                PlayerService.gI().banPlayer(target);
                                Service.gI().sendThongBao(player, "Ban người chơi " + target.name + " thành công");
                            }
                        }
                    }
                    case ConstNpc.BUFF_PET -> {
                        if (!player.isAdmin()) {
                            return;
                        }
                        if (select == 0) {
                            Object obj = PLAYERID_OBJECT.get(player.id);
                            if (obj instanceof Player pl && pl.pet == null) {
                                PetService.gI().createNormalPet(pl);
                                Service.gI().sendThongBao(player, "Phát đệ tử cho " + pl.name + " thành công");
                            }
                        }
                    }
                    case ConstNpc.SUB_MENU -> {
                        Object obj = PLAYERID_OBJECT.get(player.id);
                        if (obj instanceof Player pl) {
                            switch (select) {
                                case 0 ->
                                    SubMenuService.gI().controller(player, (int) pl.id, SubMenuService.OTT);
                                case 1 ->
                                    SubMenuService.gI().controller(player, (int) pl.id, SubMenuService.CUU_SAT);
                            }
                        }
                    }

                    case ConstNpc.BUY_BACK -> {
//                        if (select == 0) {
//                            Player pl = (Player) PLAYERID_OBJECT.get(player.id);
//                            BuyBackService.gI().buyItem(player, pl);
//                        }
                    }
                    case ConstNpc.MENU_ADMIN -> {
                        if (!player.isAdmin()) {
                            return;
                        }
                        switch (select) {
                            case 0 -> {
                                for (int i = 14; i <= 20; i++) {
                                    Item item = ItemService.gI().createNewItem((short) i);
                                    InventoryService.gI().addItemBag(player, item);
                                }
                                InventoryService.gI().sendItemBags(player);
                            }
                            case 1 -> {
                                PetService.gI().createNormalPet(player, null);
                            }
                            case 2 -> {
                                System.out.println(player.name + " Đang bảo trì game!");
                                Maintenance.gI().startSeconds(5);
                            }
                            case 3 ->
                                Input.gI().createFormFindPlayer(player);
                            case 4 ->
                                BossManager.gI().showListBoss(player);
                        }
                    }
                    case ConstNpc.CONFIRM_DISSOLUTION_CLAN -> {
                        switch (select) {
                            case 0 -> {
                                Clan clan = player.clan;
                                if (clan != null && clan.isLeader(player)) {
                                    RedRibbonHQ dt = clan.doanhTrai;
                                    BanDoKhoBau bdkb = clan.BanDoKhoBau;
                                    SnakeWay cdrd = clan.ConDuongRanDoc;
                                    DestronGas kghd = clan.KhiGasHuyDiet;
                                    GiaiCuuMiNuong gcmn = clan.giaiCuuMiNuong;
                                    if (dt != null) {
                                        try {
                                            dt.finish();
                                            dt.dispose();
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }
                                    }
                                    if (bdkb != null) {
                                        try {
                                            bdkb.finish();
                                            bdkb.dispose();
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }
                                    }
                                    if (cdrd != null) {
                                        try {
                                            cdrd.finish();
                                            cdrd.dispose();
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }
                                    }
                                    if (kghd != null) {
                                        try {
                                            kghd.finish();
                                            kghd.dispose();
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }
                                    }
                                    if (gcmn != null) {
                                        try {
                                            gcmn.finish();
                                            gcmn.dispose();
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                        }
                                    }
                                    clan.deleteDB(clan.id);
                                    synchronized (Manager.CLANS) {
                                        Manager.CLANS.remove(clan);
                                    }
                                    List<Player> onlineSnapshot;
                                    synchronized (clan) {
                                        onlineSnapshot = new java.util.ArrayList<>(clan.membersInGame);
                                        clan.membersInGame.clear();
                                    }
                                    for (Player member : onlineSnapshot) {
                                        if (member != null && member.clan == clan) {
                                            ItemTimeService.gI().removeTextDoanhTrai(member);
                                            ItemTimeService.gI().removeTextBanDoKhoBau(member);
                                            ItemTimeService.gI().removeTextConDuongRanDoc(member);
                                            ItemTimeService.gI().removeTextKhiGasHuyDiet(member);
                                            member.clan = null;
                                            member.clanMember = null;
                                            ClanService.gI().sendMyClan(member);
                                            ClanService.gI().sendClanId(member);
                                            Service.gI().sendFlagBag(member);
                                            Service.gI().sendThongBao(member, "Đã giải tán bang hội.");
                                        }
                                    }
                                    if (player.clan == clan) {
                                        ItemTimeService.gI().removeTextDoanhTrai(player);
                                        ItemTimeService.gI().removeTextBanDoKhoBau(player);
                                        ItemTimeService.gI().removeTextConDuongRanDoc(player);
                                        ItemTimeService.gI().removeTextKhiGasHuyDiet(player);
                                        player.clan = null;
                                        player.clanMember = null;
                                        ClanService.gI().sendMyClan(player);
                                        ClanService.gI().sendClanId(player);
                                        Service.gI().sendFlagBag(player);
                                        Service.gI().sendThongBao(player, "Đã giải tán bang hội.");
                                    }
                                }
                            }

                        }
                    }
                    case 671 -> {
                        switch (select) {
                            case 0 -> {
                                long[] time = new long[]{900000, 1800000, 3600000, 86400000, 259200000, 604800000, 1296000000};
                                String failMsg = null;
                                synchronized (player.inventory) {
                                    if (player.LearnSkill == null || player.nPoint == null) {
                                        failMsg = "Không thể học kỹ năng lúc này.";
                                    } else if (player.LearnSkill.Time != -1) {
                                        failMsg = "Con đang học kỹ năng khác, hãy hoàn thành hoặc huỷ trước.";
                                    } else {
                                        var bb = ItemService.gI().getTemplate(player.LearnSkill.ItemTemplateSkillId);
                                        if (bb == null || bb.name == null || bb.name.trim().isEmpty()) {
                                            failMsg = "Không tìm thấy thông tin bí kíp kỹ năng.";
                                        } else {
                                            String[] subName = bb.name.trim().split("");
                                            byte level = -1;
                                            try {
                                                level = Byte.parseByte(subName[subName.length - 1]);
                                            } catch (NumberFormatException e) {
                                                failMsg = "Cấp độ kỹ năng không hợp lệ.";
                                            }
                                            if (failMsg == null) {
                                                if (level < 1 || level > time.length) {
                                                    failMsg = "Cấp độ kỹ năng không hợp lệ.";
                                                } else if (player.LearnSkill.Potential < 0 || player.nPoint.tiemNang < player.LearnSkill.Potential) {
                                                    failMsg = "Bạn không đủ tiềm năng để học kỹ năng này.";
                                                } else {
                                                    player.LearnSkill.Time = time[level - 1] + System.currentTimeMillis();
                                                    player.nPoint.tiemNang -= player.LearnSkill.Potential;
                                                }
                                            }
                                        }
                                    }
                                }
                                if (failMsg != null) {
                                    Service.gI().sendThongBao(player, failMsg);
                                    break;
                                }
                                Service.gI().point(player);
                                Service.gI().ClosePanel(player);
                                NpcService.gI().createTutorial(player, NpcService.gI().getAvatar(13 + player.gender), "Con đã học thành công, hãy cố gắng chờ đợi nha");
                                break;
                            }
                            case 1 -> {

                                break;
                            }
                        }
                    }
                    case ConstNpc.event3 -> {
                        if (select != 0) {
                            break;
                        }
                        if (!event.EventManager.VALENTINE_EVENT) {
                            Service.gI().sendThongBaoOK(player, "Sự kiện Valentine hiện đang tạm đóng!");
                            break;
                        }
                        String errMsg = null;
                        boolean success = false;
                        synchronized (player.inventory) {
                            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                                errMsg = "Hành trang cần ít nhất 1 ô trống!";
                            } else {
                                Item gm = InventoryService.gI().findItemBag(player, 1505);
                                int giayMauCount = (gm != null) ? gm.quantity : 0;
                                long costGold = 2_000_000L;
                                if (giayMauCount < 99) {
                                    errMsg = "Bạn chưa có đủ 99 Giấy Màu";
                                } else if (player.inventory.gold < costGold) {
                                    errMsg = "Bạn chưa đủ 2.000.000 vàng!";
                                } else {
                                    Item tv = ItemService.gI().createNewItem((short) 1506, 1);
                                    if (!InventoryService.gI().addItemBag(player, tv)) {
                                        errMsg = "Hành trang không đủ chỗ trống!";
                                    } else {
                                        InventoryService.gI().subQuantityItemsBag(player, gm, 99);
                                        player.inventory.gold -= costGold;
                                        success = true;
                                    }
                                }
                            }
                        }
                        if (!success) {
                            Service.gI().sendThongBaoOK(player, errMsg);
                            break;
                        }
                        InventoryService.gI().sendItemBags(player);
                        Service.gI().sendMoney(player);
                        player.point_sukien += 1;
                        server.Manager.isTopSukienChanged = true;
                        Service.gI().sendThongBao(player, "Gói thành công 1 Hộp đựng quà (+1 điểm Đua Top)!");

                        break;
                    }
                    case ConstNpc.event3_1 -> {
                        if (select != 0 && select != 1) {
                            break;
                        }
                        if (!event.EventManager.VALENTINE_EVENT) {
                            Service.gI().sendThongBaoOK(player, "Sự kiện Valentine hiện đang tạm đóng!");
                            break;
                        }
                        String errMsg = null;
                        String okMsg = null;
                        int addPoint = 0;
                        synchronized (player.inventory) {
                            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                                errMsg = "Hành trang cần ít nhất 1 ô trống!";
                            } else {
                                Item socola = InventoryService.gI().findItemBag(player, 1507);
                                Item hoahonggiay = InventoryService.gI().findItemBag(player, 1508);
                                Item notrangtri = InventoryService.gI().findItemBag(player, 1509);
                                Item hopdungqua = InventoryService.gI().findItemBag(player, 1506);

                                if (socola == null || socola.quantity < 5) {
                                    errMsg = "Bạn chưa đủ 5 Socola.";
                                } else if (hoahonggiay == null || hoahonggiay.quantity < 30) {
                                    errMsg = "Bạn chưa đủ 30 Hoa Hồng Giấy.";
                                } else if (hopdungqua == null || hopdungqua.quantity < 1) {
                                    errMsg = "Bạn chưa đủ 1 Hộp Đựng Quà.";
                                } else if (select == 0) {
                                    Item hopqua_01 = ItemService.gI().createNewItem((short) 1510, 1);
                                    if (!InventoryService.gI().addItemBag(player, hopqua_01)) {
                                        errMsg = "Hành trang không đủ chỗ trống!";
                                    } else {
                                        InventoryService.gI().subQuantityItemsBag(player, socola, 5);
                                        InventoryService.gI().subQuantityItemsBag(player, hoahonggiay, 30);
                                        InventoryService.gI().subQuantityItemsBag(player, hopdungqua, 1);
                                        addPoint = 2;
                                        okMsg = "Bạn nhận được Hộp quà nhẹ nhàng (+2 điểm Đua Top)!";
                                    }
                                } else {
                                    if (notrangtri == null || notrangtri.quantity < 1) {
                                        errMsg = "Bạn chưa đủ 1 Nơ Trang Trí.";
                                    } else {
                                        Item hopqua_02 = ItemService.gI().createNewItem((short) 1511, 1);
                                        if (!InventoryService.gI().addItemBag(player, hopqua_02)) {
                                            errMsg = "Hành trang không đủ chỗ trống!";
                                        } else {
                                            InventoryService.gI().subQuantityItemsBag(player, socola, 5);
                                            InventoryService.gI().subQuantityItemsBag(player, hoahonggiay, 30);
                                            InventoryService.gI().subQuantityItemsBag(player, hopdungqua, 1);
                                            InventoryService.gI().subQuantityItemsBag(player, notrangtri, 1);
                                            addPoint = 4;
                                            okMsg = "Bạn nhận được Hộp quà chỉn chu (+4 điểm Đua Top)!";
                                        }
                                    }
                                }
                            }
                        }
                        if (errMsg != null) {
                            Service.gI().sendThongBaoOK(player, errMsg);
                            break;
                        }
                        InventoryService.gI().sendItemBags(player);
                        player.point_sukien += addPoint;
                        server.Manager.isTopSukienChanged = true;
                        Service.gI().sendThongBaoOK(player, okMsg);

                        break;
                    }

                    case ConstNpc.CONFIRM_REMOVE_ALL_ITEM_LUCKY_ROUND -> {
                        if (select == 0) {
                            if (player == null || player.inventory == null || player.inventory.itemsBoxCrackBall == null) {
                                break;
                            }
                            synchronized (player.inventory) {
                                if (player.inventory.itemsBoxCrackBall == null) {
                                    break;
                                }
                                for (int i = 0; i < player.inventory.itemsBoxCrackBall.size(); i++) {
                                    player.inventory.itemsBoxCrackBall.set(i, ItemService.gI().createItemNull());
                                }
                                player.inventory.itemsBoxCrackBall.clear();
                            }
                            Service.gI().sendThongBao(player, "Đã xóa hết vật phẩm trong rương");
                        }
                    }

                    case ConstNpc.MENU_FIND_PLAYER -> {
                        if (!player.isAdmin()) {
                            return;
                        }
                        Object obj = PLAYERID_OBJECT.get(player.id);
                        if (obj instanceof Player p) {
                            switch (select) {
                                case 0 -> {
                                    if (p.zone != null) {
                                        ChangeMapService.gI().changeMapYardrat(player, p.zone, p.location.x, p.location.y);
                                    }
                                }
                                case 1 -> {
                                    if (p.zone != null && player.zone != null) {
                                        ChangeMapService.gI().changeMap(p, player.zone, player.location.x, player.location.y);
                                    }
                                }
                                case 2 ->
                                    Input.gI().createFormChangeName(player, p);
                                case 3 -> {
                                    String[] selects = new String[]{"Đồng ý", "Hủy"};
                                    NpcService.gI().createMenuConMeo(player, ConstNpc.BAN_PLAYER, -1,
                                            "Bạn có chắc chắn muốn ban " + p.name, selects, p);
                                }
                                case 4 -> {
                                    Service.gI().sendThongBao(player, "Kik người chơi " + p.name + " thành công");
                                    Client.gI().getPlayers().remove(p);
                                    if (p.getSession() != null) {
                                        Client.gI().kickSession(p.getSession());
                                    }
                                }
                            }
                        }
                    }
                    case ConstNpc.CONFIRM_TELE_NAMEC -> {
                        if (select == 0) {
                            boolean paid = false;
                            synchronized (player.inventory) {
                                if (player.inventory.gem >= 10) {
                                    player.inventory.subGem(10);
                                    paid = true;
                                }
                            }
                            if (!paid) {
                                Service.gI().sendThongBao(player, "Bạn không đủ 10 ngọc để dịch chuyển");
                                break;
                            }
                            Service.gI().sendMoney(player);
                            NgocRongNamecService.gI().teleportToNrNamec(player);
                        }
                    }
                    case ConstNpc.MA_BAO_VE -> {
                        if (select == 0) {
                            if (player == null || player.inventory == null || player.idMark == null) {
                                break;
                            }
                            int mbvState; // 0 = not enough gold, 1 = activated, 2 = turned off, 3 = turned on
                            synchronized (player.inventory) {
                                if (player.mbv == 0) {
                                    if (player.inventory.gold >= 500_000) {
                                        player.inventory.gold -= 500_000;
                                        player.mbv = player.idMark.getMbv();
                                        player.baovetaikhoan = true;
                                        mbvState = 1;
                                    } else {
                                        mbvState = 0;
                                    }
                                } else if (player.baovetaikhoan) {
                                    player.baovetaikhoan = false;
                                    mbvState = 2;
                                } else {
                                    player.baovetaikhoan = true;
                                    mbvState = 3;
                                }
                            }
                            switch (mbvState) {
                                case 1 -> {
                                    Service.gI().sendMoney(player);
                                    Service.gI().sendThongBao(player, "Kích hoạt thành công, tài khoản đang được bảo vệ");
                                }
                                case 0 -> Service.gI().sendThongBao(player, "Bạn không đủ tiền để kích hoạt bảo vệ tài khoản");
                                case 2 -> Service.gI().sendThongBao(player, "Chức năng bảo vệ tài khoản đang tắt");
                                case 3 -> Service.gI().sendThongBao(player, "Tài khoản đang được bảo vệ");
                                default -> {
                                }
                            }
                        }
                    }
                    case ConstNpc.UP_TOP_ITEM -> {
                        if (select == 0) {
                            ConsignShopService.gI().StartupItemToTop(player);
                        }
                    }
                    case ConstNpc.RUONG_GO -> {
                        int i;
                        Item itemWoodChest;
                        synchronized (player.inventory) {
                            i = player.indexWoodChest;
                            if (player.itemsWoodChest == null || i < 0 || i >= player.itemsWoodChest.size()) {
                                return;
                            }
                            itemWoodChest = player.itemsWoodChest.get(i);
                            player.indexWoodChest--;
                        }
                        if (itemWoodChest == null || itemWoodChest.template == null) {
                            return;
                        }
                        String info = "|1|" + itemWoodChest.template.name;
                        String info2 = "\n|2|";
                        if (itemWoodChest.itemOptions != null && !itemWoodChest.itemOptions.isEmpty()) {
                            for (Item.ItemOption io : itemWoodChest.itemOptions) {
                                if (io != null && io.optionTemplate != null && io.optionTemplate.id != 102 && io.optionTemplate.id != 73) {
                                    info2 += io.getOptionString() + "\n";
                                }
                            }
                        }
                        info = (info2.length() > "\n|2|".length() ? (info + info2).trim() : info.trim()) + "\n|0|" + itemWoodChest.template.description;
                        NpcService.gI().createMenuConMeo(player, ConstNpc.RUONG_GO, -1, "Bạn nhận được\n"
                                + info.trim(), "OK" + (i > 0 ? " [" + i + "]" : ""));
                    }
                    case ConstNpc.MENU_XUONG_TANG_DUOI -> {
                        if (player.fightMabu != null && player.zone != null && player.zone.map != null
                                && player.fightMabu.pointMabu >= player.fightMabu.POINT_MAX && player.zone.map.mapId != 120) {
                            ChangeMapService.gI().changeMap(player, player.zone.map.mapIdNextMabu((short) player.zone.map.mapId), -1, -1, 100);
                        }
                    }
                    case ConstNpc.MENU_DIVINE_MAIN,
                         ConstNpc.MENU_DIVINE_CHOOSE_PATH,
                         ConstNpc.MENU_DIVINE_CHOOSE_FORM,
                         ConstNpc.MENU_DIVINE_CONFIRM_SWITCH_PATH,
                         ConstNpc.MENU_DIVINE_SKH_CONVERT -> {
                        if (services.DivineAscensionService.gI().canAccess(player)) {
                            services.DivineAscensionService.gI().handleMenu(player, player.idMark.getIndexMenu(), select);
                        }
                    }
                    default -> services.ActivitiesHubService.gI().handleMenuConMeo(player, player.idMark.getIndexMenu(), select);
                }
            }
        };
    }

}
