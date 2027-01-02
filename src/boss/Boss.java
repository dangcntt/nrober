package boss;

import boss.Boss_Manager.BrolyManager;
import boss.Boss_Manager.LunarNewYearEventManager;
import boss.Boss_Manager.GasDestroyManager;
import boss.Boss_Manager.RedRibbonHQManager;
import boss.Boss_Manager.SkillSummonedManager;
import boss.Boss_Manager.TreasureUnderSeaManager;
import boss.Boss_Manager.FinalBossManager;
import boss.Boss_Manager.HalloweenEventManager;
import boss.Boss_Manager.ChristmasEventManager;
import boss.Boss_Manager.TrungThuEventManager;
import boss.Boss_Manager.YardartManager;
import boss.Boss_Manager.SnakeWayManager;
import boss.Boss_Manager.HungVuongEventManager;
import boss.Boss_Manager.OtherBossManager;
import boss.Boss_Manager.BossManager;
import consts.AppearType;
import consts.BossStatus;
import consts.BossType;
import consts.ConstPlayer;
import event.EventManager;
import static consts.BossStatus.ACTIVE;
import static consts.BossStatus.AFK;
import static consts.BossStatus.CHAT_E;
import static consts.BossStatus.CHAT_S;
import static consts.BossStatus.DIE;
import static consts.BossStatus.JOIN_MAP;
import static consts.BossStatus.LEAVE_MAP;
import static consts.BossStatus.RESPAWN;
import static consts.BossStatus.REST;
import static consts.BossType.BROLY;
import static consts.BossType.CHRISTMAS_EVENT;
import static consts.BossType.FINAL;
import static consts.BossType.HALLOWEEN_EVENT;
import static consts.BossType.HUNGVUONG_EVENT;
import static consts.BossType.PHOBAN;
import static consts.BossType.PHOBANBDKB;
import static consts.BossType.PHOBANCDRD;
import static consts.BossType.PHOBANDT;
import static consts.BossType.PHOBANKGHD;
import static consts.BossType.SKILLSUMMONED;
import static consts.BossType.TET_EVENT;
import static consts.BossType.TRUNGTHU_EVENT;
import static consts.BossType.YARDART;
import network.Message;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import map.Zone;
import mob.Mob;
import player.Pet;
import player.Player;
import skill.Skill;
import server.ServerNotify;
import map.service.MapService;
import services.PlayerService;
import services.Service;
import services.SkillService;
import services.TaskService;
import map.service.ChangeMapService;
import utils.Logger;
import utils.SkillUtil;
import utils.Util;
import interfaces.IBoss;
import java.io.IOException;

public class Boss extends Player implements IBoss {

    public int currentLevel = -1;
    public final BossData[] data;

    public volatile BossStatus bossStatus;

    protected Zone lastZone;

    protected long lastTimeRest;
    protected int secondsRest;

    protected long lastTimeChatS;
    protected int timeChatS;
    protected byte indexChatS;

    protected long lastTimeChatE;
    protected int timeChatE;
    protected byte indexChatE;

    protected long lastTimeChatM;
    protected int timeChatM;

    protected long lastTimeTargetPlayer;
    protected int timeTargetPlayer;
    protected Player playerTarger;

    protected Boss parentBoss;
    public Boss[][] bossAppearTogether;

    public Zone zoneFinal = null;

    public Player playerReward;

    public int lv;

    public int error;

    public volatile boolean prepareBom;
    private long bomGeneration;

    public boolean isNotifyDisabled;
    public boolean isZone01SpawnDisabled;

    private final ConcurrentHashMap<Long, Long> dmgLeaderboard = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, String> dmgNames = new ConcurrentHashMap<>();

    public Boss(int id, boolean isNotifyDisabled, boolean isZone01SpawnDisabled, BossData... data) throws Exception {
        this(id, data);
        this.isNotifyDisabled = isNotifyDisabled;
        this.isZone01SpawnDisabled = isZone01SpawnDisabled;
    }

    public Boss(BossType bossType, int id, boolean isNotifyDisabled, boolean isZone01SpawnDisabled, BossData... data) throws Exception {
        this(bossType, id, data);
        this.isNotifyDisabled = isNotifyDisabled;
        this.isZone01SpawnDisabled = isZone01SpawnDisabled;
    }

    public Boss(int id, BossData... data) throws Exception {
        this.id = id;
        this.isBoss = true;
        if (data == null || data.length == 0) {
            throw new Exception("Dữ liệu boss không hợp lệ");
        }
        this.data = data;
        this.secondsRest = this.data[0].getSecondsRest();
        this.bossStatus = BossStatus.REST;
        this.bossAppearTogether = new Boss[this.data.length][];
        for (int i = 0; i < this.bossAppearTogether.length; i++) {
            if (this.data[i].getBossesAppearTogether() != null) {
                this.bossAppearTogether[i] = new Boss[this.data[i].getBossesAppearTogether().length];
                for (int j = 0; j < this.data[i].getBossesAppearTogether().length; j++) {
                    Boss boss = BossManager.gI().createBoss(this.data[i].getBossesAppearTogether()[j]);
                    if (boss != null) {
                        boss.parentBoss = this;
                        boss.lv = j;
                        this.bossAppearTogether[i][j] = boss;
                    }
                }
            }
        }
        BossManager.gI().addBoss(this);
    }

