package services;

import player.Player;
import network.Message;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import server.Maintenance;

/**
 *
 * @author By beardev
 * 
 */

public class ChatGlobalService implements Runnable {

    private static final int COUNT_CHAT = 100;
    private static final int COUNT_WAIT = 100;
    private static final int CHAT_GLOBAL_COST_GEM = 5;
    private static final int CHAT_GLOBAL_COOLDOWN_SEC = 30;
    private static ChatGlobalService i;

    private final ConcurrentLinkedQueue<ChatGlobal> listChatting;
    private final ConcurrentLinkedQueue<ChatGlobal> waitingChat;

    private ChatGlobalService() {
        this.listChatting = new ConcurrentLinkedQueue<>();
        this.waitingChat = new ConcurrentLinkedQueue<>();
        this.start();
    }

    private void start() {
        Executors.newSingleThreadExecutor().submit(this, "**Chat global");
    }

    public static ChatGlobalService gI() {
        if (i == null) {
            i = new ChatGlobalService();
        }
        return i;
    }

    public void chat1(Player player, String text) {
        if (player == null || text == null || player.idMark == null) {
            return;
        }
        player.idMark.setLastTimeChatGlobal(System.currentTimeMillis());
        waitingChat.add(new ChatGlobal(player, text.length() > 100 ? text.substring(0, 100) : text));
    }

    public void ThongBaoRoiDo(Player player, String text) {
        if (player == null || text == null) {
            return;
        }
        waitingChat.add(new ChatGlobal(player, text.length() > 100 ? text.substring(0, 100) : text));
    }

    public void ThongBaoDapDo(Player player, String text) {
        if (player == null || text == null) {
            return;
        }
        waitingChat.add(new ChatGlobal(player, text.length() > 100 ? text.substring(0, 100) : text));
    }

    public void chatVip(Player player, String text) {
        if (player == null || text == null) {
            return;
        }
        waitingChat.add(new ChatGlobal(player, text.length() > 100 ? text.substring(0, 100) : text));
    }

    public void chat(Player player, String text) {
        if (player == null || text == null || player.idMark == null || player.inventory == null || player.nPoint == null) {
            return;
        }
        if (waitingChat.size() >= COUNT_WAIT) {
            Service.gI().sendThongBao(player, "Kênh thế giới hiện đang quá tải, không thể chat lúc này");
            return;
        }
        String truncated = text.length() > 100 ? text.substring(0, 100) : text;
        for (ChatGlobal chat : listChatting) {
            if (chat != null && chat.text != null && chat.text.equals(truncated)) {
                return;
            }
        }
        if (!player.isAdmin() && !Util.canDoWithTime(player.idMark.getLastTimeChatGlobal(), CHAT_GLOBAL_COOLDOWN_SEC * 1000L)) {
            Service.gI().sendThongBao(player, "Không thể chat thế giới lúc này, vui lòng đợi "
                    + TimeUtil.getTimeLeft(player.idMark.getLastTimeChatGlobal(), CHAT_GLOBAL_COOLDOWN_SEC));
            return;
        }
        if (!player.isAdmin() && player.nPoint.power <= 1500000) {
            Service.gI().sendThongBao(player, "Sức mạnh phải ít nhất 1tr5 sức mạnh mới có thể chat thế giới");
            return;
        }
        synchronized (player.inventory) {
            if (player.inventory.gem < CHAT_GLOBAL_COST_GEM) {
                Service.gI().sendThongBao(player, "Không đủ ngọc chat thế giới");
                return;
            }
            player.inventory.subGem(CHAT_GLOBAL_COST_GEM);
        }
        Service.gI().sendMoney(player);
        player.idMark.setLastTimeChatGlobal(System.currentTimeMillis());
        waitingChat.add(new ChatGlobal(player, truncated));
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            try {
                ChatGlobal head = listChatting.peek();
                if (head != null && Util.canDoWithTime(head.timeSendToPlayer, 1000)) {
                    ChatGlobal removed = listChatting.poll();
                    if (removed != null) {
                        removed.dispose();
                    }
                }

                if (listChatting.size() < COUNT_CHAT) {
                    ChatGlobal chat = waitingChat.poll();
                    if (chat != null) {
                        chat.timeSendToPlayer = System.currentTimeMillis();
                        listChatting.add(chat);
                        chatGlobal(chat);
                    }
                }
                Thread.sleep(1000);
            } catch (Exception e) {
                Logger.logException(ChatGlobalService.class, e);
            }
        }
    }

    private void chatGlobal(ChatGlobal chat) {
        if (chat == null || chat.text == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(92);
            msg.writer().writeUTF(chat.playerName);
            msg.writer().writeUTF("|5|" + chat.text);
            msg.writer().writeInt((int) chat.playerId);
            msg.writer().writeShort(chat.head);
            msg.writer().writeShort(-1);
            msg.writer().writeShort(chat.body);
            msg.writer().writeShort(chat.bag); //bag
            msg.writer().writeShort(chat.leg);
            msg.writer().writeByte(0);
            Service.gI().sendMessAllPlayer(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private class ChatGlobal {

        public String playerName;
        public int playerId;
        public short head;
        public short body;
        public short leg;
        public short bag;
        public String text;
        public long timeSendToPlayer;

        public ChatGlobal(Player player, String text) {
            if (!player.isAdmin()) {
                this.playerName = player.name;
            } else if (player.name.equals("Ngọc Rồng Online")) {
                this.playerName = player.name + " - Founder";
            } else {
                this.playerName = player.name + " - Quản Trị Viên";
            }
            this.playerId = (int) player.id;
            this.head = player.getHead();
            this.body = player.getBody();
            this.leg = player.getLeg();
            this.bag = player.getFlagBag();
            this.text = text;
        }

        private void dispose() {
            this.playerName = null;
            this.text = null;
        }
    }
}
