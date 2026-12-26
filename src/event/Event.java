package event;

import boss.Boss_Manager.BossManager;
import ievent.IEvent;
import map.service.MapService;
import npc.NpcFactory;
import utils.Logger;

public abstract class Event implements IEvent {

    @Override
    public void init() {
        npc();
        boss();
        itemMap();
        itemBoss();
    }

    @Override
    public void npc() {

    }

    @Override
    public void createNpc(int mapId, int npcId, int x, int y) {
        int[] ov = npc.NpcCoordOverrideManager.getOverride(mapId, npcId);
        if (ov != null) {
            mapId = ov[0];
            x = ov[1];
            y = ov[2];
        }
        map.Map m = MapService.gI().getMapById(mapId);
        if (m == null || m.npcs == null) {
            return;
        }
        synchronized (m.npcs) {
            for (npc.Npc existing : m.npcs) {
                if (existing != null && existing.tempId == npcId) {
                    return;
                }
            }
            npc.Npc created = NpcFactory.createNPC(mapId, 1, x, y, npcId);
            if (created != null) {
                m.npcs.add(created);
            }
        }
    }

    @Override
    public void boss() {

    }

    @Override
    public void createBoss(int bossId, int... total) {
        int len = 1;
        if (total.length > 0) {
            len = total[0];
        }
        try {
            for (int i = 0; i < len; i++) {
                BossManager.gI().createBoss(bossId);
            }
        } catch (Exception e) {
            Logger.error(e + "\n");
        }
    }

    @Override
    public void itemMap() {

    }

    @Override
    public void itemBoss() {

    }
}