    public Boss(BossType bossType, int id, BossData... data) throws Exception {
        this.id = id;
        this.isBoss = true;
        if (data == null || data.length == 0) {
            throw new Exception("Dữ liệu boss không hợp lệ");
        }
        this.data = data;
        this.secondsRest = this.data[0].getSecondsRest();
        this.bossStatus = BossStatus.REST;
        this.bossAppearTogether = new Boss[this.data.length][];
        for (int i = 0; i < this.bossAppearTogether.length; i++) {
            if (this.data[i].getBossesAppearTogether() != null) {
                this.bossAppearTogether[i] = new Boss[this.data[i].getBossesAppearTogether().length];
                for (int j = 0; j < this.data[i].getBossesAppearTogether().length; j++) {
                    Boss boss = BossManager.gI().createBoss(this.data[i].getBossesAppearTogether()[j]);
                    if (boss != null) {
                        boss.parentBoss = this;
                        this.bossAppearTogether[i][j] = boss;
                    }
                }
            }
        }
        switch (bossType) {
            case YARDART ->
                YardartManager.gI().addBoss(this);
            case FINAL ->
                FinalBossManager.gI().addBoss(this);
            case SKILLSUMMONED ->
                SkillSummonedManager.gI().addBoss(this);
            case BROLY ->
                BrolyManager.gI().addBoss(this);
            case PHOBAN ->
                OtherBossManager.gI().addBoss(this);
            case PHOBANDT ->
                RedRibbonHQManager.gI().addBoss(this);
            case PHOBANBDKB ->
                TreasureUnderSeaManager.gI().addBoss(this);
            case PHOBANCDRD ->
                SnakeWayManager.gI().addBoss(this);
            case PHOBANKGHD ->
                GasDestroyManager.gI().addBoss(this);
            case TRUNGTHU_EVENT ->
                TrungThuEventManager.gI().addBoss(this);
            case HALLOWEEN_EVENT ->
                HalloweenEventManager.gI().addBoss(this);
            case CHRISTMAS_EVENT ->
                ChristmasEventManager.gI().addBoss(this);
            case HUNGVUONG_EVENT ->
                HungVuongEventManager.gI().addBoss(this);
            case TET_EVENT ->
                LunarNewYearEventManager.gI().addBoss(this);
        }
    }

    private boolean isValidLevel() {
        return this.data != null && this.currentLevel >= 0 && this.currentLevel < this.data.length && this.data[this.currentLevel] != null;
    }

    private short safeOutfit(int index, short fallback) {
        if (!isValidLevel()) {
            return fallback;
        }
        short[] outfit = this.data[this.currentLevel].getOutfit();
        if (outfit == null || index < 0 || index >= outfit.length) {
            return fallback;
        }
        return outfit[index];
    }

    @Override
    public void initBase() {
        if (!isValidLevel()) {
            return;
        }
        BossData data = this.data[this.currentLevel];
        this.name = String.format(data.getName(), Util.nextInt(0, 100));
        this.gender = data.getGender();
        this.nPoint.mpg = 31_07_2002;
        this.nPoint.dameg = data.getDame();
        this.nPoint.hpg = data.getHp()[Util.nextInt(0, data.getHp().length - 1)];
        this.nPoint.hp = nPoint.hpg;
        this.nPoint.calPoint();
        this.initSkill();
        this.resetBase();
    }

    protected void initSkill() {
        if (!isValidLevel()) {
            return;
        }
        for (Skill skill : this.playerSkill.skills) {
            skill.dispose();
        }
        this.playerSkill.skills.clear();
        this.playerSkill.skillSelect = null;
        int[][] skillTemps = data[this.currentLevel].getSkillTemp();
        for (int[] skillTemp : skillTemps) {
            Skill skill = SkillUtil.createSkill(skillTemp[0], skillTemp[1]);
            if (skillTemp.length == 3) {
                skill.coolDown = skillTemp[2];
            }
            this.playerSkill.skills.add(skill);
        }
    }

    protected void resetBase() {
        this.lastTimeChatS = 0;
        this.lastTimeChatE = 0;
        this.timeChatS = 0;
        this.timeChatE = 0;
        this.indexChatS = 0;
        this.indexChatE = 0;
    }

    //.outfit.
    @Override
    public short getHead() {
        if (effectSkill != null && effectSkill.isBinh) {
            return idOutfitMafuba[effectSkill.typeBinh][0];
        }
        if (effectSkill != null && effectSkill.isMonkey) {
            return (short) ConstPlayer.HEADMONKEY[effectSkill.levelMonkey - 1];
        }
        return safeOutfit(0, (short) 0);
    }

    @Override
    public short getBody() {
        if (effectSkill != null && effectSkill.isBinh) {
            return idOutfitMafuba[effectSkill.typeBinh][1];
        }
        if (effectSkill != null && effectSkill.isMonkey) {
            return 193;
        }
        return safeOutfit(1, (short) 0);
    }

    @Override
    public short getLeg() {
        if (effectSkill != null && effectSkill.isBinh) {
            return idOutfitMafuba[effectSkill.typeBinh][2];
        }
        if (effectSkill != null && effectSkill.isMonkey) {
            return 194;
        }
        return safeOutfit(2, (short) 0);

    }

    @Override
    public short getFlagBag() {
        return safeOutfit(3, (short) -1);
    }

    @Override
    public byte getAura() {
        return (byte) safeOutfit(4, (short) -1);
    }

    @Override
    public byte getEffFront() {
        return (byte) safeOutfit(5, (short) -1);
    }

    public Zone getMapJoin() {
        if (!isValidLevel()) {
            return null;
        }
        int[] mapJoin = this.data[this.currentLevel].getMapJoin();
        if (mapJoin == null || mapJoin.length == 0) {
            return null;
        }
        int mapId = mapJoin[Util.nextInt(0, mapJoin.length - 1)];
        Zone map = MapService.gI().getMapWithRandZone(mapId);
        return map;
    }

