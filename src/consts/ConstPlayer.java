package consts;

public class ConstPlayer {

    public static final int[] HEADMONKEY = {192, 195, 196, 199, 197, 200, 198};

    public static final byte TRAI_DAT = 0;
    public static final byte NAMEC = 1;
    public static final byte XAYDA = 2;

    // Divine Ascension paths (keeps player.gender = 0/1/2 intact for zero crash)
    public static final byte DIVINE_PATH_NONE = 0;
    public static final byte DIVINE_PATH_THIEN_SU = 1;
    public static final byte DIVINE_PATH_THAN_HUY_DIET = 2;

    // Separate intrinsic genders so gender=3 remains "all 3 base planets"
    public static final byte INTRINSIC_GENDER_THIEN_SU = 4;
    public static final byte INTRINSIC_GENDER_THAN_HUY_DIET = 5;

    //type pk
    public static final byte NON_PK = 0;
    public static final byte PK_PVP = 3;
    public static final byte PK_PVP_2 = 4;
    public static final byte PK_ALL = 5;

    //type fushion
    public static final byte NON_FUSION = 0;
    public static final byte LUONG_LONG_NHAT_THE = 4;
    public static final byte HOP_THE_PORATA = 6;
    public static byte HOP_THE_PORATA2 = 8;
    public static byte HOP_THE_PORATA3 = 9;
    public static final byte HOP_THE_GOGETA = 10;
    public static final int HOP_THE_PORATA4 = 11;
    public static final byte HOP_THE_PORATA5 = 12;

    public static boolean isPorataFusion(int typeFusion) {
        return typeFusion == HOP_THE_PORATA
                || typeFusion == HOP_THE_PORATA2
                || typeFusion == HOP_THE_PORATA3
                || typeFusion == HOP_THE_PORATA4
                || typeFusion == HOP_THE_PORATA5;
    }
}
