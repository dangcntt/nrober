package mod.DataBase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Enumeration;
import java.util.Hashtable;
import javax.microedition.rms.RecordStore;

public class RmsStore implements DataStore {
   private static RmsStore instance;
   private Hashtable intData = new Hashtable();
   private Hashtable longData = new Hashtable();
   private Hashtable stringData = new Hashtable();
   private String rmsName;
   private boolean loaded = false;

   private RmsStore(String rmsName) {
      this.rmsName = rmsName;
      this.load();
   }

   public static RmsStore getInstance() {
      if (instance == null) {
         instance = new RmsStore("Mod_DataBase");
      }

      return instance;
   }

   private synchronized void load() {
      if (!this.loaded) {
         try {
            RecordStore rms = RecordStore.openRecordStore(this.rmsName, true);
            if (rms.getNumRecords() > 0) {
               byte[] data = rms.getRecord(1);
               DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data));
               int count = dis.readInt();

               int i;
               for(i = 0; i < count; ++i) {
                  this.intData.put(dis.readUTF(), new Integer(dis.readInt()));
               }

               count = dis.readInt();

               for(i = 0; i < count; ++i) {
                  this.longData.put(dis.readUTF(), new Long(dis.readLong()));
               }

               count = dis.readInt();

               for(i = 0; i < count; ++i) {
                  this.stringData.put(dis.readUTF(), dis.readUTF());
               }

               dis.close();
            }

            rms.closeRecordStore();
            this.loaded = true;
         } catch (Exception var6) {
            this.loaded = true;
         }

      }
   }

   private synchronized void save() {
      try {
         ByteArrayOutputStream bos = new ByteArrayOutputStream();
         DataOutputStream dos = new DataOutputStream(bos);
         dos.writeInt(this.intData.size());
         Enumeration keys = this.intData.keys();

         String key;
         while(keys.hasMoreElements()) {
            key = (String)keys.nextElement();
            dos.writeUTF(key);
            dos.writeInt((Integer)this.intData.get(key));
         }

         dos.writeInt(this.longData.size());
         keys = this.longData.keys();

         while(keys.hasMoreElements()) {
            key = (String)keys.nextElement();
            dos.writeUTF(key);
            dos.writeLong((Long)this.longData.get(key));
         }

         dos.writeInt(this.stringData.size());
         keys = this.stringData.keys();

         while(keys.hasMoreElements()) {
            key = (String)keys.nextElement();
            dos.writeUTF(key);
            dos.writeUTF((String)this.stringData.get(key));
         }

         dos.flush();
         byte[] data = bos.toByteArray();
         dos.close();
         bos.close();
         RecordStore rms = RecordStore.openRecordStore(this.rmsName, true);
         if (rms.getNumRecords() == 0) {
            rms.addRecord(data, 0, data.length);
         } else {
            rms.setRecord(1, data, 0, data.length);
         }

         rms.closeRecordStore();
      } catch (Exception var6) {
      }

   }

   public synchronized void saveInt(String key, int value) {
      this.intData.put(key, new Integer(value));
      this.save();
   }

   public synchronized int loadInt(String key, int defaultValue) {
      Integer v = (Integer)this.intData.get(key);
      return v == null ? defaultValue : v;
   }

   public synchronized void saveLong(String key, long value) {
      this.longData.put(key, new Long(value));
      this.save();
   }

   public synchronized long loadLong(String key, long defaultValue) {
      Long v = (Long)this.longData.get(key);
      return v == null ? defaultValue : v;
   }

   public synchronized void saveString(String key, String value) {
      this.stringData.put(key, value == null ? "" : value);
      this.save();
   }

   public synchronized String loadString(String key, String defaultValue) {
      String v = (String)this.stringData.get(key);
      return v == null ? defaultValue : v;
   }

   public void saveBoolean(String key, boolean value) {
      this.saveInt(key, value ? 1 : 0);
   }

   public boolean loadBoolean(String key, boolean defaultValue) {
      return this.loadInt(key, defaultValue ? 1 : 0) != 0;
   }

   public synchronized void clear() {
      this.intData.clear();
      this.longData.clear();
      this.stringData.clear();
      this.save();
   }
}