    @Override
    public void changeStatus(BossStatus status) {
        this.bossStatus = status;
    }

    @Override
    public Player getPlayerAttack() {
        if (this.zone == null) {
            return null;
        }
        if (this.playerTarger != null && (this.playerTarger.isDie()
                || !this.zone.equals(this.playerTarger.zone)
                || this.playerTarger.isNewPet
                || this.playerTarger.isNewPet1
                || this.playerTarger instanceof npc.NonInteractiveNPC
                || (this.playerTarger.effectSkin != null && this.playerTarger.effectSkin.isVoHinh)
                || this.playerTarger.maBuHold != null
                || this.playerTarger.isMabuHold
                || (this.playerTarger.isPet && ((Pet) this.playerTarger).master != null && ((Pet) this.playerTarger).master.equals(this)))) {
            this.playerTarger = null;
        }
        if (this.playerTarger == null) {
            Player nearestPl = null;
            int minDistPl = Integer.MAX_VALUE;
            Player nearestOther = null;
            int minDistOther = Integer.MAX_VALUE;
            for (Player pl : this.zone.getNotBosses()) {
                if (pl == null || pl.isDie() || pl.isNewPet || pl.isNewPet1
                        || pl instanceof npc.NonInteractiveNPC
                        || (pl.effectSkin != null && pl.effectSkin.isVoHinh)
                        || pl.maBuHold != null || pl.isMabuHold) {
                    continue;
                }
                if (pl.isPet && ((Pet) pl).master != null && ((Pet) pl).master.equals(this)) {
                    continue;
                }
                int dist = Util.getDistance(this, pl);
                if (pl.isPl()) {
                    if (dist < minDistPl) {
                        minDistPl = dist;
                        nearestPl = pl;
                    }
                } else if (dist < minDistOther) {
                    minDistOther = dist;
                    nearestOther = pl;
                }
            }
            this.playerTarger = (nearestPl != null) ? nearestPl : (nearestOther != null ? nearestOther : this.zone.getRandomPlayerInMap());
            this.lastTimeTargetPlayer = System.currentTimeMillis();
            this.timeTargetPlayer = Util.nextInt(5000, 7000);
        } else if (Util.canDoWithTime(this.lastTimeTargetPlayer, this.timeTargetPlayer)) {
            this.playerTarger = this.zone.getRandomPlayerInMap();
            this.lastTimeTargetPlayer = System.currentTimeMillis();
            this.timeTargetPlayer = Util.nextInt(5000, 7000);
        }
        if (this.playerTarger != null && this.playerTarger.isPet && ((Pet) this.playerTarger).master != null && ((Pet) this.playerTarger).master.equals(this)) {
            this.playerTarger = null;
        }
        return this.playerTarger;
    }

    @Override
    public void changeToTypePK() {
        PlayerService.gI().changeAndSendTypePK(this, ConstPlayer.PK_ALL);
    }

    @Override
    public void changeToTypeNonPK() {
        PlayerService.gI().changeAndSendTypePK(this, ConstPlayer.NON_PK);
    }

    @Override
    public void updateInfo() {
        super.update();
    }

    @Override
    public void update() {
        if (prepareBom) {
            return;
        }
        super.update();
        if (this.nPoint == null) {
            return;
        }
        this.nPoint.mp = this.nPoint.mpg;
        if (this.effectSkill == null || this.effectSkill.isHaveEffectSkill() || (this.newSkill != null && this.newSkill.isStartSkillSpecial)) {
            return;
        }
        switch (this.bossStatus) {
            case CHAT_S, AFK, ACTIVE ->
                this.autoLeaveMap();
        }
        switch (this.bossStatus) {
            case REST ->
                this.rest();
            case RESPAWN -> {
                this.respawn();
                this.changeStatus(BossStatus.JOIN_MAP);
            }
            case JOIN_MAP ->
                this.joinMap();
            case CHAT_S -> {
                if (chatS()) {
                    this.doneChatS();
                    this.lastTimeChatM = System.currentTimeMillis();
                    this.timeChatM = 5000;
                    if (this.bossStatus != BossStatus.AFK) {
                        this.changeStatus(BossStatus.ACTIVE);
                    }
                }
            }
            case AFK ->
                this.afk();
            case ACTIVE -> {
                this.chatM();
                if (this.effectSkill.isCharging && !Util.isTrue(1, 20) || this.effectSkill.useTroi) {
                    return;
                }
                this.active();
            }
            case DIE ->
                this.changeStatus(BossStatus.CHAT_E);
            case CHAT_E -> {
                if (chatE()) {
                    this.doneChatE();
                    this.changeStatus(BossStatus.LEAVE_MAP);
                }
            }
            case LEAVE_MAP ->
                this.leaveMap();
        }
    }

    @Override
    public void rest() {
        int nextLevel = this.currentLevel + 1;
        if (nextLevel >= this.data.length) {
            nextLevel = 0;
        }
        if (this.data[nextLevel].getTypeAppear() == AppearType.DEFAULT_APPEAR
                && Util.canDoWithTime(lastTimeRest, secondsRest * 1000L)) {
            this.changeStatus(BossStatus.RESPAWN);
        }
    }

    @Override
    public void afk() {

    }

    @Override
    public void respawn() {
        this.currentLevel++;
        if (this.currentLevel >= this.data.length) {
            this.currentLevel = 0;
        }
        this.initBase();
        this.changeToTypeNonPK();
    }

