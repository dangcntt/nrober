using System;
using UnityEngine;

namespace Mod
{
    internal class DynamicLinkManager : IChatable
    {
        internal const string DEFAULT_LINK_WEB = ServerEndpointConfig.LINK_WEB;
        private const string RMS_LINK_KEY = ServerEndpointConfig.RMS_LINK_KEY;

        private static readonly DynamicLinkManager instance = new DynamicLinkManager();

        internal static bool IsAdmin { get; private set; }
        internal static bool IsActived { get; private set; }
        internal static bool HasServerActivedFlag { get; private set; }
        internal static bool IsAccountActivated => IsActived || IsAdmin;

        internal static string CurrentLink =>
            string.IsNullOrEmpty(ServerListScreen.linkweb) ? DEFAULT_LINK_WEB : ServerListScreen.linkweb;

        internal static void Init()
        {
            string saved = Rms.loadRMSString(RMS_LINK_KEY);
            if (!string.IsNullOrEmpty(saved))
                ApplyLink(saved, false);
            else
                ApplyLink(DEFAULT_LINK_WEB, false);
        }

        internal static void ResetSession()
        {
            IsAdmin = false;
            IsActived = false;
            HasServerActivedFlag = false;
            Cmd120ExtHandler.ResetSession();
        }

        internal static void ApplyLink(string url, bool saveRms)
        {
            if (string.IsNullOrEmpty(url))
                return;
            url = url.Trim();
            if (url.Length == 0 || url.Length > 200)
                return;
            if (!url.StartsWith("http://", StringComparison.OrdinalIgnoreCase) &&
                !url.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            {
                url = "https://" + url;
            }
            ServerListScreen.linkweb = url;
            string recoveryUrl = url.TrimEnd('/') + "/matkhau";
            if (mResources.language == 1)
                mResources.goToWebForPassword = "To recover password, please visit website " + recoveryUrl;
            else if (mResources.language == 2)
                mResources.goToWebForPassword = "Untuk me-recover password harap kunjungi website " + recoveryUrl;
            else
                mResources.goToWebForPassword = "Để lấy lại mật khẩu, xin vui lòng vào website " + recoveryUrl;

            if (saveRms)
                Rms.saveRMSString(RMS_LINK_KEY, url);
        }

        internal static void OnServerMessage(Message msg)
        {
            Cmd120ExtHandler.HandleMessage(msg);
        }

        internal static void ReadConfigPayload(Message msg)
        {
            if (msg == null)
                return;
            try
            {
                myReader r = msg.reader();
                if (r == null || r.available() < 2)
                    return;
                string url = r.readUTF();
                if (r.available() < 1)
                    return;
                bool isAdmin = r.readBoolean();
                IsAdmin = isAdmin;
                if (r.available() >= 1)
                {
                    IsActived = r.readBoolean();
                    HasServerActivedFlag = true;
                }
                else
                {
                    IsActived = isAdmin;
                    HasServerActivedFlag = false;
                }
                ApplyLink(url, true);
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Lỗi đọc gói cấu hình link động: {ex.Message}");
            }
        }

        internal static void ReadActiveBossesPayload(Message msg)
        {
            if (msg == null)
                return;
            try
            {
                myReader r = msg.reader();
                if (r == null || r.available() < 2)
                    return;
                short rawCount = r.readShort();
                int count = Math.Max(0, Math.Min(500, (int)rawCount));
                var list = new System.Collections.Generic.List<Boss>(count);
                for (int i = 0; i < count; i++)
                {
                    if (r.available() < 2)
                        break;
                    string name = r.readUTF();
                    if (r.available() < 2)
                        break;
                    string mapName = r.readUTF();
                    if (r.available() < 3)
                        break;
                    int mapId = r.readShort();
                    r.readByte();
                    list.Add(new Boss(name, mapName, mapId, -1));
                }
                Boss.SyncFromServer(list);
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Lỗi đọc gói danh sách Boss: {ex.Message}");
            }
        }

        internal static void RequestBossSync()
        {
            try
            {
                Message msg = new Message(120);
                msg.writer().writeByte(3);
                Session_ME.gI().sendMessage(msg);
                msg.cleanup();
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Không thể đồng bộ danh sách Boss: {ex.Message}");
            }
        }

        internal static void RequestUpdateLink(string rawUrl)
        {
            if (!IsAdmin)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Chỉ tài khoản Admin mới có quyền đổi link!", 0);
                return;
            }
            if (string.IsNullOrEmpty(rawUrl))
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Link không được để trống!", 0);
                return;
            }
            string url = rawUrl.Trim();
            if (url.Length == 0 || url.Length > 200 || url.Contains(" ") || url.Contains("\n") || url.Contains("\r"))
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Link không hợp lệ! Ví dụ: https://trathutuoitho.online", 0);
                return;
            }
            if (!url.StartsWith("http://", StringComparison.OrdinalIgnoreCase) &&
                !url.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            {
                url = "https://" + url;
            }
            try
            {
                Message msg = new Message(120);
                msg.writer().writeByte(2);
                msg.writer().writeUTF(url);
                Session_ME.gI().sendMessage(msg);
                msg.cleanup();
            }
            catch (Exception ex)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Không thể gửi yêu cầu đổi link: " + ex.Message, 0);
            }
        }

        internal static void OpenEditLinkDialog()
        {
            if (!IsAdmin)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Chỉ tài khoản Admin mới có quyền đổi link!", 0);
                return;
            }
            ChatTextField tf = ChatTextField.gI();
            tf.strChat = "Đổi link web (Admin)";
            tf.tfChat.name = "https://trathutuoitho.online";
            tf.tfChat.setIputType(TField.INPUT_TYPE_ANY);
            tf.startChat2(instance, string.Empty);
            tf.tfChat.setText(CurrentLink);
        }

        public void onChatFromMe(string text, string to)
        {
            ChatTextField tf = ChatTextField.gI();
            tf.isShow = false;
            tf.strChat = "Chat";
            tf.tfChat.name = "chat";
            tf.tfChat.setText(string.Empty);
            if (!string.IsNullOrEmpty(text))
                RequestUpdateLink(text);
        }

        public void onCancelChat()
        {
            ChatTextField tf = ChatTextField.gI();
            tf.isShow = false;
            tf.strChat = "Chat";
            tf.tfChat.name = "chat";
            tf.tfChat.setText(string.Empty);
        }
    }
}
