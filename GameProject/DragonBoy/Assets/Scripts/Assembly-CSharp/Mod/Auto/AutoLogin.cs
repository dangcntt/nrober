using Mod.R;
using Mod.Xmap;
using UnityEngine;

namespace Mod.Auto
{
    internal class AutoLogin
    {
        internal static bool isEnabled;
        internal static bool IsRunning => isEnabled && steps > 0;
        static long lastTimeAttemptLogin;
        static long lastTimeUpdate;
        static int lastMapID;
        static int lastZoneID;
        static int lastX;
        static int lastY;
        static int steps;

        internal static void Update()
        {
            if (!isEnabled)
                return;
            switch (steps)
            {
                case 0:
                default:
                    CheckForDisconnected();
                    break;
                case 1:
                    if (mSystem.currentTimeMillis() - lastTimeUpdate <= 750)
                        return;
                    lastTimeUpdate = mSystem.currentTimeMillis();
                    AttemptLogin();
                    break;
                case 2:
                    if (mSystem.currentTimeMillis() - lastTimeUpdate <= 750)
                        return;
                    lastTimeUpdate = mSystem.currentTimeMillis();
                    GotoLastMapAndZone();
                    break;
            }
        }

        static void CheckForDisconnected()
        {
            if (GameCanvas.currentScreen is not GameScr || !Session_ME.gI().isConnected())
            {
                lastTimeAttemptLogin = mSystem.currentTimeMillis();
                if (GameCanvas.serverScreen != null)
                    GameCanvas.serverScreen.switchToMe();
                GameCanvas.startOKDlg(string.Format(Strings.autoLoginReattemptLoginIn, 30) + '!');
                steps = 1;
            }
        }

        static void AttemptLogin()
        {
            if (GameCanvas.currentScreen is GameScr)
            {
                steps = 2;
                return;
            }
            GameCanvas.startOKDlg(string.Format(Strings.autoLoginReattemptLoginIn, 30 - (mSystem.currentTimeMillis() - lastTimeAttemptLogin) / 1000) + '!');
            if (mSystem.currentTimeMillis() - lastTimeAttemptLogin < 30000)
                return;
            lastTimeAttemptLogin = mSystem.currentTimeMillis();
            if (GameCanvas.currentScreen is LoginScr && GameCanvas.serverScreen != null)
                GameCanvas.serverScreen.switchToMe();
            Session_ME.gI().close();
            Session_ME2.gI().close();
            if (GameCanvas.loginScr == null)
                GameCanvas.loginScr = new LoginScr();
            GameCanvas.connect();
            GameCanvas.loginScr.switchToMe();
            string acc = Rms.loadRMSString("acc");
            string pass = Rms.loadRMSString("pass");
            if (string.IsNullOrEmpty(acc) || pass == null)
                return;
            Service.gI().login(acc, pass, GameMidlet.VERSION, 0);
            GameCanvas.startWaitDlg();
        }

        static void GotoLastMapAndZone()
        {
            Char me = Char.myCharz();
            if (me == null)
                return;
            if (TileMap.mapID != lastMapID)
            {
                if (!XmapController.gI.IsActing)
                    XmapController.start(lastMapID);
            }
            else if (TileMap.zoneID != lastZoneID)
                Service.gI().requestChangeZone(lastZoneID, 0);
            else if (Utils.Distance(me.cx, me.cy, lastX, lastY) > 15)
                Utils.TeleportMyChar(lastX, lastY);
            else
            {
                Char.chatPopup = null;
                ChatPopup.currChatPopup = null;
                steps = 0;
            }
        }

        internal static void OnGameScrUpdate()
        {
            if (!isEnabled || Time.timeScale <= 0f)
                return;
            int interval = Mathf.Max(1, Mathf.RoundToInt(60f * Time.timeScale));
            if (steps == 0 && GameCanvas.gameTick % interval == 0)
            {
                Char me = Char.myCharz();
                if (me == null)
                    return;
                lastMapID = TileMap.mapID;
                lastZoneID = TileMap.zoneID;
                lastX = me.cx;
                lastY = Utils.GetYGround(me.cx);
            }
        }

        internal static void SetState(bool state) => isEnabled = state;
    }
}