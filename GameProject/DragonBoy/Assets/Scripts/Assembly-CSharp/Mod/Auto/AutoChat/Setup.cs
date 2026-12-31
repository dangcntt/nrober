using System.IO;
using System.Text.RegularExpressions;
using Mod.R;

namespace Mod.Auto.AutoChat
{
    public class Setup : IChatable
    {
        public static string[] inputTextAutoChat = new string[] { Strings.inputContent, "" };

        public static string[] inputDelayAutoChat = new string[] { Strings.inputDelay, Strings.timeMilliseconds + " (> 5000)" };

        public static int delayAutoChat = 5000;//default 5000ms = 5s
        private static string cachedMessage = "";
        private static bool cacheLoaded;
        public static Setup gI { get; } = new Setup();

        public static string GetCachedMessage()
        {
            if (!cacheLoaded)
                loadFile();
            return cachedMessage;
        }

        public static void loadFile()
        {
            cacheLoaded = true;
            try
            {
                // Kiểm tra nếu tệp tin không tồn tại thì tạo mới và ghi nội dung vào
                if (!File.Exists(Utils.PathAutoChat))
                {
                    using StreamWriter sw = File.CreateText(Utils.PathAutoChat);
                    sw.WriteLine(Strings.communityMod);
                    sw.WriteLine("6500");
                }
                string[] lines = File.ReadAllLines(Utils.PathAutoChat);
                cachedMessage = lines.Length > 0 ? (lines[0] ?? "") : "";
                if (lines.Length > 1 && int.TryParse(lines[1], out int parsedDelay))
                    delayAutoChat = parsedDelay < 5000 ? 5000 : parsedDelay;
                else
                    delayAutoChat = 6500;
            }
            catch
            {
                cachedMessage = "";
                delayAutoChat = 6500;
            }
        }

        /// <summary>
        /// Kích hoạt khi người chơi tắt chức năng hoặc tắt game sẽ xóa các dòng auto chat 
        /// </summary>
        public static void clearStringTrash()
        {
            if (!File.Exists(Utils.PathChatHistory))
                return;
            // Đọc nội dung file text
            string content = File.ReadAllText(Utils.PathChatHistory);
            //Regex.Replace() thay thế các chuỗi tìm được bằng chuỗi rỗng, loại bỏ chúng khỏi chuỗi đầu vào
            string output = Regex.Replace(content, @",?\s*mcd\d{2}\:\s*[^""]*""[^""]*""", "");
            // Ghi nội dung vào file output
            File.WriteAllText(Utils.PathChatHistory, output);
        }

        public void onCancelChat()
        {
            ChatTextField.gI().isShow = false;
            ChatTextField.gI().ResetTF();
        }

        public void onChatFromMe(string text, string to)
        {
            if (string.IsNullOrEmpty(ChatTextField.gI().tfChat.getText()) || string.IsNullOrEmpty(text))
                return;
            string[] lines;
            try
            {
                if (!File.Exists(Utils.PathAutoChat))
                    loadFile();
                string[] raw = File.Exists(Utils.PathAutoChat) ? File.ReadAllLines(Utils.PathAutoChat) : new string[0];
                lines = new string[2];
                lines[0] = raw.Length > 0 ? raw[0] : Strings.communityMod;
                lines[1] = raw.Length > 1 ? raw[1] : delayAutoChat.ToString();
            }
            catch
            {
                GameCanvas.startOKDlg(Strings.errorOccurred + '!');
                ChatTextField.gI().ResetTF();
                return;
            }
            if (ChatTextField.gI().strChat.Contains(inputTextAutoChat[0]))
            {
                try
                {
                    string newLine = ChatTextField.gI().tfChat.getText();
                    lines[0] = newLine; // chỉnh sửa dòng đầu tiên
                    File.WriteAllLines(Utils.PathAutoChat, lines);
                    cachedMessage = newLine;
                    cacheLoaded = true;
                    GameCanvas.startOKDlg(Strings.contentSaved + ": " + newLine);
                }
                catch
                {
                    GameCanvas.startOKDlg(Strings.errorOccurred + '!');
                }
            }
            else if (ChatTextField.gI().strChat.Contains(inputDelayAutoChat[0]))
            {
                try
                {
                    string newContent = ChatTextField.gI().tfChat.getText();
                    if (!int.TryParse(newContent, out int parsedDelay))
                    {
                        GameCanvas.startOKDlg(Strings.invalidValue + '!');
                        ChatTextField.gI().ResetTF();
                        return;
                    }
                    delayAutoChat = parsedDelay < 5000 ? 5000 : parsedDelay;
                    lines[1] = delayAutoChat.ToString(); // chỉnh sửa dòng thứ 2
                    File.WriteAllLines(Utils.PathAutoChat, lines);
                    //Dù Interval là Int thì làm tròn hết nhưng mà cứ in ra cho nó chuyên nghiệp
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo(string.Format(Strings.valueChanged, "delay", (float)delayAutoChat / 1000), 0);
                }
                catch
                {
                    GameCanvas.startOKDlg(Strings.errorOccurred + '!');
                }
            }
            ChatTextField.gI().ResetTF();
        }
    }
}
