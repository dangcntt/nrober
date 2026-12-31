using System;
using System.Collections.Generic;
using System.Linq;
using UnityEngine;

namespace Mod.CharEffect
{
    internal class CharEffectMain
    {
        internal static bool isEnabled;

        internal static List<Char> storedChars = new List<Char>();

        internal static bool isNRDAdded, isTieAdded, isTDHSAdded, isMobMeAdded, isMonkeyAdded;

        static short NRSDImageId;

        static readonly int PADDING = 5;

        static Image[] charEffectImages;

        static readonly Image[] effImgBuf = new Image[16];
        static readonly string[] effStrBuf = new string[16];

        internal static void Init()
        {
            charEffectImages = new Image[]
            {
                GameCanvas.loadImage("/CharEffect/nrd1"),
                GameCanvas.loadImage("/CharEffect/nrd2"),
                GameCanvas.loadImage("/CharEffect/nrd3"),
                GameCanvas.loadImage("/CharEffect/nrd4"),
                GameCanvas.loadImage("/CharEffect/nrd5"),
                GameCanvas.loadImage("/CharEffect/nrd6"),
                GameCanvas.loadImage("/CharEffect/nrd7"),
                GameCanvas.loadImage("/CharEffect/shield"),
                GameCanvas.loadImage("/CharEffect/monkey"),
                GameCanvas.loadImage("/CharEffect/whistle"),
                GameCanvas.loadImage("/CharEffect/mobme"),
                GameCanvas.loadImage("/CharEffect/hypnotize"),
                GameCanvas.loadImage("/CharEffect/teleport"),
                GameCanvas.loadImage("/CharEffect/blind"),
                GameCanvas.loadImage("/CharEffect/tie"),
                GameCanvas.loadImage("/CharEffect/stone"),
                GameCanvas.loadImage("/CharEffect/choco"),
                GameCanvas.loadImage("/CharEffect/selfexplode"),
                GameCanvas.loadImage("/CharEffect/nrnm"),
                GameCanvas.loadImage("/CharEffect/qckk"),
            };
        }

        internal static void updateMe()
        {
            CharEffectTime meEffTime = Char.myCharz().charEffectTime;
            if (meEffTime.hasMobMe)
            {
                if (!isMobMeAdded)
                {
                    isMobMeAdded = true;
                    if (Utils.isMeWearingPikkoroDaimaoSet())
                        Char.vItemTime.addElement(new ItemTime(722, true));
                    else
                        Char.vItemTime.addElement(new ItemTime(722, Char.myCharz().GetTimeMobMe()));
                }
            }
            else if (isMobMeAdded)
            {
                isMobMeAdded = false;
                if (Utils.isMeWearingPikkoroDaimaoSet())
                    removeElement(new ItemTime(722, true));
                else
                    removeElement(new ItemTime(722, 0));
            }
            if (meEffTime.isTied)
            {
                if (!isTieAdded)
                {
                    isTieAdded = true;
                    Char.vItemTime.addElement(new ItemTime(3779, 35, true));
                }
            }
            else if (isTieAdded)
            {
                isTieAdded = false;
                removeElement(new ItemTime(3779, 0, true));
            }
            if (meEffTime.isTDHS)
            {
                if (!isTDHSAdded)
                {
                    isTDHSAdded = true;
                    Char.vItemTime.addElement(new ItemTime(717, Char.myCharz().freezSeconds));
                }
            }
            else if (isTDHSAdded)
            {
                isTDHSAdded = false;
                removeElement(new ItemTime(717, 0));
            }
            if (meEffTime.hasMonkey)
            {
                if (!isMonkeyAdded)
                {
                    isMonkeyAdded = true;
                    if (Utils.isMeWearingCadicSet())
                        Char.vItemTime.addElement(new ItemTime(718, Char.myCharz().GetTimeMonkey() * 5));
                    else
                        Char.vItemTime.addElement(new ItemTime(718, Char.myCharz().GetTimeMonkey()));
                }
            }
            else if (isMonkeyAdded)
            {
                isMonkeyAdded = false;
                removeElement(new ItemTime(718, 0));
            }
            if (meEffTime.hasBlackStarDragonBall)
            {
                if (!isNRDAdded)
                {
                    isNRDAdded = true;
                    NRSDImageId = Utils.getNRSDId();
                    Char.vItemTime.addElement(new ItemTime(NRSDImageId, 300));
                }
            }
            else if (isNRDAdded)
            {
                isNRDAdded = false;
                removeElement(new ItemTime(NRSDImageId, 0));
            }

        }

