using System;
using System.Collections.Generic;
using Mod.Constants;

namespace Mod.PickMob
{
    public class PickMobController
    {
        private const int TIME_REPICKITEM = 140;
        private const int TIME_REPICKITEM_STANDALONE = 1050;
        private const int TIME_DELAY_TANSAT = 90;
        private const int ID_ICON_ITEM_TDLT = 4387;
        private const short ID_ITEM_TDLT = 521;
        private const long STUCK_TELE_MS = 2000L;
        private const long TDLT_USE_COOLDOWN_MS = 5000L;
        private static int stuckX = int.MinValue;
        private static int stuckY = int.MinValue;
        private static long stuckSinceMs;
        private static long lastTdltUseMs;
        private static int lastMapId = int.MinValue;
        private static readonly MyVector reusableMobVec = new MyVector();
        private static readonly MyVector reusableEmptyCharVec = new MyVector();

        private static bool IsMeleeSkillId(sbyte id) =>
            id == 0 || id == 9 || id == 2 || id == 17 || id == 4;

        private static bool IsBlockedSkillId(sbyte id) =>
            id == 10 || id == 11 || id == 14 || id == 23 || id == 7;

        private static bool IsHighDpsSkillId(sbyte id) =>
            id == 17 || id == 9 || id == 1 || id == 3 || id == 5;

        private static readonly PickMobController _Instance = new PickMobController();

        public static bool IsPickingItems;

        private static bool IsWait;
        private static long TimeStartWait;
        private static long TimeWait;

        public static List<ItemMap> ItemPicks = new List<ItemMap>();
        private static int IndexItemPick = 0;

        internal static void ResetPickState()
        {
            IsPickingItems = false;
            ItemPicks.Clear();
            IndexItemPick = 0;
            stuckSinceMs = 0L;
            stuckX = int.MinValue;
            stuckY = int.MinValue;
            IsWait = false;
        }

