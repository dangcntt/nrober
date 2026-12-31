using System;
using UnityEngine;

namespace Mod
{
    internal static class Cmd120ExtHandler
    {
        // Capability bits khớp BE ServerManager.java:404-556
        internal const int CAP_OXY_HUD   = 0x01; // sub 4
        internal const int CAP_BP_TOAST  = 0x02; // sub 5
        internal const int CAP_TOWER_HUD = 0x04; // sub 6
        internal const int CLIENT_CAP_BITS = CAP_OXY_HUD | CAP_BP_TOAST | CAP_TOWER_HUD;

        private static bool subscribedThisSession;

        // Cached Battle Pass / Daily Quest state (UI đọc trực tiếp, 0 allocation mỗi frame)
        internal static int BpClaimableTotal;
        internal static int BpUnclaimed;
        internal static int DailyUnclaimed;
        internal static int BpLevel;
        internal static int BpXp;
        internal static int BpXpNext;
        internal static bool BpVipActive;

        // Cached Endless Tower state
        internal static bool TowerActive;
        internal static bool TowerParty;
        internal static bool TowerPaused;
        internal static bool TowerBossFloor;
        internal static bool TowerCleared;
        internal static int TowerFloor;
        internal static int TowerTimerSec;
        internal static int TowerBossHpPct = -1;
        internal static int TowerModCount;
        internal static readonly byte[] TowerModIds = new byte[5];
        internal static readonly short[] TowerModParams = new short[5];

        internal static void ResetSession()
        {
            subscribedThisSession = false;
            BpClaimableTotal = 0;
            BpUnclaimed = 0;
            DailyUnclaimed = 0;
            BpLevel = 0;
            BpXp = 0;
            BpXpNext = 0;
            BpVipActive = false;

            TowerActive = false;
            TowerParty = false;
            TowerPaused = false;
            TowerBossFloor = false;
            TowerCleared = false;
            TowerFloor = 0;
            TowerTimerSec = 0;
            TowerBossHpPct = -1;
            TowerModCount = 0;

            P2ExpansionHooks.ResetServerHudState();
            DivineVfxManager.gI().Clear();
        }

        internal static void OnLoginConfigReceived()
        {
            if (subscribedThisSession)
                return;
            subscribedThisSession = true;
            SendExtSubscribe(4);
            SendExtSubscribe(5);
            SendExtSubscribe(6);
        }

        internal static void OnMapLoaded(int mapId)
        {
            if (mapId == 197)
                SendExtSubscribe(4);
            else if (mapId == 167 || (mapId >= 169 && mapId <= 173))
                SendExtSubscribe(6);
        }

        internal static void SendExtSubscribe(byte sub)
        {
            Message msg = null;
            try
            {
                msg = new Message(120);
                msg.writer().writeByte((sbyte)sub);
                msg.writer().writeInt(CLIENT_CAP_BITS);
                Session_ME.gI().sendMessage(msg);
            }
            catch (Exception)
            {
            }
            finally
            {
                if (msg != null)
                    msg.cleanup();
            }
        }

        internal static void HandleMessage(Message msg)
        {
            if (msg == null)
                return;
            try
            {
                myReader r = msg.reader();
                if (r.available() < 1)
                    return;
                int sub = r.readUnsignedByte();

                switch (sub)
                {
                    case 1:
                        DynamicLinkManager.ReadConfigPayload(msg);
                        OnLoginConfigReceived();
                        break;
                    case 3:
                        DynamicLinkManager.ReadActiveBossesPayload(msg);
                        break;
                    case 4:
                        ReadOxyHud(r);
                        break;
                    case 5:
                        ReadBpQuestToast(r);
                        break;
                    case 6:
                        ReadTowerHud(r);
                        break;
                    case 9:
                        ReadDivineStateSync(r);
                        break;
                    case 10:
                        ReadDivineSkillVfx(r);
                        break;
                    default:
                        DrainRemaining(r);
                        break;
                }
            }
            catch (Exception)
            {
                // Không throw ra vòng lặp đọc socket
            }
        }

        // sub 4 (S->C): [ver:1B][active:bool][oxyPct:1B][buffTtlSec:int][flags:1B]
        private static void ReadOxyHud(myReader r)
        {
            if (r.available() < 8)
            {
                DrainRemaining(r);
                return;
            }
            int ver = r.readUnsignedByte();
            if (ver < 1)
            {
                DrainRemaining(r);
                return;
            }
            bool active = r.readBoolean();
            int oxyPct = Mathf.Clamp(r.readUnsignedByte(), 0, 100);
            int buffTtlSec = Math.Max(0, r.readInt());
            byte flags = r.readUnsignedByte();
            if (ver > 1)
                DrainRemaining(r);

            P2ExpansionHooks.SyncOxyFromServer(active, oxyPct, buffTtlSec, flags);
        }

