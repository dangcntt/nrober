package data;

import java.nio.charset.StandardCharsets;
import player_system.Template.ArrHead2Frames;
import player_system.Template.ItemOptionTemplate;
import server.Manager;
import network.Message;
import network.MySession;
import player_system.Template;
import utils.Logger;

public class ItemData {

    private static final int SAFE_CHUNK_WARN_BYTES = 65000;
    private static volatile int lastWarnedOptCount = -1;

    public static void updateItem(MySession session) {
        updateItemOptionItemplate(session);
        updateItemArrHead2FTemplate(session);
        int total = Manager.ITEM_TEMPLATES.size();
        if (total <= 1) {
            updateItemTemplate(session, total);
            return;
        }
        int split = computeBalancedSplitIndex(total);
        updateItemTemplate(session, split);
        updateItemTemplate(session, split, total);
    }

    private static int estimateItemBytes(Template.ItemTemplate itemTemplate) {
        if (itemTemplate == null) {
            return 16;
        }
        int nameBytes = itemTemplate.name == null ? 0 : itemTemplate.name.getBytes(StandardCharsets.UTF_8).length;
        int descBytes = itemTemplate.description == null ? 0 : itemTemplate.description.getBytes(StandardCharsets.UTF_8).length;
        return 16 + nameBytes + descBytes;
    }

    private static int computeBalancedSplitIndex(int total) {
        long totalBytes = 0;
        for (int i = 0; i < total; i++) {
            totalBytes += estimateItemBytes(Manager.ITEM_TEMPLATES.get(i));
        }
        long half = totalBytes / 2;
        long running = 0;
        int split = 1;
        for (int i = 0; i < total; i++) {
            long next = running + estimateItemBytes(Manager.ITEM_TEMPLATES.get(i));
            if (next >= half) {
                split = (Math.abs(half - running) <= Math.abs(next - half)) ? i : i + 1;
                running = (split == i) ? running : next;
                break;
            }
            running = next;
            split = i + 1;
        }
        split = Math.max(1, Math.min(total - 1, split));
        long chunk1 = running + 10;
        long chunk2 = (totalBytes - running) + 10;
        if (chunk1 > SAFE_CHUNK_WARN_BYTES || chunk2 > SAFE_CHUNK_WARN_BYTES) {
            Logger.warning("ItemData chunk exceeds 65000B: split=" + split
                    + ", chunk1=" + chunk1 + "B, chunk2=" + chunk2 + "B, total=" + total + "\n");
        }
        return split;
    }

    private static void updateItemOptionItemplate(MySession session) {
        Message msg = null;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);
            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(0); //update option
            int totalOpts = Manager.ITEM_OPTION_TEMPLATES.size();
            if (totalOpts > 255 && totalOpts != lastWarnedOptCount) {
                lastWarnedOptCount = totalOpts;
                Logger.warning("ItemData: ITEM_OPTION_TEMPLATES size=" + totalOpts
                        + " exceeds writeByte limit (255); IDs >= 255 (e.g. #255) are omitted from client sync until FE widens protocol to writeShort.\n");
            }
            int optCount = Math.min(255, totalOpts);
            msg.writer().writeByte(optCount);
            for (int i = 0; i < optCount; i++) {
                ItemOptionTemplate io = Manager.ITEM_OPTION_TEMPLATES.get(i);
                msg.writer().writeUTF(io.name);
                msg.writer().writeByte(io.type);
            }
            session.doSendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private static void updateItemTemplate(MySession session, int count) {
        Message msg = null;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);

            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(1); //reload itemtemplate
            msg.writer().writeShort(count);
            for (int i = 0; i < count; i++) {
                Template.ItemTemplate itemTemplate = Manager.ITEM_TEMPLATES.get(i);
                msg.writer().writeByte(itemTemplate.type);
                msg.writer().writeByte(itemTemplate.gender);
                msg.writer().writeUTF(itemTemplate.name);
                msg.writer().writeUTF(itemTemplate.description);
                msg.writer().writeByte(itemTemplate.level);
                msg.writer().writeInt(itemTemplate.strRequire);
                msg.writer().writeShort(itemTemplate.iconID);
                msg.writer().writeShort(itemTemplate.part);
                msg.writer().writeBoolean(itemTemplate.isUpToUp);
            }
            session.doSendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private static void updateItemTemplate(MySession session, int start, int end) {
        Message msg = null;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);

            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(2); //add itemtemplate
            msg.writer().writeShort(start);
            msg.writer().writeShort(end);
            for (int i = start; i < end; i++) {
//                System.out.println("start: " + start + " -> " + end + " id " + Manager.ITEM_TEMPLATES.get(i).id);
                msg.writer().writeByte(Manager.ITEM_TEMPLATES.get(i).type);
                msg.writer().writeByte(Manager.ITEM_TEMPLATES.get(i).gender);
                msg.writer().writeUTF(Manager.ITEM_TEMPLATES.get(i).name);
                msg.writer().writeUTF(Manager.ITEM_TEMPLATES.get(i).description);
                msg.writer().writeByte(Manager.ITEM_TEMPLATES.get(i).level);
                msg.writer().writeInt(Manager.ITEM_TEMPLATES.get(i).strRequire);
                msg.writer().writeShort(Manager.ITEM_TEMPLATES.get(i).iconID);
                msg.writer().writeShort(Manager.ITEM_TEMPLATES.get(i).part);
                msg.writer().writeBoolean(Manager.ITEM_TEMPLATES.get(i).isUpToUp);
            }
            session.doSendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private static void updateItemArrHead2FTemplate(MySession session) {
        Message msg = null;
        try {
            msg = new Message(-28);
            msg.writer().writeByte(8);
            msg.writer().writeByte(DataGame.vsItem); //vcitem
            msg.writer().writeByte(100);
            msg.writer().writeShort(Manager.ARR_HEAD_2_FRAMES.size());
            for (ArrHead2Frames io : Manager.ARR_HEAD_2_FRAMES) {
                msg.writer().writeByte(io.frames.size());
                for (int i : io.frames) {
                    msg.writer().writeShort(i);
                }
            }
            session.doSendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