    @Override
    public void joinMap() {
        clearDamageLeaderboard();
        if (zoneFinal != null) {
            joinMapByZone(zoneFinal);
            this.notifyJoinMap();
            this.changeStatus(BossStatus.CHAT_S);
            this.wakeupAnotherBossWhenAppear();
            return;
        }
        if (this.zone == null) {
            if (this.parentBoss != null) {
                this.zone = parentBoss.zone;
            } else if (this.lastZone == null) {
                this.zone = getMapJoin();
            } else {
                this.zone = this.lastZone;
            }
        }
        if (this.zone == null) {
            this.zone = getMapJoin();
        }
        if (this.zone != null && this.zone.map != null) {
            try {
                if (this.currentLevel == 0) {
                    if (this.parentBoss == null) {
                        if (this.zone.map.zones == null || this.zone.map.zones.isEmpty()) {
                            this.changeStatus(BossStatus.REST);
                            this.zone = null;
                            this.lastZone = null;
                            return;
                        }
                        int zoneid = 0;
                        //this.zone.map.mapId == 80 || this.zone.map.mapId == 103 || this.zone.map.mapId == 97 || this.zone.map.mapId == 102
                        // Chỉ cho boss xuất hiện từ khu 2 trở lên ở map thường
                        if (this.isZone01SpawnDisabled && this.zone.map.zones.size() > 2) {
                            zoneid = Util.nextInt(2, this.zone.map.zones.size() - 1);
                            while (zoneid < this.zone.map.zones.size() && !this.zone.map.zones.get(zoneid).getBosses().isEmpty()) {
                                zoneid++;
                            }

                            if (zoneid < this.zone.map.zones.size()) {
                                this.zone = this.zone.map.zones.get(zoneid);
                            } else {
                                this.changeStatus(BossStatus.REST);
                                this.zone = null;
                                this.lastZone = null;
                                return;
                            }
                        } else {
                            // Check trong khu lớn hơn 10 người chuyển sang khu n + 1
                            while (zoneid < this.zone.map.zones.size() && this.zone.map.zones.get(zoneid).getNumOfPlayers() > 10) {
                                zoneid++;
                            }
                            // Check trong khu có boss sẽ chuyển sang khu n + 1
                            while (zoneid < this.zone.map.zones.size() && !this.zone.map.zones.get(zoneid).getBosses().isEmpty()) {
                                zoneid++;
                            }
                            if (zoneid < this.zone.map.zones.size()) {
                                this.zone = this.zone.map.zones.get(zoneid);
                            } else {
                                this.zone = this.zone.map.zones.get(0);
                            }
                        }
                        if (this.zone == null || this.zone.map == null) {
                            this.changeStatus(BossStatus.REST);
                            this.zone = null;
                            this.lastZone = null;
                            return;
                        }
                        int mapWidth = this.zone.map.mapWidth;
                        int x = mapWidth > 200 ? Util.nextInt(100, mapWidth - 100) : (mapWidth > 0 ? Util.nextInt(0, mapWidth) : 100);
                        int y = this.zone.map.yPhysicInTop(x, 100);
                        ChangeMapService.gI().changeMap(this, this.zone, x, y);
                    } else {
                        int baseX = (this.parentBoss.location != null) ? this.parentBoss.location.x : 100;
                        int x = Math.max(24, baseX - (this.lv + 1) * 30);
                        int y = this.zone.map.yPhysicInTop(x, 100);
                        ChangeMapService.gI().changeMap(this, this.zone, x, y);
                    }
                    this.wakeupAnotherBossWhenAppear();
                } else {
                    ChangeMapService.gI().changeMap(this, this.zone, this.location.x, this.location.y);
                }
                Service.gI().sendFlagBag(this);
                this.notifyJoinMap();
                this.changeStatus(BossStatus.CHAT_S);
            } catch (Exception e) {
                this.changeStatus(BossStatus.REST);
                if (error < 5) {
                    Logger.error("Lỗi : " + e + "\n");
                    error++;
                }
            }
        } else {
            this.changeStatus(BossStatus.RESPAWN);
        }
    }

    public void joinMapByZone(Zone zone) {
        if (zone != null && zone.map != null) {
            this.zone = zone;
            int mapWidth = this.zone.map.mapWidth;
            int x = mapWidth > 200 ? Util.nextInt(100, mapWidth - 100) : (mapWidth > 0 ? Util.nextInt(0, mapWidth) : 100);
            int y = this.zone.map.yPhysicInTop(x, 100);
            ChangeMapService.gI().changeMap(this, this.zone, x, y);
        }
    }

    protected void notifyJoinMap() {
        Zone z = this.zone;
        if (z != null && z.map != null && canSendNotify()) {
            ServerNotify.gI().notify("BOSS " + this.name + " vừa xuất hiện tại " + z.map.mapName);
        }
    }

    private boolean canSendNotify() {
        Zone z = this.zone;
        if (this.isNotifyDisabled || z == null || z.map == null) {
            return false;
        }
        int mapId = z.map.mapId;
        return !(mapId == 140
                || mapId == 111
                || MapService.gI().isMapPhoBan(mapId)
                || MapService.gI().isMapMaBu(mapId)
                || MapService.gI().isMapBlackBallWar(mapId));
    }

