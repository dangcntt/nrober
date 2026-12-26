package npc;

import consts.ConstNpc;
import item.Item;
import map.service.NpcManager;
import player.Inventory;
import player.Player;
import services.Service;
import utils.Util;
import network.Message;
import services.ItemService;
import services.PlayerService;
import services.InventoryService;
import utils.Logger;

public class MagicTree {

    public static final byte MAX_LEVEL = 10;

    public static final short[] PEA_TEMP = {13, 60, 61, 62, 63, 64, 65, 352, 523, 595};
    public static final int[] PEA_PARAM = {100, 500, 2, 4, 8, 16, 32, 64, 128, 256};

    private static final int[][][] POS_PEAS = {
        {{19, 22}, {-1, 16}, {3, 10}, {19, 8}, {9, 0}},
        {{-1, 27}, {22, 35}, {15, 24}, {0, 17}, {-1, 7}, {26, 5}, {5, 0}},
        {{25, 41}, {-1, 40}, {25, 34}, {3, 32}, {25, 23}, {10, 19}, {2, 12}, {17, 10}, {4, 5}},
        {{3, 44}, {21, 49}, {25, 39}, {4, 30}, {29, 25}, {0, 18}, {21, 15}, {14, 39}, {18, 25}, {4, 7}, {15, 0}},
        {{21, 58}, {0, 56}, {18, 48}, {10, 0}, {25, 38}, {0, 26}, {14, 28}, {25, 16}, {1, 14}, {22, 7}, {10, 14}, {28, 23}, {15, 16}},
        {{25, 63}, {0, 66}, {21, 52}, {3, 55}, {14, 60}, {3, 45}, {22, 43}, {10, 35}, {22, 28}, {3, 28}, {18, 17}, {3, 14}, {17, 6}, {11, 22}, {6, 1}},
        {{32, 86}, {5, 77}, {25, 77}, {8, 89}, {29, 68}, {4, 63}, {18, 61}, {33, 53}, {8, 48}, {26, 39}, {11, 36}, {33, 23}, {18, 25}, {4, 20}, {26, 12}, {12, 7}, {19, 0}},
        {{32, 86}, {5, 77}, {25, 77}, {8, 89}, {29, 68}, {4, 63}, {18, 61}, {33, 53}, {8, 48}, {26, 39}, {11, 36}, {33, 23}, {18, 25}, {4, 20}, {26, 12}, {12, 7}, {19, 0}, {19, 0}, {19, 0}},
        {{32, 86}, {5, 77}, {25, 77}, {8, 89}, {29, 68}, {4, 63}, {18, 61}, {33, 53}, {8, 48}, {26, 39}, {11, 36}, {33, 23}, {18, 25}, {4, 20}, {26, 12}, {12, 7}, {19, 0}, {19, 0}, {19, 0}, {19, 0}, {19, 0}},
        {{32, 86}, {5, 77}, {25, 77}, {8, 89}, {29, 68}, {4, 63}, {18, 61}, {33, 53}, {8, 48}, {26, 39}, {11, 36}, {33, 23}, {18, 25}, {4, 20}, {26, 12}, {12, 7}, {19, 0}, {19, 0}, {19, 0}, {19, 0}, {19, 0}, {19, 0}, {19, 0}}};

    //days - hours - mins - gold
    private static final short[][] PEA_UPGRADE = {
        {0, 0, 10, 5}, {0, 1, 40, 10}, {0, 16, 40, 100}, {6, 22, 0, 1},
        {13, 21, 0, 10}, {27, 18, 0, 20}, {55, 13, 0, 50}, {69, 10, 0, 100},
        {104, 4, 0, 300}, {0, 0, 0, 0}
    };

    //icon magic tree [gender][level]
    private static final short[][] ID_MAGIC_TREE = {
        {84, 85, 86, 87, 88, 89, 90, 90, 90, 90},
        {371, 372, 373, 374, 375, 376, 377, 377, 377, 377},
        {378, 379, 380, 381, 382, 383, 384, 384, 384, 384}};
    private static final short[][] POS_MAGIC_TREE = {{348, 336}, {372, 336}, {348, 336}};

    private static final int[] UPGRADE_GEM = {20, 50, 120, 300, 800, 1500, 3000, 6000, 7500, 10000};
    private static final int[] HARVEST_GEM = {1, 2, 5, 7, 9, 12, 15, 20, 25, 30};

    private boolean loadedMagicTreeToPlayer;
    private Player player;

    public byte level;
    public int currPeas;
    public boolean isUpgrade;
    public long lastTimeHarvest;
    public long lastTimeUpgrade;

