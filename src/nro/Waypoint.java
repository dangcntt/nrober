package nro;

import main.GameCanvas;

public final class Waypoint implements IActionListener {
   public short minX;
   public short minY;
   public short maxX;
   public short maxY;
   public boolean isEnter;
   public boolean isOffline;
   public PopUp popup;
   public int index;
   public int mapNext;

   public Waypoint(short var1, short var2, short var3, short var4, boolean var5, boolean var6, String var7) {
      this.minX = var1;
      this.minY = var2;
      this.maxX = var3;
      this.maxY = var4;
      var7 = Res.changeString(var7);
      this.isEnter = var5;
      this.isOffline = var6;
      if ((TileMap.mapID != 21 && TileMap.mapID != 22 && TileMap.mapID != 23 || this.minX < 0 || this.minX > 24) && ((TileMap.mapID != 0 || Char.myCharz().cgender == 0) && (TileMap.mapID != 7 || Char.myCharz().cgender == 1) && (TileMap.mapID != 14 || Char.myCharz().cgender == 2) || !var6)) {
         if (!TileMap.isInAirMap() && TileMap.mapID != 47) {
            if (!var5 && !var6) {
               this.popup = new PopUp(var7, var1, var2 - 24);
               this.popup.command = new Command((String)null, this, 1, this);
               this.popup.isWayPoint = true;
               this.popup.isPaint = false;
               PopUp.addPopUp(this.popup);
            } else {
               if (TileMap.b()) {
                  this.popup = new PopUp(var7, var1, var2 - 16);
               } else {
                  int var8 = var1 + (var3 - var1) / 2;
                  this.popup = new PopUp(var7, var8, var2 - (var2 != 0 ? 16 : -32));
               }

               this.popup.command = new Command((String)null, this, 2, this);
               this.popup.isWayPoint = true;
               this.popup.isPaint = false;
               PopUp.addPopUp(this.popup);
            }

            TileMap.vGo.addElement(this);
         } else if (var2 <= 150 || !TileMap.isInAirMap()) {
            this.popup = new PopUp(var7, var1 + (var3 - var1) / 2, var4 - (var1 > 100 ? 24 : 48));
            this.popup.command = new Command((String)null, this, 1, this);
            this.popup.isWayPoint = true;
            this.popup.isPaint = false;
            PopUp.addPopUp(this.popup);
            TileMap.vGo.addElement(this);
         }
      }

   }

   public void perform(int var1, Object var2) {
      switch (var1) {
         case 1:
            var1 = (this.minX + this.maxX) / 2;
            int var4 = this.maxY;
            if (this.maxY > this.minY + 24) {
               var4 = (this.minY + this.maxY) / 2;
            }

            GameScr.gI().auto = 0;
            Char.myCharz().currentMovePoint = new MovePoint(var1, var4);
            Char.myCharz().cdir = Char.myCharz().cx - Char.myCharz().currentMovePoint.xEnd > 0 ? -1 : 1;
            Service.gI().charMove();
            return;
         case 2:
            GameScr.gI().auto = 0;
            if (Char.myCharz().i() != null) {
               Service.gI().charMove();
               InfoDlg.a();
               Service.gI().getMapOffline();
               Char.ischangingMap = true;
               return;
            } else if (Char.myCharz().j() != null) {
               Service.gI().charMove();
               Service.gI().requestChangeMap();
               Char.isLockKey = true;
               Char.ischangingMap = true;
               GameCanvas.clearKeyHold();
               GameCanvas.clearKeyPressed();
               InfoDlg.a();
               return;
            } else {
               var1 = (this.minX + this.maxX) / 2;
               short var3 = this.maxY;
               Char.myCharz().currentMovePoint = new MovePoint(var1, var3);
               Char.myCharz().cdir = Char.myCharz().cx - Char.myCharz().currentMovePoint.xEnd > 0 ? -1 : 1;
               Char.myCharz().endMovePointCommand = new Command((String)null, this, 2, (Object)null);
            }
         default:
      }
   }

   public Waypoint(int mapNext, int index) {
      this.mapNext = mapNext;
      this.index = index;
   }
}
