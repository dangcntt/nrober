using Mod.Constants;
using Mod.Xmap;
using System.Collections.Generic;
using UnityEngine;

namespace Mod.Auto
{
    internal enum AutoTrainPetMode
    {
        Disabled,
        Normal,
        AvoidSuperMob,
        Kaioken
    }

    internal enum AutoTrainPetAttackMode
    {
        AttackClosestMob,
        AttackMyPet,
        AttackMyself
    }

    internal class AutoTrainPet
    {
        internal static List<int> mobTemplateIdList = new List<int>();

        internal static List<int> mobIdList = new List<int>();
        static long lastTimePick;
        static int lastX;
        static bool isAssignedLastX;
        static int lastXPet;
        static bool isAssignedLastXPet;
        static bool isMyPetDied;

        internal static bool isPicking;
        static long lastTimePetFollow = mSystem.currentTimeMillis();
        static bool isGoHomeGetMorePean;
        static bool isMagicTreeUpgrading;
        static bool isMagicTreeOutOfPean;
        static long lastTimeCheckMagicTree;
        static KeyValuePair<int, int> mapZoneGoBack = new KeyValuePair<int, int>();
        static long delayCheckPet;
        static int lastMapId = int.MinValue;
        private static readonly MyVector reusableMobVec = new MyVector();
        private static readonly MyVector reusableCharVec = new MyVector();
        private static readonly MyVector reusableEmptyMobVec = new MyVector();
        private static readonly MyVector reusableEmptyCharVec = new MyVector();

        internal static bool isFirstTimeCheckPet = true;
        static bool isTTNL;

        internal static bool saoMayLuoiThe;
        internal static AutoTrainPetMode Mode { get; set; }
        internal static AutoTrainPetAttackMode ModeAttackWhenNeeded { get; set; }

        internal static void SetState(int value) => Mode = (AutoTrainPetMode)value;

        internal static void SetAttackState(int value) => ModeAttackWhenNeeded = (AutoTrainPetAttackMode)value;

        static bool IsTick(int baseTicks)
        {
            int interval = System.Math.Max(1, Mathf.RoundToInt(baseTicks * Time.timeScale));
            return GameCanvas.gameTick % interval == 0;
        }