    public MagicTree(Player player, byte level, byte currPeas, long lastTimeHarvest, boolean isUpgrade, long lastTimeUpgrade) {
        this.player = player;
        this.level = level;
        this.currPeas = currPeas;
        if (this.currPeas > this.getMaxPea()) {
            this.currPeas = this.getMaxPea();
        }
        this.isUpgrade = isUpgrade;
        this.lastTimeHarvest = lastTimeHarvest;
        this.lastTimeUpgrade = lastTimeUpgrade;
    }

    public void update() {
        if (!isUpgrade) {
            if (this.currPeas < this.getMaxPea()) {
                int timeThrow = (int) ((System.currentTimeMillis() - lastTimeHarvest) / 1000);
                int numPeaRelease = timeThrow / getSecondPerPea();
                if (numPeaRelease > 0) {
                    this.currPeas += numPeaRelease;
                    if (this.currPeas >= this.getMaxPea()) {
                        this.currPeas = this.getMaxPea();
                        this.lastTimeHarvest = System.currentTimeMillis();
                    } else {
                        this.lastTimeHarvest += (long) numPeaRelease * getSecondPerPea() * 1000L;
                    }
                }
            }
        } else {
            if (Util.canDoWithTime(lastTimeUpgrade, getTimeUpgrade())) {
                if (this.level < MAX_LEVEL) {
                    this.level++;
                }
                this.isUpgrade = false;
            }
        }
    }

    public void loadMagicTree() {
        if (this.player == null || !isValidLevel(this.level)) {
            return;
        }
        int genderIdx = this.player.gender;
        if (genderIdx < 0 || genderIdx >= ID_MAGIC_TREE.length || genderIdx >= POS_MAGIC_TREE.length) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-34);
            msg.writer().writeByte(0);

            msg.writer().writeShort(ID_MAGIC_TREE[genderIdx][level - 1]);

