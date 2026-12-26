package map.service;

import consts.ConstNpc;
import consts.ConstTask;
import npc.Npc;
import player.Player;
import server.Manager;
import services.TaskService;
import java.util.ArrayList;
import java.util.List;

public class NpcManager {

    public static Npc getByIdAndMap(int id, int mapId) {
        if (Manager.NPCS == null) {
            return null;
        }
        for (Npc npc : Manager.NPCS) {
            if (npc != null && npc.tempId == id && npc.mapId == mapId) {
                return npc;
            }
        }
        return null;
    }

    public static Npc getNpc(byte tempId) {
        if (Manager.NPCS == null) {
            return null;
        }
        for (Npc npc : Manager.NPCS) {
            if (npc != null && npc.tempId == tempId) {
                return npc;
            }
        }
        return null;
    }

    public static List<Npc> getNpcsByMapPlayer(Player player) {
    List<Npc> list = new ArrayList<>();
    if (player != null && player.zone != null && player.zone.map != null && player.zone.map.npcs != null) {
        for (Npc npc : player.zone.map.npcs) {
            if (npc == null) {
                continue;
            }
            // Điều kiện loại trừ NPC QUẢ TRỨNG
            if (npc.tempId == ConstNpc.QUA_TRUNG && player.mabuEgg == null && player.zone.map.mapId == (21 + player.gender)) {
                continue;
            } 
            // Điều kiện loại trừ NPC dưa hấu
            if (npc.tempId == ConstNpc.DUA_HAU && player.DuaHauEgg == null && player.zone.map.mapId == (21 + player.gender)) {
                continue;
            } 
            // Điều kiện loại trừ NPC CALICK dựa vào nhiệm vụ
            else if (npc.tempId == ConstNpc.CALICK && TaskService.gI().getIdTask(player) < ConstTask.TASK_21_0) {
                continue;
            } 
            // Điều kiện loại trừ NPC QUOC_VUONG nếu sức mạnh của người chơi nhỏ hơn 17 tỷ
            else if (npc.tempId == ConstNpc.QUOC_VUONG && (player.nPoint == null || player.nPoint.power < 17000000000L)) {
                continue;
            }
            // Ẩn động NPC sự kiện khi cờ tương ứng đang tắt
            else if (npc.tempId == ConstNpc.HUNG_VUONG && !event.EventManager.HUNG_VUONG) {
                continue;
            }
            else if (npc.tempId == ConstNpc.NOI_BANH
                    && !event.EventManager.HUNG_VUONG && !event.EventManager.TRUNG_THU) {
                continue;
            }
            else if ((npc.tempId == ConstNpc.TRUNG_THU || npc.tempId == ConstNpc.THO_DAI_CA)
                    && !event.EventManager.TRUNG_THU) {
                continue;
            }
            else if (npc.tempId == ConstNpc.XE_NUOC_MIA && !event.EventManager.SUMMER_EVENT) {
                continue;
            }
            else if (npc.tempId == ConstNpc.DUONG_TANG
                    && (player.zone.map.mapId == 0 || player.zone.map.mapId == 5)
                    && !event.EventManager.LUNNAR_NEW_YEAR) {
                continue;
            }
            else if ((npc.tempId == ConstNpc.ONG_GIA_NOEL || npc.tempId == ConstNpc.CAY_THONG_NOEL)
                    && !event.EventManager.CHRISTMAS) {
                continue;
            }
            else if (npc.tempId == ConstNpc.EVENT
                    && !event.EventManager.HALLOWEEN
                    && !event.EventManager.INTERNATIONAL_WOMANS_DAY
                    && !event.EventManager.VALENTINE_EVENT) {
                continue;
            }
            list.add(npc);
        }
    }
    return list;
}

}