        public static void Update()
        {
            bool connected = Session_ME.gI() != null && Session_ME.gI().isConnected();
            if (!connected || (lastMapId != int.MinValue && TileMap.mapID != lastMapId))
            {
                ResetPickState();
                ItemPickHistory.FlushIfDirty(true);
                lastMapId = connected ? TileMap.mapID : int.MinValue;
                if (!connected)
                    return;
            }
            else
            {
                lastMapId = TileMap.mapID;
                ItemPickHistory.FlushIfDirty();
            }

            if (IsWaiting())
                return;

            Char myChar = Char.myCharz();

            if (myChar == null || Char.isLoadingMap || myChar.statusMe == 14 || myChar.cHP <= 0)
                return;

            //if (myChar.cHP <= myChar.cHPFull * Pk9rPickMob.HpBuff / 100 || myChar.cMP <= myChar.cMPFull * Pk9rPickMob.MpBuff / 100) GameScr.gI().doUseHP();

            bool isUseTDLT = ItemTime.isExistItem(ID_ICON_ITEM_TDLT);
            // H10: Auto-activate TĐLT (#521) if enabled and missing buff
            if (Pk9rPickMob.IsTanSat && Pk9rPickMob.IsAutoUseTDLT && !isUseTDLT && myChar.arrItemBag != null)
            {
                long nowTdlt = mSystem.currentTimeMillis();
                if (nowTdlt - lastTdltUseMs >= TDLT_USE_COOLDOWN_MS)
                {
                    for (int i = 0; i < myChar.arrItemBag.Length; i++)
                    {
                        Item it = myChar.arrItemBag[i];
                        if (it != null && it.template != null && it.template.id == ID_ITEM_TDLT && it.quantity > 0)
                        {
                            Service.gI().useItem(0, 1, (sbyte)i, -1);
                            lastTdltUseMs = nowTdlt;
                            break;
                        }
                    }
                }
            }
            bool isTanSatTDLT = Pk9rPickMob.IsTanSat && isUseTDLT;
            if (Pk9rPickMob.IsAutoPickItems && !isTanSatTDLT)
            {
                if (TileMap.mapID == Char.myCharz().cgender + 21)
                {
                    if (GameScr.vItemMap != null && GameScr.vItemMap.size() > 0)
                    {
                        ItemMap firstItem = (ItemMap)GameScr.vItemMap.elementAt(0);
                        if (firstItem != null)
                            Service.gI().pickItem(firstItem.itemMapID);
                        return;
                    }
                }
                if (IsPickingItems)
                {
                    if (IndexItemPick < 0 || IndexItemPick >= ItemPicks.Count)
                    {
                        IsPickingItems = false;
                        return;
                    }
                    ItemMap itemMap = ItemPicks[IndexItemPick];
                    if (itemMap == null || itemMap.template == null)
                    {
                        IndexItemPick++;
                        return;
                    }
                    switch (GetTpyePickItem(itemMap))
                    {
                        case TypePickItem.PickItemTDLT:
                            myChar.cx = itemMap.xEnd;
                            myChar.cy = itemMap.yEnd;
                            Service.gI().charMove();
                            Service.gI().pickItem(itemMap.itemMapID);
                            itemMap.countAutoPick++;
                            IndexItemPick++;
                            Wait(TIME_REPICKITEM);
                            return;
                        case TypePickItem.PickItemTanSat:
                            if (Pk9rPickMob.IsTeleportToMob)
                            {
                                TeleportToPoint(itemMap.xEnd, itemMap.yEnd, true);
                                Service.gI().pickItem(itemMap.itemMapID);
                                itemMap.countAutoPick++;
                                IndexItemPick++;
                            }
                            else
                            {
                                Move(itemMap.xEnd, itemMap.yEnd);
                                myChar.mobFocus = null;
                            }
                            Wait(TIME_REPICKITEM);
                            return;
                        case TypePickItem.PickItemNormal:
                            Service.gI().charMove();
                            Service.gI().pickItem(itemMap.itemMapID);
                            itemMap.countAutoPick++;
                            IndexItemPick++;
                            Wait(Pk9rPickMob.IsTanSat ? TIME_REPICKITEM : TIME_REPICKITEM_STANDALONE);
                            return;
                        case TypePickItem.PickItemStandalone:
                            Service.gI().pickItem(itemMap.itemMapID);
                            itemMap.countAutoPick++;
                            IndexItemPick++;
                            Wait(TIME_REPICKITEM_STANDALONE);
                            return;
                        case TypePickItem.CanNotPickItem:
                            IndexItemPick++;
                            return;
                    }
                }
                ItemPicks.Clear();
                IndexItemPick = 0;
                if (GameScr.vItemMap != null && GameScr.vItemMap.size() > 0)
                {
                    for (int i = 0; i < GameScr.vItemMap.size(); i++)
                    {
                        ItemMap itemMap = GameScr.vItemMap.elementAt(i) as ItemMap;
                        if (itemMap != null && GetTpyePickItem(itemMap) != TypePickItem.CanNotPickItem)
                            ItemPicks.Add(itemMap);
                    }
                    if (ItemPicks.Count > 0)
                    {
                        IsPickingItems = true;
                        return;
                    }
                }
            }

            if (Pk9rPickMob.IsTanSat)
            {
                if (myChar.isCharge || myChar.isFlyAndCharge || myChar.isStandAndCharge
                    || myChar.isUseSkillAfterCharge || myChar.isLockMove || myChar.isWaitMonkey)
                {
                    Wait(TIME_DELAY_TANSAT);
                    return;
                }
                bool directTele = Pk9rPickMob.IsTeleportToMob || isUseTDLT;
                if (myChar.charFocus != null || myChar.npcFocus != null || myChar.itemFocus != null)
                    myChar.clearFocus(0);
                bool switchedDeadMob = false;
                if (myChar.mobFocus != null && !IsMobTanSat(myChar.mobFocus))
                {
                    myChar.mobFocus = null;
                    switchedDeadMob = true;
                }
                if (myChar.mobFocus == null)
                {
                    myChar.mobFocus = GetMobTanSat();
                }
                if (myChar.mobFocus != null)
                {
                    Mob mobFocus = myChar.mobFocus;
                    bool isFly = mobFocus.getTemplate() != null && mobFocus.getTemplate().type == MonsterType.Fly;
                    if (!isFly)
                    {
                        mobFocus.x = mobFocus.xFirst;
                        mobFocus.y = mobFocus.yFirst;
                    }

                    int tx, ty;
                    bool snapGround;
                    ComputeMobStandPoint(mobFocus, myChar, out tx, out ty, out snapGround);
                    if (directTele && (Math.Abs(myChar.cx - tx) > 36 || Math.Abs(myChar.cy - ty) > 20))
                    {
                        TeleportToPoint(tx, ty, snapGround);
                        myChar.cdir = (mobFocus.xFirst >= myChar.cx) ? 1 : -1;
                        stuckSinceMs = 0L;
                    }
                    else if (!directTele && Res.distance(myChar.cx, myChar.cy, tx, ty) > 56)
                    {
                        // H10 anti-stuck tracker for multi-tier maps (195/196/197)
                        long nowStuck = mSystem.currentTimeMillis();
                        if (stuckSinceMs == 0L || Res.distance(myChar.cx, myChar.cy, stuckX, stuckY) > 16)
                        {
                            stuckX = myChar.cx;
                            stuckY = myChar.cy;
                            stuckSinceMs = nowStuck;
                        }
                        else if (nowStuck - stuckSinceMs >= STUCK_TELE_MS)
                        {
                            TeleportToPoint(tx, ty, snapGround);
                            stuckSinceMs = 0L;
                        }
                    }
                    else
                    {
                        stuckSinceMs = 0L;
                    }

                    if (Pk9rPickMob.IsAttackMonsterBySendCommand || myChar.skillInfoPaint() == null)
                    {
                        Skill skill = GetSkillAttack();
                        if (skill != null && !skill.paintCanNotUseSkill)
                        {
                            if (Pk9rPickMob.IsAttackMonsterBySendCommand)
                            {
                                if (Char.myCharz().myskill != skill)
                                {
                                    Service.gI().selectSkill(skill.template.id);
                                    Char.myCharz().myskill = skill;
                                }
                                if (!directTele)
                                {
                                    if (isFly)
                                    {
                                        if (Math.Abs(Char.myCharz().cx - mobFocus.x) > 70)
                                            Move(mobFocus.x, Utils.GetYGroundNear(mobFocus.x, mobFocus.y));
                                        else
                                        {
                                            Char.myCharz().currentMovePoint = null;
                                            if (Res.distance(Char.myCharz().cx, Char.myCharz().cy, mobFocus.x, mobFocus.y) > 20)
                                            {
                                                Char.myCharz().cx = mobFocus.x + Res.random(-5, 5);
                                                Char.myCharz().cy = mobFocus.y + Res.random(-5, 5);
                                                Service.gI().charMove();
                                            }
                                        }
                                    }
                                    else
                                        Move(mobFocus.xFirst, mobFocus.yFirst);
                                }
                                bool inRange = directTele
                                    || Utils.Distance(Char.myCharz(), mobFocus) <= 56
                                    || (isFly && Math.Abs(Char.myCharz().cx - mobFocus.x) <= 70);
                                long nowAtk = mSystem.currentTimeMillis();
                                if (inRange && nowAtk - skill.lastTimeUseThisSkill > skill.coolDown + 15L)
                                {
                                    Char.myCharz().mobFocus = mobFocus;
                                    skill.lastTimeUseThisSkill = nowAtk;
                                    reusableMobVec.removeAllElements();
                                    reusableEmptyCharVec.removeAllElements();
                                    reusableMobVec.addElement(mobFocus);
                                    Service.gI().sendPlayerAttack(reusableMobVec, reusableEmptyCharVec, -1);
                                }
                            }
                            else
                            {
                                if (myChar.myskill != skill)
                                    GameScr.gI().doSelectSkill(skill, true);
                                if (directTele || Res.distance(mobFocus.xFirst, mobFocus.yFirst, myChar.cx, myChar.cy) <= 56)
                                {
                                    myChar.focusManualTo(mobFocus);
                                    Utils.DoDoubleClickToObj(mobFocus);
                                }
                                else
                                {
                                    Move(mobFocus.xFirst, mobFocus.yFirst);
                                }
                            }
                        }
                    }
                }
                else if (!isUseTDLT)
                {
                    Mob mob = GetMobNext();
                    if (mob != null)
                    {
                        if (directTele)
                        {
                            int nx, ny;
                            bool nSnap;
                            ComputeMobStandPoint(mob, myChar, out nx, out ny, out nSnap);
                            TeleportToPoint(nx, ny, nSnap);
                        }
                        else
                        {
                            Move(mob.xFirst - 24, mob.yFirst);
                        }
                    }
                }
                if (!switchedDeadMob || myChar.mobFocus == null)
                    Wait(TIME_DELAY_TANSAT);
            }
        }

