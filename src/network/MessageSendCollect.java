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
        if (useKey && data.length > 0) {
            synchronized (this.readKeyLock) {
                byte[] key = session.getKey();
                if (key != null && key.length > 0) {
                    int klen = key.length;
                    int r = this.curR;
                    if (r >= klen) {
                        r %= klen;
                    }
                    for (int i = 0; i < data.length; ++i) {
                        data[i] = (byte) ((key[r++] & 0xFF) ^ (data[i] & 0xFF));
                        if (r >= klen) {
                            r = 0;
                        }
                    }
                    this.curR = r;
                }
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
        writeMessageBody(session, dos, msg, true);
    }

    @Override
    public void doSendMessageNoFlush(ISession session, DataOutputStream dos, Message msg) throws Exception {
        writeMessageBody(session, dos, msg, false);
    }

    private void writeMessageBody(ISession session, DataOutputStream dos, Message msg, boolean flush) throws Exception {
        try {
            final boolean useKey = session.sentKey();
            byte[] data = msg.getData();
            if (!useKey) {
                dos.writeByte(msg.command);
                if (data != null) {
                    int size = data.length;
                    if (msg.command == -32 || msg.command == -66 || msg.command == -74 || msg.command == 11 || msg.command == -67 || msg.command == -87 || msg.command == 66) {
                        dos.writeByte(((byte) size) - 128);
                        dos.writeByte(((byte) (size >> 8)) - 128);
                        dos.writeByte(((byte) (size >> 16)) - 128);
                    } else {
                        dos.writeShort(size);
                    }
                    dos.write(data);
                } else {
                    dos.writeShort(0);
                }
            } else {
                byte[] outData = null;
                synchronized (this.writeKeyLock) {
                    byte[] key = session.getKey();
                    int klen = (key != null) ? key.length : 0;
                    int w = this.curW;
                    if (klen > 0 && w >= klen) {
                        w %= klen;
                    }
                    if (klen > 0) {
                        byte encCmd = (byte) ((key[w++] & 0xFF) ^ (msg.command & 0xFF));
                        if (w >= klen) w = 0;
                        dos.writeByte(encCmd);
                    } else {
                        dos.writeByte(msg.command);
                    }
                    if (data != null) {
                        int size = data.length;
                        if (msg.command == -32 || msg.command == -66 || msg.command == -74 || msg.command == 11 || msg.command == -67 || msg.command == -87 || msg.command == 66) {
                            byte s0 = (byte) size;
                            byte s1 = (byte) (size >> 8);
                            byte s2 = (byte) (size >> 16);
                            if (klen > 0) {
                                s0 = (byte) ((key[w++] & 0xFF) ^ (s0 & 0xFF));
                                if (w >= klen) w = 0;
                                s1 = (byte) ((key[w++] & 0xFF) ^ (s1 & 0xFF));
                                if (w >= klen) w = 0;
                                s2 = (byte) ((key[w++] & 0xFF) ^ (s2 & 0xFF));
                                if (w >= klen) w = 0;
                            }
                            dos.writeByte(s0 - 128);
                            dos.writeByte(s1 - 128);
                            dos.writeByte(s2 - 128);
                        } else {
                            byte hi = (byte) (size >> 8);
                            byte lo = (byte) (size & 0xFF);
                            if (klen > 0) {
                                hi = (byte) ((key[w++] & 0xFF) ^ (hi & 0xFF));
                                if (w >= klen) w = 0;
                                lo = (byte) ((key[w++] & 0xFF) ^ (lo & 0xFF));
                                if (w >= klen) w = 0;
                            }
                            dos.writeByte(hi);
                            dos.writeByte(lo);
                        }
                        if (klen > 0 && size > 0) {
                            outData = new byte[size];
                            for (int i = 0; i < size; ++i) {
                                outData[i] = (byte) ((key[w++] & 0xFF) ^ (data[i] & 0xFF));
                                if (w >= klen) w = 0;
                            }
                        } else {
                            outData = data;
                        }
                    } else {
                        dos.writeShort(0);
                    }
                    this.curW = w;
                }
                if (outData != null && outData.length > 0) {
                    dos.write(outData);
                }
            }
            if (flush) {
                dos.flush();
            }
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
