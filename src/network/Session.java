package network;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;
import interfaces.IKeySessionHandler;
import interfaces.IMessageHandler;
import interfaces.IMessageSendCollect;
import interfaces.ISession;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import utils.StringUtil;

public class Session implements ISession {

    private static ISession instance;
    private static final AtomicInteger ID_INIT = new AtomicInteger();

    private final int id = ID_INIT.getAndIncrement();
    private final Socket socket;
    private final String ip;
    private volatile byte[] KEYS = "NRO".getBytes();
    private volatile boolean sentKey;
    private volatile boolean connected;
    private final AtomicBoolean ddosReleased = new AtomicBoolean(false);
    private final AtomicBoolean disposed = new AtomicBoolean(false);
    private final AtomicBoolean senderStarted = new AtomicBoolean(false);
    private final AtomicBoolean collectorStarted = new AtomicBoolean(false);

    private Sender sender;
    private Collector collector;
    private final Thread tSender;
    private final Thread tCollector;

    private IKeySessionHandler keyHandler;

    public static ISession gI() throws Exception {
        if (instance == null) {
            throw new Exception("Instance has not been initialized!");
        }
        return instance;
    }

    public Session(Socket socket) {
        this.socket = socket;
        this.connected = true;

        try {
            this.socket.setTcpNoDelay(true);
            this.socket.setSendBufferSize(65536);
            this.socket.setReceiveBufferSize(65536);
            this.socket.setSoTimeout(AntiDdosGuard.gI().getHandshakeTimeoutMs());
        } catch (SocketException ignored) {
        }

        SocketAddress remoteAddr = socket.getRemoteSocketAddress();
        if (remoteAddr instanceof InetSocketAddress && ((InetSocketAddress) remoteAddr).getAddress() != null) {
            this.ip = ((InetSocketAddress) remoteAddr).getAddress().getHostAddress();
        } else {
            this.ip = "unknown";
        }

        this.sender = new Sender(this, socket);
        this.collector = new Collector(this, socket);

        this.tSender = new Thread(this.sender, "Sender - IP : " + ip);
        this.tCollector = new Thread(this.collector, "Collector - IP : " + ip);
    }

    @Override
    public ISession start() {
        if (this.senderStarted.compareAndSet(false, true)) {
            this.tSender.start();
        }
        if (this.collectorStarted.compareAndSet(false, true)) {
            this.tCollector.start();
        }
        return this;
    }

    @Override
    public ISession startSend() {
        if (this.senderStarted.compareAndSet(false, true)) {
            this.tSender.start();
        }
        return this;
    }

    @Override
    public ISession startCollect() {
        if (this.collectorStarted.compareAndSet(false, true)) {
            this.tCollector.start();
        }
        return this;
    }

    @Override
    public ISession setSendCollect(IMessageSendCollect collect) {
        this.sender.setSend(collect);
        this.collector.setCollect(collect);
        return this;
    }

    @Override
    public ISession setMessageHandler(IMessageHandler handler) {
        this.collector.setMessageHandler(handler);
        return this;
    }

    @Override
    public ISession setKeyHandler(IKeySessionHandler handler) {
        this.keyHandler = handler;
        return this;
    }

    @Override
    public void sendMessage(Message msg) {
        if (this.isConnected() && msg != null) {
            this.sender.sendMessage(msg);
        }
    }

    @Override
    public void doSendMessage(Message msg) throws Exception {
        this.sender.doSendMessage(msg);
    }

    @Override
    public void sendKey() throws Exception {
        if (this.keyHandler == null) {
            throw new Exception("Key handler has not been initialized!");
        }
        if (Network.gI().isRandomKey()) {
            this.KEYS = StringUtil.randomText(7).getBytes();
        }
        this.keyHandler.sendKey(this);
    }

    @Override
    public void setSentKey(boolean sent) {
        this.sentKey = sent;
        if (sent) {
            try {
                this.socket.setSoTimeout(AntiDdosGuard.gI().getIdleTimeoutMs());
            } catch (SocketException ignored) {
            }
        }
    }

    @Override
    public boolean sentKey() {
        return this.sentKey;
    }

    @Override
    public boolean isConnected() {
        return this.connected;
    }

    @Override
    public long getID() {
        return this.id;
    }

    @Override
    public String getIP() {
        return this.ip;
    }

    @Override
    public byte[] getKey() {
        return this.KEYS;
    }

    @Override
    public int getNumMessages() {
        return this.isConnected() ? this.sender.getNumMessages() : -1;
    }

    @Override
    public void disconnect() {
        this.closeAndDispose();
    }

    @Override
    public void dispose() {
        this.closeAndDispose();
    }

    private void closeAndDispose() {
        if (!this.disposed.compareAndSet(false, true)) {
            return;
        }
        this.connected = false;
        this.sentKey = false;
        if (this.ddosReleased.compareAndSet(false, true)) {
            AntiDdosGuard.gI().onConnectionClosed(this.ip);
        }

        if (this.sender != null) {
            this.sender.close();
        }
        if (this.collector != null) {
            this.collector.close();
        }

        if (this.socket != null) {
            try {
                this.socket.close();
            } catch (IOException ignored) {
            }
        }

        this.disposeInternal();
    }

    private void disposeInternal() {
        if (this.sender != null) {
            this.sender.dispose();
        }
        if (this.collector != null) {
            this.collector.dispose();
        }

        if (this.tSender.isAlive()) {
            this.tSender.interrupt();
        }
        if (this.tCollector.isAlive()) {
            this.tCollector.interrupt();
        }

        SessionManager.gI().removeSession(this);
    }
}
