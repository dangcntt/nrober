package shop;

import player_system.Template;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import utils.SkillUtil;

/**
 *
 * @author By beardev
 * 
 */

public class ItemShop {

    public TabShop tabShop;

    public int id;

    public Template.ItemTemplate temp;

    public boolean isNew;

    public List<Item.ItemOption> options;

    public byte typeSell;

    public int iconSpec;

    public int cost;

    public ItemShop() {
        this.options = new ArrayList<>();
    }

    public ItemShop(ItemShop itemShop) {
        this.options = new ArrayList<>();
        this.tabShop = itemShop.tabShop;
        this.id = itemShop.id;
        this.temp = itemShop.temp;
        this.isNew = itemShop.isNew;
        this.typeSell = itemShop.typeSell;
        this.iconSpec = itemShop.iconSpec;
        this.cost = itemShop.cost;
        if (itemShop.options != null) {
            for (Item.ItemOption io : itemShop.options) {
                if (io != null) {
                    this.options.add(new Item.ItemOption(io));
                }
            }
        }
    }

    public void dispose() {
        this.tabShop = null;
        this.temp = null;
        if (this.options != null) {
            for (Item.ItemOption io : this.options) {
                if (io != null) {
                    io.dispose();
                }
            }
            this.options.clear();
        }
        this.options = null;
    }

        public byte getLevelSkill() {
        if (temp == null || temp.name == null) {
            return 0;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)$").matcher(temp.name.trim());
        if (!matcher.find()) {
            return 0;
        }
        try {
            int level = Integer.parseInt(matcher.group(1));
            return (byte) Math.max(0, Math.min(Byte.MAX_VALUE, level));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    
//   public long getPowerRequire() {
//   
//    return (long) SkillUtil.getSkillByItemID(temp.id, getLevelSkill()).powRequire;
//}

    
}
