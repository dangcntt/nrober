package network;

import java.net.Socket;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import interfaces.IMessageHandler;
import interfaces.IMessageSendCollect;
import interfaces.ISession;

public final class Collector
        implements Runnable {

    private volatile ISession session;
    private volatile DataInputStream dis;
    private volatile IMessageSendCollect collect;
    private volatile IMessageHandler messageHandler;

    public Collector(ISession session, Socket socket) {
        this.session = session;
        this.setSocket(socket);
    }

    public Collector setSocket(Socket socket) {
        try {
            this.dis = new DataInputStream(new BufferedInputStream(socket.getInputStream(), 16384));
        } catch (IOException iOException) {
        }
        return this;
    }

    @Override
    public void run() {
        try {
            while (true) {
                ISession s = this.session;
                IMessageSendCollect sc = this.collect;
                DataInputStream in = this.dis;
                if (s == null || sc == null || in == null || !s.isConnected()) {
                    break;
                }
                if (!AntiDdosGuard.gI().allowPacket(s.getIP(), (byte) 0)) {
                    break;
                }
                Message msg = sc.readMessage(s, in);
                if (msg.command == -27) {
                    if (!s.sentKey()) {
                        s.sendKey();
                    }
                } else {
                    IMessageHandler mh = this.messageHandler;
                    if (mh != null) {
                        mh.onMessage(s, msg);
                    }
                }
                msg.cleanup();
            }
        } catch (Exception exception) {
        }
        ISession s = this.session;
        try {
            Network.gI().getAcceptHandler().sessionDisconnect(s);
        } catch (Exception exception) {
        }
        if (s != null) {
            s.disconnect();
        }
    }

    public void setCollect(IMessageSendCollect collect) {
        this.collect = collect;
    }

    public void setMessageHandler(IMessageHandler handler) {
        this.messageHandler = handler;
    }

    public void close() {
        if (this.dis != null) {
            try {
                this.dis.close();
            } catch (IOException iOException) {
            }
        }
    }

    public void dispose() {
        this.session = null;
        this.dis = null;
        this.collect = null;
    }
}