    @Override
    public boolean chatS() {
        if (Util.canDoWithTime(lastTimeChatS, timeChatS)) {
            if (!isValidLevel()) {
                return true;
            }
            String[] textS = this.data[this.currentLevel].getTextS();
            if (textS == null || this.indexChatS < 0 || this.indexChatS >= textS.length) {
                return true;
            }
            String textChat = textS[this.indexChatS];
            int prefix = parseChatPrefix(textChat);
            textChat = extractChatText(textChat);
            if (!this.chat(prefix, textChat)) {
                return false;
            }
            this.lastTimeChatS = System.currentTimeMillis();
            this.timeChatS = textChat.length() * 100;
            if (this.timeChatS > 2000) {
                this.timeChatS = 2000;
            }
            this.indexChatS++;
        }
        return false;
    }

    @Override
    public void doneChatS() {

    }

    @Override
    public void chatM() {
        if (this.typePk == ConstPlayer.NON_PK) {
            return;
        }
        if (!isValidLevel()) {
            return;
        }
        String[] textM = this.data[this.currentLevel].getTextM();
        if (textM == null || textM.length == 0) {
            return;
        }
        if (!Util.canDoWithTime(this.lastTimeChatM, this.timeChatM)) {
            return;
        }
        String textChat = textM[Util.nextInt(0, textM.length - 1)];
        int prefix = parseChatPrefix(textChat);
        textChat = extractChatText(textChat);
        this.chat(prefix, textChat);
        this.lastTimeChatM = System.currentTimeMillis();
        this.timeChatM = Util.nextInt(3000, 20000);
    }

    @Override
    public void active() {
        if (this.typePk == ConstPlayer.NON_PK) {
            this.changeToTypePK();
        }
        this.attack();
    }

