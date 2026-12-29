package mod.Xmap;

import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.CollectionsLib.HashMap;
import nro.Char;

public class XmapData {

   public static int[] idMapsHome = new int[]{21, 22, 23};
   public static int[] idMapsNamek = new int[]{43, 22, 7, 8, 9, 11, 12, 13, 10, 31, 32, 33, 34, 43, 25};
   public static int[] idMapsXayda = new int[]{44, 23, 14, 15, 16, 17, 18, 20, 19, 35, 36, 37, 38, 52, 44, 26, 84, 113, 127, 129};
   public static int[] idMapsTraiDat = new int[]{42, 21, 0, 1, 2, 3, 4, 5, 6, 27, 28, 29, 30, 47, 42, 24, 53, 58, 59, 60, 61, 62, 55, 56, 54, 57};
   public static int[] idMapsTuongLai = new int[]{102, 92, 93, 94, 96, 97, 98, 99, 100, 103};
   public static int[] idMapsCold = new int[]{109, 108, 107, 110, 106, 105};
   public static int[] idMapsNappa = new int[]{68, 69, 70, 71, 72, 64, 65, 63, 66, 67, 73, 74, 75, 76, 77, 81, 82, 83, 79, 80, 131, 132, 133};
   public static int[] idMapsThapleo = new int[]{46, 45, 48, 50, 154, 155, 166};
   public static int[] idMapsManhVoBT = new int[]{153, 156, 157, 158, 159};
   public static int[] idMapsKhiGas = new int[]{149, 147, 152, 151, 148};
   public static int[] idMapsThanHuyDiet = new int[]{154, 155, 145};
   public static int[] idMapsPhongTN = new int[]{166, 165, 153, 183, 184, 185};
   public static int[] idMapsVuTru6 = new int[]{193, 197, 200, 195, 196};
   public static int[] idMapsHanhTinhTV = new int[]{160, 161, 162, 163};
   public static int[] idMapsThapVoTan = new int[]{167, 169, 170, 171, 172, 173};
   public static int[] idMapsBangChien = new int[]{186, 187, 188};

   public static class PlanetEntry {
      public String name;
      public int[] maps;

      public PlanetEntry(String name, int[] maps) {
         this.name = name;
         this.maps = maps;
      }
   }

   public static ArrayList planetList;
   public static HashMap linkMaps;

   public static void LoadData() {
      linkMaps = new HashMap();
      planetList = new ArrayList();

      loadLinkMaps();
      loadNPCLinkMaps();
      loadPlanetList();
   }

   private static void loadLinkMaps() {
      addLinkMaps(new int[]{0, 21});
      addLinkMaps(new int[]{1, 47});
      addLinkMaps(new int[]{47, 111});
      addLinkMaps(new int[]{2, 24});
      addLinkMaps(new int[]{5, 29});
      addLinkMaps(new int[]{7, 22});
      addLinkMaps(new int[]{9, 25});
      addLinkMaps(new int[]{13, 33});
      addLinkMaps(new int[]{14, 23});
      addLinkMaps(new int[]{16, 26});
      addLinkMaps(new int[]{20, 37});
      addLinkMaps(new int[]{39, 21});
      addLinkMaps(new int[]{40, 22});
      addLinkMaps(new int[]{41, 23});
      addLinkMaps(new int[]{109, 105});
      addLinkMaps(new int[]{109, 106});
      addLinkMaps(new int[]{106, 107});
      addLinkMaps(new int[]{108, 105});
      addLinkMaps(new int[]{80, 105});
      addLinkMaps(new int[]{3, 27, 28, 29, 30});
      addLinkMaps(new int[]{11, 31, 32, 33, 34});
      addLinkMaps(new int[]{17, 35, 36, 37, 38});
      addLinkMaps(new int[]{109, 108, 107, 110, 106});
      addLinkMaps(new int[]{47, 46, 45, 48});
      addLinkMaps(new int[]{131, 132, 133});
      addLinkMaps(new int[]{42, 0, 1, 2, 3, 4, 5, 6});
      addLinkMaps(new int[]{43, 7, 8, 9, 11, 12, 13, 10});
      addLinkMaps(new int[]{52, 44, 14, 15, 16, 17, 18, 20, 19});
      addLinkMaps(new int[]{53, 58, 59, 60, 61, 62, 55, 56, 54, 57});
      addLinkMaps(new int[]{68, 69, 70, 71, 72, 64, 65, 63, 66, 67, 73, 74, 75, 76, 77, 81, 82, 83, 79, 80});
      addLinkMaps(new int[]{102, 92, 93, 94, 96, 97, 98, 99, 100, 103});
      addLinkMaps(new int[]{153, 156, 157, 158, 159});
      addLinkMaps(new int[]{46, 45, 48, 50, 154, 155, 166});
      addLinkMaps(new int[]{149, 147, 152, 151, 148});
      addLinkMaps(new int[]{139, 140});
      addLinkMaps(new int[]{160, 161, 162, 163});
      addLinkMaps(new int[]{84, 104});
      addLinkMaps(new int[]{183, 184, 185});
      addLinkMaps(new int[]{193, 197, 200});
      addLinkMaps(new int[]{195, 196});
   }