        private static void ComputeMobStandPoint(Mob mob, Char myChar, out int tx, out int ty, out bool snapGround)
        {
            bool isFly = mob.getTemplate() != null && mob.getTemplate().type == MonsterType.Fly;
            if (isFly)
            {
                tx = mob.x;
                ty = mob.y;
                snapGround = false;
            }
            else
            {
                int offset = (myChar != null && myChar.cx <= mob.xFirst) ? -20 : 20;
                tx = mob.xFirst + offset;
                ty = mob.yFirst;
                snapGround = true;
            }
        }

        private static void TeleportToPoint(int targetX, int targetY, bool snapGround)
        {
            Char myChar = Char.myCharz();
            if (myChar == null)
                return;
            int minX = 24;
            int maxX = Math.Max(minX, TileMap.pxw - 24);
            int tx = Math.Max(minX, Math.Min(maxX, targetX));
            int ty = targetY;
            if (snapGround)
            {
                int gy = Utils.GetYGroundNear(tx, targetY);
                if (gy > 0 && gy < TileMap.pxh)
                    ty = gy;
            }
            int minY = 24;
            int maxY = Math.Max(minY, TileMap.pxh - 24);
            ty = Math.Max(minY, Math.Min(maxY, ty));

            if (Math.Abs(myChar.cx - tx) <= 24 && Math.Abs(myChar.cy - ty) <= 18)
                return;

            myChar.currentMovePoint = null;
            Utils.TeleportMyChar(tx, ty);
        }

