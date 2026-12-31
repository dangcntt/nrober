namespace Mod.Auto
{
    /// <summary>
    /// Lock Target onto a selected Boss or Player so focus never drifts to mobs.
    /// </summary>
    internal static class LockTarget
    {
        private const long MISSING_GRACE_MS = 3000L;

        private static int lockedCharId = int.MinValue;
        private static int lockedMapId = int.MinValue;
        private static string lockedName = "";
        private static long lastSeenMs;

        internal static bool IsLocked => lockedCharId != int.MinValue;

        internal static void SetState(bool enable)
        {
            if (enable)
            {
                Char me = Char.myCharz();
                if (me == null || me.charFocus == null)
                {
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Hãy chọn 1 Boss hoặc người chơi trước khi khóa!", 0);
                    return;
                }
                lockedCharId = me.charFocus.charID;
                lockedMapId = TileMap.mapID;
                lockedName = me.charFocus.cName;
                lastSeenMs = mSystem.currentTimeMillis();
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Đã khóa mục tiêu: " + lockedName, 0);
            }
            else
            {
                Unlock("Đã mở khóa mục tiêu!");
            }
        }

        internal static void ToggleLock() => SetState(!IsLocked);

        private static void Unlock(string msg)
        {
            bool wasLocked = IsLocked;
            lockedCharId = int.MinValue;
            lockedMapId = int.MinValue;
            lockedName = "";
            if (wasLocked && !string.IsNullOrEmpty(msg) && GameScr.info1 != null)
                GameScr.info1.addInfo(msg, 0);
        }

        internal static void Update()
        {
            if (!IsLocked)
                return;
            if (Session_ME.gI() == null || !Session_ME.gI().isConnected())
            {
                Unlock(null);
                return;
            }
            if (GameCanvas.currentScreen != GameScr.gI() || Char.isLoadingMap)
                return;
            if (TileMap.mapID != lockedMapId)
            {
                Unlock("Đã mở khóa mục tiêu (đổi map)");
                return;
            }
            Char me = Char.myCharz();
            if (me == null || GameScr.vCharInMap == null)
                return;

            long now = mSystem.currentTimeMillis();
            for (int i = 0; i < GameScr.vCharInMap.size(); i++)
            {
                Char c = (Char)GameScr.vCharInMap.elementAt(i);
                if (c != null && c.charID == lockedCharId)
                {
                    if (c.IsCharDead())
                    {
                        Unlock("Đã mở khóa (mục tiêu đã chết): " + lockedName);
                        return;
                    }
                    lastSeenMs = now;
                    me.charFocus = c;
                    me.mobFocus = null;
                    return;
                }
            }

            if (now - lastSeenMs > MISSING_GRACE_MS)
                Unlock("Đã mở khóa (mất dấu): " + lockedName);
        }
    }
}