   private static void loadNPCLinkMaps() {
      addNPCLinkMap(19, 68, 12, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(19, 109, 12, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(19, 109, 12, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(24, 25, 10, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(24, 26, 10, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(24, 84, 10, 2, -1, -1, false, -1, -1);
      addNPCLinkMap(25, 24, 11, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(25, 26, 11, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(25, 84, 11, 2, -1, -1, false, -1, -1);
      addNPCLinkMap(26, 24, 12, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(26, 25, 12, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(26, 84, 12, 2, -1, -1, false, -1, -1);
      addNPCLinkMap(27, 102, 38, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(27, 53, 25, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(28, 102, 38, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(29, 102, 38, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(45, 48, 19, 3, -1, -1, false, -1, -1);
      addNPCLinkMap(52, 127, 44, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(52, 129, 23, 2, -1, -1, false, -1, -1);
      addNPCLinkMap(52, 113, 23, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(68, 19, 12, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(80, 131, 60, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(102, 27, 38, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(113, 52, 22, 4, -1, -1, false, -1, -1);
      addNPCLinkMap(127, 52, 44, 2, -1, -1, false, -1, -1);
      addNPCLinkMap(129, 52, 23, 3, -1, -1, false, -1, -1);
      addNPCLinkMap(131, 80, 60, 1, -1, -1, false, -1, -1);
      addNPCLinkMapByName(5, 153, 13, "Nói chuyện", "Về khu vực bang");
      addNPCLinkMapByName(153, 156, 47, "OK", null);
      addNPCLinkMap(48, 50, 20, 3, 1, -1, false, -1, -1);
      addNPCLinkMap(50, 154, 44, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(154, 155, 44, 1, -1, -1, false, -1, -1);
      addNPCLinkMap(50, 48, 44, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(48, 45, 20, 3, 0, -1, false, -1, -1);
      addNPCLinkMap(154, 50, 55, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(155, 154, 44, 0, -1, -1, false, -1, -1);
      addNPCLinkMapByName(153, 5, 10, "Đảo Kame", null);
      addNPCLinkMap(155, 166, -1, -1, -1, -1, true, 1400, 600);
      addNPCLinkMap(46, 47, -1, -1, -1, -1, true, 80, 700);
      addNPCLinkMap(45, 46, -1, -1, -1, -1, true, 80, 700);
      addNPCLinkMap(46, 45, -1, -1, -1, -1, true, 380, 90);
      addNPCLinkMap(0, 149, 67, 3, 0, -1, false, -1, -1);
      addNPCLinkMap(24, 139, 63, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(139, 24, 63, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(84, 26, 10, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(84, 25, 10, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(84, 24, 10, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(126, 19, 53, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(19, 126, 53, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(52, 181, 44, 1, 0, -1, false, -1, -1);
      addNPCLinkMap(181, 52, 44, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(0, 145, 60, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(20, 166, 83, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(166, 20, 83, 0, -1, -1, false, -1, -1);
      addNPCLinkMap(5, 153, 13, 0, 2, -1, false, -1, -1);
      addNPCLinkMap(153, 183, 47, 4, -1, -1, false, -1, -1);
      addNPCLinkMap(52, 165, 44, 1, 0, -1, false, -1, -1);
      addNPCLinkMapByName(0, 193, 60, "Vũ Trụ 6", null);
      addNPCLinkMapByName(0, 195, 60, "Địa Ngục", null);
      addNPCLinkMapByName(154, 193, 56, "Vũ Trụ 6", null);
      addNPCLinkMapByName(154, 195, 56, "Địa Ngục", null);
      addNPCLinkMap(193, 154, -1, -1, -1, -1, false, -1, -1);
      addNPCLinkMap(195, 154, -1, -1, -1, -1, false, -1, -1);

      Integer key999 = new Integer(999);
      if (linkMaps.containsKey(key999)) {
         linkMaps.remove(key999);
      }
      ArrayList list999 = new ArrayList();
      try {
         list999.add(new NextMap(24 + Char.myCharz().cgender, 10, 0, -1, -1, false, -1, -1));
      } catch (Exception e) {
         list999.add(new NextMap(24, 10, 0, -1, -1, false, -1, -1));
      }
      linkMaps.put(key999, list999);
   }

   private static void loadPlanetList() {
      planetList.add(new PlanetEntry("Về nhà", idMapsHome));
      planetList.add(new PlanetEntry("Trái đất", idMapsTraiDat));
      planetList.add(new PlanetEntry("Namek", idMapsNamek));
      planetList.add(new PlanetEntry("Xayda", idMapsXayda));
      planetList.add(new PlanetEntry("Fide", idMapsNappa));
      planetList.add(new PlanetEntry("Tương lai", idMapsTuongLai));
      planetList.add(new PlanetEntry("Cold", idMapsCold));
      planetList.add(new PlanetEntry("Tháp leo", idMapsThapleo));
      planetList.add(new PlanetEntry("Khu vực bang", idMapsManhVoBT));
      planetList.add(new PlanetEntry("Khi Gas", idMapsKhiGas));
      planetList.add(new PlanetEntry("Thần Hủy Diệt", idMapsThanHuyDiet));
      planetList.add(new PlanetEntry("Phòng TN & Bang", idMapsPhongTN));
      planetList.add(new PlanetEntry("Vũ Trụ 6 & Ma Giới", idMapsVuTru6));
      planetList.add(new PlanetEntry("Hành tinh Thực Vật", idMapsHanhTinhTV));
      planetList.add(new PlanetEntry("Tháp Vô Tận", idMapsThapVoTan));
      planetList.add(new PlanetEntry("Bang Chiến", idMapsBangChien));
   }

   private static void addLinkMaps(int[] link) {
      for (int i = 0; i < link.length; i++) {
         Integer key = new Integer(link[i]);
         if (!linkMaps.containsKey(key)) {
            linkMaps.put(key, new ArrayList());
         }
         ArrayList list = (ArrayList) linkMaps.get(key);
         if (i != 0) {
            list.add(new NextMap(link[i - 1], -1, -1, -1, -1, false, -1, -1));
         }
         if (i != link.length - 1) {
            list.add(new NextMap(link[i + 1], -1, -1, -1, -1, false, -1, -1));
         }
      }
   }

   private static void addNPCLinkMapByName(int currentMapID, int nextMapID, int npcID, String selectName, String selectName2) {
      Integer key = new Integer(currentMapID);
      if (!linkMaps.containsKey(key)) {
         linkMaps.put(key, new ArrayList());
      }
      ArrayList list = (ArrayList) linkMaps.get(key);
      list.add(new NextMap(nextMapID, npcID, selectName, selectName2, null, false, -1, -1));
   }

   private static void addNPCLinkMap(int currentMapID, int nextMapID, int npcID, int select, int select2, int select3, boolean walk, int x, int y) {
      Integer key = new Integer(currentMapID);
      if (!linkMaps.containsKey(key)) {
         linkMaps.put(key, new ArrayList());
      }
      ArrayList list = (ArrayList) linkMaps.get(key);
      list.add(new NextMap(nextMapID, npcID, select, select2, select3, walk, x, y));
   }

   public static boolean isHomeMap(int mapId) {
      for (int i = 0; i < idMapsHome.length; i++) {
         if (mapId == idMapsHome[i]) {
            return true;
         }
      }
      return false;
   }

   public static boolean isHomeArray(int[] array) {
      if (array == null || array.length != 3) return false;
      return array[0] == 21 && array[1] == 22 && array[2] == 23;
   }

   public static boolean isFutureMap(int mapID) {
      for (int i = 0; i < idMapsTuongLai.length; i++) {
         if (idMapsTuongLai[i] == mapID) {
            return true;
         }
      }
      return false;
   }

   public static boolean isNRDMap(int mapID) {
      return mapID >= 85 && mapID <= 91;
   }
}