        internal static void removeElement(ItemTime item)
        {
            for (int i = 0; i < Char.vItemTime.size(); i++)
            {
                ItemTime itemTime = Char.vItemTime.elementAt(i) as ItemTime;
                if (itemTime.idIcon == item.idIcon && itemTime.isEquivalence == item.isEquivalence && itemTime.isInfinity == item.isInfinity)
                {
                    Char.vItemTime.removeElementAt(i);
                    return;
                }
            }
        }

        internal static void Update()
        {
            updateMe();
            for (int i = storedChars.Count - 1; i >= 0; i--)
            {
                Char c = storedChars.ElementAt(i);
                Char ch = GameScr.findCharInMap(c.charID);
                if (!c.charEffectTime.HasAnyEffect())
                    storedChars.RemoveAt(i);
                else if (ch == null)
                    c.charEffectTime.Update();
                else
                {
                    GameScr.findCharInMap(c.charID).charEffectTime = c.charEffectTime;
                    storedChars[i] = ch;
                }
            }
        }

        internal static bool isContains(int charId)
        {
            foreach (Char c in storedChars)
                if (c.charID == charId)
                    return true;
            return false;
        }

        internal static void Paint(mGraphics g)
        {
            if (!isEnabled)
                return;
            Char focus = Char.myCharz().charFocus;
            if (focus == null)
                return;
            string str = $"{focus.cName} - {Utils.FormatWithSIPrefix(focus.cHP)}/{Utils.FormatWithSIPrefix(focus.cHPFull)}";
            if (focus.charID > 0)
                str += $" [{focus.charID}]";
            g.setColor(new Color(0f, 0f, 0f, 0.4f));
            g.fillRect(GameCanvas.w / 2 - mFont.tahoma_7b_red.getWidth(str) / 2 - 5, 50 + 1, mFont.tahoma_7b_red.getWidth(str) + 8, 10);
            mFont.tahoma_7b_red.drawString(g, str, GameCanvas.w / 2, 50, mFont.CENTER);
            if (focus.charEffectTime != null && focus.charEffectTime.HasAnyEffect() && charEffectImages != null && charEffectImages.Length >= 20)
            {
                int effCount = 0;
                int nrdIdx = TileMap.mapID - 85;
                if (focus.charEffectTime.hasBlackStarDragonBall && nrdIdx >= 0 && nrdIdx < 7 && charEffectImages[nrdIdx] != null)
                {
                    effImgBuf[effCount] = charEffectImages[nrdIdx];
                    effStrBuf[effCount] = focus.charEffectTime.timeHoldingBlackStarDragonBall + "s";
                    effCount++;
                }
                if (focus.charEffectTime.hasShield && charEffectImages[7] != null)
                {
                    effImgBuf[effCount] = charEffectImages[7];
                    effStrBuf[effCount] = "~" + focus.charEffectTime.timeShield + "s";
                    effCount++;
                }
                if (focus.charEffectTime.hasMonkey && charEffectImages[8] != null)
                {
                    effImgBuf[effCount] = charEffectImages[8];
                    effStrBuf[effCount] = focus.charEffectTime.timeMonkey + "s";
                    effCount++;
                }
                if (focus.charEffectTime.hasHuytSao && charEffectImages[9] != null)
                {
                    effImgBuf[effCount] = charEffectImages[9];
                    effStrBuf[effCount] = focus.charEffectTime.timeHuytSao + "s";
                    effCount++;
                }
                if (focus.charEffectTime.hasMobMe && charEffectImages[10] != null)
                {
                    effImgBuf[effCount] = charEffectImages[10];
                    effStrBuf[effCount] = focus.charEffectTime.timeMobMe + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isHypnotized && charEffectImages[11] != null)
                {
                    effImgBuf[effCount] = charEffectImages[11];
                    effStrBuf[effCount] = focus.charEffectTime.isHypnotizedByMe ? "" : "~" + focus.charEffectTime.timeHypnotized + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isTeleported && charEffectImages[12] != null)
                {
                    effImgBuf[effCount] = charEffectImages[12];
                    effStrBuf[effCount] = focus.charEffectTime.timeTeleported + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isTDHS && charEffectImages[13] != null)
                {
                    effImgBuf[effCount] = charEffectImages[13];
                    effStrBuf[effCount] = focus.charEffectTime.timeTDHS + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isTied && charEffectImages[14] != null)
                {
                    effImgBuf[effCount] = charEffectImages[14];
                    effStrBuf[effCount] = focus.charEffectTime.isTiedByMe ? "" : "~" + focus.charEffectTime.timeTied + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isStone && charEffectImages[15] != null)
                {
                    effImgBuf[effCount] = charEffectImages[15];
                    effStrBuf[effCount] = focus.charEffectTime.timeStone + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isChocolate && charEffectImages[16] != null)
                {
                    effImgBuf[effCount] = charEffectImages[16];
                    effStrBuf[effCount] = focus.charEffectTime.timeChocolate + "s";
                    effCount++;
                }
                if (focus.charEffectTime.isSelfExplode && charEffectImages[17] != null)
                {
                    effImgBuf[effCount] = charEffectImages[17];
                    effStrBuf[effCount] = focus.charEffectTime.timeSelfExplode + "s";
                    effCount++;
                }
                if (focus.charEffectTime.hasNamekianDragonBall && charEffectImages[18] != null)
                {
                    effImgBuf[effCount] = charEffectImages[18];
                    effStrBuf[effCount] = "???";
                    effCount++;
                }
                if (focus.charEffectTime.isQCKK && charEffectImages[19] != null)
                {
                    effImgBuf[effCount] = charEffectImages[19];
                    effStrBuf[effCount] = focus.charEffectTime.timeQCKK + "s";
                    effCount++;
                }
                if (effCount > 0)
                {
                    int iconW = (charEffectImages[0] != null) ? (charEffectImages[0].w / Math.Max(1, mGraphics.zoomLevel)) : 20;
                    if (iconW <= 0) iconW = 20;
                    int totalWidth = iconW * effCount + PADDING * (effCount - 1);
                    int xStart = GameCanvas.w / 2 - totalWidth / 2;
                    g.fillRect(xStart - 3, 64 - 3, totalWidth + 6, 20 + mFont.tahoma_7b_white.getHeight() + 6);
                    for (int i = 0; i < effCount; i++)
                    {
                        g.drawImage(effImgBuf[i], xStart, 64);
                        mFont.tahoma_7_white.drawString(g, effStrBuf[i], xStart + 10, 64 + mFont.tahoma_7b_white.getHeight() + 10, mFont.CENTER, mFont.tahoma_7b_dark);
                        effImgBuf[i] = null;
                        effStrBuf[i] = null;
                        xStart += 20 + PADDING;
                    }
                }
            }
        }