        // sub 5 (S->C): [ver:1B][eventType:1B][claimableTotal:short][bpUnclaimed:short][dailyUnclaimed:short][bpLevel:short][bpXp:int][bpXpNext:int][vipActive:bool][toastTitle:UTF][toastBody:UTF][iconId:short]
        private static void ReadBpQuestToast(myReader r)
        {
            if (r.available() < 23)
            {
                DrainRemaining(r);
                return;
            }
            int ver = r.readUnsignedByte();
            if (ver < 1)
            {
                DrainRemaining(r);
                return;
            }
            int eventType = r.readUnsignedByte(); // 0=snapshot, 1=toast, 2=badge
            int claimableTotal = Math.Max(0, (int)r.readShort());
            int bpUnclaimed = Math.Max(0, (int)r.readShort());
            int dailyUnclaimed = Math.Max(0, (int)r.readShort());
            int bpLevel = Math.Max(0, (int)r.readShort());
            int bpXp = Math.Max(0, r.readInt());
            int bpXpNext = Math.Max(0, r.readInt());
            bool bpVipActive = r.readBoolean();
            if (r.available() < 2)
            {
                DrainRemaining(r);
                return;
            }
            string toastTitle = r.readUTF();
            if (r.available() < 2)
            {
                DrainRemaining(r);
                return;
            }
            string toastBody = r.readUTF();
            if (r.available() < 2)
            {
                DrainRemaining(r);
                return;
            }
            short iconId = r.readShort();
            if (ver > 1)
                DrainRemaining(r);

            BpClaimableTotal = claimableTotal;
            BpUnclaimed = bpUnclaimed;
            DailyUnclaimed = dailyUnclaimed;
            BpLevel = bpLevel;
            BpXp = bpXp;
            BpXpNext = bpXpNext;
            BpVipActive = bpVipActive;

            if (eventType == 1 && (!string.IsNullOrEmpty(toastTitle) || !string.IsNullOrEmpty(toastBody)))
                P2ExpansionHooks.EnqueueToast(toastTitle, toastBody, iconId, 3500);
        }

        // sub 6 (S->C): [ver:1B][active:bool][floor:short][timerRemainSec:short][bossHpPct:short][modCount:1B] x {[modId:1B][modParam:short]} [flags:1B]
        private static void ReadTowerHud(myReader r)
        {
            if (r.available() < 9)
            {
                DrainRemaining(r);
                return;
            }
            int ver = r.readUnsignedByte();
            if (ver < 1)
            {
                DrainRemaining(r);
                return;
            }
            TowerActive = r.readBoolean();
            TowerFloor = Math.Max(0, (int)r.readShort());
            TowerTimerSec = Math.Max(0, (int)r.readShort());
            TowerBossHpPct = r.readShort();
            int modCount = Mathf.Clamp(r.readUnsignedByte(), 0, 5);
            TowerModCount = modCount;
            for (int i = 0; i < modCount; i++)
            {
                if (r.available() < 3)
                {
                    TowerModCount = i;
                    DrainRemaining(r);
                    return;
                }
                TowerModIds[i] = r.readUnsignedByte();
                TowerModParams[i] = r.readShort();
            }
            byte flags = r.available() >= 1 ? r.readUnsignedByte() : (byte)0;
            TowerParty = (flags & 0x01) != 0;
            TowerPaused = (flags & 0x02) != 0;
            TowerBossFloor = (flags & 0x04) != 0;
            TowerCleared = (flags & 0x08) != 0;
            if (ver > 1)
                DrainRemaining(r);

            P2ExpansionHooks.SyncTowerHud(TowerActive, TowerFloor, TowerTimerSec, TowerBossHpPct, flags);
        }

        // sub 9 (S->C): [ver:1B][charId:int][divinePath:1B][divineForm:1B][flags:1B][uiChargeTenths:short][durationRemainSec:short]
        private static void ReadDivineStateSync(myReader r)
        {
            if (r.available() < 12)
            {
                DrainRemaining(r);
                return;
            }
            int ver = r.readUnsignedByte();
            int charId = r.readInt();
            sbyte divinePath = r.readByte();
            sbyte divineForm = r.readByte();
            byte flags = r.readUnsignedByte();
            short uiChargeTenths = r.readShort();
            short durSec = r.readShort();
            if (ver > 1)
                DrainRemaining(r);

            Char me = Char.myCharz();
            Char ch = (me != null && me.charID == charId) ? me : GameScr.findCharInMap(charId);
            if (ch != null)
            {
                ch.divinePath = divinePath;
                ch.divineForm = divineForm;
                ch.divineFlags = flags;
                ch.divineUiChargeSec = uiChargeTenths / 10f;
                ch.divineDurRemainSec = durSec;
            }
        }

        // sub 10 (S->C): [ver:1B][casterId:int][skillTemplateId:short][targetType:1B][targetId:int][targetX:short][targetY:short][param1:short][flags:1B]
        private static void ReadDivineSkillVfx(myReader r)
        {
            if (r.available() < 19)
            {
                DrainRemaining(r);
                return;
            }
            int ver = r.readUnsignedByte();
            int casterId = r.readInt();
            short skillTemplateId = r.readShort();
            sbyte targetType = r.readByte();
            int targetId = r.readInt();
            short targetX = r.readShort();
            short targetY = r.readShort();
            short param1 = r.readShort();
            byte flags = r.readUnsignedByte();
            if (ver > 1)
                DrainRemaining(r);

            DivineVfxManager.gI().Play(casterId, skillTemplateId, targetType, targetId, targetX, targetY, param1, flags);
        }

        private static void DrainRemaining(myReader r)
        {
            int rem = r.available();
            if (rem > 0)
            {
                sbyte[] buf = new sbyte[rem];
                r.read(ref buf);
            }
        }
    }
}