    protected long lastTimeAttack;

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = getPlayerAttack();
                if (pl == null || pl.isDie()) {
                    return;
                }
                if (this.playerSkill.skills == null || this.playerSkill.skills.isEmpty()) {
                    return;
                }
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                    if (Util.isTrue(5, 20)) {
                        if (SkillUtil.isUseSkillChuong(this)) {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(20, 200)),
                                    Util.nextInt(10) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(0, 70));
                        } else {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(10, 40)),
                                    Util.nextInt(10) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(0, 50));
                        }
                    }
                    SkillService.gI().useSkill(this, pl, null, -1, null);
                    checkPlayerDie(pl);
                } else {
                    this.moveToPlayer(pl);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @Override
    public void checkPlayerDie(Player player) {
        if (player.isDie()) {

        }
    }

    protected int getRangeCanAttackWithSkillSelect() {
        int skillId = this.playerSkill.skillSelect.template.id;
        if (skillId == Skill.KAMEJOKO || skillId == Skill.MASENKO || skillId == Skill.ANTOMIC) {
            return Skill.RANGE_ATTACK_CHIEU_CHUONG;
        } else if (skillId == Skill.DRAGON || skillId == Skill.DEMON || skillId == Skill.GALICK || skillId == Skill.LIEN_HOAN || skillId == Skill.KAIOKEN) {
            return Skill.RANGE_ATTACK_CHIEU_DAM;
        }
        return 500;
    }

    @Override
    public void die(Player plKill) {
        int mapId = (this.zone != null && this.zone.map != null) ? this.zone.map.mapId : -1;
        if (plKill != null
                && mapId != 140
                && !MapService.gI().isMapMaBu(mapId)
                && !MapService.gI().isMapDoanhTrai(mapId)
                && !MapService.gI().isMapBanDoKhoBau(mapId)) {
            if (!plKill.isBot) {
                reward(plKill);
            }
            ServerNotify.gI().notify(plKill.name + ": Đã tiêu diệt được " + this.name + " mọi người đều ngưỡng mộ.");
            broadcastTopDamageSummary();
            this.changeStatus(BossStatus.DIE);
        } else {
            if (plKill != null && !plKill.isBot) {
                reward(plKill);
            }
            broadcastTopDamageSummary();
            this.changeStatus(BossStatus.DIE);
        }
    }

    private void clearDamageLeaderboard() {
        dmgLeaderboard.clear();
        dmgNames.clear();
    }

    private void broadcastTopDamageSummary() {
        Zone z = this.zone;
        if (z == null || dmgLeaderboard.isEmpty()) {
            return;
        }
        List<Map.Entry<Long, Long>> entries = new ArrayList<>(dmgLeaderboard.entrySet());
        entries.removeIf(e -> e.getValue() == null || e.getValue() <= 0L);
        if (entries.isEmpty()) {
            return;
        }
        entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        StringBuilder sb = new StringBuilder("[TOP] Top Sát Thương [").append(this.name).append("]: ");
        int limit = Math.min(3, entries.size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                sb.append(" | ");
            }
            Map.Entry<Long, Long> e = entries.get(i);
            String pName = dmgNames.getOrDefault(e.getKey(), "Người chơi #" + e.getKey());
            sb.append(i + 1).append(". ").append(pName).append(" (").append(Util.numberToMoney(e.getValue())).append(")");
        }
        String summary = sb.toString();
        try {
            List<Player> playersInZone = z.getPlayers();
            if (playersInZone != null) {
                List<Player> snapshot = new ArrayList<>(playersInZone);
                for (Player pl : snapshot) {
                    if (pl != null && !pl.isPet && !pl.isBot && !pl.isNewPet && pl.getSession() != null) {
                        Service.gI().sendThongBao(pl, summary);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static int parseChatPrefix(String textChat) {
        if (textChat == null) {
            return -1;
        }
        int sep = textChat.lastIndexOf("|");
        if (sep <= 1) {
            return -1;
        }
        try {
            return Integer.parseInt(textChat.substring(1, sep).trim());
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static String extractChatText(String textChat) {
        if (textChat == null) {
            return "";
        }
        int sep = textChat.lastIndexOf("|");
        return (sep >= 0 && sep + 1 <= textChat.length()) ? textChat.substring(sep + 1) : textChat;
    }

    @Override
    public void reward(Player plKill) {
        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
        try {
            if (plKill != null && !plKill.isPet && !plKill.isBot && !plKill.isNewPet) {
                if (!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || plKill.isAdmin()) {
                    if (services.BattlePassService.gI().isEnabled()) {
                        services.BattlePassService.gI().addXpAsync(plKill, services.BattlePassService.SRC_BOSS_ENDGAME, 50, "boss-" + this.id);
                    }
                    if (services.DailyRetentionService.gI().isAnyRetentionEnabled() && plKill.getSession() != null) {
                        services.DailyRetentionService.gI().incrementQuestProgressAsync(plKill.getSession().userId, "W_BOSS_1", 1);
                    }
                    if (services.CodexService.gI().isEnabled()) {
                        services.CodexService.gI().onBossKill(plKill, (int) this.id);
                    }
                    if (EventManager.FEATURE_NEWBIE_7DAY) {
                        services.NewbieMentorService.gI().recordExtraBossKill(plKill);
                    }
                    if (EventManager.FEATURE_MENTOR_SYSTEM && plKill.isPl()) {
                        try {
                            services.NewbieMentorService.gI().onBossKillTogether(plKill, this);
                        } catch (Exception ignored) {
                        }
                    }
                }
                if (this.zone != null && this.zone.map != null && services_dungeon.EndlessTowerService.isTowerArenaMap(this.zone.map.mapId)) {
                    services_dungeon.EndlessTowerService.gI().completeCurrentFloor(plKill);
                    if (services.DailyRetentionService.gI().isAnyRetentionEnabled() && plKill.getSession() != null) {
                        services.DailyRetentionService.gI().incrementQuestProgressAsync(plKill.getSession().userId, "D_DUNGEON_1", 1);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean chatE() {
        if (Util.canDoWithTime(lastTimeChatE, timeChatE)) {
            if (!isValidLevel()) {
                return true;
            }
            String[] textE = this.data[this.currentLevel].getTextE();
            if (textE == null || this.indexChatE < 0 || this.indexChatE >= textE.length) {
                return true;
            }
            String textChat = textE[this.indexChatE];
            int prefix = parseChatPrefix(textChat);
            textChat = extractChatText(textChat);
            if (!this.chat(prefix, textChat)) {
                return false;
            }
            this.lastTimeChatE = System.currentTimeMillis();
            this.timeChatE = textChat.length() * 100;
            if (this.timeChatE > 2000) {
                this.timeChatE = 2000;
            }
            this.indexChatE++;
        }
        return false;
    }

    @Override
    public void doneChatE() {

    }

    @Override
    public void leaveMap() {
        clearDamageLeaderboard();
        if (this.currentLevel < this.data.length - 1) {
            this.lastZone = this.zone;
            this.changeStatus(BossStatus.RESPAWN);
        } else {
            ChangeMapService.gI().exitMap(this);
            this.lastZone = null;
            this.lastTimeRest = System.currentTimeMillis();
            this.changeStatus(BossStatus.REST);
        }
        this.wakeupAnotherBossWhenDisappear();
    }

    public static boolean hasIgnoreDodge(Player plAtt) {
        return plAtt != null && plAtt.setClothes != null && plAtt.setClothes.thanHuyDiet >= 4;
    }

    public static boolean hasFullThanHuyDiet(Player plAtt) {
        return plAtt != null && plAtt.setClothes != null && plAtt.setClothes.thanHuyDiet >= 5;
    }

    protected boolean rollDodgeWithThd(Player plAtt, boolean piercing, int chance, int base) {
        if (piercing || hasIgnoreDodge(plAtt)) {
            return false;
        }
        return Util.isTrue(chance, base);
    }

    protected boolean isNrnmCapped(Player plAtt) {
        return plAtt != null && plAtt.idNRNM != -1;
    }

    protected int applyDamageAndLeaderboard(Player plAtt, long damage) {
        return applyDamageAndLeaderboard(plAtt, damage, Integer.MAX_VALUE);
    }

    /**
     * Progressive damage cap based on Boss's CURRENT HP (giảm dần theo thanh máu hiện tại):
     * - At 100% HP: max 5.0% of current HP (e.g., 100 HP -> max 5 dmg)
     * - At  80% HP: max 4.3% of current HP (e.g.,  80 HP -> max 3 dmg)
     * - At  60% HP: max 3.6% of current HP (e.g.,  60 HP -> max 2 dmg)
     * - At  40% HP: max 2.9% of current HP (e.g.,  40 HP -> max 1 dmg)
     * Smoothly decreases down to a ~0.33% maxHp finish floor (min 1) so the final HP sliver finishes cleanly.
     */
    public static long calcProgressiveHpDamageCap(long currentHp, long maxHp) {
        if (currentHp <= 0L || maxHp <= 0L) {
            return 1L;
        }
        long clampedCur = Math.min(currentHp, maxHp);
        long pctPermille = 15L + (35L * clampedCur) / maxHp;
        long progressiveCap = (clampedCur * pctPermille) / 1000L;
        long finishFloor = Math.max(1L, maxHp / 300L);
        long cap = Math.max(finishFloor, progressiveCap);
        return Math.min(clampedCur, Math.min((long) Integer.MAX_VALUE, cap));
    }

    protected int applyDamageAndLeaderboard(Player plAtt, long damage, long maxCap) {
        long effectiveCap = maxCap >= 0L ? Math.min(maxCap, (long) Integer.MAX_VALUE) : (long) Integer.MAX_VALUE;
        long finalDmg = Math.min(effectiveCap, Math.max(0L, damage));
        if (hasFullThanHuyDiet(plAtt) && finalDmg > 0) {
            finalDmg = Math.min(effectiveCap, finalDmg * 135L / 100L);
        }
        synchronized (this) {
            if (finalDmg > 0 && plAtt != null) {
                long hpBefore = Math.max(0L, this.nPoint.hp);
                long actualDamage = Math.min(hpBefore, finalDmg);
                if (actualDamage > 0) {
                    Player owner = plAtt;
                    if (plAtt.isPet && ((Pet) plAtt).master != null) {
                        owner = ((Pet) plAtt).master;
                    }
                    if (!owner.isBoss && !owner.isPet && !owner.isNewPet && !owner.isBot) {
                        dmgLeaderboard.merge(owner.id, actualDamage, Long::sum);
                        if (owner.name != null) {
                            dmgNames.putIfAbsent(owner.id, owner.name);
                        }
                    }
                }
            }
            this.nPoint.subHP(finalDmg);
        }
        return (int) finalDmg;
    }

    public static long applyThanHuyDietShieldBreak(Player plAtt, long rawDamage, long shieldedDamage) {
        if (!hasFullThanHuyDiet(plAtt) || rawDamage <= shieldedDamage) {
            return shieldedDamage;
        }
        long pierced = shieldedDamage + (rawDamage - shieldedDamage) / 2L;
        return Math.max(1L, Math.min(2_147_483_647L, pierced));
    }

    @Override
    public int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        boolean dodged = false;
        boolean justDied = false;
        int finalDamage = 0;

        synchronized (this) {
            if (this.isDie()) {
                return 0;
            }
            if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
                dodged = true;
            } else if (isNrnmCapped(plAtt)) {
                return 1;
            } else {
                finalDamage = applyDamageAndLeaderboard(plAtt, damage);
                justDied = isDie();
            }
        }

        if (dodged) {
            this.chat("Xí hụt");
            return 0;
        }
        if (justDied) {
            this.setDie(plAtt);
            die(plAtt);
        }
        return finalDamage;
    }

    @Override
    public void moveToPlayer(Player pl) {
        if (pl.location != null) {
            moveTo(pl.location.x, pl.location.y);
        }
    }

    @Override
    public void moveTo(int x, int y) {
        byte dir = (byte) (this.location.x - x < 0 ? 1 : -1);
        int distX = Math.abs(this.location.x - x);
        byte move = (byte) (distX > 300 ? Util.nextInt(80, 120) : Util.nextInt(40, 60));
        PlayerService.gI().playerMove(this, this.location.x + (dir == 1 ? move : -move), y + (Util.isTrue(3, 10) ? -50 : 0));
    }

    public void chat(String text) {
        Service.gI().chat(this, text);
    }

    protected boolean chat(int prefix, String textChat) {
        if (prefix == -1) {
            this.chat(textChat);
        } else if (prefix == -2) {
            if (this.zone != null) {
                Player plMap = this.zone.getRandomPlayerInMap();
                if (plMap != null && !plMap.isDie()) {
                    Service.gI().chat(plMap, textChat);
                }
            }
            return true;
        } else if (prefix == -3) {
            if (this.parentBoss != null && !this.parentBoss.isDie()) {
                this.parentBoss.chat(textChat);
            }
        } else if (prefix >= 0) {
            if (this.bossAppearTogether != null
                    && this.currentLevel >= 0
                    && this.currentLevel < this.bossAppearTogether.length
                    && this.bossAppearTogether[this.currentLevel] != null
                    && prefix < this.bossAppearTogether[this.currentLevel].length) {
                Boss boss = this.bossAppearTogether[this.currentLevel][prefix];
                if (boss != null && !boss.isDie()) {
                    boss.chat(textChat);
                }
            } else if (this.parentBoss != null
                    && this.parentBoss.bossAppearTogether != null
                    && this.parentBoss.currentLevel >= 0
                    && this.parentBoss.currentLevel < this.parentBoss.bossAppearTogether.length
                    && this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel] != null
                    && prefix < this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel].length) {
                Boss boss = this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel][prefix];
                if (boss != null && !boss.isDie()) {
                    boss.chat(textChat);
                }
            }
        }
        return true;
    }

    @Override
    public void wakeupAnotherBossWhenAppear() {
        if (this.bossAppearTogether == null
                || this.currentLevel < 0
                || this.currentLevel >= this.bossAppearTogether.length
                || this.bossAppearTogether[this.currentLevel] == null) {
            return;
        }
        for (Boss boss : this.bossAppearTogether[this.currentLevel]) {
            if (boss == null || boss.data == null || boss.data.length == 0) {
                continue;
            }
            int nextLevelBoss = boss.currentLevel + 1;
            if (nextLevelBoss < 0 || nextLevelBoss >= boss.data.length) {
                nextLevelBoss = 0;
            }
            if (boss.data[nextLevelBoss] == null) {
                continue;
            }
            if (boss.data[nextLevelBoss].getTypeAppear() == AppearType.CALL_BY_ANOTHER) {
                if (boss.zone != null) {
                    boss.leaveMap();
                }
            }
            if (boss.data[nextLevelBoss].getTypeAppear() == AppearType.APPEAR_WITH_ANOTHER) {
                if (boss.zone != null) {
                    boss.leaveMap();
                }
                boss.changeStatus(BossStatus.RESPAWN);
            }
        }
    }

    @Override
    public void wakeupAnotherBossWhenDisappear() {
    }

    @Override
    public void autoLeaveMap() {

    }

    public void leaveMapNew() {
        if (this.data != null) {
            this.currentLevel = this.data.length;
        }
        this.changeStatus(BossStatus.LEAVE_MAP);
    }

    public long getRestLeftSeconds() {
        if (this.bossStatus != BossStatus.REST) {
            return 0L;
        }
        long elapsed = (System.currentTimeMillis() - this.lastTimeRest) / 1000L;
        return Math.max(0L, this.secondsRest - elapsed);
    }

    public String getTargetPlayerName() {
        Player p = this.playerTarger;
        return (p != null && p.name != null) ? p.name : "";
    }

    public void forceRespawnNow() {
        synchronized (this) {
            this.prepareBom = false;
            this.bomGeneration++;
        }
        clearDamageLeaderboard();
        try {
            if (this.zone != null) {
                ChangeMapService.gI().exitMap(this);
            }
        } catch (Exception ignored) {
        }
        this.zone = null;
        this.lastZone = null;
        this.currentLevel = -1;
        this.lastTimeRest = 0L;
        this.changeStatus(BossStatus.RESPAWN);
    }

    public void teleportToZone(Zone targetZone) {
        if (targetZone == null) {
            return;
        }
        if (this.zone == null || this.currentLevel < 0 || this.isDie()) {
            if (this.currentLevel < 0 || this.data == null || this.currentLevel >= this.data.length) {
                this.currentLevel = 0;
            }
            this.initBase();
            this.changeToTypePK();
            this.joinMapByZone(targetZone);
            Service.gI().sendFlagBag(this);
            this.changeStatus(BossStatus.ACTIVE);
        } else {
            this.joinMapByZone(targetZone);
            Service.gI().sendFlagBag(this);
            if (this.bossStatus != BossStatus.ACTIVE) {
                this.changeStatus(BossStatus.ACTIVE);
            }
        }
    }

    private static final java.util.concurrent.ScheduledExecutorService BOM_SCHED =
            java.util.concurrent.Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "Boss-Bom-Sched");
                t.setDaemon(true);
                return t;
            });

    @Override
    public void setBom(Player plAtt) {
        boolean started = false;
        long expectedGen = 0L;
        Zone expectedZone = null;
        try {
            synchronized (this) {
                if (prepareBom || this.isDie()) {
                    return;
                }
                prepareBom = true;
                started = true;
                expectedGen = ++bomGeneration;
                expectedZone = this.zone;
                if (this.nPoint != null) {
                    this.nPoint.hp = 1;
                }
            }
            final Player plAttFinal = plAtt;
            final long genSnapshot = expectedGen;
            final Zone zoneSnapshot = expectedZone;
            //gồng tự sát
            Service.gI().chat(Boss.this, "Rồi, rồi, mày xong rồi!");
            Message msg = null;
            try {
                msg = new Message(-45);
                msg.writer().writeByte(7);
                msg.writer().writeInt((int) Boss.this.id);
                msg.writer().writeShort(104);
                msg.writer().writeShort(2000);
                Service.gI().sendMessAllPlayerInMap(Boss.this, msg);
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
            BOM_SCHED.schedule(() -> {
                Zone z = null;
                long dame = 0L;
                boolean shouldExplode = false;
                try {
                    synchronized (Boss.this) {
                        if (!prepareBom || bomGeneration != genSnapshot || Boss.this.isDie()
                                || Boss.this.zone == null || Boss.this.zone != zoneSnapshot) {
                            return;
                        }
                        prepareBom = false;
                        bomGeneration++;
                        z = zoneSnapshot;
                        if (Boss.this.nPoint != null) {
                            dame = Boss.this.nPoint.hpMax;
                            Boss.this.nPoint.hp = 0;
                        }
                        shouldExplode = true;
                    }
                    if (!shouldExplode) {
                        return;
                    }
                    setDie(Boss.this);
                    die(plAttFinal);
                    if (z != null && z.map != null) {
                        for (Mob mob : new java.util.ArrayList<>(z.mobs)) {
                            if (mob != null && !mob.isDie()) {
                                mob.injured(Boss.this, dame, true);
                            }
                        }
                        if (!MapService.gI().isMapOffline(z.map.mapId)) {
                            List<Player> playersMap = new java.util.ArrayList<>(z.getNotBosses());
                            for (int i = playersMap.size() - 1; i >= 0; i--) {
                                Player pl = playersMap.get(i);
                                if (pl != null && !Boss.this.equals(pl)) {
                                    pl.injured(Boss.this, dame, false, false);
                                    PlayerService.gI().sendInfoHpMpMoney(pl);
                                    Service.gI().Send_Info_NV(pl);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    Logger.logException(Boss.class, e);
                } finally {
                    synchronized (Boss.this) {
                        if (bomGeneration == genSnapshot) {
                            prepareBom = false;
                        }
                    }
                }
            }, 2500, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            boolean shouldDie = false;
            if (started) {
                synchronized (this) {
                    if (bomGeneration == expectedGen) {
                        prepareBom = false;
                        bomGeneration++;
                    }
                    if (!this.isDie()) {
                        if (this.nPoint != null) {
                            this.nPoint.hp = 0;
                        }
                        shouldDie = true;
                    }
                }
            }
            if (shouldDie) {
                setDie(this);
                die(plAtt);
            }
        }
    }

}
