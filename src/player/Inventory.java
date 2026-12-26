package player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import consts.ConstTaskBadges;
import item.Item;
import item.Item.ItemOption;
import task.BadgesTaskService;

/**
 *
 * @author By beardev
 *
 */
public class Inventory {

    public static final long LIMIT_GOLD = 200_000_000_000L;
    public static final int MAX_ITEMS_BAG = 120;
    public static final int MAX_ITEMS_BOX = 100;
    public Item trainArmor;
    public List<String> giftCode;
    public List<Item> itemsBody;
    public List<Item> itemsBag;
    public List<Item> itemsBox;

    public List<Item> itemsBoxCrackBall;
    public List<Item> itemsDaBan;

    public long gold;
    public int gem;
    public int ruby;
    public int coupon;
    public int event;

    public Inventory() {
        itemsBody = new ArrayList<>();
        itemsBag = new ArrayList<>();
        itemsBox = new ArrayList<>();
        itemsBoxCrackBall = new ArrayList<>();
        itemsDaBan = new ArrayList<>();
        giftCode = new ArrayList<>();
    }

    public int getGem() {
        return this.gem;
    }

    public int getParam(Item it, int id) {
        if (it == null || it.itemOptions == null) {
            return 0;
        }
        for (ItemOption op : it.itemOptions) {
            if (op != null && op.optionTemplate != null && op.optionTemplate.id == id) {
                return op.param;
            }
        }
        return 0;
    }

    public boolean haveOption(List<Item> l, int index, int id) {
        if (l == null || index < 0 || index >= l.size()) {
            return false;
        }
        Item it = l.get(index);
        if (it != null && it.isNotNullItem() && it.itemOptions != null) {
            return it.itemOptions.stream().anyMatch(op -> op != null && op.optionTemplate != null && op.optionTemplate.id == id);
        }
        return false;
    }

    public void subGem(int num) {
        if (num <= 0) {
            return;
        }
        this.gem = Math.max(0, this.gem - num);
    }

    public void subRuby(int num) {
        if (num <= 0) {
            return;
        }
        this.ruby = Math.max(0, this.ruby - num);
    }

    public void subGold(int num) {
        if (num <= 0) {
            return;
        }
        this.gold = Math.max(0L, this.gold - num);
    }

    public void addGold(int gold) {
        if (gold <= 0) {
            return;
        }
        this.gold += gold;
        if (this.gold > LIMIT_GOLD) {
            this.gold = LIMIT_GOLD;
        }
    }

    public void dispose() {
        if (this.trainArmor != null) {
            this.trainArmor.dispose();
        }
        this.trainArmor = null;
        if (this.itemsBody != null) {
            for (Item it : this.itemsBody) {
                if (it != null) {
                    it.dispose();
                }
            }
            this.itemsBody.clear();
        }
        if (this.itemsBag != null) {
            for (Item it : this.itemsBag) {
                if (it != null) {
                    it.dispose();
                }
            }
            this.itemsBag.clear();
        }
        if (this.itemsBox != null) {
            for (Item it : this.itemsBox) {
                if (it != null) {
                    it.dispose();
                }
            }
            this.itemsBox.clear();
        }
        if (this.itemsBoxCrackBall != null) {
            for (Item it : this.itemsBoxCrackBall) {
                if (it != null) {
                    it.dispose();
                }
            }
            this.itemsBoxCrackBall.clear();
        }
        if (this.itemsDaBan != null) {
            for (Item it : this.itemsDaBan) {
                if (it != null) {
                    it.dispose();
                }
            }
            this.itemsDaBan.clear();
        }
        this.itemsBody = null;
        this.itemsBag = null;
        this.itemsBox = null;
        this.itemsBoxCrackBall = null;
        this.itemsDaBan = null;
    }

    public void checkAndUpdateMeRongBadges(Player player) {
        if (player == null) {
            return;
        }
        int matchedCount = 0;
        synchronized (this) {
            Set<Integer> checkedItemIds = new HashSet<>();

            List<List<Item>> inventories = Arrays.asList(
                    this.itemsBag,
                    this.itemsBox,
                    this.itemsBody
            );

            for (List<Item> inventory : inventories) {
                if (inventory == null) {
                    continue;
                }
                for (Item item : inventory) {
                    if (item != null && item.template != null && isPermanent(item)) {
                        int itemId = item.template.id;
                        if (itemId >= 1765 && itemId <= 1771 && checkedItemIds.add(itemId)) {
                            matchedCount++;
                        }
                    }
                }
            }
        }
        if (matchedCount > 0) {
            BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.ME_RONG, matchedCount);
        }
    }

    private boolean isPermanent(Item item) {
        return item != null && item.getOptionById(93) == null;
    }
}
