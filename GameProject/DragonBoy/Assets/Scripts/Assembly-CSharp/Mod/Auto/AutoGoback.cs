using Mod.ModHelper.CommandMod.Hotkey;
using Mod.R;
using Mod.Xmap;

namespace Mod.Auto
{
    internal class AutoGoback
    {
        internal static InfoGoBack goingBackTo = new InfoGoBack();
        internal static bool IsGoingBack => isGoingBack;
        static bool isGoingBack;
        internal static GoBackMode mode { get; set; }
        static long diedAtMs;
        static long lastReturnReqMs;
        static int deathReturnAttempts;
        static long lastTimeUpdate;

        internal static bool isEnabled => mode != GoBackMode.Disabled;

        internal static void setState(int value)
        {
            mode = (GoBackMode)value;
            if (isEnabled)
                Enable();
            else
                Disable();
        }

        [HotkeyCommand('o')]
        internal static void CycleMode()
        {
            if (AutoTrainNewAccount.isEnabled)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo(string.Format(Strings.functionShouldBeDisabled, Strings.autoTrainForNewbieTitle) + '!', 0);
                return;
            }
            int next = ((int)mode + 1) % 3;
            setState(next);
            if (GameScr.info1 != null)
            {
                string label = next == 0 ? "TẮT" : (next == 1 ? "Về chỗ chết" : "Về tọa độ cố định");
                GameScr.info1.addInfo("Tự quay lại khi chết: " + label, 0);
            }
        }

        internal static void Enable()
        {
            if (mode != GoBackMode.GoBackToFixedLocation)
                return;
            Char me = Char.myCharz();
            if (me == null)
                return;
            goingBackTo = new InfoGoBack(TileMap.mapID, TileMap.zoneID, me.cx, me.cy);
            if (GameScr.info1 != null)
                GameScr.info1.addInfo(string.Format(Strings.gobackTo, TileMap.mapName, TileMap.zoneID, goingBackTo.x, goingBackTo.y) + '!', 0);
        }

        internal static void Disable()
        {
            isGoingBack = false;
            diedAtMs = 0L;
            deathReturnAttempts = 0;
            XmapController.finishXmap();
        }

        internal static void Update()
        {
            if (!isEnabled || XmapController.gI.IsActing)
                return;
            if (mSystem.currentTimeMillis() - lastTimeUpdate < 1000)
                return;
            lastTimeUpdate = mSystem.currentTimeMillis();
            if (!Session_ME.gI().isConnected() || GameCanvas.currentScreen != GameScr.gI())
            {
                diedAtMs = 0L;
                lastReturnReqMs = 0L;
                deathReturnAttempts = 0;
                return;
            }
            Char me = Char.myCharz();
            if (me == null || Char.isLoadingMap)
                return;
            if (me.IsCharDead())
            {
                if (!AutoRevive.ShouldSuppressGoback())
                    HandleDeath();
            }
            else
            {
                diedAtMs = 0L;
                deathReturnAttempts = 0;
                if (isGoingBack)
                    HandleGoingBack();
            }
        }

        static void HandleGoingBack()
        {
            Char me = Char.myCharz();
            if (me == null)
                return;
            if (Utils.IsMyCharHome())
            {
                if (me.cHP <= 1)
                {
                    if (me.taskMaint != null && me.taskMaint.taskId > 2)
                        Service.gI().pickItem(-1);
                    else if (GameScr.gI() != null)
                        GameScr.gI().doUseHP();
                }
                else
                    XmapController.start(goingBackTo.mapID);
            }
            else if (TileMap.mapID == goingBackTo.mapID)
            {
                if (TileMap.zoneID != goingBackTo.zoneID)
                    Service.gI().requestChangeZone(goingBackTo.zoneID, 0);
                else
                {
                    Char.chatPopup = null;
                    if (mode != GoBackMode.GoBackToWhereIDied && (me.cx != goingBackTo.x || me.cy != goingBackTo.y))
                        Utils.TeleportMyChar(goingBackTo.x, goingBackTo.y);
                    else
                        isGoingBack = false;
                }
            }
        }

        static void HandleDeath()
        {
            Char me = Char.myCharz();
            if (me == null)
                return;
            long now = mSystem.currentTimeMillis();
            if (diedAtMs == 0L)
            {
                diedAtMs = now;
                return;
            }
            if (now - diedAtMs < 3000L)
                return;
            long retryCooldown = deathReturnAttempts >= 3 ? 12000L : 4000L;
            if (lastReturnReqMs != 0L && now - lastReturnReqMs < retryCooldown)
                return;
            if (mode != GoBackMode.GoBackToFixedLocation)
                goingBackTo = new InfoGoBack(TileMap.mapID, TileMap.zoneID, me);
            Service.gI().returnTownFromDead();
            lastReturnReqMs = now;
            deathReturnAttempts++;
            isGoingBack = true;
        }

        static bool HasChicken() => GameScr.vItemMap.size() > 0;

        internal struct InfoGoBack
        {
            internal int mapID;
            internal int zoneID;
            internal int x;
            internal int y;

            internal InfoGoBack(int mapId, int zoneId, int x, int y)
            {
                mapID = mapId;
                zoneID = zoneId;
                this.x = x;
                this.y = TileMap.tileTypeAt(x, y, 2) ? y : Utils.GetYGroundNear(x, y);
            }
            internal InfoGoBack(int mapId, int zoneId, IMapObject mapObject)
            {
                mapID = mapId;
                zoneID = zoneId;
                x = mapObject.getX();
                int objY = mapObject.getY();
                y = TileMap.tileTypeAt(x, objY, 2) ? objY : Utils.GetYGroundNear(x, objY);
            }
        }

        internal enum GoBackMode
        {
            Disabled,
            GoBackToWhereIDied,
            GoBackToFixedLocation,
        }
    }
}