        private static void Move(int x, int y)
        {
            Char myChar = Char.myCharz();
            // H10: If target is below a blocking bridge/ledge, walk to the nearest drop-off edge
            if (y > myChar.cy + 48 && TileMap.tileTypeAt(myChar.cx, myChar.cy + 12, 2))
            {
                int dropX = FindDropEdgeX(myChar.cx, myChar.cy + 24, x);
                if (dropX >= 0)
                {
                    if (myChar.currentMovePoint == null || myChar.currentMovePoint.xEnd != dropX || myChar.currentMovePoint.yEnd != myChar.cy)
                        myChar.currentMovePoint = new MovePoint(dropX, myChar.cy);
                    return;
                }
            }
            if (!Pk9rPickMob.IsVuotDiaHinh)
            {
                if (myChar.currentMovePoint == null || myChar.currentMovePoint.xEnd != x || myChar.currentMovePoint.yEnd != y)
                    myChar.currentMovePoint = new MovePoint(x, y);
                return;
            }
            GetPointYsdMax(myChar.cx, x, out int vx, out int vy);
            if (vx < 0 || vy < 0 || vy >= y || vy >= TileMap.pxh || (vy >= myChar.cy && (myChar.statusMe == 2 || myChar.statusMe == 1)))
            {
                vx = x;
                vy = y;
            }
            if (myChar.currentMovePoint == null || myChar.currentMovePoint.xEnd != vx || myChar.currentMovePoint.yEnd != vy)
                myChar.currentMovePoint = new MovePoint(vx, vy);
        }