        internal static void AddEffectCreatedByMe(Skill skill)
        {
            if (Char.myCharz().charFocus != null)
            {
                if (skill.template.id == 22)
                    Char.myCharz().charFocus.charEffectTime.isHypnotizedByMe = true;
                if (skill.template.id == 23)
                    Char.myCharz().charFocus.charEffectTime.isTiedByMe = true;
            }
            if (skill.template.id == 6 && mSystem.currentTimeMillis() - skill.lastTimeUseThisSkill > skill.coolDown)
                Char.vItemTime.addElement(new ItemTime(717, Char.myCharz().GetTimeBlind() - 1));
        }

        internal static void setState(bool value) => isEnabled = value;

        internal static void OnMapChanged()
        {
            storedChars.Clear();
        }

        internal static void Reset()
        {
            storedChars.Clear();
            isNRDAdded = false;
            isTieAdded = false;
            isTDHSAdded = false;
            isMobMeAdded = false;
            isMonkeyAdded = false;
            NRSDImageId = 0;
        }

        internal static void UpdateChar(Char ch)
        {
            if (ch.charEffectTime.HasAnyEffect() && !isContains(ch.charID))
                storedChars.Add(ch);
            ch.charEffectTime.Update();
            if (ch.head == 412 && ch.body == 413 && ch.leg == 414)
            {
                if (!ch.charEffectTime.isChocolate)
                {
                    ch.charEffectTime.isChocolate = true;
                    ch.charEffectTime.lastTimeChocolated = mSystem.currentTimeMillis();
                    ch.charEffectTime.timeChocolate = ch.GetTimeChocolate() + 1;
                }
            }
            else
            {
                ch.charEffectTime.isChocolate = false;
                ch.charEffectTime.timeChocolate = 0;
            }
            if (ch.bag >= 0 && ClanImage.idImages.containsKey(ch.bag.ToString()))
            {
                ClanImage clanImage = (ClanImage)ClanImage.idImages.get(ch.bag.ToString());
                bool isResetNRD = true;
                bool hasNamekianDragonBall = false;
                if (clanImage.idImage != null)
                {
                    for (int i = 0; i < clanImage.idImage.Length; i++)
                    {
                        if (clanImage.idImage[i] == 2322 && Utils.IsMeInNRDMap())
                        {
                            ch.charEffectTime.hasBlackStarDragonBall = true;
                            isResetNRD = false;
                            if (ch.charEffectTime.timeHoldingBlackStarDragonBall == 0)
                                ch.charEffectTime.timeHoldingBlackStarDragonBall = 302;
                            break;
                        }
                        if (clanImage.idImage[i] == 2287)
                            hasNamekianDragonBall = true;
                    }
                }
                if (isResetNRD)
                {
                    ch.charEffectTime.hasBlackStarDragonBall = false;
                    ch.charEffectTime.timeHoldingBlackStarDragonBall = 0;
                }
                ch.charEffectTime.hasNamekianDragonBall = hasNamekianDragonBall;
            }

            if (ch.sleepEff)
            {
                if (!ch.charEffectTime.isHypnotized)
                {
                    ch.charEffectTime.isHypnotized = true;
                    ch.charEffectTime.lastTimeHypnotized = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeHypnotized <= 0)
                        ch.charEffectTime.timeHypnotized = ch.GetTimeHypnotize() + 1;
                }
            }
            else
            {
                ch.charEffectTime.isHypnotized = false;
                ch.charEffectTime.timeHypnotized = 0;
            }
            if (ch.isMonkey == 1)
            {
                if (!ch.charEffectTime.hasMonkey)
                {
                    ch.charEffectTime.hasMonkey = true;
                    ch.charEffectTime.lastTimeMonkey = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeMonkey <= 0)
                        ch.charEffectTime.timeMonkey = ch.GetTimeMonkey();
                }
            }
            else
            {
                ch.charEffectTime.hasMonkey = false;
                ch.charEffectTime.timeMonkey = 0;
            }
            if (ch.huytSao)
            {
                if (!ch.charEffectTime.hasHuytSao)
                {
                    ch.charEffectTime.hasHuytSao = true;
                    ch.charEffectTime.lastTimeHuytSao = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeHuytSao <= 0)
                        ch.charEffectTime.timeHuytSao = ch.GetTimeWhistle() + 1;
                }
            }
            if (ch.blindEff)
            {
                if (!ch.charEffectTime.isTeleported)
                {
                    ch.charEffectTime.isTeleported = true;
                    ch.charEffectTime.lastTimeTeleported = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeTeleported <= 0)
                        ch.charEffectTime.timeTeleported = 6 + 1;
                }
            }
            else
            {
                ch.charEffectTime.isTeleported = false;
                ch.charEffectTime.timeTeleported = 0;
            }
            if (ch.protectEff)
            {
                if (!ch.charEffectTime.hasShield)
                {
                    ch.charEffectTime.hasShield = true;
                    ch.charEffectTime.lastTimeShield = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeShield <= 0)
                        ch.charEffectTime.timeShield = ch.GetTimeShield() + 1;
                }
            }
            else
            {
                ch.charEffectTime.hasShield = false;
                ch.charEffectTime.timeShield = 0;
            }
            if (ch.stone)
            {
                if (!ch.charEffectTime.isStone)
                {
                    ch.charEffectTime.isStone = true;
                    ch.charEffectTime.lastTimeStoned = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeStone <= 0)
                        ch.charEffectTime.timeStone = ch.GetTimeStone() + 1;
                }
            }
            else
            {
                ch.charEffectTime.isStone = false;
                ch.charEffectTime.timeStone = 0;
            }
            if (ch.isFreez)
            {
                ch.charEffectTime.isTDHS = true;
                if (ch.me && ch.meDead)
                {
                    ch.freezSeconds = 0;
                    ch.charEffectTime.isTDHS = false;
                    ch.charEffectTime.timeTDHS = 0;
                }
                else
                {
                    ch.charEffectTime.lastTimeTDHS = mSystem.currentTimeMillis();
                    ch.charEffectTime.timeTDHS = ch.freezSeconds + 1;
                }
            }
            else
            {
                ch.charEffectTime.isTDHS = false;
                ch.charEffectTime.timeTDHS = 0;
            }
            if (ch.mobMe != null)
            {
                if (ch.mobMe.isDie || ch.mobMe.hp <= 0)
                    ch.charEffectTime.hasMobMe = false;
                else if (!ch.charEffectTime.hasMobMe)
                {
                    ch.charEffectTime.hasMobMe = true;
                    ch.charEffectTime.lastTimeMobMe = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeMobMe <= 0)
                        ch.charEffectTime.timeMobMe = ch.GetTimeMobMe() + 1;
                }
            }
            else
                ch.charEffectTime.hasMobMe = false;
            if (ch.holdEffID == 0 && !ch.blindEff && !ch.sleepEff && ch.holder && ch.me && ch.statusMe == 2 && ch.currentMovePoint != null)
            {
                ch.charEffectTime.isTied = false;
                if (ch.charHold != null)
                    ch.charHold.charEffectTime.isTiedByMe = false;
            }
            if (ch.isStandAndCharge)
            {
                if (!ch.charEffectTime.isSelfExplode)
                {
                    ch.charEffectTime.isSelfExplode = true;
                    ch.charEffectTime.lastTimeSelfExplode = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeSelfExplode <= 0)
                        ch.charEffectTime.timeSelfExplode = ch.GetTimeSelfExplode();
                }
            }
            else
            {
                ch.charEffectTime.isSelfExplode = false;
                ch.charEffectTime.timeSelfExplode = 0;
            }
            if (ch.isFlyAndCharge)
            {
                if (!ch.charEffectTime.isQCKK)
                {
                    ch.charEffectTime.isQCKK = true;
                    ch.charEffectTime.lastTimeQCKK = mSystem.currentTimeMillis();
                    if (ch.charEffectTime.timeQCKK <= 0)
                        ch.charEffectTime.timeQCKK = ch.GetTimeQCKK();
                }
            }
            else
            {
                ch.charEffectTime.isQCKK = false;
                ch.charEffectTime.timeQCKK = 0;
            }
        }

        internal static void AddCharHoldChar(Char ch, Char r)
        {
            r.charEffectTime.isTied = true;
            r.charEffectTime.timeTied = r.GetTimeHold() + 1;
            if (ch.me)
                Char.vItemTime.addElement(new ItemTime(3779, ch.GetTimeHold()));
        }

        internal static void AddCharHoldMob(Char ch)
        {
            if (ch.me)
                Char.vItemTime.addElement(new ItemTime(3779, ch.GetTimeHold()));
        }

        internal static void RemoveHold(Char ch)
        {
            if (ch.me)
                removeElement(new ItemTime(3779, 0));
        }
    }
}