        internal static void Update()
        {
            bool connected = Session_ME.gI() != null && Session_ME.gI().isConnected();
            if (!connected)
            {
                isPicking = false;
                isAssignedLastX = false;
                isAssignedLastXPet = false;
                isMyPetDied = false;
                isFirstTimeCheckPet = true;
                isTTNL = false;
                saoMayLuoiThe = false;
                lastMapId = int.MinValue;
                return;
            }
            if (lastMapId != int.MinValue && TileMap.mapID != lastMapId)
            {
                isPicking = false;
                isAssignedLastX = false;
                isAssignedLastXPet = false;
                isMyPetDied = false;
                isTTNL = false;
            }
            lastMapId = TileMap.mapID;
            if (Mode == AutoTrainPetMode.Disabled || Char.myCharz() == null || Char.myPetz() == null || Char.isLoadingMap || Time.timeScale <= 0f)
                return;
            if (isFirstTimeCheckPet)
            {
                delayCheckPet = mSystem.currentTimeMillis();
                isFirstTimeCheckPet = false;
            }
            if (mSystem.currentTimeMillis() - delayCheckPet < 3000)
                return;
            if (!IsTick(30) || XmapController.gI.IsActing)
                return;
            AutoPick();
            if (Char.myPetz().cStamina < 5 && GameScr.hpPotion > 0 && !(Char.myPetz().cHP <= 0 || Char.myPetz().isDie)) GameScr.gI().doUseHP();
            if (isMagicTreeOutOfPean && mSystem.currentTimeMillis() - lastTimeCheckMagicTree >= 600000)
            {
                isMagicTreeOutOfPean = false;
                lastTimeCheckMagicTree = mSystem.currentTimeMillis();
            }
            if (!isMagicTreeUpgrading)
            {
                if (GameScr.hpPotion == 0 && !isGoHomeGetMorePean && !isMagicTreeOutOfPean)
                {
                    isGoHomeGetMorePean = true;
                    mapZoneGoBack = new KeyValuePair<int, int>(TileMap.mapID, TileMap.zoneID);
                }
            }
            if (isGoHomeGetMorePean && !isMagicTreeOutOfPean && IsTick(60))
            {
                if (TileMap.mapID != Char.myCharz().cgender + 21)
                {
                    if (!XmapController.gI.IsActing && GameScr.hpPotion == 0)
                        XmapController.start(Char.myCharz().cgender + 21);
                }
                else
                {
                    if (GameCanvas.menu.showMenu)
                        GameCanvas.menu.doCloseMenu();
                    MagicTree tree = GameScr.gI() != null ? GameScr.gI().magicTree : null;
                    if (tree == null)
                        return;
                    if (tree.currPeas > 0)
                    {
                        Service.gI().openMenu(4);
                        Service.gI().confirmMenu(4, 0);
                        return;
                    }
                    else
                        isMagicTreeOutOfPean = true;
                    if (tree.isUpdateTree)
                    {
                        lastTimeCheckMagicTree = mSystem.currentTimeMillis();
                        isMagicTreeUpgrading = true;
                    }
                    if ((tree.isPeasEffect || tree.isUpdateTree || tree.currPeas == 0) && !XmapController.gI.IsActing)
                        XmapController.start(mapZoneGoBack.Key);
                }
                if (TileMap.mapID == mapZoneGoBack.Key && !XmapController.gI.IsActing)
                {
                    if (TileMap.zoneID == mapZoneGoBack.Value)
                    {
                        if (Char.myCharz().cx == lastX)
                            isGoHomeGetMorePean = false;
                    }
                    else if (IsTick(120))
                        Service.gI().requestChangeZone(mapZoneGoBack.Value, 0);
                }
            }
            TeleToSafePos();
            AutoSkill();
            if (isMyPetDied)
                return;
            else if (isAssignedLastXPet)
            {
                isAssignedLastXPet = false;
                Utils.TeleportMyChar(lastXPet);
            }
            Char petInMap = GameScr.findCharInMap(-Char.myCharz().charID);
            if (mSystem.currentTimeMillis() - lastTimePetFollow > 600000 || (petInMap != null && Utils.Distance(Char.myCharz(), petInMap) > 400))
            {
                lastTimePetFollow = mSystem.currentTimeMillis();
                Service.gI().petStatus(0);
                Utils.TeleportMyChar(Char.myCharz().cx);
                return;
            }
            if (Mode == AutoTrainPetMode.Normal)
            {
                //up đệ thường
                if (Char.myPetz().petStatus != 2)
                    Service.gI().petStatus(2);    //tấn công
            }
            else
            {
                if (isTTNL)
                    return;
                if (Mode == AutoTrainPetMode.AvoidSuperMob)
                {
                    //up đệ né siêu quái
                    if (Char.myPetz().petStatus != 1)
                        Service.gI().petStatus(1);    //bảo vệ
                    Mob closestMob = ClosestMob();
                    if (closestMob != null && closestMob.x > 50 && closestMob.y > 50)
                        Char.myCharz().currentMovePoint = new MovePoint(closestMob.x + Res.random(-5, 5), closestMob.y);
                }
                else if (Mode == AutoTrainPetMode.Kaioken)
                {
                    //up đệ kaioken
                    if (Char.myPetz().petStatus != 2)
                        Service.gI().petStatus(2);    //tấn công
                    int halfInterval = System.Math.Max(1, Mathf.RoundToInt(30f * Time.timeScale));
                    int fullInterval = System.Math.Max(2, halfInterval * 2);
                    if (GameCanvas.gameTick % fullInterval == 0)
                    {
                        Char.myCharz().cy--;
                        Service.gI().charMove();
                    }
                    else if (GameCanvas.gameTick % fullInterval == halfInterval)
                    {
                        Char.myCharz().cy++;
                        Service.gI().charMove();
                    }
                }
            }
        }

        static void TeleToSafePos()
        {
            if (!isPicking && (Char.myCharz().arrItemBody == null || Char.myCharz().arrItemBody.Length <= 5 || Char.myCharz().arrItemBody[5] == null || Char.myCharz().arrItemBody[5].template == null || Char.myCharz().arrItemBody[5].template.id != 449))
            {
                Char myPet = GameScr.findCharInMap(-Char.myCharz().charID);
                if (myPet == null)
                    myPet = Char.myPetz();
                if (myPet != null)
                {
                    if (myPet.cHP <= 0 || myPet.isDie)
                    {
                        if (!isMyPetDied)
                        {
                            isMyPetDied = true;
                            if (!isAssignedLastXPet)
                            {
                                isAssignedLastXPet = true;
                                lastXPet = Char.myCharz().cx;
                            }
                            Utils.TeleportMyChar(50);
                        }
                    }
                    else if (isMyPetDied)
                        isMyPetDied = false;
                }
                else if (isMyPetDied)
                    isMyPetDied = false;
            }
        }