        private static int FindDropEdgeX(int startX, int belowY, int targetX)
        {
            int maxDist = 384;
            for (int d = 24; d <= maxDist; d += 24)
            {
                int first = (targetX >= startX) ? startX + d : startX - d;
                int second = (targetX >= startX) ? startX - d : startX + d;
                if (first > 24 && first < TileMap.pxw - 24 && !TileMap.tileTypeAt(first, belowY, 2))
                    return first;
                if (second > 24 && second < TileMap.pxw - 24 && !TileMap.tileTypeAt(second, belowY, 2))
                    return second;
            }
            return -1;
        }

        #region Get data pick item
        private static TypePickItem GetTpyePickItem(ItemMap itemMap)
        {
            Char myChar = Char.myCharz();
            bool isMyItem = (itemMap.playerId == myChar.charID || itemMap.playerId == -1);
            if (Pk9rPickMob.IsItemMe && !isMyItem)
                return TypePickItem.CanNotPickItem;

            if (Pk9rPickMob.IsLimitTimesPickItem && itemMap.countAutoPick > Pk9rPickMob.TimesAutoPickItemMax)
                return TypePickItem.CanNotPickItem;

            if (!FilterItemPick(itemMap))
                return TypePickItem.CanNotPickItem;

            if (Res.abs(myChar.cx - itemMap.xEnd) < 60 && Res.abs(myChar.cy - itemMap.yEnd) < 60)
                return TypePickItem.PickItemNormal;

            if (ItemTime.isExistItem(ID_ICON_ITEM_TDLT))
                return TypePickItem.PickItemTDLT;

            if (Pk9rPickMob.IsTanSat)
                return TypePickItem.PickItemTanSat;

            return TypePickItem.PickItemStandalone;
        }

        private static bool FilterItemPick(ItemMap itemMap)
        {
            if (itemMap == null || itemMap.template == null)
                return false;
            if (itemMap.template.type == 22)
                return false;
            if (Pk9rPickMob.IdItemPicks.Count != 0 && !Pk9rPickMob.IdItemPicks.Contains(itemMap.template.id))
                return false;

            if (Pk9rPickMob.IdItemBlocks.Count != 0 && Pk9rPickMob.IdItemBlocks.Contains(itemMap.template.id))
                return false;

            if (Pk9rPickMob.TypeItemPicks.Count != 0 && !Pk9rPickMob.TypeItemPicks.Contains(itemMap.template.type))
                return false;

            if (Pk9rPickMob.TypeItemBlocks.Count != 0 && Pk9rPickMob.TypeItemBlocks.Contains(itemMap.template.type))
                return false;

            return true;
        }

        private enum TypePickItem
        {
            CanNotPickItem,
            PickItemNormal,
            PickItemTDLT,
            PickItemTanSat,
            PickItemStandalone
        }
        #endregion

        #region Get data tan sat
        private static Mob GetMobTanSat()
        {
            Mob mobDmin = null;
            int d;
            int dmin = int.MaxValue;
            Char myChar = Char.myCharz();
            if (myChar == null || GameScr.vMob == null)
                return null;
            for (int i = 0; i < GameScr.vMob.size(); i++)
            {
                Mob mob = (Mob)GameScr.vMob.elementAt(i);
                if (mob == null)
                    continue;
                d = (mob.xFirst - myChar.cx) * (mob.xFirst - myChar.cx) + (mob.yFirst - myChar.cy) * (mob.yFirst - myChar.cy);
                if (IsMobTanSat(mob) && d < dmin)
                {
                    mobDmin = mob;
                    dmin = d;
                }
            }
            return mobDmin;
        }

