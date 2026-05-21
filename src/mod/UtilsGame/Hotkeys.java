package mod.UtilsGame;

public class Hotkeys {
   public static Hotkeys instace;
   public int A = 97;
   public int B = 98;
   public int C = 99;
   public int D = 100;
   public int E = 101;
   public int F = 102;
   public int G = 103;
   public int H = 104;
   public int I = 105;
   public int J = 106;
   public int K = 107;
   public int L = 108;
   public int M = 109;
   public int N = 110;
   public int O = 111;
   public int P = 112;
   public int Q = 113;
   public int R = 114;
   public int S = 115;
   public int T = 116;
   public int U = 117;
   public int V = 118;
   public int W = 119;
   public int X = 120;
   public int Y = 121;
   public int Z = 122;
   public int SHIFT_A = 65;
   public int SHIFT_Z = 90;
   public int SHIFT_B = 66;
   public int SHIFT_C = 67;
   public int SHIFT_D = 68;
   public int SHIFT_E = 69;
   public int SHIFT_F = 70;
   public int SHIFT_G = 71;
   public int SHIFT_H = 72;
   public int SHIFT_I = 73;
   public int SHIFT_J = 74;
   public int SHIFT_K = 75;
   public int SHIFT_L = 76;
   public int SHIFT_M = 77;
   public int SHIFT_N = 78;
   public int SHIFT_O = 79;
   public int SHIFT_P = 80;
   public int SHIFT_Q = 81;
   public int SHIFT_R = 82;
   public int SHIFT_S = 83;
   public int SHIFT_T = 84;
   public int SHIFT_U = 85;
   public int SHIFT_V = 86;
   public int SHIFT_W = 87;
   public int SHIFT_X = 88;
   public int SHIFT_Y = 89;

   public static Hotkeys gI() {
      if (instace == null) {
         instace = new Hotkeys();
      }

      return instace;
   }

   Hotkeys() {
   }
}
