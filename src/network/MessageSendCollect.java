package network;

import network.Message;
import java.io.DataOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import interfaces.IMessageSendCollect;
import interfaces.ISession;

public class MessageSendCollect implements IMessageSendCollect {

    private final Object readKeyLock = new Object();
    private final Object writeKeyLock = new Object();
    private int curR = 0;
    private int curW = 0;

    @Override
    public Message readMessage(ISession session, DataInputStream dis) throws Exception {
        final boolean useKey = session.sentKey();
        int size;
        byte cmd = dis.readByte();
        if (useKey) {
            cmd = this.readKey(session, cmd);
        }
        if (useKey) {
            byte b1 = dis.readByte();
            byte b2 = dis.readByte();
            size = (this.readKey(session, b1) & 0xFF) << 8 | this.readKey(session, b2) & 0xFF;
        } else {
            size = dis.readUnsignedShort();
        }
        int maxBytes = AntiDdosGuard.gI().getMaxPacketBytes();
        if (size < 0 || size > maxBytes) {
            AntiDdosGuard.gI().recordMalformedPacket(session.getIP(), "Oversize packet: " + size + "B (cmd=" + cmd + ")");
            throw new IOException("Packet too large: " + size);
        }
        byte[] data = new byte[size];
        int len = 0;
        for (int byteRead = 0; byteRead < size; byteRead += len) {
            len = dis.read(data, byteRead, size - byteRead);
            if (len == -1) {
                throw new java.io.EOFException("Unexpected EOF while reading packet");
            }
        }
        if (useKey) {
            for (int i = 0; i < data.length; ++i) {
                data[i] = this.readKey(session, data[i]);
            }
        }
        return new Message(cmd, data);
    }

    @Override
    public byte readKey(ISession session, byte b) {
        synchronized (this.readKeyLock) {
            byte[] key = session.getKey();
            if (key == null || key.length == 0) {
                return b;
            }
            if (this.curR >= key.length) {
                this.curR %= key.length;
            }
            byte i = (byte) (key[this.curR++] & 0xFF ^ b & 0xFF);
            if (this.curR >= key.length) {
                this.curR %= key.length;
            }
            return i;
        }
    }

    @Override
    public void doSendMessage(ISession session, DataOutputStream dos, Message msg) throws Exception {
        try {
            final boolean useKey = session.sentKey();
            byte[] data = msg.getData();
            if (useKey) {
                byte b = this.writeKey(session, msg.command);
                dos.writeByte(b);
            } else {
                dos.writeByte(msg.command);
            }
            if (data != null) {
                int size = data.length;
                if (msg.command == -32 || msg.command == -66 || msg.command == -74 || msg.command == 11 || msg.command == -67 || msg.command == -87 || msg.command == 66) {
                    byte b2 = this.writeKey(session, (byte) size);
                    dos.writeByte(b2 - 128);
                    byte b3 = this.writeKey(session, (byte) (size >> 8));
                    dos.writeByte(b3 - 128);
                    byte b4 = this.writeKey(session, (byte) (size >> 16));
                    dos.writeByte(b4 - 128);
                } else if (useKey) {
                    byte byte1 = this.writeKey(session, (byte) (size >> 8));
                    dos.writeByte(byte1);
                    byte byte2 = this.writeKey(session, (byte) (size & 0xFF));
                    dos.writeByte(byte2);
                } else {
                    dos.writeShort(size);
                }
                if (useKey) {
                    for (int i = 0; i < data.length; ++i) {
                        data[i] = this.writeKey(session, data[i]);
                    }
                }
                dos.write(data);
            } else {
                dos.writeShort(0);
            }
            dos.flush();
            msg.cleanup();
        } catch (IOException iOException) {
            if (session != null && session.isConnected()) {
                session.disconnect();
            }
            throw iOException;
        }
    }

    @Override
    public byte writeKey(ISession session, byte b) {
        synchronized (this.writeKeyLock) {
            byte[] key = session.getKey();
            if (key == null || key.length == 0) {
                return b;
            }
            if (this.curW >= key.length) {
                this.curW %= key.length;
            }
            byte i = (byte) (key[this.curW++] & 0xFF ^ b & 0xFF);
            if (this.curW >= key.length) {
                this.curW %= key.length;
            }
            return i;
        }
    }
}
