using Mod.ModHelper.CommandMod.Chat;
using Mod.ModHelper.Menu;
using Mod.ModHelper;
using System.IO;
using Mod.R;

namespace Mod.Auto.AutoChat
{
    internal class AutoChat : ThreadActionUpdate<AutoChat>
    {
        internal override int Interval => /*Res.random(5000, 10000)*/ Setup.delayAutoChat;

        protected override void update()
        {
            if (!Session_ME.gI().isConnected())
                return;
            string msg = Setup.GetCachedMessage();
            if (string.IsNullOrEmpty(msg))
                return;
            Service.gI().chat(msg);
        }

        [ChatCommand("openachat")]
        internal static void showMenu()
        {
            new MenuBuilder()
                .addItem("Auto chat: \n" + (gI.IsActing ? mResources.ON : mResources.OFF), new MenuAction(() =>
                {
                    gI.toggle();
                    if (!gI.IsActing)
                    {
                        Setup.clearStringTrash();
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo(Strings.autoChatDisabled + '!', 0);
                    }
                }))
                .addItem(Strings.inputContent, new MenuAction(() =>
                {
                    ChatTextField.gI().strChat = Setup.inputTextAutoChat[0];
                    ChatTextField.gI().tfChat.name = Setup.inputTextAutoChat[1];
                    ChatTextField.gI().startChat2(Setup.gI, string.Empty);
                }))
                .addItem(string.Format(Strings.delaySeconds, (float)Setup.delayAutoChat / 1000), new MenuAction(() =>
                {
                    ChatTextField.gI().strChat = Setup.inputDelayAutoChat[0];
                    ChatTextField.gI().tfChat.name = Setup.inputDelayAutoChat[1];
                    ChatTextField.gI().startChat2(Setup.gI, string.Empty);
                }))
                .addItem(Strings.viewContent, new MenuAction(() =>
                {
                    if (!File.Exists(Utils.PathAutoChat))
                        Setup.loadFile();
                    string content = File.Exists(Utils.PathAutoChat) ? File.ReadAllText(Utils.PathAutoChat) : "";
                    GameCanvas.startOKDlg(Strings.autoChatContent + ":\n" + content);
                })).start();
        }
    }
}