            msg.writer().writeUTF("Đậu thần cấp " + level);
            msg.writer().writeShort(POS_MAGIC_TREE[genderIdx][0]);
            msg.writer().writeShort(POS_MAGIC_TREE[genderIdx][1]);
            msg.writer().writeByte(level);
            msg.writer().writeShort(this.currPeas);
            msg.writer().writeShort(getMaxPea());
            msg.writer().writeUTF("Đang kết hạt\nCây lớn sinh nhiều hạt hơn");
            msg.writer().writeInt(this.isUpgrade ? getSecondUpgrade() : getSecondPea()); //seconds
            msg.writer().writeByte(POS_PEAS[this.level - 1].length); //pos pea
            for (int i = 0; i < POS_PEAS[this.level - 1].length; i++) {
                msg.writer().writeByte(POS_PEAS[this.level - 1][i][0]);
                msg.writer().writeByte(POS_PEAS[this.level - 1][i][1]);
            }
            msg.writer().writeBoolean(this.isUpgrade);
            player.sendMessage(msg);
            if (!loadedMagicTreeToPlayer) {
                loadedMagicTreeToPlayer = true;
            }
        } catch (Exception e) {
            Logger.logException(MagicTree.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void openMenuTree() {
        if (this.player == null || this.player.idMark == null || !isValidLevel(this.level)) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-34);
            msg.writer().writeByte(1);
            if (!isUpgrade) {
                msg.writer().writeUTF("Thu\nhoạch");
                if (this.level < MAX_LEVEL) {
                    msg.writer().writeUTF(getTextMenuUpgrade());
                }
                if (this.currPeas < this.getMaxPea()) {
                    msg.writer().writeUTF("Kết hạt\nnhanh\n" + HARVEST_GEM[this.level - 1] + " ngọc");
                    this.player.idMark.setIndexMenu(ConstNpc.MAGIC_TREE_NON_UPGRADE_LEFT_PEA);
                } else {
                    this.player.idMark.setIndexMenu(ConstNpc.MAGIC_TREE_NON_UPGRADE_FULL_PEA);
                }
            } else {
                msg.writer().writeUTF("Nâng cấp\nnhanh\n" + UPGRADE_GEM[this.level - 1] + " ngọc");
                msg.writer().writeUTF("Hủy\nnâng cấp\nhồi " + (PEA_UPGRADE[this.level - 1][3] / 2 + (this.level <= 3 ? " k" : " Tr")) + "\nvàng");
                this.player.idMark.setIndexMenu(ConstNpc.MAGIC_TREE_UPGRADE);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(MagicTree.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void harvestPea() {
        if (this.player == null || this.player.inventory == null || !isValidLevel(this.level)) {
            return;
        }
        int remainingPeas;
        int harvestedCount;
        String peaName = null;
        synchronized (this.player.inventory) {
            if (this.currPeas <= 0 || !isValidLevel(this.level)) {
                return;
            }
            int currPeasTemp = this.currPeas;
            Item pea = ItemService.gI().createNewItem(MagicTree.PEA_TEMP[this.level - 1], currPeasTemp);
            pea.itemOptions.add(new Item.ItemOption(this.level - 1 > 1 ? 2 : 48, MagicTree.PEA_PARAM[this.level - 1]));
            InventoryService.gI().addItemBag(player, pea);
            if (pea.quantity > 0) {
                InventoryService.gI().addItemBox(player, pea);
            }
            remainingPeas = pea.quantity;
            harvestedCount = currPeasTemp - remainingPeas;
            if (remainingPeas == currPeasTemp) {
                return;
            }
            this.currPeas = (byte) remainingPeas;
            this.lastTimeHarvest = System.currentTimeMillis();
            if (pea.template != null) {
                peaName = pea.template.name;
            }
        }
        if (harvestedCount > 0 && peaName != null) {
            Service.gI().sendThongBao(player, "Bạn vừa thu hoạch được " + harvestedCount + " hạt " + peaName);
        }
        InventoryService.gI().sendItemBags(player);
        Message msg = null;
        try {
            msg = new Message(-34);
            msg.writer().writeByte(2);
            msg.writer().writeShort(remainingPeas);
            msg.writer().writeInt(getSecondPea());
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(MagicTree.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void showConfirmUpgradeMagicTree() {
        if (this.player == null || this.player.zone == null || this.player.zone.map == null) {
            return;
        }
        Npc npc = NpcManager.getByIdAndMap(ConstNpc.DAU_THAN, this.player.zone.map.mapId);
        if (npc != null) {
            npc.createOtherMenu(player, ConstNpc.MAGIC_TREE_CONFIRM_UPGRADE, "Bạn có chắc chắn nâng cấp cây đậu?", "OK", "Từ chối");
        }
    }

    public void showConfirmUnuppgradeMagicTree() {
        if (this.player == null || this.player.zone == null || this.player.zone.map == null) {
            return;
        }
        Npc npc = NpcManager.getByIdAndMap(ConstNpc.DAU_THAN, this.player.zone.map.mapId);
        if (npc != null) {
            npc.createOtherMenu(player, ConstNpc.MAGIC_TREE_CONFIRM_UNUPGRADE, "Bạn có chắc chắn hủy nâng cấp cây đậu?", "OK", "Từ chối");
        }
    }

    public void upgradeMagicTree() {
        if (this.isUpgrade || this.level >= MAX_LEVEL) {
            return;
        }
        int idx = this.level - 1;
        if (idx < 0 || idx >= PEA_UPGRADE.length) {
            return;
        }
        short gold = PEA_UPGRADE[idx][3];
        long goldRequire = (long) gold * (this.level <= 3 ? 1000L : 1000000L);
        long missingGold = 0;
        boolean upgraded = false;
        synchronized (this.player.inventory) {
            if (this.isUpgrade || this.level >= MAX_LEVEL) {
                return;
            }
            if (this.player.inventory.gold < goldRequire) {
                missingGold = goldRequire - this.player.inventory.gold;
            } else {
                this.player.inventory.gold -= goldRequire;
                this.isUpgrade = true;
                this.lastTimeUpgrade = System.currentTimeMillis();
                upgraded = true;
            }
        }
        if (!upgraded) {
            Service.gI().sendThongBao(player, "Bạn không đủ vàng để nâng cấp, còn thiếu "
                    + missingGold + " vàng nữa");
        } else {
            PlayerService.gI().sendInfoHpMpMoney(this.player);
            this.loadMagicTree();
        }
    }

    public void unupgradeMagicTree() {
        if (!this.isUpgrade) {
            return;
        }
        int idx = this.level - 1;
        if (idx < 0 || idx >= PEA_UPGRADE.length) {
            return;
        }
        short gold = PEA_UPGRADE[idx][3];
        long goldReturn = (long) gold * (this.level <= 3 ? 1000L : 1000000L) / 2L;
        synchronized (this.player.inventory) {
            if (!this.isUpgrade) {
                return;
            }
            this.isUpgrade = false;
            this.player.inventory.gold = Math.min(Inventory.LIMIT_GOLD, this.player.inventory.gold + goldReturn);
        }
        PlayerService.gI().sendInfoHpMpMoney(this.player);
        this.loadMagicTree();
    }

    public void fastRespawnPea() {
        int idx = this.level - 1;
        if (idx < 0 || idx >= HARVEST_GEM.length) {
            return;
        }
        int gemRequired = HARVEST_GEM[idx];
        int missingGem = 0;
        boolean ok = false;
        synchronized (this.player.inventory) {
            if (this.player.inventory.gem >= gemRequired) {
                this.player.inventory.gem -= gemRequired;
                this.currPeas = this.getMaxPea();
                ok = true;
            } else {
                missingGem = gemRequired - this.player.inventory.gem;
            }
        }
        if (ok) {
            Service.gI().sendMoney(player);
            this.loadMagicTree();
        } else {
            Service.gI().sendThongBao(player, "Bạn không đủ gem để kết hạt nhanh, còn thiếu "
                    + missingGem + " gem.");
        }
    }

    public void fastUpgradeMagicTree() {
        int idx = this.level - 1;
        if (idx < 0 || idx >= UPGRADE_GEM.length) {
            return;
        }
        int upgradeGemCost = UPGRADE_GEM[idx];
        boolean ok = false;
        synchronized (this.player.inventory) {
            if (this.level < MAX_LEVEL && this.player.inventory.gem >= upgradeGemCost) {
                this.player.inventory.gem -= upgradeGemCost;
                this.level++;
                this.isUpgrade = false;
                ok = true;
            }
        }
        if (ok) {
            Service.gI().sendMoney(player);
            this.loadMagicTree();
            Service.gI().sendThongBao(player, "Nâng cấp nhanh thành công! Bạn đã mất " + upgradeGemCost + " ngọc.");
        } else {
            Service.gI().sendThongBao(player, "Bạn không đủ ngọc để nâng cấp nhanh hoặc cây đã đạt cấp tối đa.");
        }
    }

    private byte getMaxPea() {
        return (byte) ((this.level - 1) * 2 + 5);
    }

    private short getSecondPerPea() {
        return (short) (this.level * 60);
    }

    private int getSecondPea() {
        short secondPerPea = (short) getSecondPerPea();
        long timePeaRelease = lastTimeHarvest + secondPerPea * 1000L;
        int secondLeft = (int) ((timePeaRelease - System.currentTimeMillis()) / 1000L);
        return secondLeft < 0 ? 0 : secondLeft;
    }

    private int getSecondUpgrade() {
        return (int) ((lastTimeUpgrade + getTimeUpgrade() - System.currentTimeMillis()) / 1000);
    }

    private boolean isValidLevel(int lvl) {
        return lvl >= 1
                && lvl <= MAX_LEVEL
                && lvl <= PEA_TEMP.length
                && lvl <= PEA_PARAM.length
                && lvl <= POS_PEAS.length
                && lvl <= PEA_UPGRADE.length
                && lvl <= UPGRADE_GEM.length
                && lvl <= HARVEST_GEM.length;
    }

    private String getTextMenuUpgrade() {
        if (!isValidLevel(this.level)) {
            return "Nâng cấp";
        }
        String text = "Nâng cấp\n";
        short d = PEA_UPGRADE[this.level - 1][0];
        short h = PEA_UPGRADE[this.level - 1][1];
        short m = PEA_UPGRADE[this.level - 1][2];
        short gold = PEA_UPGRADE[this.level - 1][3];
        if (d != 0) {
            text += d + "d";
        }
        if (h != 0) {
            text += h + "h";
        }
        if (m != 0) {
            text += m + "'";
        }
        text += "\n" + gold + (this.level <= 3 ? " k" : " Tr") + "\nvàng";
        return text;
    }

    private long getTimeUpgrade() {
        if (!isValidLevel(this.level)) {
            return 0L;
        }
        short d = PEA_UPGRADE[this.level - 1][0];
        short h = PEA_UPGRADE[this.level - 1][1];
        short m = PEA_UPGRADE[this.level - 1][2];
        return d * 24 * 60 * 60 * 1000L + h * 60 * 60 * 1000L + m * 60 * 1000L;
    }

    public void dispose() {
        this.player = null;
    }

    public int addPeaHarvest(byte level, int quantity) {
        if (this.player == null || this.player.inventory == null || quantity <= 0) {
            return Math.max(0, quantity);
        }
        if (level < 1 || level > PEA_TEMP.length || level > PEA_PARAM.length) {
            return quantity;
        }
        int remaining;
        int harvested;
        String peaName = null;
        synchronized (this.player.inventory) {
            Item pea = ItemService.gI().createNewItem(MagicTree.PEA_TEMP[level - 1], quantity);
            if (pea == null || pea.template == null) {
                return quantity;
            }
            pea.itemOptions.add(new Item.ItemOption(level - 1 > 1 ? 2 : 48, MagicTree.PEA_PARAM[level - 1]));
            InventoryService.gI().addItemBag(player, pea);
            if (pea.quantity > 0) {
                InventoryService.gI().addItemBox(player, pea);
            }
            remaining = pea.quantity;
            harvested = quantity - remaining;
            peaName = pea.template.name;
        }
        if (harvested > 0 && peaName != null) {
            Service.gI().sendThongBao(player, "Bạn vừa thu hoạch được " + harvested + " hạt " + peaName);
        }
        return remaining;
    }

}
