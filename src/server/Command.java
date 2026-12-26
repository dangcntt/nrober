package server;

import services.PlayerService;
import services.PlayerQoLService;
import boss.Boss_Manager.BrolyManager;
import consts.ConstNpc;
import managers.GiftCodeManager;
import item.Item;
import java.util.ArrayList;
import player.Pet;
import player.Player;
import network.SessionManager;
import services.ItemService;
import services.PetService;
import services.Service;
import services_func.Input;
import map.service.ChangeMapService;
import map.service.NpcService;
import services.InventoryService;
import utils.SystemMetrics;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import Bot.BotAttackplayer;
import Bot.BotManager;
import consts.ConstPlayer;
import data.LocalManager;
import services.TaskService;

/**
 *
 * @author By beardev
 *
 */
public class Command {

    private static Command instance;

    private final Map<String, Consumer<Player>> adminCommands = new HashMap<>();
    private final Map<String, BiConsumer<Player, String>> parameterizedCommands = new LinkedHashMap<>();

    public static Command gI() {
        if (instance == null) {
            instance = new Command();
        }
        return instance;
    }

    private Command() {
        initAdminCommands();
        initParameterizedCommands();
    }

    private void initAdminCommands() {
        adminCommands.put("item", player -> Input.gI().createFormGiveItem(player));
        adminCommands.put("shop", player -> {
            Manager.reloadShop();
            Service.gI().sendThongBao(player, "Reload shop thành công");
        });
        adminCommands.put("brl", player -> BrolyManager.gI().showListBoss(player));
        adminCommands.put("getitem", player -> Input.gI().createFormGetItem(player));
        adminCommands.put("hs", player -> Service.gI().releaseCooldownSkill(player));
        adminCommands.put("d", player -> Service.gI().setPos(player, player.location.x, player.location.y + 10));
        adminCommands.put("a", player -> NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_ADMIN, -1,
                "|0|Time start: " + ServerManager.timeStart
                + "\nClients: " + Client.gI().getPlayers().size()
                + "\n Sessions: " + SessionManager.gI().getNumSession()
                + "\nThreads: " + Thread.activeCount()
                + " luồng" + "\n" + SystemMetrics.ToString(),
                "Ngọc rồng", "Đệ tử", "Bảo trì", "Tìm kiếm\nngười chơi", "Boss", "Đóng"));
    }

    private void initParameterizedCommands() {
        Map<String, BiConsumer<Player, String>> rawCommands = new HashMap<>();

        rawCommands.put("m", (player, text) -> {
            try {
                int mapId = Integer.parseInt(text.substring("m".length()).trim());
                map.Zone z = map.service.MapService.gI().getMapCanJoin(player, mapId, -1);
                if (z == null || z.map == null) {
                    Service.gI().sendThongBao(player, "Không tìm thấy map #" + mapId + "!");
                    return;
                }
                if (z.map.tileMap == null) {
                    Service.gI().sendThongBao(player, "Map #" + mapId + " (" + z.map.mapName + ") thiếu dữ liệu tile_map_data!");
                    return;
                }
                ChangeMapService.gI().changeMapInYard(player, mapId, -1, -1);
            } catch (NumberFormatException e) {
                Service.gI().sendThongBao(player, "Sai định dạng map ID!");
            }
        });

        rawCommands.put("toado", (player, text) -> {
            Service.gI().sendThongBaoOK(player, "x: " + player.location.x + " - y: " + player.location.y);
        });

        rawCommands.put("1", (player, text) -> {
            NpcService.gI().createMenuConMeo(player, 206783, 206783, "|7| Menu bot\n"
                    + "Player online : " + Client.gI().getPlayers().size() + "\n"
                    + "\b|1|Thread: " + Thread.activeCount() + "\n"
                    + "\n Sessions: " + SessionManager.gI().getNumSession() + "\n"
                    + "Bot online : " + BotManager.gI().bot.size(),
                    "Bot\nPem Quái", "Bot\nBán Item", "Bot\nSăn Boss", "Bot\nAttack Player");
            return;
        });

        rawCommands.put("2", (player, text) -> {
            if (player.zone == null) {
                Service.gI().sendThongBao(player, "Không xác định được khu vực hiện tại!");
                return;
            }
            player.originalName = player.name;
            PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.PK_ALL);
            Service.gI().Send_Caitrang(player);
            BotAttackplayer bot = new BotAttackplayer((short) 1624, (short) 1628, (short) 1629, 1, "đánh nhau không?", (short) 0);
            bot.player = player;
            bot.zone = player.zone;
            bot.location.x = player.location.x;
            bot.location.y = player.location.y;

            player.zone.addPlayer(bot);
            BotManager.gI().bot.add(bot);

            for (Player p : player.zone.getPlayers()) {
                if (p != null && p.session != null) {
                    Service.gI().sendAppear(bot, p);
                    Service.gI().sendInfoCharMoiToMe(p, bot);
                }
            }

            if (player.session != null) {
                Service.gI().Send_Info_NV(player);
            }

            bot.update();

            ServerNotify.gI().notify("Đã gọi bot tấn công người chơi!");
        });

        rawCommands.put("b", (player, text) -> {
            Input.gI().createFormSenditem1(player);
        });

        rawCommands.put("n", (player, text) -> {
            try {
                if (player.playerTask == null || player.playerTask.taskMain == null) {
                    Service.gI().sendThongBao(player, "Không tìm thấy nhiệm vụ hiện tại!");
                    return;
                }
                int idTask = Integer.parseInt(text.substring("n".length()).trim());
                if (idTask < 1 || idTask > Manager.TASKS.size()) {
                    Service.gI().sendThongBao(player, "Task ID không hợp lệ (1 - " + Manager.TASKS.size() + ")!");
                    return;
                }
                player.playerTask.taskMain.id = idTask - 1;
                player.playerTask.taskMain.index = 0;
                TaskService.gI().sendNextTaskMain(player);
            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Sai định dạng task ID!");
            }
        });
        // dmg <value>
        rawCommands.put("dm", (player, text) -> {
            try {
                int dmg = Integer.parseInt(text.substring("dm".length()).trim());
                player.nPoint.dameg = dmg;
                Service.gI().point(player);
                Service.gI().sendThongBao(player, "SET DAMAGE = " + dmg);
            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Sai cú pháp: dmg <số>");
            }
        });

