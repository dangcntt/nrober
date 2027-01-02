package data;

import player_system.Template.HeadAvatar;
import player_system.Template.MapTemplate;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import utils.FileIO;
import services.Service;
import skill.NClass;
import skill.Skill;
import player_system.Template.MobTemplate;
import player_system.Template.NpcTemplate;
import player_system.Template.SkillTemplate;
import interfaces.ISession;
import network.Message;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import server.Manager;
import network.MySession;
import utils.Logger;

import player_system.Template.BgItem;

public class DataGame {

    public static byte vsData = 16;
    public static byte vsMap = 12;
    public static byte vsSkill = 3;
    public static byte vsItem = 30;
    public static int vsRes = 3;
    public static short maxSmallVersion = 32767;
    private static volatile byte[][] SMALL_VERSION_BY_ZOOM;
    private static volatile byte[][] BG_ITEM_VERSION_BY_ZOOM;

    public static synchronized void initAssetVersions() {
        if (SMALL_VERSION_BY_ZOOM != null && BG_ITEM_VERSION_BY_ZOOM != null) {
            return;
        }
        long st = System.currentTimeMillis();

        byte[][] smallArr = new byte[5][maxSmallVersion];
        int iconCount = 0;
        for (int zoom = 1; zoom <= 4; zoom++) {
            File dir = new File("data/icon/x" + zoom);
            File[] files = dir.listFiles();
            if (files == null) {
                continue;
            }
            int zCount = 0;
            for (File f : files) {
                if (f == null || !f.isFile()) {
                    continue;
                }
                String name = f.getName();
                if (!name.endsWith(".png")) {
                    continue;
                }
                try {
                    int id = Integer.parseInt(name.substring(0, name.length() - 4));
                    if (id >= 0 && id < maxSmallVersion) {
                        smallArr[zoom][id] = (byte) (f.length() % 127);
                        zCount++;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            if (zCount > iconCount) {
                iconCount = zCount;
            }
        }

        int maxIdImage = -1;
        if (Manager.BG_ITEMS != null) {
            for (BgItem bgItem : Manager.BG_ITEMS) {
                if (bgItem != null && bgItem.idImage > maxIdImage) {
                    maxIdImage = bgItem.idImage;
                }
            }
        }
        File[][] bgFilesByZoom = new File[5][];
        for (int zoom = 1; zoom <= 4; zoom++) {
            File dir = new File("data/item_bg_temp/x" + zoom);
            File[] files = dir.listFiles();
            bgFilesByZoom[zoom] = files;
            if (files == null) {
                continue;
            }
            for (File f : files) {
                if (f == null || !f.isFile()) {
                    continue;
                }
                String name = f.getName();
                if (!name.endsWith(".png")) {
                    continue;
                }
                try {
                    int id = Integer.parseInt(name.substring(0, name.length() - 4));
                    if (id > maxIdImage) {
                        maxIdImage = id;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        int bgItemSize = Manager.BG_ITEMS != null ? Manager.BG_ITEMS.size() : 0;
        int bgLen = Math.min(Short.MAX_VALUE, Math.max(maxIdImage + 1, bgItemSize));
        if (bgLen <= 0) {
            bgLen = 1;
        }
        byte[][] bgArr = new byte[5][bgLen];
        for (int zoom = 1; zoom <= 4; zoom++) {
            File[] files = bgFilesByZoom[zoom];
            if (files == null) {
                continue;
            }
            for (File f : files) {
                if (f == null || !f.isFile()) {
                    continue;
                }
                String name = f.getName();
                if (!name.endsWith(".png")) {
                    continue;
                }
                try {
                    int id = Integer.parseInt(name.substring(0, name.length() - 4));
                    if (id >= 0 && id < bgLen) {
                        bgArr[zoom][id] = (byte) (f.length() % 127);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        SMALL_VERSION_BY_ZOOM = smallArr;
        BG_ITEM_VERSION_BY_ZOOM = bgArr;
        Logger.success(Logger.GREEN + "Precomputed asset versions (icons=" + iconCount
                + ", bgItems=" + bgLen + ") in " + (System.currentTimeMillis() - st) + " ms\n");
    }

    public static File getIconFile(int iconId) {
        String[] zoomLevels = {"x4", "x3", "x2", "x1"};
        for (String zoom : zoomLevels) {
            File file = new File("data/icon/" + zoom + "/" + iconId + ".png");
            if (file.exists()) {
                return file;
            }
        }
        return new File("data/icon/x4/" + iconId + ".png");
    }

    public static String LINK_IP_PORT = "Ngọc Rồng Online:36.50.134.190:14445:0";
    public static Map<Object, Object> MAP_MOUNT_NUM = new ConcurrentHashMap<>();

    private static int clampZoom(MySession session) {
        if (session == null) {
            return 1;
        }
        return Math.max(1, Math.min(4, session.zoomLevel));
    }

    public static void sendVersionGame(MySession session) {
        Message msg = null;
        try {
            msg = Service.gI().messageNotMap((byte) 4);
            msg.writer().writeByte(vsData);
            msg.writer().writeByte(vsMap);
            msg.writer().writeByte(vsSkill);
            msg.writer().writeByte(vsItem);
            msg.writer().writeByte(0);

            long[] smtieuchuan = {1000L, 3000L, 15000L, 40000L, 90000L, 170000L, 340000L, 700000L,
                1500000L, 15000000L, 150000000L, 1500000000L, 5000000000L, 10000000000L, 40000000000L,
                50010000000L, 60010000000L, 70010000000L, 80010000000L, 100010000000L, 1000010000000L, 10000010000000L};
            msg.writer().writeByte(smtieuchuan.length);
            for (int i = 0; i < smtieuchuan.length; i++) {
                msg.writer().writeLong(smtieuchuan[i]);
            }
            session.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    //vData
    public static void updateData(MySession session) {
        final byte[] dart = FileIO.readFileCached("data/update_data/dart");
        final byte[] arrow = FileIO.readFileCached("data/update_data/arrow");
        final byte[] effect = FileIO.readFileCached("data/update_data/effect");
        final byte[] image = FileIO.readFileCached("data/update_data/image");
        final byte[] part = FileIO.readFileCached("data/update_data/part");
        final byte[] skill = FileIO.readFileCached("data/update_data/skill");
        if (dart == null || arrow == null || effect == null || image == null || part == null || skill == null) {
            Logger.warning("DataGame.updateData: missing update_data file(s)\n");
            return;
        }

        Message msg = null;
        try {
            msg = new Message(-87);
            msg.writer().writeByte(vsData);
            msg.writer().writeInt(dart.length);
            msg.writer().write(dart);
            msg.writer().writeInt(arrow.length);
            msg.writer().write(arrow);
            msg.writer().writeInt(effect.length);
            msg.writer().write(effect);
            msg.writer().writeInt(image.length);
            msg.writer().write(image);
            msg.writer().writeInt(part.length);
            msg.writer().write(part);
            msg.writer().writeInt(skill.length);
            msg.writer().write(skill);

            session.doSendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * Build a map-name array indexed strictly by {@code MapTemplate.id} (0..maxId, max length 255)
     * so ID gaps (e.g. 150, 174-182, 189-192, 194, 198-199) never shift or truncate client mapNames.
     */
    public static String[] buildMapNamesById(MapTemplate[] templates) {
        if (templates == null || templates.length == 0) {
            return new String[0];
        }
        int maxId = -1;
        for (MapTemplate temp : templates) {
            if (temp != null && temp.id >= 0 && temp.id <= 254 && temp.id > maxId) {
                maxId = temp.id;
            }
        }
        if (maxId < 0) {
            return new String[0];
        }
        String[] names = new String[maxId + 1];
        java.util.Arrays.fill(names, "");
        for (MapTemplate temp : templates) {
            if (temp != null && temp.id >= 0 && temp.id < names.length) {
                names[temp.id] = temp.name != null ? temp.name : "";
            }
        }
        return names;
    }

    //vMap
    public static void updateMap(MySession session) {
        Message msg = null;
        try {
            msg = Service.gI().messageNotMap((byte) 6);
            msg.writer().writeByte(vsMap);
            String[] mapNames = buildMapNamesById(Manager.MAP_TEMPLATES);
            msg.writer().writeByte(mapNames.length);
            for (String mapName : mapNames) {
                msg.writer().writeUTF(mapName);
            }
            int npcCount = Math.min(255, Manager.NPC_TEMPLATES.size());
            msg.writer().writeByte(npcCount);
            for (int i = 0; i < npcCount; i++) {
                NpcTemplate temp = Manager.NPC_TEMPLATES.get(i);
                msg.writer().writeUTF(temp.name);
                msg.writer().writeShort(temp.head);
                msg.writer().writeShort(temp.body);
                msg.writer().writeShort(temp.leg);
                msg.writer().writeByte(0);
            }
            int mobCount = Math.min(255, Manager.MOB_TEMPLATES.size());
            msg.writer().writeByte(mobCount);
            for (int i = 0; i < mobCount; i++) {
                MobTemplate temp = Manager.MOB_TEMPLATES.get(i);
                msg.writer().writeByte(temp.type);
                msg.writer().writeUTF(temp.name);
                msg.writer().writeInt(temp.hp);
                msg.writer().writeByte(temp.rangeMove);
                msg.writer().writeByte(temp.speed);
                msg.writer().writeByte(temp.dartType);
            }
            session.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    //vSkill
    public static void updateSkill(MySession session) {
        Message msg = null;
        try {
            msg = new Message(-28);

            msg.writer().writeByte(7);
            msg.writer().writeByte(vsSkill);
            msg.writer().writeByte(0); //count skill option

            int nClassCount = Math.min(255, Manager.NCLASS.size());
            msg.writer().writeByte(nClassCount);
            for (int c = 0; c < nClassCount; c++) {
                NClass nClass = Manager.NCLASS.get(c);
                msg.writer().writeUTF(nClass.name);

                int tempCount = Math.min(255, nClass.skillTemplatess.size());
                msg.writer().writeByte(tempCount);
                for (int t = 0; t < tempCount; t++) {
                    SkillTemplate skillTemp = nClass.skillTemplatess.get(t);
                    msg.writer().writeByte(skillTemp.id);
                    msg.writer().writeUTF(skillTemp.name);
                    msg.writer().writeByte(skillTemp.maxPoint);
                    msg.writer().writeByte(skillTemp.manaUseType);
                    msg.writer().writeByte(skillTemp.type);
                    msg.writer().writeShort(skillTemp.iconId);
                    msg.writer().writeUTF(skillTemp.damInfo);
                    msg.writer().writeUTF("null");
                    if (skillTemp.id != 0) {
                        int skillCount = Math.min(255, skillTemp.skillss.size());
                        msg.writer().writeByte(skillCount);
                        for (int s = 0; s < skillCount; s++) {
                            Skill skill = skillTemp.skillss.get(s);
                            msg.writer().writeShort(skill.skillId);
                            msg.writer().writeByte(skill.point);
                            msg.writer().writeLong(skill.powRequire);
                            msg.writer().writeShort(skill.manaUse);
                            msg.writer().writeInt(skill.coolDown);
                            msg.writer().writeShort(skill.dx);
                            msg.writer().writeShort(skill.dy);
                            msg.writer().writeByte(skill.maxFight);
                            msg.writer().writeShort(skill.damage);
                            msg.writer().writeShort(skill.price);
                            msg.writer().writeUTF(skill.moreInfo);
                        }
                    } else {
                        //Thêm 2 skill trống 105, 106
                        int skillCount = Math.min(253, skillTemp.skillss.size());
                        msg.writer().writeByte(skillCount + 2);
                        for (int s = 0; s < skillCount; s++) {
                            Skill skill = skillTemp.skillss.get(s);
                            msg.writer().writeShort(skill.skillId);
                            msg.writer().writeByte(skill.point);
                            msg.writer().writeLong(skill.powRequire);
                            msg.writer().writeShort(skill.manaUse);
                            msg.writer().writeInt(skill.coolDown);
                            msg.writer().writeShort(skill.dx);
                            msg.writer().writeShort(skill.dy);
                            msg.writer().writeByte(skill.maxFight);
                            msg.writer().writeShort(skill.damage);
                            msg.writer().writeShort(skill.price);
                            msg.writer().writeUTF(skill.moreInfo);
                        }
                        for (int i = 105; i <= 106; i++) {
                            msg.writer().writeShort(i);
                            msg.writer().writeByte(0);
                            msg.writer().writeLong(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeInt(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeByte(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeUTF("");
                        }
                    }
                }
            }
            session.doSendMessage(msg);
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendDataImageVersion(MySession session) {
        Message msg;
        try {
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        }
    }

    public static void sendEffectTemplate(MySession session, int id, int... idtemp) {
        int idT = id;
        if (idtemp.length > 0 && idtemp[0] != 0) {
            idT = idtemp[0];
        }
        int zoom = clampZoom(session);
        Message msg = null;
        try {
            final byte[] effData = FileIO.readFileCached("data/effdata/DataEffect_" + idT);
            final byte[] effImg = FileIO.readFileCached("data/effect/x" + zoom + "/ImgEffect_" + idT + ".png");
            if (effData == null || effImg == null) {
                return;
            }
            msg = new Message(-66);
            msg.writer().writeShort(id);
            msg.writer().writeInt(effData.length);
            msg.writer().write(effData);
            if (session.version > 220) {
                msg.writer().write(idT == 60 ? 2 : 0);
            }
            msg.writer().writeInt(effImg.length);
            msg.writer().write(effImg);
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendBgItemVersion(MySession session) {
        if (BG_ITEM_VERSION_BY_ZOOM == null) {
            initAssetVersions();
        }
        Message msg = null;
        try {
            int zoom = clampZoom(session);
            byte[] versions = BG_ITEM_VERSION_BY_ZOOM[zoom];
            msg = new Message(-93);
            msg.writer().writeShort(versions.length);
            msg.writer().write(versions);
            session.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendItemBGTemplate(MySession session, int id) {
        int zoom = clampZoom(session);
        Message msg = null;
        try {
            final byte[] bg_temp = FileIO.readFileCached("data/item_bg_temp/x" + zoom + "/" + id + ".png");
            if (bg_temp == null) {
                return;
            }
            msg = new Message(-32);
            msg.writer().writeShort(id);
            msg.writer().writeInt(bg_temp.length);
            msg.writer().write(bg_temp);
            session.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendDataItemBG(MySession session) {
        Message msg = null;
        try {
            msg = new Message(-31);
            msg.writer().writeShort(Manager.BG_ITEMS.size());
            for (BgItem bgItem : Manager.BG_ITEMS) {
                msg.writer().writeShort(bgItem.idImage);
                msg.writer().writeByte(bgItem.layer);
                msg.writer().writeShort(bgItem.dx);
                msg.writer().writeShort(bgItem.dy);
                msg.writer().writeByte(0);
            }
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendIcon(MySession session, int id) {
        int zoom = clampZoom(session);
        Message msg = null;
        try {
            File iconFile = null;
            int[] order = new int[]{zoom, 2, 3, 4, 1};
            for (int z : order) {
                File candidate = new File("data/icon/x" + z + "/" + id + ".png");
                if (candidate.isFile()) {
                    iconFile = candidate;
                    break;
                }
            }
            if (iconFile == null) {
                return;
            }
            final byte[] icon = FileIO.readFileCached(iconFile.getPath());

            if (icon == null) {
                return;
            }

            msg = new Message(-67);
            msg.writer().writeInt(id);
            msg.writer().writeInt(icon.length);
            msg.writer().write(icon);
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendSmallVersion(MySession session) {
        if (SMALL_VERSION_BY_ZOOM == null) {
            initAssetVersions();
        }
        Message msg = null;
        try {
            int zoom = clampZoom(session);
            byte[] versions = SMALL_VERSION_BY_ZOOM[zoom];
            msg = new Message(-77);
            msg.writer().writeShort(versions.length);
            msg.writer().write(versions);
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void requestMobTemplate(MySession session, int id) {
        int zoom = clampZoom(session);
        Message msg = null;
        try {
//            if (!session.check && id > 106) {
//                byte[] mob = FileIO.readFile("data/mob/x" + zoom + "/" + 0);
//                msg = new Message(11);
//                msg.writer().writeByte(id);
//                msg.writer().write(mob);
//                session.sendMessage(msg);
//                msg.cleanup();
//                return;
//            }
            final byte[] mob = FileIO.readFileCached("data/mob/x" + zoom + "/" + id);
            if (mob == null) {
                return;
            }
            msg = new Message(11);
            msg.writer().writeByte(id);
            msg.writer().write(mob);
            session.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendTileSetInfo(MySession session) {
        Message msg = null;
        try {
            final byte[] data = FileIO.readFileCached("data/map/tile_set_info");
            if (data == null) {
                return;
            }
            msg = new Message(-82);
            msg.writer().write(data);
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    //data vẽ map
    public static void sendMapTemp(MySession session, int id) {
        Message msg = null;
        try {
            final byte[] data = FileIO.readFileCached("data/map/tile_map_data/" + id);
            if (data == null) {
                return;
            }
            msg = new Message(-28);
            msg.writer().writeByte(10);
            msg.writer().write(data);
            session.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(DataGame.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    //head-avatar
    public static void sendHeadAvatar(Message msg) {
        try {
            msg.writer().writeShort(Manager.HEAD_AVATARS.size());
            for (HeadAvatar ha : Manager.HEAD_AVATARS) {
                msg.writer().writeShort(ha.headId);
                msg.writer().writeShort(ha.avatarId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void sendImageByName(MySession session, String imgName) {
        if (session == null || imgName == null
                || !imgName.matches("[A-Za-z0-9_.-]{1,64}") || imgName.contains("..")) {
            return;
        }
        int zoom = clampZoom(session);
        java.nio.file.Path base = java.nio.file.Paths.get("data", "img_by_name", "x" + zoom).toAbsolutePath().normalize();
        java.nio.file.Path target = base.resolve(imgName + ".png").normalize();
        if (!target.startsWith(base)) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(66);
            msg.writer().writeUTF(imgName);
            msg.writer().writeByte(Manager.getNFrameImageByName(imgName));

            final byte[] data = java.nio.file.Files.isRegularFile(target) ? FileIO.readFileCached(target.toString()) : null;

            if (data == null) {
                msg.writer().writeInt(0);
            } else {
                msg.writer().writeInt(data.length);
                msg.writer().write(data);
            }

            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendVersionRes(ISession session) {
        Message msg = null;
        try {
            msg = new Message(-74);
            msg.writer().writeByte(0);
            msg.writer().writeInt(vsRes);
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendSizeRes(MySession session) {
        int zoom = clampZoom(session);
        Message msg = null;
        try {
            msg = new Message(-74);
            msg.writer().writeByte(1);
            final File[] files = new File("data/res/x" + zoom).listFiles();
            int count = 0;
            if (files != null) {
                for (File f : files) {
                    if (f != null && f.isFile()) {
                        count++;
                    }
                }
            }
            msg.writer().writeShort(Math.min(Short.MAX_VALUE, count));
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendRes(MySession session) {
        if (session == null || !session.isConnected()) {
            return;
        }
        int zoom = clampZoom(session);
        Message msg = null;
        try {
            File dir = new File("data/res/x" + zoom);
            File[] files = dir.listFiles();
            if (files != null) {
                for (final File fileEntry : files) {
                    if (!session.isConnected()) {
                        break;
                    }
                    if (fileEntry == null || !fileEntry.isFile()) {
                        continue;
                    }
                    String original = fileEntry.getName();
                    Message resMsg = null;
                    try {
                        byte[] res = FileIO.readFileCached(fileEntry.getPath());
                        if (res == null) {
                            continue;
                        }
                        resMsg = new Message(-74);
                        resMsg.writer().writeByte(2);
                        resMsg.writer().writeUTF(original);
                        resMsg.writer().writeInt(res.length);
                        resMsg.writer().write(res);
                        session.doSendMessage(resMsg);
                    } catch (Exception e) {
                        if (!session.isConnected()) {
                            break;
                        }
                        Logger.logException(DataGame.class, e);
                        break;
                    } finally {
                        if (resMsg != null) {
                            resMsg.cleanup();
                        }
                    }
                }
            }
            if (!session.isConnected()) {
                return;
            }
            msg = new Message(-74);
            msg.writer().writeByte(3);
            msg.writer().writeInt(vsRes);
            session.doSendMessage(msg);
        } catch (Exception e) {
            if (session.isConnected()) {
                Logger.logException(DataGame.class, e);
            }
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendLinkIP(MySession session) {
        Message msg = null;
        try {
            msg = new Message(-29);
            msg.writer().writeByte(2);
            msg.writer().writeUTF(LINK_IP_PORT + ",0,0");
            msg.writer().writeByte(1);
            session.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
