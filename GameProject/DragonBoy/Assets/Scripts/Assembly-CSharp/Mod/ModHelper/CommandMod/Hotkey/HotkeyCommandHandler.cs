using System;
using System.Collections.Generic;
using System.IO;
using Newtonsoft.Json;
using UnityEngine;

namespace Mod.ModHelper.CommandMod.Hotkey
{
    public class HotkeyCommandHandler
    {
        public static List<HotkeyCommand> hotkeyCommands = new List<HotkeyCommand>();

        public static int NormalizeKey(int key)
        {
            if (key >= 'A' && key <= 'Z')
                return key + 32;
            return key;
        }

        public static bool IsModifierHeld()
        {
            return Input.GetKey(KeyCode.LeftControl)
                || Input.GetKey(KeyCode.RightControl)
                || Input.GetKey(KeyCode.LeftAlt)
                || Input.GetKey(KeyCode.RightAlt);
        }

        public static bool IsBoundTo(int key, string methodFullName)
        {
            if (key <= 0 || IsModifierHeld())
                return false;
            int normalizedKey = NormalizeKey(key);
            foreach (var h in hotkeyCommands)
            {
                if (char.ToLowerInvariant(h.key) == normalizedKey &&
                    string.Equals(h.fullCommand, methodFullName, StringComparison.Ordinal))
                {
                    return true;
                }
            }
            return false;
        }

        /// <summary>
        /// Tải phím tắt mặc định.
        /// </summary>
        public static void loadDefault()
        {
            hotkeyCommands.Clear();
            var methods = CommandUtils.GetMethods();

            for (int i = 0; i < methods.Length; i++)
            {
                var method = methods[i];
                var attributes = Attribute.GetCustomAttributes(method, typeof(HotkeyCommandAttribute));
                foreach (var attribute in attributes)
                {
                    if (attribute is HotkeyCommandAttribute kca)
                    {
                        var hotkeyCommand = new HotkeyCommand()
                        {
                            key = char.ToLowerInvariant(kca.key),
                            delimiter = kca.delimiter,
                            fullCommand = method.DeclaringType.FullName + "." + method.Name,
                            method = method,
                            parameterInfos = method.GetParameters(),
                        };
                        if (hotkeyCommand.canExecute(kca.agrs, out hotkeyCommand.parameters))
                        {
                            hotkeyCommands.Add(hotkeyCommand);
                        }
                    }
                }
            }

            save();
        }

        /// <summary>
        /// Lưu phím tắt.
        /// </summary>
        public static void save()
        {
            try
            {
                string dir = Path.GetDirectoryName(Utils.PathHotkeyCommand);
                if (!string.IsNullOrEmpty(dir) && !Directory.Exists(dir))
                    Directory.CreateDirectory(dir);
                File.WriteAllText(Utils.PathHotkeyCommand, JsonConvert.SerializeObject(hotkeyCommands));
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Không thể lưu danh sách phím tắt: {ex.Message}");
            }
        }

        /// <summary>
        /// Xử lý phím nhấn.
        /// </summary>
        /// <param name="key">Mã ASCII phím được nhấn.</param>
        /// <returns>true nếu có lệnh được thực hiện thành công.</returns>
        public static bool handleHotkey(int key)
        {
            if (key <= 0 || IsModifierHeld())
                return false;

            int normalizedKey = NormalizeKey(key);
            foreach (var h in hotkeyCommands)
            {
                if (char.ToLowerInvariant(h.key) == normalizedKey)
                {
                    try
                    {
                        h.execute();
                    }
                    catch (Exception ex)
                    {
                        Debug.LogException(ex);
                    }
                    return true;
                }
            }

            return false;
        }
    }
}