        private static Mob GetMobNext()
        {
            if (GameScr.vMob == null)
                return null;
            Mob mobTmin = null;
            long tmin = mSystem.currentTimeMillis();
            for (int i = 0; i < GameScr.vMob.size(); i++)
            {
                Mob mob = (Mob)GameScr.vMob.elementAt(i);
                if (mob == null)
                    continue;
                if (IsMobNext(mob) && mob.lastTimeDie < tmin)
                {
                    mobTmin = mob;
                    tmin = mob.lastTimeDie;
                }
            }
            return mobTmin;
        }

        private static bool IsMobTanSat(Mob mob)
        {
            if (mob == null || mob.status == 0 || mob.status == 1 || mob.hp <= 0 || mob.isMobMe)
                return false;

            bool checkNeSieuQuai = Pk9rPickMob.IsNeSieuQuai && !ItemTime.isExistItem(ID_ICON_ITEM_TDLT);
            if (mob.levelBoss != 0 && checkNeSieuQuai)
                return false;

            if (!FilterMobTanSat(mob))
                return false;

            return true;
        }

        private static bool IsMobNext(Mob mob)
        {
            if (mob.isMobMe)
                return false;

            if (!FilterMobTanSat(mob))
                return false;

            if (Pk9rPickMob.IsNeSieuQuai && !ItemTime.isExistItem(ID_ICON_ITEM_TDLT) && mob.getTemplate() != null && mob.getTemplate().hp >= 3000)
            {
                if (mob.levelBoss != 0)
                {
                    Mob mobNextSieuQuai = null;
                    bool isHaveMob = false;
                    for (int i = 0; i < GameScr.vMob.size(); i++)
                    {
                        mobNextSieuQuai = (Mob)GameScr.vMob.elementAt(i);
                        if (mobNextSieuQuai.countDie == 10 && (mobNextSieuQuai.status == 0 || mobNextSieuQuai.status == 1))
                        {
                            isHaveMob = true;
                            break;
                        }
                    }
                    if (!isHaveMob)
                    {
                        return false;
                    }
                    mob.lastTimeDie = mobNextSieuQuai.lastTimeDie;
                }
                else if (mob.countDie == 10 && (mob.status == 0 || mob.status == 1))
                {
                    return false;
                }
            }
            return true;
        }

        private static bool FilterMobTanSat(Mob mob)
        {
            if (Pk9rPickMob.IdMobsTanSat.Count != 0 && !Pk9rPickMob.IdMobsTanSat.Contains(mob.mobId))
                return false;

            if (Pk9rPickMob.TypeMobsTanSat.Count != 0 && (mob.getTemplate() == null || !Pk9rPickMob.TypeMobsTanSat.Contains(mob.getTemplate().mobTemplateId)))
                return false;

            return true;
        }

        private static Skill GetSkillAttack()
        {
            Char myChar = Char.myCharz();
            if (myChar == null || myChar.vSkillFight == null)
                return null;
            long now = mSystem.currentTimeMillis();
            Skill bestReady = null;
            Skill bestFallback = null;

            if (Pk9rPickMob.IdSkillsTanSat.Count == 0)
            {
                for (int j = 0; j < myChar.vSkillFight.size(); j++)
                {
                    Skill cand = myChar.vSkillFight.elementAt(j) as Skill;
                    if (cand == null || !CanUseSkill(cand, now))
                        continue;
                    bool ready = (now - cand.lastTimeUseThisSkill) >= cand.coolDown;
                    if (ready)
                    {
                        if (IsSkillBetter(cand, bestReady))
                            bestReady = cand;
                    }
                    else if (bestFallback == null || cand.coolDown < bestFallback.coolDown)
                    {
                        bestFallback = cand;
                    }
                }
                return bestReady ?? bestFallback;
            }

            for (int i = 0; i < Pk9rPickMob.IdSkillsTanSat.Count; i++)
            {
                sbyte wantId = Pk9rPickMob.IdSkillsTanSat[i];
                Skill nextSkill = null;
                for (int j = 0; j < myChar.vSkillFight.size(); j++)
                {
                    Skill cand = myChar.vSkillFight.elementAt(j) as Skill;
                    if (cand != null && cand.template != null && cand.template.id == wantId)
                    {
                        nextSkill = cand;
                        break;
                    }
                }
                if (nextSkill == null || !CanUseSkill(nextSkill, now))
                    continue;
                bool ready = (now - nextSkill.lastTimeUseThisSkill) >= nextSkill.coolDown;
                if (ready)
                {
                    if (IsSkillBetter(nextSkill, bestReady))
                        bestReady = nextSkill;
                }
                else if (bestFallback == null || nextSkill.coolDown < bestFallback.coolDown)
                {
                    bestFallback = nextSkill;
                }
            }
            return bestReady ?? bestFallback;
        }