// hpg <value>
        rawCommands.put("hp", (player, text) -> {
            try {
                int hpg = Integer.parseInt(text.substring("hp".length()).trim());
                player.nPoint.hpg = hpg;
                Service.gI().point(player);
                Service.gI().sendThongBao(player, "SET HP GỐC = " + hpg);
            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Sai cú pháp: hpg <số>");
            }
        });

// ki <value>
        rawCommands.put("ki", (player, text) -> {
            try {
                int ki = Integer.parseInt(text.substring("ki".length()).trim());
                player.nPoint.mpg = ki;
                Service.gI().point(player);
                Service.gI().sendThongBao(player, "SET KI GỐC = " + ki);
            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Sai cú pháp: ki <số>");
            }
        });
// up <power>
        rawCommands.put("up", (player, text) -> {
            try {
                long power = Long.parseLong(text.substring("up".length()).trim());
                Service.gI().addSMTN(player, (byte) 2, power, false);
                Service.gI().sendThongBao(player, "UP SMTN = " + power);
            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Sai cú pháp: up <số>");
            }
        });
        rawCommands.put("upp", (player, text) -> {
            try {
                if (player.pet == null) {
                    Service.gI().sendThongBao(player, "Bạn chưa có đệ tử");
                    return;
                }

                long power = Long.parseLong(text.substring("upp".length()).trim());
                Service.gI().addSMTN(player.pet, (byte) 2, power, false);
                Service.gI().sendThongBao(
                        player,
                        "UP TNSM cho đệ tử = " + power
                );
            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Sai cú pháp: upp <số>");
            }
        });

        rawCommands.put("i ", (player, text) -> {
            try {
                if (player.inventory == null) {
                    Service.gI().sendThongBao(player, "Không tìm thấy hành trang!");
                    return;
                }
                String[] split = text.trim().split("\\s+");
                if (split.length < 2) {
                    Service.gI().sendThongBao(player, "Cú pháp: i <itemId> <số lượng> [option:value...]");
                    return;
                }

                int itemId = Integer.parseInt(split[1]);
                int quantity = split.length >= 3 ? Integer.parseInt(split[2]) : 1;
                if (quantity < 1 || quantity > 999) {
                    Service.gI().sendThongBao(player, "Số lượng phải từ 1 đến 999!");
                    return;
                }
                var tpl = ItemService.gI().getTemplate(itemId);
                if (tpl == null) {
                    Service.gI().sendThongBao(player, "Không tồn tại vật phẩm ID [" + itemId + "]!");
                    return;
                }

                List<Item.ItemOption> customOptions = new ArrayList<>();
                for (int i = 3; i < split.length; i++) {
                    if (split[i].contains(":")) {
                        String[] optSplit = split[i].split(":");
                        int optionId = Integer.parseInt(optSplit[0]);
                        int optionValue = Integer.parseInt(optSplit[1]);
                        customOptions.add(new Item.ItemOption(optionId, optionValue));
                    }
                }

                int added = 0;
                synchronized (player.inventory) {
                    for (int i = 0; i < quantity; i++) {
                        Item item = ItemService.gI().createNewItem((short) itemId);
                        if (!customOptions.isEmpty()) {
                            item.itemOptions = new ArrayList<>(customOptions);
                        } else {
                            List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop((short) itemId);
                            if (ops != null && !ops.isEmpty()) {
                                item.itemOptions = ops;
                            }
                        }
                        if (InventoryService.gI().addItemBag(player, item)) {
                            added++;
                        } else {
                            break;
                        }
                    }
                }

                InventoryService.gI().sendItemBags(player);
                if (added == quantity) {
                    Service.gI().sendThongBao(player, "GET " + added + " x " + tpl.name + " [" + itemId + "] SUCCESS!");
                } else if (added > 0) {
                    Service.gI().sendThongBao(player, "Hành trang đã đầy! Chỉ nhận được " + added + "/" + quantity + " x " + tpl.name + " [" + itemId + "].");
                } else {
                    Service.gI().sendThongBao(player, "Hành trang đã đầy, không thể thêm " + tpl.name + " [" + itemId + "]!");
                }

            } catch (Exception e) {
                Service.gI().sendThongBao(player, "Lỗi cú pháp! Dùng: i <itemId> <số lượng> [optionId:value]");
            }
        });

        List<Map.Entry<String, BiConsumer<Player, String>>> sorted = new ArrayList<>(rawCommands.entrySet());
        sorted.sort(Comparator.comparingInt((Map.Entry<String, BiConsumer<Player, String>> e) -> e.getKey().length()).reversed());
        for (Map.Entry<String, BiConsumer<Player, String>> entry : sorted) {
            parameterizedCommands.put(entry.getKey(), entry.getValue());
        }
    }

    public void chat(Player player, String text) {
        String cleanedText = text.trim();
        if (cleanedText.isEmpty()) {
            return;
        }
        if (!check(player, cleanedText)) {
            Service.gI().chat(player, cleanedText);
        }
    }

    private static boolean acceptsAdjacentDigit(String key) {
        return switch (key) {
            case "m", "n", "dm", "hp", "ki", "up", "upp" -> true;
            default -> false;
        };
    }

    private static boolean matchesParameterizedCommand(String key, String text) {
        if (key.endsWith(" ")) {
            return text.startsWith(key);
        }
        if (text.equals(key)) {
            return true;
        }
        if (text.length() > key.length() && text.startsWith(key)) {
            char next = text.charAt(key.length());
            return Character.isWhitespace(next)
                    || (acceptsAdjacentDigit(key) && (Character.isDigit(next) || next == '-'));
        }
        return false;
    }

    public boolean check(Player player, String text) {
        if (player.isAdmin()) {
            if (adminCommands.containsKey(text)) {
                adminCommands.get(text).accept(player);
                return true;
            }

            for (Map.Entry<String, BiConsumer<Player, String>> entry : parameterizedCommands.entrySet()) {
                if (matchesParameterizedCommand(entry.getKey(), text)) {
                    entry.getValue().accept(player, text);
                    return true;
                }
            }
        }

        if (FeatureTestCommands.handle(player, text)) {
            return true;
        }

        if (PlayerQoLService.gI().handleChat(player, text)) {
            return true;
        }

        if (text.startsWith("ten con la ")) {
            PetService.gI().changeNamePet(player, text.replace("ten con la ", ""));
            return true;
        }

        if (player.pet != null) {
            switch (text) {
                case "di theo", "follow" -> {
                    player.pet.changeStatus(Pet.FOLLOW);
                    return true;
                }
                case "bao ve", "protect" -> {
                    player.pet.changeStatus(Pet.PROTECT);
                    return true;
                }
                case "tan cong", "attack" -> {
                    player.pet.changeStatus(Pet.ATTACK);
                    return true;
                }
                case "ve nha", "go home" -> {
                    player.pet.changeStatus(Pet.GOHOME);
                    return true;
                }
                case "bien hinh" -> {
                    player.pet.transform();
                    return true;
                }
                case "sach tuyet ky" -> {
                    final Pet pet = player.pet;
                    if (pet == null) {
                        return true;
                    }
                    int typePet = pet.typePet;
                    if (typePet == 2 || typePet == 3 || typePet == 4 || typePet == 5) {
                        if (player.inventory == null) {
                            return true;
                        }
                        Item itemToEquip = null;
                        int bagIndex = -1;
                        boolean powerTooLow = false;
                        synchronized (player.inventory) {
                            for (int i = 0; i < player.inventory.itemsBag.size(); i++) {
                                Item item = player.inventory.itemsBag.get(i);
                                if (item != null && item.isNotNullItem() && item.template != null && item.template.type == 25) {
                                    if (pet.nPoint != null && pet.nPoint.power >= 1500000) {
                                        itemToEquip = item;
                                        bagIndex = i;
                                        player.inventory.itemsBag.set(i, ItemService.gI().createItemNull());
                                    } else {
                                        powerTooLow = true;
                                    }
                                    break;
                                }
                            }
                        }
                        String equippedName = null;
                        if (itemToEquip != null) {
                            Item returnedItem = itemToEquip;
                            boolean refundBagFull = false;
                            try {
                                if (pet.inventory != null) {
                                    synchronized (pet.inventory) {
                                        returnedItem = InventoryService.gI().putItemBody(pet, itemToEquip);
                                    }
                                } else {
                                    returnedItem = InventoryService.gI().putItemBody(pet, itemToEquip);
                                }
                                if (returnedItem != itemToEquip) {
                                    equippedName = itemToEquip.template.name;
                                }
                            } finally {
                                synchronized (player.inventory) {
                                    if (bagIndex < player.inventory.itemsBag.size()
                                            && (player.inventory.itemsBag.get(bagIndex) == null
                                            || !player.inventory.itemsBag.get(bagIndex).isNotNullItem())) {
                                        player.inventory.itemsBag.set(bagIndex, returnedItem);
                                    } else if (returnedItem != null && returnedItem.isNotNullItem()) {
                                        if (!InventoryService.gI().addItemBag(player, returnedItem)) {
                                            refundBagFull = true;
                                        }
                                    }
                                }
                                if (refundBagFull && returnedItem != null && returnedItem.isNotNullItem() && returnedItem.template != null) {
                                    boolean queuedInbox = false;
                                    if (player.session != null && player.session.userId > 0) {
                                        String optsJson = null;
                                        if (returnedItem.itemOptions != null && !returnedItem.itemOptions.isEmpty()) {
                                            StringBuilder sb = new StringBuilder("[");
                                            boolean first = true;
                                            for (Item.ItemOption opt : returnedItem.itemOptions) {
                                                if (opt == null || opt.optionTemplate == null) {
                                                    continue;
                                                }
                                                if (!first) {
                                                    sb.append(",");
                                                }
                                                sb.append("[").append(opt.optionTemplate.id).append(",").append(opt.param).append("]");
                                                first = false;
                                            }
                                            sb.append("]");
                                            if (!first) {
                                                optsJson = sb.toString();
                                            }
                                        }
                                        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
                                        String refKey = "STK_REFUND:" + player.id + ":" + returnedItem.template.id + ":" + System.nanoTime();
                                        queuedInbox = database.RewardInboxDAO.enqueueReward(
                                                player.session.userId, pid, "EVENT", refKey,
                                                "Hoàn trả Sách Tuyệt Kỹ (túi đầy)",
                                                returnedItem.template.id, Math.max(1, returnedItem.quantity), optsJson,
                                                0L, 0, 0, 0, null);
                                        if (queuedInbox) {
                                            utils.Logger.warning("[Command] sach tuyet ky refund bag full -> queued inbox player="
                                                    + player.id + " itemId=" + returnedItem.template.id + " ref=" + refKey + "\n");
                                        } else {
                                            utils.Logger.error("[Command] CRITICAL: sach tuyet ky refund bag full & inbox failed player="
                                                    + player.id + " itemId=" + returnedItem.template.id + " ref=" + refKey + "\n");
                                        }
                                    } else {
                                        utils.Logger.error("[Command] CRITICAL: sach tuyet ky refund bag full & no valid session player="
                                                + player.id + " itemId=" + returnedItem.template.id + "\n");
                                    }
                                    Service.gI().sendThongBao(player, queuedInbox
                                            ? "Hành trang đầy, Sách Tuyệt Kỹ đã được gửi vào Hộp Thư Thưởng."
                                            : "Hành trang đầy khi hoàn trả Sách Tuyệt Kỹ, vui lòng liên hệ Admin!");
                                }
                            }
                        }
                        if (equippedName != null) {
                            InventoryService.gI().sendItemBags(player);
                            InventoryService.gI().sendItemBody(player);
                            Service.gI().Send_Caitrang(pet);
                            Service.gI().Send_Caitrang(player);
                            Service.gI().sendThongBao(player, "Đã dùng " + equippedName + " cho đệ tử");
                        } else if (powerTooLow) {
                            Service.gI().sendThongBaoOK(player, "Đệ tử cần đạt 1tr5 sức mạnh để trang bị.");
                        }
                    } else {
                        Service.gI().sendThongBaoOK(player, "Chỉ đệ tử (Goku vô cực, Kid Beerus, Jiren, Đệ Black Goku) mới có thể dùng sách tuyệt kỹ.");
                    }
                    return true;
                }
            }
        }
        return false;
    }
}
