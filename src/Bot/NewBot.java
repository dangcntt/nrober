package Bot;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import player_system.Template;
import server.Manager;
import services.ItemService;

public class NewBot {

    public static NewBot i;

    public boolean LOAD_PART = true;
    public int MAXPART = 0;
    public static int[][] PARTBOT = new int[0][4];

    private final String[] FIRST_NAMES = java.util.stream.IntStream.rangeClosed(1, 50000)
            .mapToObj(i -> "beardev" + i)
            .toArray(String[]::new);

    public static NewBot gI() {
        if (i == null) {
            i = new NewBot();
        }
        return i;
    }

    public synchronized void LoadPart() {
        if (LOAD_PART && Manager.ITEM_TEMPLATES != null && !Manager.ITEM_TEMPLATES.isEmpty()) {
            List<int[]> parts = new ArrayList<>();
            for (Template.ItemTemplate it : Manager.ITEM_TEMPLATES) {
                if (it != null && it.type == 5) {
                    if (it.head != -1 && it.leg != -1 && it.body != -1 && it.leg != 194) {
                        parts.add(new int[]{it.head, it.leg, it.body, it.gender});
                    }
                }
            }
            PARTBOT = parts.toArray(new int[0][]);
            MAXPART = PARTBOT.length;
            LOAD_PART = false;
        }
    }

    public String Getname() {
        return FIRST_NAMES[ThreadLocalRandom.current().nextInt(FIRST_NAMES.length)];
    }

    public int getIndex(int gender) {
        if (MAXPART <= 0 || PARTBOT.length == 0) {
            return -1;
        }
        int limit = Math.min(MAXPART, PARTBOT.length);
        List<Integer> matched = new ArrayList<>();
        for (int idx = 0; idx < limit; idx++) {
            if (PARTBOT[idx][3] == gender) {
                matched.add(idx);
            }
        }
        if (!matched.isEmpty()) {
            return matched.get(ThreadLocalRandom.current().nextInt(matched.size()));
        }
        return ThreadLocalRandom.current().nextInt(limit);
    }

    public void runBot(int type, BotGiaoDich shop, int slot) {
        if (slot <= 0) {
            return;
        }
        LoadPart();
        if (MAXPART <= 0 || PARTBOT.length == 0) {
            return;
        }
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < slot; i++) {
            int Gender = rng.nextInt(3);
            int Random1 = getIndex(Gender);
            if (Random1 < 0 || Random1 >= PARTBOT.length) {
                continue;
            }
            int head = PARTBOT[Random1][0];
            int leg = PARTBOT[Random1][1];
            int body = PARTBOT[Random1][2];

            BotGiaoDich shopBotCopy = null;
            if (shop != null) {
                shopBotCopy = new BotGiaoDich(shop);
            }

            int flag = 0;
            if (Manager.gI().FLAGS_BAGS != null && !Manager.gI().FLAGS_BAGS.isEmpty()) {
                Template.FlagBag fb = Manager.gI().FLAGS_BAGS.get(rng.nextInt(Manager.gI().FLAGS_BAGS.size()));
                if (fb != null) {
                    flag = fb.id;
                }
            }

            Bot b;
            if (type == 3) {
                b = new BotAttackplayer((short) head, (short) body, (short) leg, type, Getname(), (short) flag);
            } else {
                b = new Bot((short) head, (short) body, (short) leg, type, Getname(), shopBotCopy, (short) flag);
            }

            BotSanBoss bos = new BotSanBoss(b);
            BotPemQuai mo1 = new BotPemQuai(b);
            b.mo1 = mo1;
            b.boss = bos;

            int congThem = rng.nextInt(50000000);
            if (b.nPoint != null) {
                b.nPoint.limitPower = 8;
                b.nPoint.power = 1000L + congThem;
                b.nPoint.tiemNang = 20000000L + congThem;
                b.nPoint.dameg = 600000;
                b.nPoint.mpg = 600000;
                b.nPoint.mpMax = 2000000000;
                b.nPoint.mp = 600000;
                b.nPoint.hpg = 675000;
                b.nPoint.hpMax = 675000;
                b.nPoint.hp = 600000;
                b.nPoint.maxStamina = 20000;
                b.nPoint.stamina = 20000;
                b.nPoint.critg = 10;
                b.nPoint.defg = 10;
            }
            b.gender = (byte) Gender;
            if (b.charms != null) {
                b.charms.tdThuHut = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000);
            }

            if (b.inventory != null && b.inventory.itemsBag != null) {
                for (int j = 0; j < 500; j++) {
                    b.inventory.itemsBag.add(ItemService.gI().createItemNull());
                }
            }

            if (shopBotCopy != null) {
                shopBotCopy.bot = b;
            }

            if (type != 3) {
                b.leakSkill();
            }
            if (b.joinMap()) {
                BotManager.gI().bot.add(b);
            }
        }
    }

}