        static void AutoSkill()
        {
            Char me = Char.myCharz();
            Char pet = Char.myPetz();
            if (me == null || pet == null || me.nClass == null || me.nClass.skillTemplates == null || me.nClass.skillTemplates.Length <= 2)
                return;
            //auto skill 3
            Skill skill3 = me.getSkill(me.nClass.skillTemplates[2]);
            Skill skill1 = me.getSkill(me.nClass.skillTemplates[0]);
            if (skill3 != null && skill3.template != null)
            {
                if (skill3.point > 0 && mSystem.currentTimeMillis() - skill3.lastTimeUseThisSkill > skill3.coolDown)
                {
                    bool petLowHp = pet.cHPFull > 0 && pet.cHP * 100 / pet.cHPFull < 10;
                    bool petLowMp = pet.cMPFull > 0 && pet.cMP * 100 / pet.cMPFull < 10;
                    bool meLowHp = me.cHPFull > 0 && me.cHP * 100 / me.cHPFull < 10;
                    bool meLowMp = me.cMPFull > 0 && me.cMP * 100 / me.cMPFull < 10;
                    if ((petLowHp || petLowMp || meLowHp || meLowMp) && me.cgender == 1 && skill3.manaUse < me.cMP)
                    {
                        if (skill3.point > 1)
                            Utils.buffMe();
                        else
                        {
                            Char petInMap = GameScr.findCharInMap(-me.charID);
                            if (petInMap != null && skill1 != null && skill1.template != null)
                            {
                                reusableCharVec.removeAllElements();
                                reusableEmptyMobVec.removeAllElements();
                                reusableCharVec.addElement(petInMap);
                                Service.gI().selectSkill(skill3.template.id);
                                Service.gI().sendPlayerAttack(reusableEmptyMobVec, reusableCharVec, 2);
                                Service.gI().selectSkill(skill1.template.id);
                            }
                        }
                        skill3.lastTimeUseThisSkill = mSystem.currentTimeMillis();
                        return;
                    }
                    if ((meLowHp || meLowMp) && me.cgender == 2)
                    {
                        GameScr.gI().doUseSkillNotFocus(skill3);
                        isTTNL = true;
                        skill3.lastTimeUseThisSkill = mSystem.currentTimeMillis();
                        return;
                    }
                }
                if (me.cgender == 2 && isTTNL && mSystem.currentTimeMillis() - skill3.lastTimeUseThisSkill > 10000)
                {
                    me.myskill = skill1;
                    isTTNL = false;
                }
            }
            //auto khống chế siêu quái
            Skill controlSkill = null;
            if (Char.myCharz().cgender == 0)
                controlSkill = Char.myCharz().getSkill(Char.myCharz().nClass.skillTemplates[2]);
            else if (Char.myCharz().cgender == 1)
                controlSkill = Char.myCharz().getSkill(Char.myCharz().nClass.skillTemplates[6]);
            else if (Char.myCharz().cgender == 2)
                controlSkill = Char.myCharz().getSkill(Char.myCharz().nClass.skillTemplates[6]);
            if (controlSkill != null && controlSkill.template != null && GameScr.vMob != null)
            {
                for (int i = 0; i < GameScr.vMob.size(); i++)
                {
                    Mob superMob = (Mob)GameScr.vMob.elementAt(i);
                    if (superMob != null && superMob.levelBoss != 0 && !superMob.isMobMe && superMob.hp > 0)
                    {
                        Char.myCharz().mobFocus = superMob;
                        if (controlSkill.point > 0 && controlSkill.manaUse < Char.myCharz().cMP && mSystem.currentTimeMillis() - controlSkill.lastTimeUseThisSkill > controlSkill.coolDown)
                        {
                            reusableMobVec.removeAllElements();
                            reusableEmptyCharVec.removeAllElements();
                            reusableMobVec.addElement(superMob);
                            Service.gI().selectSkill(controlSkill.template.id);
                            Service.gI().sendPlayerAttack(reusableMobVec, reusableEmptyCharVec, 1);
                            if (skill1 != null && skill1.template != null)
                                Service.gI().selectSkill(skill1.template.id);
                            controlSkill.lastTimeUseThisSkill = mSystem.currentTimeMillis();
                        }
                        return;
                    }
                }
            }
            //đánh khi đệ cần
            if (saoMayLuoiThe && skill1 != null && skill1.template != null)
            {
                saoMayLuoiThe = false;
                Service.gI().selectSkill(skill1.template.id);
                switch (ModeAttackWhenNeeded)
                {
                    case AutoTrainPetAttackMode.AttackClosestMob:
                        Mob targetMob = ClosestMob();
                        if (targetMob != null)
                        {
                            reusableMobVec.removeAllElements();
                            reusableEmptyCharVec.removeAllElements();
                            reusableMobVec.addElement(targetMob);
                            Service.gI().sendPlayerAttack(reusableMobVec, reusableEmptyCharVec, 1);
                        }
                        break;
                    case AutoTrainPetAttackMode.AttackMyPet:
                        Char myPetInMap = GameScr.findCharInMap(-Char.myCharz().charID);
                        if (myPetInMap != null)
                        {
                            if (Char.myCharz().cFlag != 8)
                                Service.gI().getFlag(1, 8);
                            reusableCharVec.removeAllElements();
                            reusableEmptyMobVec.removeAllElements();
                            reusableCharVec.addElement(myPetInMap);
                            Service.gI().sendPlayerAttack(reusableEmptyMobVec, reusableCharVec, 2);
                        }
                        break;
                    case AutoTrainPetAttackMode.AttackMyself:
                        if (Char.myCharz().cFlag != 8)
                            Service.gI().getFlag(1, 8);
                        reusableEmptyMobVec.removeAllElements();
                        Service.gI().sendPlayerAttack(reusableEmptyMobVec, Utils.getMyVectorMe(), 2);
                        break;
                }
            }
        }

