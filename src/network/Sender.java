package network;

import java.net.Socket;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import lombok.NonNull;
import interfaces.IMessageSendCollect;
import interfaces.ISession;

public final class Sender implements Runnable {

    private static final int MAX_QUEUE_SIZE = 2048;

    @NonNull
    private volatile ISession session;
    @NonNull
    private volatile BlockingDeque<Message> messages;
    private volatile DataOutputStream dos;
    private volatile IMessageSendCollect sendCollect;

    public Sender(@NonNull ISession session, @NonNull Socket socket) {
        if (session == null) {
            throw new NullPointerException("session is marked non-null but is null");
        }
        if (socket == null) {
            throw new NullPointerException("socket is marked non-null but is null");
        }
        try {
            this.session = session;
            this.messages = new LinkedBlockingDeque<Message>(MAX_QUEUE_SIZE);
            this.setSocket(socket);
        } catch (Exception exception) {
        }
    }

    public Sender setSocket(@NonNull Socket socket) {
        if (socket == null) {
            throw new NullPointerException("socket is marked non-null but is null");
        }
        try {
            this.dos = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), 16384));
        } catch (IOException iOException) {
        }
        return this;
    }

    @Override
    public void run() {
        try {
            while (this.session != null && this.session.isConnected()) {
                BlockingDeque<Message> queue = this.messages;
                if (queue == null) {
                    break;
                }
                Message message = queue.poll(200L, TimeUnit.MILLISECONDS);
                if (message == null) {
                    continue;
                }
                this.doSendMessageNoFlush(message);
                message.cleanup();
                int batched = 1;
                while (batched < 32 && this.session != null && this.session.isConnected()) {
                    Message next = queue.poll();
                    if (next == null) {
                        break;
                    }
                    this.doSendMessageNoFlush(next);
                    next.cleanup();
                    batched++;
                }
                this.flush();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception exception) {
            ISession s = this.session;
            if (s != null && s.isConnected()) {
                s.disconnect();
            }
        }
    }

    public synchronized void doSendMessage(Message message) throws Exception {
        ISession s = this.session;
        DataOutputStream out = this.dos;
        IMessageSendCollect sc = this.sendCollect;
        if (s == null || out == null || sc == null) {
            throw new IOException("Sender disposed");
        }
        sc.doSendMessage(s, out, message);
    }

    public synchronized void doSendMessageNoFlush(Message message) throws Exception {
        ISession s = this.session;
        DataOutputStream out = this.dos;
        IMessageSendCollect sc = this.sendCollect;
        if (s == null || out == null || sc == null) {
            throw new IOException("Sender disposed");
        }
        sc.doSendMessageNoFlush(s, out, message);
    }

    public synchronized void flush() throws IOException {
        DataOutputStream out = this.dos;
        if (out != null) {
            out.flush();
        }
    }

    public void sendMessage(Message msg) {
        try {
            ISession s = this.session;
            BlockingDeque<Message> queue = this.messages;
            if (s != null && s.isConnected() && queue != null && msg != null) {
                if (!queue.offer(msg)) {
                    msg.cleanup();
                    s.disconnect();
                }
            }
        } catch (Exception exception) {
        }
    }

    public void setSend(IMessageSendCollect sendCollect) {
        this.sendCollect = sendCollect;
    }

    public int getNumMessages() {
        BlockingDeque<Message> queue = this.messages;
        return queue != null ? queue.size() : 0;
    }

    public void close() {
        BlockingDeque<Message> queue = this.messages;
        if (queue != null) {
            queue.clear();
        }
        if (this.dos != null) {
            try {
                this.dos.close();
            } catch (IOException iOException) {
            }
        }
    }

    public void dispose() {
        this.session = null;
        this.messages = null;
        this.sendCollect = null;
        this.dos = null;
    }
}
