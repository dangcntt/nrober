package managers;
import data.LocalManager;
import player_system.GiftCode;
import player.Player;
import map.service.NpcService;
import services.Service;
import java.util.ArrayList;
import services.InventoryService;

public class GiftCodeManager {

    public String name;
    public final ArrayList<GiftCode> listGiftCode = new ArrayList<>();

    private static GiftCodeManager instance;

    public static GiftCodeManager gI() {
        if (instance == null) {
            instance = new GiftCodeManager();
        }
        return instance;
    }

    private static String normalizeCode(String rawCode) {
        if (rawCode == null) {
            return "";
        }
        return rawCode.trim().toUpperCase();
    }

    private static boolean isUsedNormalized(Player player, String normalizedCode) {
        if (player == null || player.giftCode == null || player.giftCode.rewards == null || normalizedCode.isEmpty()) {
            return false;
        }
        for (String used : player.giftCode.rewards) {
            if (normalizedCode.equals(normalizeCode(used))) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean containsCode(String code) {
        String normalized = normalizeCode(code);
        if (normalized.isEmpty()) {
            return false;
        }
        for (GiftCode giftCode : listGiftCode) {
            if (giftCode != null && normalized.equals(normalizeCode(giftCode.code))) {
                return true;
            }
        }
        return false;
    }

    public synchronized GiftCode checkUseGiftCode(Player player, String code) {
        if (player == null || code == null) {
            return null;
        }
        String normalized = normalizeCode(code);
        if (normalized.isEmpty()) {
            return null;
        }
        for (GiftCode giftCode : listGiftCode) {
            if (giftCode != null && normalized.equals(normalizeCode(giftCode.code))) {
                if (giftCode.timeCode()) {
                    Service.gI().sendThongBaoOK(player, "Code đã hết hạn");
                    return null;
                }
                if (giftCode.countLeft <= 0) {
                    Service.gI().sendThongBaoOK(player, "Giftcode đã hết");
                    return null;
                } else if (giftCode.isUsedGiftCode(player) || isUsedNormalized(player, normalized)) {
                    Service.gI().sendThongBaoOK(player, "Tham lam!");
                    return null;
                }
                int requiredSlots = 0;
                if (giftCode.detail != null) {
                    for (java.util.Map.Entry<Integer, Integer> e : giftCode.detail.entrySet()) {
                        int idItem = e.getKey();
                        int qty = e.getValue() != null ? e.getValue() : 0;
                        if (idItem < 0 || qty <= 0) {
                            continue;
                        }
                        player_system.Template.ItemTemplate tpl = (server.Manager.ITEM_TEMPLATES != null
                                && idItem >= 0 && idItem < server.Manager.ITEM_TEMPLATES.size())
                                ? server.Manager.ITEM_TEMPLATES.get(idItem)
                                : null;
                        if (tpl != null && !tpl.isUpToUp) {
                            requiredSlots += qty;
                        } else {
                            requiredSlots += 1;
                        }
                    }
                }
                if (requiredSlots > 0 && InventoryService.gI().getCountEmptyBag(player) < requiredSlots) {
                    Service.gI().sendThongBaoOK(player, "Cần tối thiểu " + requiredSlots + " ô hành trang trống");
                    return null;
                }
                giftCode.countLeft -= 1;
                player.giftCode.add(normalized);
                return giftCode;
            }
        }
        return null;
    }

    public synchronized void rollbackUseGiftCode(Player player, GiftCode giftCode, String code) {
        if (giftCode != null) {
            giftCode.countLeft += 1;
        }
        String normalized = normalizeCode(code);
        if (player != null && player.giftCode != null && player.giftCode.rewards != null && !normalized.isEmpty()) {
            for (int i = player.giftCode.rewards.size() - 1; i >= 0; i--) {
                if (normalized.equals(normalizeCode(player.giftCode.rewards.get(i)))) {
                    player.giftCode.rewards.remove(i);
                    break;
                }
            }
        }
    }

    public void rollbackGiftCodeInDb(GiftCode giftcode) {
        if (giftcode == null) {
            return;
        }
        int idToSave;
        synchronized (this) {
            idToSave = giftcode.id;
        }
        try {
            LocalManager.executeUpdate("update giftcode set count_left = count_left + 1 where id = ?", idToSave);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void updateGiftCode(GiftCode giftcode) {
        if (giftcode == null) {
            return;
        }
        int idToSave;
        synchronized (this) {
            idToSave = giftcode.id;
        }
        try {
            LocalManager.executeUpdate(
                    "update giftcode set count_left = count_left - 1 where id = ? and count_left > 0",
                    idToSave);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void checkInfomationGiftCode(Player p) {
        if (listGiftCode.isEmpty()) {
            NpcService.gI().createTutorial(p, 5073, "Hiện chưa có Giftcode nào.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (GiftCode giftCode : listGiftCode) {
            sb.append("Code: ").append(giftCode.code).append(", Số lượng còn lại: ").append(giftCode.countLeft).append(", ")
                    .append("Ngày tạo: ")
                    .append(giftCode.datecreate).append(", Ngày hết hạn: ").append(giftCode.dateexpired)
                    .append("\n");
        }
        sb.deleteCharAt(sb.length() - 1);
        NpcService.gI().createTutorial(p, 5073, sb.toString());
    }

}