        static Mob ClosestMob()
        {
            if (GameScr.vMob == null || Char.myCharz() == null)
                return null;
            Mob result = null;
            int minDistance = int.MaxValue;
            bool hasFilter = mobTemplateIdList.Count > 0 || mobIdList.Count > 0;
            for (int i = 0; i < GameScr.vMob.size(); i++)
            {
                Mob mob = (Mob)GameScr.vMob.elementAt(i);
                if (mob == null || mob.getTemplate() == null)
                    continue;
                bool matchFilter = !hasFilter
                    || (mobTemplateIdList.Count > 0 && mobTemplateIdList.Contains(mob.templateId))
                    || (mobIdList.Count > 0 && mobIdList.Contains(mob.mobId));
                if (mob.status != 0 && mob.status != 1 && mob.hp > 0 && !mob.isMobMe && mob.levelBoss == 0 && mob.getTemplate().type != MonsterType.Fly && matchFilter)
                {
                    int distance = Res.distance(mob.x, mob.y, Char.myCharz().cx, Char.myCharz().cy);
                    if (minDistance > distance)
                    {
                        minDistance = distance;
                        result = mob;
                    }
                }
            }
            return result;
        }

        static void AutoPick()
        {
            if (GameScr.vItemMap == null || Char.myCharz() == null)
                return;
            if (mSystem.currentTimeMillis() - lastTimePick > 550)
            {
                bool hasPickableItem = false;
                if (GameScr.vItemMap.size() == 0)
                    isPicking = false;
                for (int i = GameScr.vItemMap.size() - 1; i >= 0; i--)
                {
                    ItemMap itemMap = (ItemMap)GameScr.vItemMap.elementAt(i);
                    if (itemMap == null || itemMap.template == null)
                        continue;
                    if (itemMap.template.id >= 828 && itemMap.template.id <= 842 || itemMap.template.id == 859 || itemMap.template.id == 362 || itemMap.template.id >= 353 && itemMap.template.id <= 360)
                    {
                        GameScr.vItemMap.removeElementAt(i);
                        continue;
                    }
                    if (itemMap.template.id == 74)
                    {
                        Service.gI().pickItem(itemMap.itemMapID);
                        lastTimePick = mSystem.currentTimeMillis();
                        return;
                    }
                    int distance = Utils.Distance(itemMap, Char.myCharz());
                    if (itemMap.playerId == Char.myCharz().charID || itemMap.playerId == -1)
                    {
                        hasPickableItem = true;
                        if (!isAssignedLastX)
                        {
                            isAssignedLastX = true;
                            lastX = Char.myCharz().cx;
                        }
                        if (distance > 60)
                            Utils.TeleportMyChar(itemMap.x);
                        else
                            Char.myCharz().currentMovePoint = new MovePoint(itemMap.x, itemMap.y);
                        Service.gI().pickItem(itemMap.itemMapID);
                        isPicking = true;
                        lastTimePick = mSystem.currentTimeMillis();
                        break;
                    }
                }
                if (isAssignedLastX && !hasPickableItem)
                {
                    if (lastX <= 50 && lastXPet > 50)
                        lastX = lastXPet;
                    isPicking = false;
                    int backY = Utils.GetYGroundNear(lastX, Char.myCharz().cy);
                    if (Res.distance(Char.myCharz().cx, Char.myCharz().cy, lastX, backY) > 60)
                        Utils.TeleportMyChar(lastX, backY);
                    else
                        Char.myCharz().currentMovePoint = new MovePoint(lastX, backY);
                    isAssignedLastX = false;
                }
            }

        }
    }
}
