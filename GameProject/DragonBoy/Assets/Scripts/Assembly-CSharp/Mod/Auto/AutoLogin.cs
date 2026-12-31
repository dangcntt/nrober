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
        static bool hadActiveSession;
        static bool waitingConnection;
        static long connectStartedAtMs;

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
            if (GameCanvas.currentScreen is GameScr && Session_ME.gI().isConnected())
            {
                hadActiveSession = true;
                return;
            }
            if (!hadActiveSession)
                return;
            if (GameCanvas.currentScreen is Mod.AccountManager.InGameAccountManager || GameCanvas.currentScreen is ServerListScreen)
                return;
            if (GameCanvas.currentScreen is not GameScr || !Session_ME.gI().isConnected())
            {
                waitingConnection = false;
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
                waitingConnection = false;
                hadActiveSession = true;
                steps = 2;
                return;
            }
            if (GameCanvas.currentScreen is Mod.AccountManager.InGameAccountManager)
            {
                waitingConnection = false;
                hadActiveSession = false;
                steps = 0;
                return;
            }
            long now = mSystem.currentTimeMillis();
            if (waitingConnection)
            {
                if (Session_ME.gI().isConnected())
                {
                    waitingConnection = false;
                    string acc = Rms.loadRMSString("acc");
                    string pass = Rms.loadRMSString("pass");
                    if (string.IsNullOrEmpty(acc) || pass == null)
                        return;
                    Service.gI().login(acc, pass, GameMidlet.VERSION, 0);
                    GameCanvas.startWaitDlg();
                    return;
                }
                if (now - connectStartedAtMs > 10000L)
                    waitingConnection = false;
                return;
            }
            long remain = 30L - (now - lastTimeAttemptLogin) / 1000L;
            if (remain > 0L)
                GameCanvas.startOKDlg(string.Format(Strings.autoLoginReattemptLoginIn, remain) + '!');
            if (now - lastTimeAttemptLogin < 30000)
                return;
            lastTimeAttemptLogin = now;
            if (GameCanvas.currentScreen is LoginScr && GameCanvas.serverScreen != null)
                GameCanvas.serverScreen.switchToMe();
            Session_ME.gI().close();
            Session_ME2.gI().close();
            if (GameCanvas.loginScr == null)
                GameCanvas.loginScr = new LoginScr();
            GameCanvas.connect();
            GameCanvas.loginScr.switchToMe();
            waitingConnection = true;
            connectStartedAtMs = now;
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
            if (!isEnabled || Time.timeScale <= 0f || Char.isLoadingMap)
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
                lastY = Utils.GetYGroundNear(me.cx, me.cy);
            }
        }

        internal static void SetState(bool state) => isEnabled = state;
    }
}