package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import mod.Auto.Modules.AutoTrain;
import mod.Auto.Modules.AutoTrainNewAccount;
import mod.Auto.Modules.GraphicsReducer;

public class Mob implements IMapObject {
   public static MobTemplate[] arrMobTemplate;
   boolean changBody;
   short smallBody;
   public boolean f;
   public boolean g = false;
   public int h;
   public long i;
   public int j;
   public int hp;
   public int maxHp;
   public int x;
   public int y;
   public int dir = 1;
   private int a = 1;
   public int status;
   public int q;
   public int r;
   public int s;
   public int xFirst;
   public int yFirst;
   public int v;
   public int w;
   public int timeStatus;
   public int mobId;
   public boolean isDontMove;
   public boolean isIce;
   public boolean isWind;
   private boolean isDie;
   private MyVector ad = new MyVector("vMobMove");
   public int templateId;
   public Char D;
   public int dame;
   public int F;
   public int sys;
   public byte levelBoss;
   public boolean isBoss;
   public boolean isMobMe;
   public static MyVector K = new MyVector("lastMob");
   public static MyVector newMob = new MyVector("newMob");
   public boolean M = false;
   public int N;
   public int O;
   public int xSd;
   public int ySd;
   private boolean ae;
   private int af;
   private boolean ag = true;
   private int ah;
   private int ai;
   public static Image imgHP = mSystem.load("/mainImage/myTexture2dmobHP.png");
   private boolean aj;
   private int ak;
   private int al;
   private int am;
   public int S;
   public boolean isBusyAttackSomeOne = true;
   private int[] stand = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1};
   private int[] move = new int[]{1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2};
   private int[] moveFast = new int[]{1, 1, 2, 2, 3, 3, 2};
   private int[] attack1 = new int[]{4, 5, 6};
   private int[] attack2 = new int[]{7, 8, 9};
   private int[] as = new int[1];
   public int U = 24;
   public int V = 100;
   public int W = 100;
   public Image X;
   private int at = 0;
   public boolean Y = false;
   public Char Z;
   public boolean isDisable;
   private Mob au;
   private int av;
   public boolean ab;
   public boolean ac;
   private int[][] aw;
   private boolean isFire;

   public final boolean isBigBoss() {
      return this instanceof BachTuoc || this instanceof BigBoss2 || this instanceof BigBoss || this instanceof NewBoss;
   }

   public Mob() {
      byte[] var10000 = new byte[]{-1, 1};
      this.isDisable = false;
      this.aw = new int[][]{{0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}};
      this.isFire = true;
   }

   public void getData() {
      if (arrMobTemplate[this.templateId].data == null) {
         arrMobTemplate[this.templateId].data = new EffectData();
         String var1 = "/Mob/" + this.templateId;
         if ("".getClass().getResourceAsStream(var1) != null) {
            arrMobTemplate[this.templateId].data.a(var1 + "/data");
            arrMobTemplate[this.templateId].data.a = mSystem.load(var1 + "/img.png");
         } else {
            Service.gI().h(this.templateId);
         }

         if (K.size() > 15) {
            arrMobTemplate[Integer.parseInt((String)K.elementAt(0))].data = null;
            K.removeElementAt(0);
         }

         K.addElement(String.valueOf(this.templateId));
      } else {
         this.v = arrMobTemplate[this.templateId].data.f;
         this.w = arrMobTemplate[this.templateId].data.g;
      }

   }

   public void setBody(short id) {
      this.changBody = true;
      this.smallBody = id;
   }

   public void clearBody() {
      this.changBody = false;
   }

   public Mob(int mobId, boolean isDisable, boolean isDontMove, boolean isFire, boolean isIce, boolean isWind, int templateId, int sys, int hp, byte level, int maxp, short pointx, short pointy, byte status, byte levelBoss) {
      byte[] var10000 = new byte[]{-1, 1};
      this.isDisable = isDisable;
      this.aw = new int[][]{{0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}, {0, 0, 0, 0, 1, 1, 1, 1}};
      this.isFire = isFire;
      this.isDontMove = isDontMove;
      this.isIce = isIce;
      this.isWind = isWind;
      this.sys = sys;
      this.mobId = mobId;
      this.templateId = templateId;
      this.hp = hp;
      this.xFirst = this.x = pointx;
      this.yFirst = this.y = pointy;
      this.status = status;
      if (templateId != 70) {
         checkData();
         this.getData();
      }

      if (!a(String.valueOf(templateId))) {
         newMob.addElement(String.valueOf(templateId));
      }

      this.maxHp = maxp;
      this.levelBoss = levelBoss;
      this.updateHp_bar();
      this.isDie = false;
      this.xSd = pointx;
      this.ySd = pointy;
      if (this.isNewModStand()) {
         this.stand = new int[]{0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2};
         this.move = new int[]{0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2};
         this.moveFast = new int[]{0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2};
         this.attack1 = new int[]{3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5};
         this.attack2 = new int[]{3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5};
      } else if (this.isNewMod()) {
         this.stand = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1};
         this.move = new int[]{1, 1, 1, 1, 2, 2, 2, 2, 1, 1, 1, 1, 3, 3, 3, 3};
         this.moveFast = new int[]{1, 1, 2, 2, 1, 1, 3, 3};
         this.attack1 = new int[]{4, 4, 4, 5, 5, 5, 6, 6, 6, 6, 6};
         this.attack2 = new int[]{7, 7, 7, 8, 8, 8, 9, 9, 9, 9, 9};
      } else if (this.isSpecial()) {
         this.stand = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1};
         this.move = new int[]{2, 2, 3, 3, 2, 2, 4, 4, 2, 2, 3, 3, 2, 2, 4, 4};
         this.moveFast = new int[]{2, 2, 3, 3, 2, 2, 4, 4};
         this.attack1 = new int[]{5, 6, 7, 8, 9, 10, 11, 12};
         this.attack2 = new int[]{5, 12, 13, 14};
      } else {
         this.stand = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1};
         this.move = new int[]{1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2};
         this.moveFast = new int[]{1, 1, 2, 2, 3, 3, 2};
         this.attack1 = new int[]{4, 5, 6};
         this.attack2 = new int[]{7, 8, 9};
      }

      Res.outz("MOB ID= " + mobId);
   }

   private static boolean a(String var0) {
      for(int var1 = 0; var1 < newMob.size(); ++var1) {
         if (((String)newMob.elementAt(var1)).equals(var0)) {
            return true;
         }
      }

      return false;
   }

   private static void checkData() {
      int var0 = 0;

      int var1;
      for(var1 = 0; var1 < arrMobTemplate.length; ++var1) {
         if (arrMobTemplate[var1].data != null) {
            ++var0;
         }
      }

      if (var0 >= 10) {
         for(var1 = 0; var1 < arrMobTemplate.length; ++var1) {
            if (arrMobTemplate[var1].data != null && var0 > 5) {
               arrMobTemplate[var1].data = null;
            }
         }
      }

   }

   public void a(int[] var1) {
      if (this.ah > var1.length - 1) {
         this.ah = 0;
      }

      this.ai = var1[this.ah];
      ++this.ah;
   }

   public void updateSuperEff() {
      if (this.S == 0 && GameCanvas.gameTick % 25 == 0) {
         ServerEffect.addServerEffect(114, (Mob)this, 1);
      }

      if (this.S == 1 && GameCanvas.gameTick % 4 == 0) {
         ServerEffect.addServerEffect(132, (Mob)this, 1);
      }

      if (this.S == 2 && GameCanvas.gameTick % 7 == 0) {
         ServerEffect.addServerEffect(131, (Mob)this, 1);
      }

   }

   public void update() {
      if (!this.M) {
         this.B();
         if (this.ab && GameCanvas.gameTick % 5 == 0) {
            ServerEffect.addServerEffect(113, this.x, this.y, 1);
         }

         if (this.ac && GameCanvas.gameTick % 10 == 0) {
            EffecMn.addEff(new Effect(41, this.x, this.y, 3, 1, 1));
         }

         int var1;
         if (!GameCanvas.lowGraphic && this.status != 1 && this.status != 0 && !GameCanvas.lowGraphic && GameCanvas.gameTick % (15 + (this.mobId << 1)) == 0) {
            Char var4;
            for(var1 = 0; var1 < GameScr.vCharInMap.size(); ++var1) {
               if ((var4 = (Char)GameScr.vCharInMap.elementAt(var1)) != null && var4.isFlyAndCharge && var4.as == 32) {
                  Char var3;
                  (var3 = new Char()).cx = var4.cx;
                  var3.cy = var4.cy - var4.ch;
                  if (var4.cgender == 0) {
                     MonsterDart.addMonsterDart(this.x + this.dir * this.v, this.y, this.checkIsBoss(), -100, -100, var3, 25);
                  }
               }
            }

            if (Char.myCharz().isFlyAndCharge && Char.myCharz().as == 32) {
               (var4 = new Char()).cx = Char.myCharz().cx;
               var4.cy = Char.myCharz().cy - Char.myCharz().ch;
               if (Char.myCharz().cgender == 0) {
                  MonsterDart.addMonsterDart(this.x + this.dir * this.v, this.y, this.checkIsBoss(), -100, -100, var4, 25);
               }
            }
         }

         if (this.j != 0 && GameCanvas.gameTick % 5 == 0) {
            EffecMn.addEff(new Effect(this.j, this.x, this.y + 24, 3, 5, 1));
         }

         if (this.g) {
            if (GameCanvas.gameTick % 5 == 0) {
               ServerEffect.addServerEffect(113, this.x, this.y, 1);
            }

            long var5;
            if ((var5 = System.currentTimeMillis()) - this.i >= 1000L) {
               --this.h;
               this.i = var5;
               if (this.h < 0) {
                  this.g = false;
                  this.h = 0;
               }
            }

            if (this.F()) {
               this.ai = this.as[GameCanvas.gameTick % this.as.length];
            } else if (this.isNewModStand()) {
               this.ai = this.attack1[GameCanvas.gameTick % this.attack1.length];
            } else if (this.isNewMod()) {
               if (GameCanvas.gameTick % 20 > 5) {
                  this.ai = 11;
               } else {
                  this.ai = 10;
               }
            } else if (this.isSpecial()) {
               if (GameCanvas.gameTick % 20 > 5) {
                  this.ai = 1;
               } else {
                  this.ai = 15;
               }
            } else if (GameCanvas.gameTick % 20 > 5) {
               this.ai = 11;
            } else {
               this.ai = 10;
            }
         }

         if (this.i()) {
            if (this.ag) {
               Mob var6 = this;
               byte var7 = TileMap.size;
               this.xSd = this.x;
               this.af = 0;
               if (this.ySd > 0 && !TileMap.tileTypeAt(this.xSd, this.ySd, 2)) {
                  if (TileMap.tileTypeAt(this.xSd / var7, this.ySd / var7) == 0) {
                     this.ae = true;
                  } else if (TileMap.tileTypeAt(this.xSd / var7, this.ySd / var7) != 0 && !TileMap.tileTypeAt(this.xSd, this.ySd, 2)) {
                     this.xSd = this.x;
                     this.ySd = this.y;
                     this.ae = false;
                  }

                  while(var6.ae && var6.af < 10) {
                     ++var6.af;
                     var6.ySd += 24;
                     if (TileMap.tileTypeAt(var6.xSd, var6.ySd, 2)) {
                        if (var6.ySd % 24 != 0) {
                           var6.ySd %= 24;
                        }
                        break;
                     }
                  }
               }
            }

            if (this.ad != null || arrMobTemplate[this.templateId].rangeMove == 0) {
               if (this.status != 3 && this.isBusyAttackSomeOne) {
                  if (this.D != null) {
                     this.D.doInjure(this.dame, this.F, false, true);
                  } else if (this.au != null) {
                     this.au.d();
                  }

                  this.isBusyAttackSomeOne = false;
               }

               if (this.levelBoss > 0) {
                  this.updateSuperEff();
               }

               switch (this.status) {
                  case 1:
                     this.isDontMove = false;
                     this.isIce = false;
                     this.isWind = false;
                     this.y += this.q;
                     if (GameCanvas.gameTick % 2 == 0) {
                        if (this.r > 1) {
                           --this.r;
                        } else if (this.r < -1) {
                           ++this.r;
                        }
                     }

                     this.x += this.r;
                     if (this.F()) {
                        this.ai = this.as[GameCanvas.gameTick % this.as.length];
                     } else if (this.isNewModStand()) {
                        this.ai = this.attack1[GameCanvas.gameTick % this.attack1.length];
                     } else if (!this.isNewMod() && this.isSpecial()) {
                        this.ai = 15;
                     } else {
                        this.ai = 11;
                     }

                     if (this.isDie) {
                        this.isDie = false;
                        if (this.isMobMe) {
                           for(var1 = 0; var1 < GameScr.vMob.size(); ++var1) {
                              if (((Mob)GameScr.vMob.elementAt(var1)).mobId == this.mobId) {
                                 GameScr.vMob.removeElementAt(var1);
                              }
                           }
                        }

                        this.q = 0;
                        this.r = 0;
                        this.x = this.xFirst;
                        this.y = this.yFirst;
                        this.hp = this.getTemplate().hp;
                        this.status = 0;
                        this.timeStatus = 0;
                        return;
                     }

                     if ((TileMap.tileTypeAtPixel(this.x, this.y) & 2) == 2) {
                        this.q = this.q > 4 ? -4 : -this.q;
                        if (this.s == 0) {
                           this.s = 16;
                        }
                     } else {
                        ++this.q;
                     }

                     if (this.s > 0) {
                        --this.s;
                        if (this.s == 0) {
                           this.isDie = true;
                           return;
                        }
                     }
                     break;
                  case 2:
                     if (this.j != 0) {
                        return;
                     }

                     if (this.g) {
                        return;
                     }

                     if (this.ab) {
                        return;
                     }

                     if (this.ac) {
                        return;
                     }

                     this.timeStatus = 0;
                     this.a(this.stand);
                     switch (arrMobTemplate[this.templateId].type) {
                        case 0:
                        case 1:
                        case 2:
                        case 3:
                           ++this.q;
                           if (this.q > 10 + this.mobId % 10 && (this.D == null || Res.g(this.D.cx - this.x) > 80) && (this.au == null || Res.g(this.au.x - this.x) > 80)) {
                              this.status = 5;
                           }
                           break;
                        case 4:
                        case 5:
                           ++this.q;
                           if (this.q > this.mobId % 3 && (this.D == null || Res.g(this.D.cx - this.x) > 80) && (this.au == null || Res.g(this.au.x - this.x) > 80)) {
                              this.status = 5;
                           }
                     }

                     if (this.D != null && GameCanvas.gameTick % (10 + this.q % 20) == 0) {
                        if (this.D.cx > this.x) {
                           this.dir = 1;
                        } else {
                           this.dir = -1;
                        }
                     } else if (this.au != null && GameCanvas.gameTick % (10 + this.q % 20) == 0) {
                        if (this.au.x > this.x) {
                           this.dir = 1;
                        } else {
                           this.dir = -1;
                        }
                     }

                     if (this.av > 0) {
                        --this.av;
                        this.status = 2;
                     }

                     return;
                  case 3:
                     if (this.j != 0) {
                        return;
                     }

                     if (this.ab) {
                        return;
                     }

                     if (this.ac) {
                        return;
                     }

                     if (this.g) {
                        return;
                     }

                     this.f();
                     return;
                  case 4:
                     if (this.j != 0) {
                        return;
                     }

                     if (this.ab) {
                        return;
                     }

                     if (this.ac) {
                        return;
                     }

                     if (this.g) {
                        return;
                     }

                     this.timeStatus = 0;
                     ++this.q;
                     if (this.q > 40 + this.mobId % 5) {
                        this.y -= 2;
                        this.status = 5;
                        this.q = 0;
                        return;
                     }
                     break;
                  case 5:
                     if (this.j != 0) {
                        return;
                     } else if (this.ab) {
                        return;
                     } else if (this.ac) {
                        return;
                     } else if (this.g) {
                        if (arrMobTemplate[this.templateId].type == 4) {
                           ++this.am;
                           ++this.ak;
                           this.al += !this.aj ? 1 : -1;
                           if (this.ak == 10) {
                              this.ak = 0;
                              this.aj = !this.aj;
                           }
                        }

                        return;
                     } else {
                        this.timeStatus = 0;
                        this.g();
                        return;
                     }
                  case 6:
                     this.timeStatus = 0;
                     ++this.q;
                     this.y += this.q;
                     if (this.y >= this.yFirst) {
                        this.y = this.yFirst;
                        this.q = 0;
                        this.status = 5;
                        return;
                     }
                     break;
                  case 7:
                     if (!this.isBusyAttackSomeOne && GameCanvas.gameTick % 4 == 0) {
                        if (this.F()) {
                           this.ai = this.as[GameCanvas.gameTick % this.as.length];
                        } else if (this.isNewModStand()) {
                           this.ai = this.attack1[GameCanvas.gameTick % this.attack1.length];
                        } else if (this.isNewMod()) {
                           if (this.ai != 10) {
                              this.ai = 10;
                           } else {
                              this.ai = 11;
                           }
                        } else if (this.isSpecial()) {
                           if (this.ai != 1) {
                              this.ai = 1;
                           } else {
                              this.ai = 15;
                           }
                        } else if (this.ai != 10) {
                           this.ai = 10;
                        } else {
                           this.ai = 11;
                        }
                     }

                     --this.timeStatus;
                     if (this.timeStatus <= 0 && (this.F() || this.isNewModStand() || this.isNewMod() && this.ai == 11 || this.isSpecial() && this.ai == 15 || this.templateId < 58 && this.ai == 11)) {
                        if ((this.Z == null || !this.isDisable) && this.hp != 0) {
                           this.status = 5;
                           if (this.Z != null) {
                              this.dir = -this.Z.cdir;
                              if (Res.g(this.x - this.Z.cx) < 24) {
                                 this.status = 2;
                              }
                           }

                           this.q = this.r = this.s = 0;
                           this.timeStatus = 0;
                        } else {
                           this.status = 1;
                           this.r = this.Z.cdir << 1;
                           this.q = -3;
                           this.s = 0;
                        }

                        this.Z = null;
                        return;
                     }

                     if (arrMobTemplate[this.templateId].type != 0 && this.Z != null) {
                        int var8 = -this.Z.cdir << 1;
                        if (this.x > this.xFirst - arrMobTemplate[this.templateId].rangeMove && this.x < this.xFirst + arrMobTemplate[this.templateId].rangeMove) {
                           this.x -= var8;
                        }
                     }
               }
            }
         }
      }

   }

   public void d() {
      if (!AutoTrain.gI().isTrain && !AutoTrainNewAccount.isEnabled) {
         if (this.hp > 0 && this.status != 3 && this.status != 7) {
            this.timeStatus = 4;
            this.status = 7;
            if (this.getTemplate().type != 0 && Res.g(this.x - this.xFirst) < 30) {
               this.x -= 10 * this.dir;
            }
         }

      }
   }

   public static BigBoss getBigBoss() {
      for(int var0 = 0; var0 < GameScr.vMob.size(); ++var0) {
         Mob var1;
         if ((var1 = (Mob)GameScr.vMob.elementAt(var0)) instanceof BigBoss) {
            return (BigBoss)var1;
         }
      }

      return null;
   }

   public static BigBoss2 x() {
      for(int var0 = 0; var0 < GameScr.vMob.size(); ++var0) {
         Mob var1;
         if ((var1 = (Mob)GameScr.vMob.elementAt(var0)) instanceof BigBoss2) {
            return (BigBoss2)var1;
         }
      }

      return null;
   }

   public static BachTuoc y() {
      for(int var0 = 0; var0 < GameScr.vMob.size(); ++var0) {
         Mob var1;
         if ((var1 = (Mob)GameScr.vMob.elementAt(var0)) instanceof BachTuoc) {
            return (BachTuoc)var1;
         }
      }

      return null;
   }

   public static NewBoss a(byte var0) {
      Mob var1;
      return (var1 = (Mob)GameScr.vMob.elementAt(var0)) instanceof NewBoss ? (NewBoss)var1 : null;
   }

   public void setAttack(Char var1) {
      this.isBusyAttackSomeOne = true;
      this.au = null;
      this.D = var1;
      this.q = 0;
      this.r = 0;
      this.status = 3;
      this.ah = 0;
      this.dir = var1.cx > this.x ? 1 : -1;
      int var2 = var1.cx;
      int var3 = var1.cy;
      if (Res.g(var2 - this.x) < this.v << 1 && Res.g(var3 - this.y) < this.w << 1) {
         this.s = 0;
      } else {
         this.s = 1;
      }

   }

   boolean isSpecial() {
      return this.templateId >= 58 && this.templateId <= 65 || this.templateId == 67 || this.templateId == 68;
   }

   private boolean isNewModStand() {
      return this.templateId == 76;
   }

   private boolean isNewMod() {
      return this.templateId >= 73 && !this.isNewModStand();
   }

   public void f() {
      int[] var1 = this.s == 0 ? this.attack1 : this.attack2;
      if (this.ah < var1.length) {
         this.a(var1);
         if (this.x >= GameScr.cmx && this.x <= GameScr.cmx + GameCanvas.w && this.s == 0 && GameCanvas.gameTick % 2 == 0) {
            SoundMn.gI();
         }
      }

      if (this.q == 0) {
         int var2 = this.D != null ? this.D.cx : this.au.x;
         int var3 = this.D != null ? this.D.cy : this.au.y;
         if (!this.isNewMod()) {
            if (this.x > this.xFirst + arrMobTemplate[this.templateId].rangeMove) {
               this.q = 1;
            }

            if (this.x < this.xFirst - arrMobTemplate[this.templateId].rangeMove) {
               this.q = 1;
            }
         }

         if ((arrMobTemplate[this.templateId].type == 4 || arrMobTemplate[this.templateId].type == 5) && !this.isDontMove) {
            this.y += (var3 - this.y) / 20;
         }

         ++this.r;
         if (this.r > var1.length - 1 || this.q == 1) {
            this.q = 1;
            if (this.s == 0) {
               if (this.D != null) {
                  this.D.doInjure(this.dame, this.F, false, true);
               } else {
                  this.au.d();
               }

               this.isBusyAttackSomeOne = false;
            } else {
               if (this.D != null) {
                  MonsterDart.addMonsterDart(this.x + this.dir * this.v, this.y, this.checkIsBoss(), this.dame, this.F, this.D, this.getTemplate().dartType);
               } else {
                  Char var4;
                  (var4 = new Char()).cx = this.au.x;
                  var4.cy = this.au.y;
                  var4.charID = -100;
                  MonsterDart.addMonsterDart(this.x + this.dir * this.v, this.y, this.checkIsBoss(), this.dame, this.F, var4, this.getTemplate().dartType);
               }

               this.isBusyAttackSomeOne = false;
            }
         }

         this.dir = this.x < var2 ? 1 : -1;
      } else if (this.q == 1 && this.ah == var1.length) {
         this.status = 2;
         this.q = 0;
         this.r = 0;
         this.ah = 0;
      }

      if (this.ah == 5 && this.D != null && this.D.charID == Char.myCharz().charID) {
         if (this.templateId == 88 && this.s != 0) {
            GameScr.bt = 2;
         }

         if (this.templateId == 89) {
            GameScr.bt = 2;
         }
      }

   }

   public void g() {
      try {
         if (AutoTrain.gI().isTrain || AutoTrainNewAccount.isEnabled) {
            return;
         }

         if (this.isDisable) {
            this.status = 1;
            this.r = this.Z.cdir << 3;
            this.q = -5;
            this.s = 0;
         }

         if (this.isIce) {
            return;
         }

         if (this.isDontMove || this.isWind) {
            this.a(this.stand);
            return;
         }

         byte var1;
         switch (arrMobTemplate[this.templateId].type) {
            case 0:
               if (!this.isNewModStand()) {
                  this.ai = 0;
                  return;
               }

               this.ai = this.stand[GameCanvas.gameTick % this.stand.length];
               break;
            case 1:
            case 2:
            case 3:
               if ((var1 = arrMobTemplate[this.templateId].speed) == 1) {
                  if (GameCanvas.gameTick % 2 == 1) {
                     return;
                  }
               } else if (var1 > 2) {
                  var1 = (byte)(var1 + this.mobId % 2);
               } else if (GameCanvas.gameTick % 2 == 1) {
                  --var1;
               }

               this.x += var1 * this.dir;
               if (this.x > this.xFirst + arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = -1;
               } else if (this.x < this.xFirst - arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = 1;
               }

               if (Res.g(this.x - Char.myCharz().cx) < 40 && Res.g(this.x - this.xFirst) < arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = this.x > Char.myCharz().cx ? -1 : 1;
                  if (Res.g(this.x - Char.myCharz().cx) < 20) {
                     this.x -= this.dir * 10;
                  }

                  this.status = 2;
                  this.av = 20;
               }

               this.a(this.v > 30 ? this.move : this.moveFast);
               return;
            case 4:
               var1 = (byte)(arrMobTemplate[this.templateId].speed + this.mobId % 2);
               this.x += var1 * this.dir;
               if (GameCanvas.gameTick % 10 > 2) {
                  this.y += var1 * this.a;
               }

               if (this.x > this.xFirst + arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = -1;
                  this.status = 2;
                  this.av = GameCanvas.gameTick % 20 + 20;
                  this.q = 0;
               } else if (this.x < this.xFirst - arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = 1;
                  this.status = 2;
                  this.av = GameCanvas.gameTick % 20 + 20;
                  this.q = 0;
               }

               if (this.y > this.yFirst + 24) {
                  this.a = -1;
               } else if (this.y < this.yFirst - (20 + GameCanvas.gameTick % 10)) {
                  this.a = 1;
               }

               this.a(this.move);
               return;
            case 5:
               var1 = (byte)(arrMobTemplate[this.templateId].speed + this.mobId % 2);
               this.x += var1 * this.dir;
               var1 = (byte)(var1 + (GameCanvas.gameTick + this.mobId) % 2);
               if (GameCanvas.gameTick % 10 > 2) {
                  this.y += var1 * this.a;
               }

               if (this.x > this.xFirst + arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = -1;
                  this.status = 2;
                  this.av = GameCanvas.gameTick % 20 + 20;
                  this.q = 0;
               } else if (this.x < this.xFirst - arrMobTemplate[this.templateId].rangeMove) {
                  this.dir = 1;
                  this.status = 2;
                  this.av = GameCanvas.gameTick % 20 + 20;
                  this.q = 0;
               }

               if (this.y > this.yFirst + 24) {
                  this.a = -1;
               } else if (this.y < this.yFirst - (20 + GameCanvas.gameTick % 10)) {
                  this.a = 1;
               }

               if (!TileMap.tileTypeAt(this.x, this.y, 2)) {
                  break;
               }

               if (GameCanvas.gameTick % 10 > 5) {
                  this.y = TileMap.e(this.y);
                  this.status = 4;
                  this.q = 0;
                  this.a = -1;
                  return;
               }

               this.a = -1;
            default:
               return;
         }
      } catch (Exception var2) {
      }

   }

   public final MobTemplate getTemplate() {
      return arrMobTemplate[this.templateId];
   }

   public boolean h() {
      if (this.x < GameScr.cmx) {
         return false;
      } else if (this.x > GameScr.cmx + GameScr.d) {
         return false;
      } else if (this.y < GameScr.cmy) {
         return false;
      } else if (this.y > GameScr.cmy + GameScr.e + 30) {
         return false;
      } else if (arrMobTemplate[this.templateId] == null) {
         return false;
      } else if (arrMobTemplate[this.templateId].data == null) {
         return false;
      } else if (arrMobTemplate[this.templateId].data.a == null) {
         return false;
      } else {
         return this.status != 0;
      }
   }

   public boolean i() {
      if (arrMobTemplate[this.templateId] == null) {
         return false;
      } else if (arrMobTemplate[this.templateId].data == null) {
         return false;
      } else {
         return this.status != 0;
      }
   }

   public boolean checkIsBoss() {
      return this.isBoss || this.levelBoss > 0;
   }

   public void updateHp_bar() {
      this.V = (int)((long)this.hp * 100L / (long)this.maxHp);
      if (this.V >= 100) {
         this.W = this.V;
      }

      this.at = 0;
      if (this.V < 30) {
         this.X = GameScr.aG;
      } else if (this.V < 60) {
         this.X = GameScr.aH;
      } else {
         this.X = GameScr.aJ;
      }

   }

   public void a(mGraphics var1) {
      if (!GraphicsReducer.paintMobSimple(this, var1)) {
         if (!this.Y) {
            if (this.M) {
               if (!this.changBody) {
                  arrMobTemplate[this.templateId].data.a(var1, this.ai, this.N, this.O, this.dir == 1 ? 0 : 1, 2);
               } else {
                  SmallImage.drawSmallImage(var1, this.smallBody, this.N, this.O, this.dir == 1 ? 0 : 2, 33);
               }
            } else {
               int var2;
               if (this.ag && this.status != 0) {
                  var2 = TileMap.size;
                  if (TileMap.tileTypeAt(this.xSd + var2 / 2, this.ySd + 1, 4)) {
                     var1.setClip(this.xSd / var2 * var2, (this.ySd - 30) / var2 * var2, var2, 100);
                  } else if (TileMap.tileTypeAt((this.xSd - var2 / 2) / var2, (this.ySd + 1) / var2) == 0) {
                     var1.setClip(this.xSd / var2 * var2, (this.ySd - 30) / var2 * var2, 100, 100);
                  } else if (TileMap.tileTypeAt((this.xSd + var2 / 2) / var2, (this.ySd + 1) / var2) == 0) {
                     var1.setClip(this.xSd / var2 * var2, (this.ySd - 30) / var2 * var2, var2, 100);
                  } else if (TileMap.tileTypeAt(this.xSd - var2 / 2, this.ySd + 1, 8)) {
                     var1.setClip(this.xSd / 24 * var2, (this.ySd - 30) / var2 * var2, var2, 100);
                  }

                  var1.drawImage(TileMap.x, this.xSd, this.ySd, 3);
                  var1.setClip(GameScr.cmx, GameScr.cmy - GameCanvas.ac, GameScr.d, GameScr.e + 2 * GameCanvas.ac);
               }

               if (this.h() && (this.status != 1 || this.s <= 0 || GameCanvas.gameTick % 3 != 0)) {
                  var1.translate(0, GameCanvas.ac);
                  if (!this.changBody) {
                     arrMobTemplate[this.templateId].data.a(var1, this.ai, this.x, this.y + this.al, this.dir == 1 ? 0 : 1, 2);
                  } else {
                     SmallImage.drawSmallImage(var1, this.smallBody, this.x, this.y + this.al - 9, this.dir == 1 ? 0 : 2, 33);
                  }

                  var1.translate(0, -GameCanvas.ac);
                  if (Char.myCharz().mobFocus != null && Char.myCharz().mobFocus.equals(this) && this.status != 1 && this.hp > 0 && this.X != null) {
                     var2 = mGraphics.getImageWidth(this.X);
                     int var3 = mGraphics.getImageHeight(this.X);
                     int var6;
                     int var5 = var6 = var2 * this.V / 100;
                     if (this.W >= this.V) {
                        int var10002 = this.W;
                        int var10003;
                        if (GameCanvas.gameTick % 6 > 3) {
                           int var10005 = this.at;
                           var10003 = var10005;
                           this.at = var10005 + 1;
                        } else {
                           var10003 = this.at;
                        }

                        var5 = var2 * (this.W = var10002 - var10003) / 100;
                        if (this.W <= 0) {
                           this.W = 0;
                        }

                        if (this.W < this.V) {
                           this.W = this.V;
                        }

                        if (this.at >= 3) {
                           this.at = 3;
                        }
                     }

                     var1.drawImage(GameScr.aI, this.x - (var2 >> 1), this.y - this.w - 5, 20);
                     var1.setColor(16777215);
                     var1.fillRect(this.x - (var2 >> 1), this.y - this.w - 5, var5, 2);
                     var1.drawRegion(this.X, 0, 0, var6, var3, 0, this.x - (var2 >> 1), this.y - this.w - 5, 20);
                  }
               }
            }
         }

      }
   }

   public void startDie() {
      this.hp = 0;
      this.isDisable = true;
      this.hp = 0;
      this.status = 1;
      this.q = -3;
      this.r = -this.dir;
      this.s = 0;
   }

   public void attackOtherMob(Mob var1) {
      this.au = var1;
      this.isBusyAttackSomeOne = true;
      this.D = null;
      this.q = 0;
      this.r = 0;
      this.status = 3;
      this.ah = 0;
      this.dir = var1.x > this.x ? 1 : -1;
      int var2 = var1.x;
      int var3 = var1.y;
      if (Res.g(var2 - this.x) < this.v << 1 && Res.g(var3 - this.y) < this.w << 1) {
         if (this.x < var2) {
            this.x = var2 - this.v;
         } else {
            this.x = var2 + this.v;
         }

         this.s = 0;
      } else {
         this.s = 1;
      }

   }

   public int getX() {
      return this.x;
   }

   public int getY() {
      return this.y;
   }

   public int getH() {
      return this.w;
   }

   public int getW() {
      return this.v;
   }

   public void stopMoving() {
      if (this.status == 5) {
         this.status = 2;
         this.q = this.r = this.s = 0;
         this.av = 50;
      }

   }

   public boolean isInvisible() {
      return this.status == 0 || this.status == 1;
   }

   public void r() {
      if (this.j != 0) {
         this.j = 0;
      }

   }

   public void s() {
      this.ab = false;
   }

   public void t() {
      this.ac = false;
   }

   public void B() {
      if (this.isFire && this.F() && arrMobTemplate[this.templateId].data != null) {
         this.aw = (int[][])((int[][])Controller.frameNewBoss.get(String.valueOf(this.templateId)));
         this.stand = this.aw[0];
         this.move = this.aw[1];
         this.moveFast = this.aw[2];
         this.attack1 = this.aw[3];
         this.attack2 = this.aw[4];
         this.as = this.aw[5];
         this.isFire = false;
      }

   }

   private boolean F() {
      return arrMobTemplate[this.templateId].data != null && arrMobTemplate[this.templateId].data.e == 2;
   }
}
