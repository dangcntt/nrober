package network;

import lombok.NonNull;
import lombok.Setter;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;
import interfaces.IMessageHandler;
import interfaces.ISession;

public class QueueHandler implements Runnable {

    private static final int MAX_QUEUE_SIZE = 500;

    private volatile ISession session;
    private volatile BlockingDeque<Message> messages;
    @Setter
    private volatile IMessageHandler messageHandler;

    public QueueHandler(@NonNull ISession session) {
        try {
            this.session = session;
            this.messages = new LinkedBlockingDeque<>(MAX_QUEUE_SIZE);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void run() {
        try {
            while (true) {
                ISession s = this.session;
                BlockingDeque<Message> q = this.messages;
                if (s == null || q == null || !s.isConnected()) {
                    break;
                }
                while (!q.isEmpty()) {
                    Message message = q.poll(5, TimeUnit.SECONDS);
                    if (message != null) {
                        try {
                            IMessageHandler handler = this.messageHandler;
                            ISession currentSession = this.session;
                            if (handler != null && currentSession != null) {
                                handler.onMessage(currentSession, message);
                            }
                        } catch (Exception ignored) {
                        } finally {
                            message.cleanup();
                        }
                    }
                }
                TimeUnit.MILLISECONDS.sleep(33);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {
        }
    }

    public void addMessage(Message msg) {
        try {
            ISession s = this.session;
            BlockingDeque<Message> q = this.messages;
            if (s != null && q != null && msg != null && s.isConnected()) {
                if (!q.offer(msg)) {
                    msg.cleanup();
                }
            } else if (msg != null) {
                msg.cleanup();
            }
        } catch (Exception ignored) {
        }
    }

    public void close() {
        BlockingDeque<Message> q = this.messages;
        if (q != null) {
            q.clear();
        }
    }

    public void dispose() {
        close();
        this.session = null;
        this.messages = null;
        this.messageHandler = null;
    }
}