        private static bool IsSkillBetter(Skill candidate, Skill current)
        {
            if (candidate == null || candidate.template == null)
                return false;
            if (current == null || current.template == null)
                return true;

            bool candHigh = IsHighDpsSkillId(candidate.template.id);
            bool curHigh = IsHighDpsSkillId(current.template.id);
            if (candHigh != curHigh)
                return candHigh;

            return candidate.coolDown < current.coolDown;
        }

        private static bool CanUseSkill(Skill skill, long now)
        {
            if (skill == null || skill.template == null)
                return false;
            if (skill.template.maxPoint > 0 && skill.point <= 0)
                return false;
            if (now - skill.lastTimeUseThisSkill > skill.coolDown)
                skill.paintCanNotUseSkill = false;

            if (skill.paintCanNotUseSkill && !IsMeleeSkillId(skill.template.id))
                return false;

            if (IsBlockedSkillId(skill.template.id))
                return false;

            if (skill.template.id == 9 && Char.myCharz().cHP <= Char.myCharz().cHPFull / 10)
                return false;

            if (Char.myCharz().cMP < GetManaUseSkill(skill))
                return false;

            return true;
        }

        private static int GetManaUseSkill(Skill skill)
        {
            if (skill == null || skill.template == null)
                return int.MaxValue;
            if (skill.template.manaUseType == 2)
                return 1;
            else if (skill.template.manaUseType == 1)
                return (int)((long)skill.manaUse * Char.myCharz().cMPFull / 100L);
            else
                return skill.manaUse;
        }

        private static int GetYsd(int xsd)
        {
            Char myChar = Char.myCharz();
            int dmin = TileMap.pxh;
            int d;
            int ysdBest = -1;
            for (int i = 24; i < TileMap.pxh; i += 24)
            {
                if (TileMap.tileTypeAt(xsd, i, 2))
                {
                    d = Res.abs(i - myChar.cy);
                    if (d < dmin)
                    {
                        dmin = d;
                        ysdBest = i;
                    }    
                }    
            }
            return ysdBest;
        }

        private static void GetPointYsdMax(int xStart, int xEnd, out int outX, out int outY)
        {
            int ysdMin = TileMap.pxh;
            int x = -1;

            if (xStart > xEnd)
            {
                for (int i = xEnd; i < xStart; i += 24)
                {
                    int ysd = GetYsd(i);
                    if (ysd >= 0 && ysd < ysdMin)
                    {
                        ysdMin = ysd;
                        x = i;
                    }
                }
            }
            else
            {
                for (int i = xEnd; i > xStart; i -= 24)
                {
                    int ysd = GetYsd(i);
                    if (ysd >= 0 && ysd < ysdMin)
                    {
                        ysdMin = ysd;
                        x = i;
                    }
                }
            }
            outX = x;
            outY = ysdMin;
        }
        #endregion

        #region Control update
        private static void Wait(int time)
        {
            IsWait = true;
            TimeStartWait = mSystem.currentTimeMillis();
            TimeWait = time;
        }

        private static bool IsWaiting()
        {
            if (IsWait && (mSystem.currentTimeMillis() - TimeStartWait >= TimeWait))
                IsWait = false;
            return IsWait;
        }
        #endregion
    }
}
