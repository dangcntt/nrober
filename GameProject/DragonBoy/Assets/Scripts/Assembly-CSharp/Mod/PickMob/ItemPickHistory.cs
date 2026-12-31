using System;
using System.Collections.Generic;
using System.IO;
using System.Text;
using Newtonsoft.Json;

namespace Mod.PickMob
{
    /// <summary>
    /// Persistent history of picked-up items (manual, Auto Nhặt, and Tàn Sát).
    /// Hooked from Controller.cs case -20.
    /// </summary>
    internal static class ItemPickHistory
    {
        private const int MAX_RECORDS = 200;
        private const string DATA_KEY = "item_pick_history";
        private const string RMS_ENABLED = "pick_history_enabled";
        private const string RMS_GOLD_GEM = "pick_history_gold_gem";

        internal sealed class PickRecord
        {
            public string Time;
            public short ItemId;
            public string ItemName;
            public int Quantity;
            public string MapName;
            public int ZoneId;
        }

        private const long SAVE_DEBOUNCE_MS = 5000L;
        private static bool loaded;
        private static bool isEnabled = true;
        private static bool includeGoldGem;
        private static bool isDirty;
        private static long lastSaveMs;
        private static readonly List<PickRecord> records = new List<PickRecord>(64);

        internal static bool IsEnabled
        {
            get { EnsureLoaded(); return isEnabled; }
        }

        internal static bool IncludeGoldGem
        {
            get { EnsureLoaded(); return includeGoldGem; }
        }

        internal static List<PickRecord> Records
        {
            get { EnsureLoaded(); return records; }
        }

        internal static void EnsureLoaded()
        {
            if (loaded) return;
            loaded = true;

            int en = Rms.loadRMSInt(RMS_ENABLED);
            isEnabled = en != 0; // default true (-1 means unset)
            int gg = Rms.loadRMSInt(RMS_GOLD_GEM);
            includeGoldGem = gg == 1;

            try
            {
                string json = Utils.LoadDataString(DATA_KEY);
                if (!string.IsNullOrEmpty(json))
                {
                    List<PickRecord> parsed = JsonConvert.DeserializeObject<List<PickRecord>>(json);
                    if (parsed != null)
                    {
                        records.Clear();
                        int take = Math.Min(MAX_RECORDS, parsed.Count);
                        for (int i = 0; i < take; i++)
                        {
                            if (parsed[i] != null && !string.IsNullOrEmpty(parsed[i].ItemName))
                                records.Add(parsed[i]);
                        }
                    }
                }
            }
            catch { }
        }

        internal static void SetEnabled(bool value)
        {
            EnsureLoaded();
            isEnabled = value;
            Rms.saveRMSInt(RMS_ENABLED, value ? 1 : 0);
            if (!ModMenu.ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Lưu lịch sử nhặt đồ: " + (value ? "BẬT" : "TẮT"), 0);
        }

        internal static void SetIncludeGoldGem(bool value)
        {
            EnsureLoaded();
            includeGoldGem = value;
            Rms.saveRMSInt(RMS_GOLD_GEM, value ? 1 : 0);
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Lịch sử nhặt đồ (Vàng/Ngọc): " + (value ? "GHI" : "BỎ QUA"), 0);
        }

        internal static void Record(ItemMap itemMap, int qty, string serverText = null)
        {
            if (itemMap == null || itemMap.template == null)
                return;
            EnsureLoaded();
            if (!isEnabled)
                return;

            sbyte type = itemMap.template.type;
            bool isCurrency = (type == 9 || type == 10 || type == 34);
            if (isCurrency && !includeGoldGem)
                return;

            int finalQty = qty > 0 ? qty : 1;
            if (isCurrency && qty == 9999 && !string.IsNullOrEmpty(serverText))
            {
                int parsed = ParseFirstFormattedInt(serverText);
                if (parsed > 0)
                    finalQty = parsed;
            }

            PickRecord rec = new PickRecord
            {
                Time = DateTime.Now.ToString("HH:mm:ss dd/MM"),
                ItemId = itemMap.template.id,
                ItemName = string.IsNullOrEmpty(itemMap.template.name) ? ("Vật phẩm #" + itemMap.template.id) : itemMap.template.name,
                Quantity = finalQty,
                MapName = string.IsNullOrEmpty(TileMap.mapName) ? ("Map #" + TileMap.mapID) : TileMap.mapName,
                ZoneId = TileMap.zoneID
            };

            records.Insert(0, rec);
            if (records.Count > MAX_RECORDS)
                records.RemoveRange(MAX_RECORDS, records.Count - MAX_RECORDS);

            isDirty = true;
            long now = mSystem.currentTimeMillis();
            if (lastSaveMs == 0L)
                lastSaveMs = now;
            else if (now - lastSaveMs >= SAVE_DEBOUNCE_MS)
                FlushIfDirty(true);
        }

        internal static void FlushIfDirty(bool force = false)
        {
            if (!isDirty)
                return;
            long now = mSystem.currentTimeMillis();
            if (!force && now - lastSaveMs < SAVE_DEBOUNCE_MS)
                return;
            isDirty = false;
            lastSaveMs = now;
            SaveRecords();
        }

        private static int ParseFirstFormattedInt(string text)
        {
            int start = -1;
            for (int i = 0; i < text.Length; i++)
            {
                char c = text[i];
                if (c >= '0' && c <= '9')
                {
                    start = i;
                    break;
                }
            }
            if (start < 0)
                return 0;

            StringBuilder sb = new StringBuilder(16);
            for (int i = start; i < text.Length; i++)
            {
                char c = text[i];
                if (c >= '0' && c <= '9')
                    sb.Append(c);
                else if (c == ',' || c == '.')
                    continue;
                else
                    break;
            }
            return int.TryParse(sb.ToString(), out int value) ? value : 0;
        }

        internal static void Clear()
        {
            EnsureLoaded();
            records.Clear();
            isDirty = false;
            lastSaveMs = mSystem.currentTimeMillis();
            SaveRecords();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đã xóa toàn bộ lịch sử nhặt đồ!", 0);
        }

        internal static string ExportToTxt()
        {
            EnsureLoaded();
            try
            {
                string dir = Utils.dataPath ?? "Data";
                if (!string.IsNullOrEmpty(dir) && !Directory.Exists(dir))
                    Directory.CreateDirectory(dir);
                string filePath = Path.Combine(dir, "LichSuNhatDo.txt");
                StringBuilder sb = new StringBuilder(records.Count * 64 + 128);
                sb.AppendLine("=== LỊCH SỬ NHẶT ĐỒ (" + records.Count + " món) ===");
                sb.AppendLine("Xuất lúc: " + DateTime.Now.ToString("HH:mm:ss dd/MM/yyyy"));
                sb.AppendLine();
                for (int i = 0; i < records.Count; i++)
                {
                    PickRecord r = records[i];
                    sb.Append('[').Append(r.Time).Append("] ")
                      .Append(r.ItemName).Append(" (#").Append(r.ItemId).Append(") x").Append(r.Quantity)
                      .Append(" | ").Append(r.MapName).Append(" (K").Append(r.ZoneId).AppendLine(")");
                }
                File.WriteAllText(filePath, sb.ToString(), new UTF8Encoding(false));
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Đã xuất: " + filePath, 0);
                return filePath;
            }
            catch (Exception ex)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Lỗi xuất lịch sử: " + ex.Message, 0);
                return null;
            }
        }

        private static void SaveRecords()
        {
            try
            {
                Utils.SaveData(DATA_KEY, JsonConvert.SerializeObject(records));
            }
            catch { }
        }
    }
}
