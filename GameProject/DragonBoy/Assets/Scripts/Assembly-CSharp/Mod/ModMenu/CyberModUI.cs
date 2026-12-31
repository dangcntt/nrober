using System;
using System.Collections.Generic;
using Mod.Graphics;
using Mod.ModHelper.CommandMod.Hotkey;
using Mod.R;
using UnityEngine;

namespace Mod.ModMenu
{
    internal static class CyberModUI
    {
        internal static bool IsOpen { get; private set; }
        internal static int MapInfoStripBottomLogicalY { get; private set; }
        internal static void InvalidateActiveCount() => nextActiveBoolsUpdate = 0f;

        private const string BRAND_NAME = "Trả Thù Tuổi Thơ";
        private const string DISPLAY_VERSION = "2.4.5";
        private const string ZALO_BOX_URL = "https://zalo.me/g/rtfz1ajbwu1gbmngxaqe";

        private static string BuildWebUrl(string path)
        {
            string baseUrl = string.IsNullOrEmpty(DynamicLinkManager.CurrentLink)
                ? "https://nrobear.online"
                : DynamicLinkManager.CurrentLink;
            return baseUrl.TrimEnd('/') + path;
        }

        private static void RunQuickChatCommand(string cmd)
        {
            if (Service.gI() != null && Char.myCharz() != null)
                Service.gI().chat(cmd);
        }

        private static int activeTab = 0; // 0: Tàn sát, 1: Up đệ & Auto, 2: Đậu thần, 3: Xmap & Bay, 4: Săn Boss, 5: Hiển thị & FPS, 6: Phím tắt, 7: Hệ thống, 8: Hướng dẫn
        private static string searchText = "";
        private static Vector2 scrollPos = Vector2.zero;
        private static Rect lastPillRect = Rect.zero;
        private static bool pillVisibleThisFrame = false;
        private static Rect lastBossHudRect = Rect.zero;
        private static bool bossHudVisibleThisFrame = false;
        private static bool wasInGameScr = false;

        // Inline numeric editing (edit directly inside CyberModUI without closing the modal)
        private static string editingValueId = null;
        private static string editingValueText = "";
        private static bool focusInlineNextFrame = false;

        // Footer toast status banner
        private static string statusBannerText = "";
        private static bool statusBannerIsError = false;
        private static float statusBannerUntil = 0f;

        // Smooth toggle knob animations
        private static readonly Dictionary<string, float> toggleAnim = new Dictionary<string, float>(StringComparer.Ordinal);

        // GPU vector rounded box spec (uses Unity's native borderRadius + borderWidth — razor-sharp at any size)
        private struct BoxSpec
        {
            public Color fill;
            public Color border;
            public float borderWidth;
            public float radius;
            public Color topSheen;
            public BoxSpec(Color fill, Color border, float radius, float borderWidth = 1f, Color topSheen = default)
            {
                this.fill = fill;
                this.border = border;
                this.radius = radius;
                this.borderWidth = borderWidth;
                this.topSheen = topSheen;
            }
        }

        // Cached resources
        private static bool initialized = false;
        private static Font fontRegular;
        private static Font fontSemiBold;
        private static Font fontMono;

        private static Texture2D texBrandLogo;
        private static Texture2D texScrim;
        private static Texture2D texHeaderSep;
        private static Texture2D texHeaderBand;
        private static Texture2D texAccentBar;
        private static Texture2D texSidebarBg;
        private static Texture2D texKnob;
        private static Texture2D texDotGreen;
        private static Texture2D texDotSky;
        private static Texture2D texScrollThumb;
        private static Texture2D texIconSearch;
        private static Texture2D[] texTabIcons;

        private static BoxSpec boxModal;
        private static BoxSpec boxShadow1;
        private static BoxSpec boxShadow2;
        private static BoxSpec boxShadow3;
        private static BoxSpec boxPill;
        private static BoxSpec boxPillHover;
        private static BoxSpec boxFpsBadge;
        private static BoxSpec boxMapStrip;
        private static BoxSpec boxLogoFrame;
        private static BoxSpec boxCardIdle;
        private static BoxSpec boxCardHover;
        private static BoxSpec boxCardOn;
        private static BoxSpec boxCardOnHover;
        private static BoxSpec boxCardDisabled;
        private static BoxSpec boxTabActive;
        private static BoxSpec boxTabHover;
        private static BoxSpec boxSearch;
        private static BoxSpec boxBtnSubtle;
        private static BoxSpec boxBtnSubtleHover;
        private static BoxSpec boxBtnAccent;
        private static BoxSpec boxBtnAccentHover;
        private static BoxSpec boxBtnCloseHover;
        private static BoxSpec boxKeycap;
        private static BoxSpec boxBadgeAdmin;
        private static BoxSpec boxBadgeMuted;
        private static BoxSpec boxToggleOn;
        private static BoxSpec boxToggleOff;
        private static BoxSpec boxOnStripe;

        private static GUIStyle stTitle;
        private static GUIStyle stBrandSub;
        private static GUIStyle stCardTitle;
        private static GUIStyle stCardTitleOn;
        private static GUIStyle stCardTitleDim;
        private static GUIStyle stCardDesc;
        private static GUIStyle stCardDescDim;
        private static GUIStyle stPillText;
        private static GUIStyle stPillMeta;
        private static GUIStyle stPillFps;
        private static GUIStyle stMapName;
        private static GUIStyle stMapZone;
        private static GUIStyle stMapCoord;
        private static GUIStyle stMapTime;
        private static GUIStyle stPillBtn;
        private static GUIStyle stTabText;
        private static GUIStyle stTabTextActive;
        private static GUIStyle stTabCount;
        private static GUIStyle stSearch;
        private static GUIStyle stSearchPlaceholder;
        private static GUIStyle stKeycap;
        private static GUIStyle stBadgeAdmin;
        private static GUIStyle stBtnLabel;
        private static GUIStyle stBtnAccentLabel;
        private static GUIStyle stFooter;
        private static GUIStyle stFooterOk;
        private static GUIStyle stFooterErr;
        private static GUIStyle stFooterRight;
        private static GUIStyle stValueChip;
        private static GUIStyle stSectionHeader;
        private static GUIStyle stBossHudText;
        private static GUIStyle stVScroll;
        private static GUIStyle stVThumb;
        private static GUIStyle stCloseText;
        private static GUIStyle stFpsText;
        private static GUIStyle stLoginBrand;
        private static GUIStyle stGuideTitle;
        private static GUIStyle stGuideBody;
        private static GUIStyle stGuideBadge;

        private struct GuideSection
        {
            public string badge;
            public string title;
            public string body;
            public GuideSection(string badge, string title, string body)
            {
                this.badge = badge;
                this.title = title;
                this.body = body;
            }
        }

        private static readonly GuideSection[] GuideSections =
        {
            new GuideSection(
                "CƠ BẢN",
                "Mở Menu & 8 tab chuyên mục",
                "• Mở / đóng bảng điều khiển: nhấn phím X hoặc bấm vào thanh trạng thái ở đỉnh màn hình.\n" +
                "• Đóng nhanh: nhấn ESC, phím X (khi không gõ ở ô tìm kiếm) hoặc bấm ra vùng tối bên ngoài.\n" +
                "• Các chức năng đã được gom theo đúng mục đích: Tàn sát, Up đệ & Auto, Đậu thần, Xmap & Bay, Săn Boss, Hiển thị & FPS, Phím tắt, Hệ thống và Hướng dẫn.\n" +
                "• Ô tìm kiếm góc trên-phải tìm xuyên TẤT CẢ các nhóm (không cần chọn tab trước). Mọi thao tác trong menu đều chặn xuyên xuống game."
            ),
            new GuideSection(
                "PHÍM TẮT",
                "Phím tắt trực tiếp (không cần mở Menu X, hỗ trợ CapsLock)",
                "• A: Tự đánh   ·   N: Auto Nhặt (toàn map)   ·   T: Tàn sát quái   ·   E: Tự hồi sinh bằng ngọc\n" +
                "• Q: Auto KS Boss (1-Hit)   ·   H: Thông báo Boss   ·   D: Tự trỏ Boss   ·   O: Tự quay lại khi chết\n" +
                "• P: Auto vặt đậu   ·   I: Ẩn UI   ·   U: Tele NPC   ·   W / S: Khinh công / Độn thổ\n" +
                "• X: Menu tổng   ·   V: Xmap   ·   Z: Dịch chuyển   ·   M: Đổi khu   ·   C: Capsule   ·   F: Bông tai\n" +
                "• G: Giao dịch   ·   B: Trị thương (Namek)   ·   J / K / L: Chuyển map Trái / Giữa / Phải   ·   `: Set đồ\n" +
                "• Shift + 1..9: Mặc set đồ bản thân   ·   Ctrl + Shift + 1..9: Mặc set đồ đệ tử\n" +
                "• Phím game gốc: 0–9 (skill), Space (ăn đậu), Y (đồng ý popup), R (chat). Tự khóa khi giữ Ctrl/Alt hoặc mở chat/NPC/Menu X."
            ),
            new GuideSection(
                "TÀN SÁT",
                "Đánh quái, tự nhặt & lọc vật phẩm",
                "• Tàn sát (phím T) / Auto Nhặt (phím N): Hoạt động cả khi không Tàn sát (lọc vật phẩm toàn map, tự bỏ qua Vệ tinh). Phải tắt Tự động up SS.\n" +
                "• Tự đánh (phím A): Tự tắt Tàn sát khi bật để tránh xung đột.\n" +
                "• Hỗ trợ Né siêu quái, Vượt địa hình, Đánh không dùng vũ lực, Không nhặt đồ người khác và Giới hạn lần nhặt.\n" +
                "• Nút Mở ở cuối tab sẽ mở Menu Tàn sát & Nhặt đồ chi tiết (lọc ID quái, skill, item)."
            ),
            new GuideSection(
                "UP ĐỆ & AUTO",
                "Auto Skill, Buff, Đập đồ, Mở hộp & Treo máy",
                "• Auto Skill (/askill, /saveskill, /loadskill): tự nạp bố cục 10 ô skill khi đăng nhập và tự kích hoạt skill hỗ trợ/combo.\n" +
                "• Auto Buff (/abuff), Auto Mở Hộp (/mohop), Auto Đập Đồ (/dapdo), Auto Oxy Map 197 (/aoxy), Auto Chat (/achat).\n" +
                "• Điều khiển đệ tử nhanh (/detu hoặc /dt0..4), Né người lạ / PK (đổi khu vắng /khuvang).\n" +
                "• Tự hồi sinh bằng ngọc (phím E / /ahs), Auto Nhặt toàn map (phím N), Tự quay lại (phím O), Đăng nhập lại khi rớt mạng."
            ),
            new GuideSection(
                "ĐẬU & XMAP",
                "Auto ăn đậu theo % HP/KI & Dẫn đường liên map",
                "• Tab Đậu thần: Auto ăn đậu theo % HP/KI (/andau), Auto cho đệ ăn đậu, Xin / Cho / Vặt đậu thần (phím P).\n" +
                "• Tab Xmap & Bay: Menu Xmap (V), Dịch chuyển (Z), Chuyển khu vắng nhất (/khuvang), Capsule thường/VIP, chạy bộ A*."
            ),
            new GuideSection(
                "HIỂN THỊ & FPS",
                "Treo siêu nhẹ (AFK), CD Skill & HP trên đầu",
                "• Chế độ Treo Siêu Nhẹ (/afk): 1 nút bật 15 FPS + tắt VSync + Giảm đồ họa 3 + Ẩn UI.\n" +
                "• Hiển thị số giây hồi chiêu ngay trên ô skill và HP rút gọn (K/M/B) trên đầu Boss / Người chơi.\n" +
                "• Tùy chỉnh FPS, Tốc độ game, Độ trễ, Hình nền, Video mở đầu, Gõ tiếng Việt (Telex / VNI / Auto)."
            ),
            new GuideSection(
                "SĂN BOSS",
                "Theo dõi, dò khu, khóa target & Auto KS Boss",
                "• Bật Thông báo Boss (H) để mở bảng góc trên-phải; bấm trực tiếp vào Boss để Xmap tới map hoặc tele tới Boss cùng khu.\n" +
                "• Hỗ trợ Tự trỏ Boss (D), Auto KS Boss 1-Hit (Q, /ksboss, active = 1), Auto dò khu Boss (/doboss) & Khóa mục tiêu (/khoa)."
            ),
            new GuideSection(
                "COMBO",
                "3 Cấu hình treo acc gợi ý",
                "• Treo farm quái qua đêm: Bật Tàn sát + Tự động nhặt + Không nhặt đồ người khác + Auto vặt đậu + Đăng nhập lại + Tự quay lại khi chết (về chỗ cũ).\n" +
                "• Treo nhiều acc nhẹ máy: Tắt VSync + FPS 30 + Giảm đồ họa mức 2/3 + Bỏ qua tàu vũ trụ.\n" +
                "• Up đệ tử an toàn: Tắt Tàn sát + Auto up đệ né siêu quái + Đánh khi đệ kêu (quái gần nhất). Namek bật thêm Auto trị thương (chỉ đệ tử bản thân)."
            ),
            new GuideSection(
                "HỆ THỐNG",
                "Đổi Link Web (Admin) & Trích xuất dữ liệu",
                "• Xem nhanh Nhân vật, Máy chủ, Map (ID), Khu, FPS, Link web và mở trình duyệt trực tiếp.\n" +
                "• Đổi Link Web (Admin): Chỉ tài khoản Admin mới đổi được, lưu vào Config.properties và đồng bộ tức thì.\n" +
                "• Công cụ nhà phát triển: Xuất Map, NPC, Quái, Vật phẩm, Kỹ năng, Option, NClass, Part, Hiệu ứng (JSON) vào Clipboard."
            )
        };

        private enum SectionKind
        {
            Bools,
            Values,
            Functions
        }

        private struct CategoryDef
        {
            public string[] boolIds;
            public string[] valueIds;
            public string[] funcIds;
            public SectionKind[] order;
        }

        private static readonly CategoryDef[] Categories =
        {
            // 0: Tàn sát
            new CategoryDef
            {
                boolIds = new[]
                {
                    "PickMob_Toggle",
                    "PickMob_TeleportToMob_Toggle",
                    "PickMob_AutoTDLT_Toggle",
                    "PickMob_AutoPickItem_Toggle",
                    "PickHistory_Toggle",
                    "AutoSendAttack_Toggle",
                    "PickMob_AvoidSuperMob_Toggle",
                    "PickMob_VDH_Toggle",
                    "PickMob_AttackMonsterBySendCommand_Toggle",
                    "PickMob_PickMyItemOnly_Toggle",
                    "PickMob_LimitPickTimes_Toggle",
                },
                valueIds = new string[0],
                funcIds = new[]
                {
                    "OpenPickMobMenu",
                },
                order = new[] { SectionKind.Bools, SectionKind.Functions }
            },
            // 1: Up đệ & Auto
            new CategoryDef
            {
                valueIds = new[]
                {
                    "Set_AutoTrainPet",
                    "Set_AutoAttackWhenDiscipleNeed",
                    "Set_AutoRescue",
                    "Set_GoBack",
                    "Set_AvoidPlayer",
                    "Set_CombineTargetStar",
                },
                boolIds = new[]
                {
                    "AutoRevive_Toggle",
                    "PickMob_AutoPickItem_Toggle",
                    "AutoLoadSkillBar_Toggle",
                    "AutoUseSkill_Toggle",
                    "AutoItemBuff_Toggle",
                    "AutoCombine_Toggle",
                    "AutoOxy_Toggle",
                    "AutoChat_Toggle",
                    "AutoTrainForNewbie_Toggle",
                    "AutoSellTrashItems_Toggle",
                    "AutoLogin_Toggle",
                },
                funcIds = new[]
                {
                    "OpenAutoSkillMenu",
                    "SaveSkillBarFunc",
                    "LoadSkillBarFunc",
                    "OpenAutoItemBuffMenu",
                    "OpenAutoOpenBoxMenu",
                    "OpenPetQuickMenu",
                    "OpenAutoChatMenu",
                    "OpenSetsMenu",
                    "AddUserAoToAccountManager",
                },
                order = new[] { SectionKind.Values, SectionKind.Bools, SectionKind.Functions }
            },
            // 2: Đậu thần
            new CategoryDef
            {
                boolIds = new[]
                {
                    "AutoEatPean_Toggle",
                    "AutoFeedPet_Toggle",
                    "AutoAskForPeans_Toggle",
                    "AutoDonatePeans_Toggle",
                    "AutoHarvestPeans_Toggle",
                },
                valueIds = new[]
                {
                    "Set_AutoEatHpPct",
                    "Set_AutoEatMpPct",
                },
                funcIds = new string[0],
                order = new[] { SectionKind.Bools, SectionKind.Values }
            },
            // 3: Xmap & Bay
            new CategoryDef
            {
                funcIds = new[]
                {
                    "OpenXmapMenu",
                    "OpenTeleportMenu",
                    "FindQuietestZoneFunc",
                },
                boolIds = new[]
                {
                    "SkipSpaceship_Toggle",
                    "Xmap_UseNormalCapsule_Toggle",
                    "Xmap_UseCapsuleVIP_Toggle",
                    "Xmap_UseAStar_Toggle",
                },
                valueIds = new[]
                {
                    "Set_XmapTimeout",
                    "Set_MyCharSpeed",
                },
                order = new[] { SectionKind.Functions, SectionKind.Bools, SectionKind.Values }
            },
            // 4: Hiển thị & FPS
            new CategoryDef
            {
                boolIds = new[]
                {
                    "UltraAfk_Toggle",
                    "ShowSkillCooldown_Toggle",
                    "ShowHeadHp_Toggle",
                    "VSync_Toggle",
                    "ShowTargetInfo_Toggle",
                    "HideGameUI_Toggle",
                    "CustomBg_Toggle",
                    "Intro_Toggle",
                    "ShowCharList_Toggle",
                    "ShowPetInCharList_Toggle",
                },
                valueIds = new[]
                {
                    "Set_FPS",
                    "Set_GameSpeed",
                    "Set_GameDelay",
                    "Set_ReduceGraphics",
                    "Set_BgScaleMode",
                    "Set_TimeChangeBg",
                    "Set_IntroVolume",
                },
                funcIds = new[]
                {
                    "OpenCustomBackgroundMenu",
                    "OpenIntroMenu",
                    "OpenVietnameseInputMenu",
                },
                order = new[] { SectionKind.Bools, SectionKind.Values, SectionKind.Functions }
            },
        };

        private static readonly string[] BossBoolIds =
        {
            "NotifyBoss_Toggle",
            "Boss_DrawLine_Toggle",
            "Boss_AutoFocus_Toggle",
            "Boss_AutoKs_Toggle",
            "Boss_ScanZone_Toggle",
            "LockTarget_Toggle",
        };

        private static float smoothFps = 60f;
        private static float lastUiScale = 1f;
        private static bool isRepaintFrame = false;
        private static string cachedFpsText = "60 FPS";
        private static float nextFpsTextUpdate = 0f;
        private static int cachedActiveBools = 0;
        private static float nextActiveBoolsUpdate = 0f;
        private static int cachedInfoMapId = int.MinValue;
        private static int cachedInfoZoneId = int.MinValue;
        private static int cachedInfoX = int.MinValue;
        private static int cachedInfoY = int.MinValue;
        private static long cachedInfoSec = -1L;
        private static string cachedInfoMapRaw = null;
        private static string cachedInfoMapText = "";
        private static string cachedInfoZoneText = "";
        private static string cachedInfoCoordText = "";
        private static string cachedInfoTimeText = "";
        private static float cachedInfoMapW, cachedInfoZoneW, cachedInfoCoordW, cachedInfoTimeW;
        private static readonly GUIContent tmpMeasureContent = new GUIContent();
        private static bool isPointerDragging = false;
        private static Vector2 pointerDownUiPos = Vector2.zero;
        private static Vector2 lastDragUiPos = Vector2.zero;

        // Reusable zero-GC scratch lists
        private static readonly List<ModMenuItemBoolean> tmpBools = new List<ModMenuItemBoolean>(32);
        private static readonly List<ModMenuItemValues> tmpValues = new List<ModMenuItemValues>(16);
        private static readonly List<ModMenuItemFunction> tmpFuncs = new List<ModMenuItemFunction>(16);
        private static readonly List<HotkeyCommand> tmpHotkeys = new List<HotkeyCommand>(32);
        private static readonly List<Boss> tmpBosses = new List<Boss>(32);
        private static readonly List<GuideSection> tmpGuide = new List<GuideSection>(16);
        private static readonly List<ModMenuItemFunction> tmpDevs = new List<ModMenuItemFunction>(8);
        private readonly struct TruncKey : IEquatable<TruncKey>
        {
            public readonly string text;
            public readonly int maxLen;
            public TruncKey(string text, int maxLen) { this.text = text; this.maxLen = maxLen; }
            public bool Equals(TruncKey other) => maxLen == other.maxLen && string.Equals(text, other.text, StringComparison.Ordinal);
            public override bool Equals(object obj) => obj is TruncKey o && Equals(o);
            public override int GetHashCode() => ((text != null ? text.GetHashCode() : 0) * 397) ^ maxLen;
        }
        private static readonly Dictionary<TruncKey, string> truncateCache = new Dictionary<TruncKey, string>();
        private static readonly List<Mod.PickMob.ItemPickHistory.PickRecord> tmpHistFiltered = new List<Mod.PickMob.ItemPickHistory.PickRecord>(40);
        private static readonly List<Skill> tmpPickableSkills = new List<Skill>(16);

        // Cached guide layout metrics (recomputed only when width or search changes)
        private static float lastGuideTextW = -1f;
        private static string lastGuideQuery = null;
        private static float[] cachedGuideBodyHeights;
        private static float[] cachedGuideBadgeWidths;
        private static float cachedGuideTotalH;
        private static GUIContent[] cachedGuideBodyContents;
        private static GUIContent[] cachedGuideBadgeContents;

        private static float GetUiScale()
        {
            if (Application.isMobilePlatform || Screen.height > 720)
                return Mathf.Clamp(Mathf.Min(Screen.width / 920f, Screen.height / 520f), 1f, 2.5f);
            return 1f;
        }

        private static void DrawLabel(Rect r, string text, GUIStyle st)
        {
            if (isRepaintFrame && !string.IsNullOrEmpty(text))
            {
                tmpMeasureContent.text = text;
                GUI.Label(r, tmpMeasureContent, st);
            }
        }

        private static void DrawTex(Rect r, Texture tex)
        {
            if (isRepaintFrame && tex != null)
                GUI.DrawTexture(r, tex);
        }

        private static void DrawTexFit(Rect r, Texture tex)
        {
            if (isRepaintFrame && tex != null)
                GUI.DrawTexture(r, tex, ScaleMode.ScaleToFit, true);
        }

        private static void HandleScrollDrag(Rect viewArea, float maxScrollY)
        {
            if (!Application.isMobilePlatform || maxScrollY <= 0f || Event.current == null)
                return;
            Event e = Event.current;
            if (e.type == EventType.MouseDrag && e.button == 0 && viewArea.Contains(e.mousePosition))
            {
                if (!isPointerDragging && Vector2.Distance(e.mousePosition, pointerDownUiPos) > 10f)
                    isPointerDragging = true;
                if (isPointerDragging)
                {
                    float dy = e.mousePosition.y - lastDragUiPos.y;
                    scrollPos.y = Mathf.Clamp(scrollPos.y - dy, 0f, maxScrollY);
                    lastDragUiPos = e.mousePosition;
                    e.Use();
                }
            }
        }

        private static readonly string[] TabLabels =
        {
            "Tàn sát",
            "Up đệ & Auto",
            "Đậu thần",
            "Xmap & Bay",
            "Săn Boss",
            "Hiển thị & FPS",
            "Phím tắt",
            "Hệ thống",
            "Hướng dẫn"
        };

        private static readonly Dictionary<string, string> HotkeyNames = new Dictionary<string, string>(StringComparer.Ordinal)
        {
            { "Mod.Xmap.Pk9rXmap.ShowXmapMenu", "Mở / hủy Xmap dẫn đường" },
            { "Mod.TeleportMenu.TeleportMenuMain.ShowMenu", "Mở menu dịch chuyển nhanh" },
            { "Mod.Set.SetDo.ShowMenu", "Mở menu quản lý Set đồ" },
            { "Mod.Utils.menuZone", "Mở bảng đổi khu vực" },
            { "Mod.Utils.useCapsule", "Dùng Capsule bay nhanh" },
            { "Mod.Utils.usePorata", "Dùng bông tai Porata" },
            { "Mod.Utils.buffMe", "Tự trị thương (Namek)" },
            { "Mod.Utils.showMenuTeleNpc", "Dịch chuyển tới NPC trong map" },
            { "Mod.Utils.sendGiaoDichToCharFocusing", "Gửi lời mời giao dịch" },
            { "Mod.Utils.ChangeMapLeft", "Chuyển map bên Trái" },
            { "Mod.Utils.ChangeMapMiddle", "Chuyển map ở Giữa / NRSD" },
            { "Mod.Utils.ChangeMapRight", "Chuyển map bên Phải" },
            { "Mod.Utils.KhinhCong", "Khinh công lên (+50px)" },
            { "Mod.Utils.DonTho", "Độn thổ xuống (-50px)" },
            { "Mod.Utils.DichTrai", "Dịch nhanh sang Trái" },
            { "Mod.Utils.DichPhai", "Dịch nhanh sang Phải" },
            { "Mod.ModMenu.ModMenuMain.TogglePanel", "Mở / đóng Menu tổng" },
            { "Mod.ModMenu.ModMenuMain.ShowPanel", "Mở Menu tổng" },
            { "Mod.Auto.AutoSendAttack.toggleAutoAttack", "Bật / tắt Tự đánh" },
            { "Mod.PickMob.Pk9rPickMob.ToggleAutoPickUpItems", "Bật / tắt Auto Nhặt (toàn map)" },
            { "Mod.PickMob.Pk9rPickMob.ToggleSlaughter", "Bật / tắt Tàn sát quái" },
            { "Mod.Auto.AutoRevive.Toggle", "Bật / tắt Tự hồi sinh bằng ngọc" },
            { "Mod.Auto.AutoKsBoss.Toggle", "Bật / tắt Auto KS Boss (1-Hit)" },
            { "Mod.Boss.ToggleNotify", "Bật / tắt Thông báo Boss" },
            { "Mod.Boss.ToggleAutoFocus", "Bật / tắt Tự trỏ mục tiêu Boss" },
            { "Mod.Auto.AutoGoback.CycleMode", "Đổi chế độ Tự quay lại khi chết" },
            { "Mod.Auto.AutoPean.ToggleAutoHarvest", "Bật / tắt Auto vặt đậu thần" },
            { "Mod.Graphics.HideGameUI.Toggle", "Bật / tắt Ẩn giao diện game" },
        };

        internal static void Open()
        {
            ModMenuMain.Initialize();
            IsOpen = true;
            GUI.FocusControl(null);
        }

        internal static void OpenTab(int tabIndex)
        {
            Open();
            activeTab = Mathf.Clamp(tabIndex, 0, TabLabels.Length - 1);
            scrollPos = Vector2.zero;
        }

        internal static void Close()
        {
            if (!IsOpen)
                return;
            CancelInlineEdit();
            IsOpen = false;
            GUI.FocusControl(null);
        }

        private static void CancelInlineEdit()
        {
            editingValueId = null;
            editingValueText = "";
            focusInlineNextFrame = false;
        }

        private static void ShowStatus(string msg, bool isError = false)
        {
            statusBannerText = msg ?? "";
            statusBannerIsError = isError;
            statusBannerUntil = Time.unscaledTime + 3.2f;
            if (!string.IsNullOrEmpty(msg))
                GameScr.info1.addInfo(msg, 0);
        }

        private static double GetStepForValue(ModMenuItemValues it)
        {
            switch (it.ID)
            {
                case "Set_GameSpeed": return 0.25d;
                case "Set_GameDelay": return 0.25d;
                case "Set_FPS": return 5d;
                case "Set_MyCharSpeed": return 1d;
                case "Set_XmapTimeout": return 10d;
                case "Set_TimeChangeBg": return 5d;
                case "Set_IntroVolume": return 10d;
                default: return 1d;
            }
        }

        private static void CommitInlineEdit()
        {
            if (string.IsNullOrEmpty(editingValueId))
                return;
            ModMenuItemValues it = FindValue(editingValueId);
            if (it == null)
            {
                CancelInlineEdit();
                return;
            }
            if (it.TrySetFromString(editingValueText, out string err))
            {
                string valStr = it.SelectedValue.ToString(it.IsFloatingPoint ? "0.##" : "0");
                CancelInlineEdit();
                GUI.FocusControl(null);
                ShowStatus("✓ Đã lưu " + it.Title + ": " + valStr, false);
            }
            else
            {
                ShowStatus(err, true);
                focusInlineNextFrame = true;
            }
        }

        internal static void Toggle()
        {
            if (IsOpen)
                Close();
            else
                Open();
        }

        internal static bool ShouldBlockGameInput()
        {
            if (!(GameCanvas.currentScreen is GameScr))
                return false;
            if (IsOpen)
                return true;
            float invScale = lastUiScale > 0.01f ? (1f / lastUiScale) : 1f;
            if (pillVisibleThisFrame)
            {
                Vector2 guiMouse = new Vector2(Input.mousePosition.x * invScale, (Screen.height - Input.mousePosition.y) * invScale);
                if (lastPillRect.Contains(guiMouse))
                    return true;
            }
            if (bossHudVisibleThisFrame)
            {
                Vector2 guiMouse = new Vector2(Input.mousePosition.x * invScale, (Screen.height - Input.mousePosition.y) * invScale);
                if (lastBossHudRect.Contains(guiMouse))
                    return true;
            }
            return false;
        }

        private static bool CanShowInGamePill()
        {
            if (!(GameCanvas.currentScreen is GameScr))
                return false;
            if (Char.isLoadingMap)
                return false;
            if (HideGameUI.isEnabled)
                return false;
            if (ChatTextField.gI().isShow)
                return false;
            if (GameCanvas.menu.showMenu)
                return false;
            if (GameCanvas.currentDialog != null)
                return false;
            return true;
        }

        internal static void OnGUI()
        {
            if (!Main.started)
                return;

            Event ev = Event.current;
            if (ev == null || ev.type == EventType.Used || ev.type == EventType.Ignore || ev.type == EventType.Layout)
                return;

            isRepaintFrame = (ev.type == EventType.Repaint);

            if (isRepaintFrame)
            {
                float dt = Time.unscaledDeltaTime;
                if (dt > 0.0001f)
                {
                    float inst = Mathf.Clamp(1f / dt, 1f, 240f);
                    smoothFps = Mathf.Lerp(smoothFps, inst, 0.08f);
                }
                float now = Time.unscaledTime;
                if (now >= nextFpsTextUpdate)
                {
                    nextFpsTextUpdate = now + 0.25f;
                    cachedFpsText = Mathf.RoundToInt(smoothFps) + " FPS";
                }
                if (now >= nextActiveBoolsUpdate)
                {
                    nextActiveBoolsUpdate = now + 0.2f;
                    cachedActiveBools = ComputeActiveBools();
                }
            }

            EnsureResources();

            float uiScale = GetUiScale();
            lastUiScale = uiScale;
            float uiW = Screen.width / uiScale;
            float uiH = Screen.height / uiScale;
            Matrix4x4 prevMatrix = GUI.matrix;
            if (uiScale > 1.01f)
                GUI.matrix = Matrix4x4.TRS(Vector3.zero, Quaternion.identity, new Vector3(uiScale, uiScale, 1f));

            try
            {
                if (ev.type == EventType.MouseDown && ev.button == 0)
                {
                    pointerDownUiPos = ev.mousePosition;
                    lastDragUiPos = ev.mousePosition;
                    isPointerDragging = false;
                }

                // Handle inline numeric Enter/ESC and modal close BEFORE drawing TextFields
                if (IsOpen && ev.type == EventType.KeyDown)
                {
#if ENABLE_BOSS_COMBO || !PROD_BUILD
                    if (Mod.Auto.BossComboMacro.TryCaptureKeyBind(ev.keyCode))
                    {
                        ev.Use();
                        return;
                    }
#endif
                    if (!string.IsNullOrEmpty(editingValueId))
                    {
                        if (ev.keyCode == KeyCode.Return || ev.keyCode == KeyCode.KeypadEnter)
                        {
                            CommitInlineEdit();
                            ev.Use();
                            return;
                        }
                        if (ev.keyCode == KeyCode.Escape)
                        {
                            CancelInlineEdit();
                            GUI.FocusControl(null);
                            ev.Use();
                            return;
                        }
                    }
                    else
                    {
                        if (ev.keyCode == KeyCode.Escape)
                        {
                            Close();
                            ev.Use();
                            return;
                        }
                        if (ev.keyCode == KeyCode.X &&
                            GUI.GetNameOfFocusedControl() != "CyberSearchBox" &&
                            !HotkeyCommandHandler.IsModifierHeld())
                        {
                            Close();
                            ev.Use();
                            return;
                        }
                    }
                }

                if (!(GameCanvas.currentScreen is GameScr))
                {
                    if (wasInGameScr)
                    {
                        Boss.ClearLiveSpawns();
                        wasInGameScr = false;
                    }
                    pillVisibleThisFrame = false;
                    bossHudVisibleThisFrame = false;
                    MapInfoStripBottomLogicalY = 0;
                    if (IsOpen)
                        IsOpen = false;
                    DrawCornerBrandBadge();
                    return;
                }
                wasInGameScr = true;

                pillVisibleThisFrame = CanShowInGamePill();
                bossHudVisibleThisFrame = Boss.isEnabled && !IsOpen && pillVisibleThisFrame;
                if (bossHudVisibleThisFrame)
                    DrawBossOverlay(uiW);
                if (IsOpen)
                    DrawCommandCenterModal(uiW, uiH);
                if (pillVisibleThisFrame)
                    DrawTopCenterPill(uiW);
                bool panelOpen = (GameCanvas.panel != null && GameCanvas.panel.isShow)
                    || (GameCanvas.panel2 != null && GameCanvas.panel2.isShow);
                bool showMapStrip = pillVisibleThisFrame && !IsOpen && !panelOpen;
                if (!showMapStrip)
                    MapInfoStripBottomLogicalY = 0;
                else if (isRepaintFrame)
                    DrawMapInfoStrip(uiW, uiScale);

                if (ev.type == EventType.MouseUp && ev.button == 0)
                    isPointerDragging = false;
            }
            finally
            {
                GUI.matrix = prevMatrix;
            }
        }

        private static bool ClickRect(Rect r)
        {
            Event e = Event.current;
            if (e == null || e.button != 0)
                return false;
            if (Application.isMobilePlatform)
            {
                if (e.type == EventType.MouseUp && !isPointerDragging && r.Contains(e.mousePosition))
                {
                    e.Use();
                    return true;
                }
                return false;
            }
            if (e.type == EventType.MouseDown && r.Contains(e.mousePosition))
            {
                e.Use();
                return true;
            }
            return false;
        }

        private static void DrawBox(Rect r, BoxSpec spec)
        {
            if (!isRepaintFrame)
                return;
            if (spec.fill.a > 0f)
                GUI.DrawTexture(r, Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0f, spec.fill, 0f, spec.radius);
            if (!Application.isMobilePlatform && spec.topSheen.a > 0f && r.width > spec.radius * 2f + 4f)
            {
                Rect sheen = new Rect(r.x + spec.radius, r.y + 1f, r.width - spec.radius * 2f, 1f);
                GUI.DrawTexture(sheen, Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0f, spec.topSheen, 0f, 0f);
            }
            if (spec.border.a > 0f && spec.borderWidth > 0f)
                GUI.DrawTexture(r, Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0f, spec.border, spec.borderWidth, spec.radius);
        }

        private static Texture2D GetCurrentLogoTex() => texBrandLogo;

        private static void DrawCornerBrandBadge()
        {
            if (!isRepaintFrame)
                return;
            Rect r = new Rect(10f, 10f, 196f, 26f);
            DrawBox(r, boxFpsBadge);
            float x = r.x + 5f;
            Texture2D logoTex = GetCurrentLogoTex();
            if (logoTex != null)
            {
                DrawTexFit(new Rect(x, r.y + 3f, 24f, 20f), logoTex);
                x += 28f;
            }
            else
            {
                DrawTex(new Rect(x + 3f, r.y + 9.5f, 7f, 7f), texDotSky);
                x += 15f;
            }
            DrawLabel(new Rect(x, r.y, 106f, r.height), BRAND_NAME, stLoginBrand);
            DrawLabel(new Rect(x + 106f, r.y, 8f, r.height), "·", stPillMeta);
            DrawLabel(new Rect(x + 114f, r.y, 46f, r.height), cachedFpsText, stFpsText);
        }

        private static void DrawTopCenterPill(float uiW)
        {
            int activeCount = cachedActiveBools;
            int zoneId = TileMap.zoneID;
            string zoneTxt = "K" + zoneId;
            string activeTxt = activeCount + " bật";

            float pillW = DynamicLinkManager.IsAdmin ? 308f : 266f;
            float pillH = 30f;
            Rect pill = new Rect(Mathf.Round((uiW - pillW) * 0.5f), 8f, pillW, pillH);
            lastPillRect = pill;

            if (isRepaintFrame)
            {
                Vector2 mp = Event.current.mousePosition;
                bool hover = pill.Contains(mp);

                DrawBox(pill, hover ? boxPillHover : boxPill);

                // Brand logo on left
                float x = pill.x + 7f;
                Texture2D logoTex = GetCurrentLogoTex();
                if (logoTex != null)
                {
                    DrawTexFit(new Rect(x, pill.y + 5f, 24f, 20f), logoTex);
                    x += 29f;
                }
                else
                {
                    DrawTex(new Rect(x + 4f, pill.y + 11.5f, 7f, 7f), activeCount > 0 ? texDotGreen : texDotSky);
                    x += 16f;
                }

                DrawLabel(new Rect(x, pill.y, 44f, pillH), cachedFpsText, stPillFps);
                x += 43f;
                DrawLabel(new Rect(x, pill.y, 9f, pillH), "·", stPillMeta);
                x += 10f;
                DrawLabel(new Rect(x, pill.y, 24f, pillH), zoneTxt, stPillText);
                x += 22f;
                DrawLabel(new Rect(x, pill.y, 9f, pillH), "·", stPillMeta);
                x += 10f;
                DrawLabel(new Rect(x, pill.y, 38f, pillH), activeTxt, stPillText);
                x += 38f;

                if (DynamicLinkManager.IsAdmin)
                {
                    Rect admR = new Rect(x, pill.y + 7f, 36f, 16f);
                    DrawBox(admR, boxBadgeAdmin);
                    DrawLabel(admR, "ADM", stBadgeAdmin);
                }

                float btnW = 76f;
                Rect btnR = new Rect(pill.xMax - btnW - 4f, pill.y + 4f, btnW, 22f);
                DrawBox(btnR, IsOpen ? boxBtnAccentHover : boxBtnAccent);
                DrawLabel(btnR, IsOpen ? "Đóng [X]" : "Menu [X]", stPillBtn);
            }

            if (ClickRect(pill))
                Toggle();
        }

        private static float MeasureWidth(GUIStyle st, string text)
        {
            if (st == null || string.IsNullOrEmpty(text))
                return 0f;
            tmpMeasureContent.text = text;
            return st.CalcSize(tmpMeasureContent).x;
        }

        private static void DrawMapInfoStrip(float uiW, float uiScale)
        {
            int mapId = TileMap.mapID;
            string rawMapName = TileMap.mapName;
            int zoneId = TileMap.zoneID;
            Char ch = Char.myCharz();
            int cx = ch != null ? ch.cx : 0;
            int cy = ch != null ? ch.cy : 0;
            DateTime now = DateTime.Now;
            long sec = now.Ticks / TimeSpan.TicksPerSecond;

            if (mapId != cachedInfoMapId || !string.Equals(rawMapName, cachedInfoMapRaw, StringComparison.Ordinal))
            {
                cachedInfoMapId = mapId;
                cachedInfoMapRaw = rawMapName;
                cachedInfoMapText = string.IsNullOrEmpty(rawMapName) ? ("Map #" + mapId) : rawMapName;
                cachedInfoMapW = Mathf.Min(150f, Mathf.Ceil(MeasureWidth(stMapName, cachedInfoMapText)) + 2f);
            }
            if (zoneId != cachedInfoZoneId)
            {
                cachedInfoZoneId = zoneId;
                cachedInfoZoneText = "Khu " + zoneId;
                cachedInfoZoneW = Mathf.Ceil(MeasureWidth(stMapZone, cachedInfoZoneText)) + 2f;
            }
            if (cx != cachedInfoX || cy != cachedInfoY)
            {
                cachedInfoX = cx;
                cachedInfoY = cy;
                cachedInfoCoordText = "X:" + cx + " Y:" + cy;
                cachedInfoCoordW = Mathf.Ceil(MeasureWidth(stMapCoord, cachedInfoCoordText)) + 2f;
            }
            if (sec != cachedInfoSec)
            {
                cachedInfoSec = sec;
                cachedInfoTimeText = now.ToString("dd/MM/yyyy HH:mm:ss");
                cachedInfoTimeW = Mathf.Ceil(MeasureWidth(stMapTime, cachedInfoTimeText)) + 2f;
            }

            float zoom = Mathf.Max(1, mGraphics.zoomLevel);
            int arrowLogicalW = (GameScr.imgMenu != null) ? mGraphics.getImageWidth(GameScr.imgMenu) : 14;
            int panelLogicalH = (GameScr.imgPanel != null) ? mGraphics.getImageHeight(GameScr.imgPanel) : 48;
            float arrowClearLogicalX = Mathf.Max(24f, arrowLogicalW + 10f);
            float stripX = Mathf.Round((arrowClearLogicalX * zoom) / uiScale);
            float stripTopLogicalY = Mathf.Max(50f, panelLogicalH + 3f);
            float stripY = Mathf.Round((stripTopLogicalY * zoom) / uiScale);
            float stripH = 24f;
            MapInfoStripBottomLogicalY = Mathf.CeilToInt(((stripY + stripH) * uiScale) / zoom);
            float dotW = 12f;
            float sepW = 11f;
            float padL = 8f, padR = 10f;
            float fixedOtherW = padL + dotW + sepW + cachedInfoZoneW + sepW + cachedInfoCoordW + sepW + cachedInfoTimeW + padR;
            float contentW = fixedOtherW + cachedInfoMapW;
            float maxW = Mathf.Max(160f, uiW - stripX - 10f);
            float stripW = Mathf.Min(contentW, maxW);
            float mapDrawW = Mathf.Max(36f, cachedInfoMapW - Mathf.Max(0f, contentW - stripW));
            Rect r = new Rect(stripX, stripY, stripW, stripH);

            DrawBox(r, boxMapStrip);
            float x = r.x + padL;
            DrawTex(new Rect(x, r.y + (stripH - 6f) * 0.5f, 6f, 6f), texDotSky);
            x += dotW;

            DrawLabel(new Rect(x, r.y, mapDrawW, stripH), cachedInfoMapText, stMapName);
            x += mapDrawW;
            DrawLabel(new Rect(x, r.y, sepW, stripH), "·", stPillMeta);
            x += sepW;

            DrawLabel(new Rect(x, r.y, cachedInfoZoneW, stripH), cachedInfoZoneText, stMapZone);
            x += cachedInfoZoneW;
            DrawLabel(new Rect(x, r.y, sepW, stripH), "·", stPillMeta);
            x += sepW;

            DrawLabel(new Rect(x, r.y, cachedInfoCoordW, stripH), cachedInfoCoordText, stMapCoord);
            x += cachedInfoCoordW;
            DrawLabel(new Rect(x, r.y, sepW, stripH), "·", stPillMeta);
            x += sepW;

            DrawLabel(new Rect(x, r.y, cachedInfoTimeW, stripH), cachedInfoTimeText, stMapTime);
        }

        private static void DrawCommandCenterModal(float uiW, float uiH)
        {
            ModMenuMain.Initialize();

            // Smoked backdrop scrim
            DrawTex(new Rect(0, 0, uiW, uiH), texScrim);

            float maxModalW = Mathf.Max(320f, uiW - 16f);
            float maxModalH = Mathf.Max(260f, uiH - 16f);
            float modalW = Mathf.Min(maxModalW, Mathf.Clamp(uiW - 120f, 680f, 820f));
            float modalH = Mathf.Min(maxModalH, Mathf.Clamp(uiH - 92f, 412f, 496f));
            float modalX = Mathf.Round((uiW - modalW) * 0.5f);
            float modalY = Mathf.Round((uiH - modalH) * 0.5f + 8f);
            Rect modal = new Rect(modalX, modalY, modalW, modalH);

            if (Event.current != null && Event.current.type == EventType.MouseDown && Event.current.button == 0)
            {
                if (!modal.Contains(Event.current.mousePosition) && !lastPillRect.Contains(Event.current.mousePosition))
                {
                    Close();
                    Event.current.Use();
                    return;
                }
            }

            // Desktop uses 1 subtle outer drop shadow; mobile skips expanding shadows to cut full-screen overdraw
            if (!Application.isMobilePlatform)
                DrawBox(new Rect(modal.x - 4f, modal.y - 2f, modal.width + 8f, modal.height + 9f), boxShadow1);

            // Modal outer glass shell
            DrawBox(modal, boxModal);

            float headerH = 54f;
            float footerH = 30f;
            float sidebarW = 174f;

            // Subtle header glass band
            DrawTex(new Rect(modal.x + 1f, modal.y + 1f, modal.width - 2f, headerH - 1f), texHeaderBand);

            // Sidebar panel
            Rect sidebar = new Rect(modal.x + 1f, modal.y + headerH, sidebarW, modal.height - headerH - footerH);
            DrawTex(sidebar, texSidebarBg);

            // Hairline dividers
            DrawTex(new Rect(modal.x + 1f, modal.y + headerH - 1f, modal.width - 2f, 1f), texHeaderSep);
            DrawTex(new Rect(modal.x + sidebarW + 1f, modal.y + headerH, 1f, modal.height - headerH - footerH), texHeaderSep);
            DrawTex(new Rect(modal.x + 1f, modal.yMax - footerH, modal.width - 2f, 1f), texHeaderSep);

            DrawHeader(new Rect(modal.x, modal.y, modal.width, headerH));
            DrawSidebar(sidebar);

            Rect contentArea = new Rect(modal.x + sidebarW + 2f, modal.y + headerH, modal.width - sidebarW - 3f, modal.height - headerH - footerH);
            DrawContent(contentArea);

            DrawFooter(new Rect(modal.x, modal.yMax - footerH, modal.width, footerH));
        }

        private static void DrawHeader(Rect r)
        {
            // Framed 44x34 brand logo emblem
            Rect logoFrame = new Rect(r.x + 14f, r.y + 10f, 44f, 34f);
            if (isRepaintFrame)
            {
                DrawBox(logoFrame, boxLogoFrame);
                Texture2D logoTex = GetCurrentLogoTex();
                if (logoTex != null)
                    DrawTexFit(new Rect(logoFrame.x + 2f, logoFrame.y + 2f, 40f, 30f), logoTex);
                else
                    DrawTex(new Rect(logoFrame.x + 18f, logoFrame.y + 13f, 8f, 8f), texDotSky);

                DrawLabel(new Rect(r.x + 66f, r.y + 10f, 220f, 20f), BRAND_NAME, stTitle);

                if (DynamicLinkManager.IsAdmin)
                {
                    Rect admR = new Rect(r.x + 66f, r.y + 31f, 44f, 14f);
                    DrawBox(admR, boxBadgeAdmin);
                    DrawLabel(admR, "ADMIN", stBadgeAdmin);
                    DrawLabel(new Rect(r.x + 116f, r.y + 29f, 120f, 16f), "v" + DISPLAY_VERSION + " · Bảng điều khiển", stBrandSub);
                }
                else
                {
                    DrawLabel(new Rect(r.x + 66f, r.y + 29f, 160f, 16f), "v" + DISPLAY_VERSION + " · Bảng điều khiển", stBrandSub);
                }
            }

            // Close button
            Rect closeR = new Rect(r.xMax - 42f, r.y + 13f, 28f, 28f);
            if (isRepaintFrame)
            {
                bool closeHover = closeR.Contains(Event.current.mousePosition);
                DrawBox(closeR, closeHover ? boxBtnCloseHover : boxBtnSubtle);
                DrawLabel(closeR, "✕", stCloseText);
            }
            if (ClickRect(closeR))
            {
                Close();
                return;
            }

            // Search box with crisp magnifier icon
            float searchW = 216f;
            Rect searchR = new Rect(closeR.x - searchW - 10f, r.y + 13f, searchW, 28f);
            DrawBox(searchR, boxSearch);

            if (isRepaintFrame && texIconSearch != null)
            {
                Color prev = GUI.color;
                GUI.color = new Color(0.58f, 0.68f, 0.80f, 0.85f);
                DrawTexFit(new Rect(searchR.x + 8f, searchR.y + 7f, 14f, 14f), texIconSearch);
                GUI.color = prev;
            }

            GUI.SetNextControlName("CyberSearchBox");
            float textLeft = searchR.x + 28f;
            string newSearch = GUI.TextField(new Rect(textLeft, searchR.y + 4f, searchR.width - (string.IsNullOrEmpty(searchText) ? 36f : 52f), 20f), searchText, 40, stSearch);
            if (newSearch != searchText)
            {
                searchText = newSearch;
                scrollPos = Vector2.zero;
            }
            if (string.IsNullOrEmpty(searchText))
            {
                DrawLabel(new Rect(textLeft + 1f, searchR.y + 4f, searchR.width - 38f, 20f), "Tìm mọi tính năng...", stSearchPlaceholder);
            }
            else
            {
                Rect clrR = new Rect(searchR.xMax - 24f, searchR.y + 4f, 20f, 20f);
                DrawLabel(clrR, "×", stCloseText);
                if (ClickRect(clrR))
                {
                    searchText = "";
                    scrollPos = Vector2.zero;
                    GUI.FocusControl(null);
                }
            }
        }

        private static void DrawSidebar(Rect r)
        {
            // Bottom live stats card in sidebar (positioned first so tab step fits dynamically)
            Rect statCard = new Rect(r.x + 10f, r.yMax - 62f, r.width - 20f, 52f);
            float startY = r.y + 8f;
            float availH = (statCard.y - 6f) - startY;
            float step = Mathf.Min(33f, availH / TabLabels.Length);
            float itemH = Mathf.Max(25f, step - 3f);
            float y = startY;

            for (int i = 0; i < TabLabels.Length; i++)
            {
                Rect itemR = new Rect(r.x + 8f, y, r.width - 16f, itemH);
                if (isRepaintFrame)
                {
                    bool active = (activeTab == i);
                    bool hover = itemR.Contains(Event.current.mousePosition);

                    if (active)
                    {
                        DrawBox(itemR, boxTabActive);
                        DrawTex(new Rect(itemR.x, itemR.y + 7f, 3f, itemR.height - 14f), texAccentBar);
                    }
                    else if (hover)
                    {
                        DrawBox(itemR, boxTabHover);
                    }

                    // Vector glyph icon
                    float tx = itemR.x + 11f;
                    if (texTabIcons != null && i < texTabIcons.Length && texTabIcons[i] != null)
                    {
                        Color prev = GUI.color;
                        GUI.color = active ? new Color(0.45f, 0.85f, 1f, 1f) : new Color(0.64f, 0.72f, 0.82f, 0.88f);
                        DrawTexFit(new Rect(tx, itemR.y + (itemR.height - 14f) * 0.5f, 14f, 14f), texTabIcons[i]);
                        GUI.color = prev;
                        tx += 21f;
                    }

                    DrawLabel(new Rect(tx, itemR.y, itemR.xMax - tx - 30f, itemR.height), TabLabels[i], active ? stTabTextActive : stTabText);

                    int count = GetTabItemCount(i);
                    bool highlightGreen = false;
                    if (i >= 0 && i <= 3)
                        highlightGreen = CountCategoryActiveBools(i) > 0;
                    else if (i == 4)
                        highlightGreen = Boss.isEnabled || Boss.isDrawLine || Boss.isAutoFocus || count > 0;
                    else if (i == 5)
                        highlightGreen = CountCategoryActiveBools(4) > 0;

                    if (count > 0 || i == 4)
                    {
                        Rect cntR = new Rect(itemR.xMax - 28f, itemR.y + (itemR.height - 16f) * 0.5f, 22f, 16f);
                        DrawBox(cntR, highlightGreen ? boxCardOn : boxBadgeMuted);
                        DrawLabel(cntR, count.ToString(), highlightGreen ? stFpsText : stTabCount);
                    }
                }

                if (ClickRect(itemR))
                {
                    if (activeTab != i)
                    {
                        CancelInlineEdit();
                        activeTab = i;
                        scrollPos = Vector2.zero;
                        GUI.FocusControl(null);
                    }
                }
                y += step;
            }

            if (isRepaintFrame)
            {
                DrawBox(statCard, boxCardIdle);
                int activeBools = cachedActiveBools;
                DrawTex(new Rect(statCard.x + 11f, statCard.y + 14.5f, 7f, 7f), activeBools > 0 ? texDotGreen : texDotSky);
                DrawLabel(new Rect(statCard.x + 23f, statCard.y + 8f, statCard.width - 30f, 18f), activeBools + " tính năng bật", stCardTitle);
                DrawLabel(new Rect(statCard.x + 11f, statCard.y + 27f, statCard.width - 18f, 18f), "FPS: " + Mathf.RoundToInt(smoothFps) + " · Khu " + TileMap.zoneID, stCardDesc);
            }
        }

        private static void DrawContent(Rect area)
        {
            float pad = 14f;
            Rect inner = new Rect(area.x + pad, area.y + pad, area.width - pad * 2f, area.height - pad * 2f);
            string q = string.IsNullOrEmpty(searchText) ? "" : searchText.Trim().ToLowerInvariant();

            if (!string.IsNullOrEmpty(q) && activeTab != 8)
            {
                DrawGlobalSearchResults(inner, q);
                return;
            }

            switch (activeTab)
            {
                case 0:
                case 1:
                case 2:
                case 3:
                    DrawCategoryTab(inner, q, Categories[activeTab]);
                    break;
                case 4:
                    DrawBossTab(inner, q);
                    break;
                case 5:
                    DrawCategoryTab(inner, q, Categories[4]);
                    break;
                case 6:
                    DrawHotkeysTab(inner, q);
                    break;
                case 7:
                    DrawSystemTab(inner, q);
                    break;
                case 8:
                    DrawGuideTab(inner, q);
                    break;
            }
        }

        private static void DrawGlobalSearchResults(Rect area, string q)
        {
            tmpBools.Clear();
            if (ModMenuMain.modMenuItemBools != null)
                foreach (var it in ModMenuMain.modMenuItemBools)
                    if (it != null && MatchesSearch(it.Title, it.Description, q))
                        tmpBools.Add(it);

            tmpValues.Clear();
            if (ModMenuMain.modMenuItemValues != null)
                foreach (var it in ModMenuMain.modMenuItemValues)
                    if (it != null && MatchesSearch(it.Title, it.Description, q))
                        tmpValues.Add(it);

            tmpFuncs.Clear();
            if (ModMenuMain.modMenuItemFunctions != null)
                foreach (var it in ModMenuMain.modMenuItemFunctions)
                    if (it != null && MatchesSearch(it.Title, it.Description, q))
                        tmpFuncs.Add(it);

            tmpHotkeys.Clear();
            if (HotkeyCommandHandler.hotkeyCommands != null)
                foreach (var h in HotkeyCommandHandler.hotkeyCommands)
                {
                    string lbl = GetFriendlyHotkeyName(h.fullCommand);
                    if (MatchesSearch(lbl, h.key.ToString() + " " + h.fullCommand, q))
                        tmpHotkeys.Add(h);
                }

            int total = tmpBools.Count + tmpValues.Count + tmpFuncs.Count + tmpHotkeys.Count;
            if (total == 0)
            {
                DrawLabel(area, "Không tìm thấy tính năng nào khớp \"" + searchText + "\".", stSearchPlaceholder);
                return;
            }

            float gap = 10f;
            float headerH = 20f;
            float headerGap = 6f;
            float sectionGap = 12f;
            float scrollBarW = 10f;
            float contentW = area.width - scrollBarW;
            int cols = contentW >= 440f ? 2 : 1;
            float colW = (contentW - gap * (cols - 1)) / cols;

            float totalH = 0f;
            int sec = 0;
            if (tmpValues.Count > 0)
            {
                totalH += headerH + headerGap + tmpValues.Count * 60f + Mathf.Max(0, tmpValues.Count - 1) * gap;
                sec++;
            }
            if (tmpBools.Count > 0)
            {
                if (sec > 0) totalH += sectionGap;
                int rows = Mathf.CeilToInt(tmpBools.Count / (float)cols);
                totalH += headerH + headerGap + rows * 62f + Mathf.Max(0, rows - 1) * gap;
                sec++;
            }
            if (tmpFuncs.Count > 0)
            {
                if (sec > 0) totalH += sectionGap;
                int rows = Mathf.CeilToInt(tmpFuncs.Count / (float)cols);
                totalH += headerH + headerGap + rows * 64f + Mathf.Max(0, rows - 1) * gap;
                sec++;
            }
            if (tmpHotkeys.Count > 0)
            {
                if (sec > 0) totalH += sectionGap;
                int rows = Mathf.CeilToInt(tmpHotkeys.Count / (float)cols);
                totalH += headerH + headerGap + rows * 52f + Mathf.Max(0, rows - 1) * gap;
            }

            float viewH = Mathf.Max(area.height, totalH + 4f);
            HandleScrollDrag(area, Mathf.Max(0f, viewH - area.height));
            float visTop = scrollPos.y - 4f;
            float visBot = scrollPos.y + area.height + 4f;
            scrollPos = GUI.BeginScrollView(area, scrollPos, new Rect(0, 0, contentW, viewH), false, viewH > area.height, GUIStyle.none, stVScroll);
            Vector2 mp = Event.current != null ? Event.current.mousePosition : Vector2.zero;

            float y = 0f;
            int sIdx = 0;
            Action pendingAction = null;

            if (tmpValues.Count > 0)
            {
                Rect hdr = new Rect(2f, y, contentW, headerH);
                if (hdr.yMax >= visTop && hdr.y <= visBot)
                    DrawLabel(hdr, "ĐIỀU CHỈNH (" + tmpValues.Count + ")", stSectionHeader);
                y += headerH + headerGap;
                for (int i = 0; i < tmpValues.Count; i++)
                {
                    Rect card = new Rect(0, y + i * (60f + gap), contentW, 60f);
                    if (card.yMax < visTop || card.y > visBot) continue;
                    Action act = DrawValueCard(card, tmpValues[i], mp);
                    if (act != null && pendingAction == null) pendingAction = act;
                }
                y += tmpValues.Count * 60f + Mathf.Max(0, tmpValues.Count - 1) * gap;
                sIdx++;
            }
            if (tmpBools.Count > 0)
            {
                if (sIdx > 0) y += sectionGap;
                Rect hdr = new Rect(2f, y, contentW, headerH);
                if (hdr.yMax >= visTop && hdr.y <= visBot)
                    DrawLabel(hdr, "BẬT / TẮT (" + tmpBools.Count + ")", stSectionHeader);
                y += headerH + headerGap;
                int rows = Mathf.CeilToInt(tmpBools.Count / (float)cols);
                for (int i = 0; i < tmpBools.Count; i++)
                {
                    Rect card = new Rect((i % cols) * (colW + gap), y + (i / cols) * (62f + gap), colW, 62f);
                    if (card.yMax < visTop || card.y > visBot) continue;
                    DrawBoolCard(card, tmpBools[i], mp);
                }
                y += rows * 62f + Mathf.Max(0, rows - 1) * gap;
                sIdx++;
            }
            if (tmpFuncs.Count > 0)
            {
                if (sIdx > 0) y += sectionGap;
                Rect hdr = new Rect(2f, y, contentW, headerH);
                if (hdr.yMax >= visTop && hdr.y <= visBot)
                    DrawLabel(hdr, "MENU MỞ RỘNG (" + tmpFuncs.Count + ")", stSectionHeader);
                y += headerH + headerGap;
                int rows = Mathf.CeilToInt(tmpFuncs.Count / (float)cols);
                for (int i = 0; i < tmpFuncs.Count; i++)
                {
                    Rect card = new Rect((i % cols) * (colW + gap), y + (i / cols) * (64f + gap), colW, 64f);
                    if (card.yMax < visTop || card.y > visBot) continue;
                    Action act = DrawFunctionCard(card, tmpFuncs[i], mp);
                    if (act != null && pendingAction == null) pendingAction = act;
                }
                y += rows * 64f + Mathf.Max(0, rows - 1) * gap;
                sIdx++;
            }
            if (tmpHotkeys.Count > 0)
            {
                if (sIdx > 0) y += sectionGap;
                Rect hdr = new Rect(2f, y, contentW, headerH);
                if (hdr.yMax >= visTop && hdr.y <= visBot)
                    DrawLabel(hdr, "PHÍM TẮT (" + tmpHotkeys.Count + ")", stSectionHeader);
                y += headerH + headerGap;
                for (int i = 0; i < tmpHotkeys.Count; i++)
                {
                    HotkeyCommand hk = tmpHotkeys[i];
                    Rect card = new Rect((i % cols) * (colW + gap), y + (i / cols) * (52f + gap), colW, 52f);
                    if (card.yMax < visTop || card.y > visBot) continue;
                    if (isRepaintFrame)
                    {
                        DrawBox(card, card.Contains(mp) ? boxCardHover : boxCardIdle);
                        Rect capR = new Rect(card.x + 10f, card.y + 12f, 34f, 28f);
                        DrawBox(capR, boxKeycap);
                        DrawLabel(capR, hk.key.ToString().ToUpperInvariant(), stKeycap);
                        DrawLabel(new Rect(capR.xMax + 10f, card.y + 8f, card.width - 62f, 20f), Truncate(GetFriendlyHotkeyName(hk.fullCommand), 28), stCardTitle);
                        DrawLabel(new Rect(capR.xMax + 10f, card.y + 27f, card.width - 62f, 18f), "Nhấn phím hoặc chạm để chạy", stCardDesc);
                    }
                    if (ClickRect(card) && pendingAction == null)
                    {
                        HotkeyCommand capHk = hk;
                        pendingAction = () =>
                        {
                            try { capHk.execute(); }
                            catch (Exception ex) { Debug.LogException(ex); }
                        };
                    }
                }
            }

            GUI.EndScrollView();

            if (pendingAction != null)
            {
                Close();
                pendingAction();
            }
        }

        private static ModMenuItemBoolean FindBool(string id)
        {
            ModMenuItemBoolean[] arr = ModMenuMain.modMenuItemBools;
            if (arr == null || string.IsNullOrEmpty(id)) return null;
            for (int i = 0; i < arr.Length; i++)
                if (arr[i] != null && arr[i].ID == id) return arr[i];
            return null;
        }

        private static ModMenuItemValues FindValue(string id)
        {
            ModMenuItemValues[] arr = ModMenuMain.modMenuItemValues;
            if (arr == null || string.IsNullOrEmpty(id)) return null;
            for (int i = 0; i < arr.Length; i++)
                if (arr[i] != null && arr[i].ID == id) return arr[i];
            return null;
        }

        private static ModMenuItemFunction FindFunction(string id)
        {
            ModMenuItemFunction[] arr = ModMenuMain.modMenuItemFunctions;
            if (arr == null || string.IsNullOrEmpty(id)) return null;
            for (int i = 0; i < arr.Length; i++)
                if (arr[i] != null && arr[i].ID == id) return arr[i];
            return null;
        }

        private static List<ModMenuItemBoolean> CollectBools(string[] ids, string q)
        {
            tmpBools.Clear();
            if (ids == null) return tmpBools;
            for (int i = 0; i < ids.Length; i++)
            {
                ModMenuItemBoolean it = FindBool(ids[i]);
                if (it != null && MatchesSearch(it.Title, it.Description, q))
                    tmpBools.Add(it);
            }
            return tmpBools;
        }

        private static List<ModMenuItemValues> CollectValues(string[] ids, string q)
        {
            tmpValues.Clear();
            if (ids == null) return tmpValues;
            for (int i = 0; i < ids.Length; i++)
            {
                ModMenuItemValues it = FindValue(ids[i]);
                if (it != null && MatchesSearch(it.Title, it.Description, q))
                    tmpValues.Add(it);
            }
            return tmpValues;
        }

        private static List<ModMenuItemFunction> CollectFunctions(string[] ids, string q)
        {
            tmpFuncs.Clear();
            if (ids == null) return tmpFuncs;
            for (int i = 0; i < ids.Length; i++)
            {
                ModMenuItemFunction it = FindFunction(ids[i]);
                if (it != null && MatchesSearch(it.Title, it.Description, q))
                    tmpFuncs.Add(it);
            }
            return tmpFuncs;
        }

        private static int CountAliveBosses()
        {
            if (Boss.listBosses == null) return 0;
            int n = 0;
            for (int i = 0; i < Boss.listBosses.Count; i++)
                if (Boss.listBosses[i] != null && !Boss.listBosses[i].isDied) n++;
            return n;
        }

        private static int GetTabItemCount(int tabIndex)
        {
            int catIdx = -1;
            if (tabIndex >= 0 && tabIndex <= 3) catIdx = tabIndex;
            else if (tabIndex == 5) catIdx = 4;

            if (catIdx >= 0 && catIdx < Categories.Length)
            {
                CategoryDef cat = Categories[catIdx];
                int n = 0;
                if (cat.boolIds != null)
                    for (int i = 0; i < cat.boolIds.Length; i++)
                        if (FindBool(cat.boolIds[i]) != null) n++;
                if (cat.valueIds != null)
                    for (int i = 0; i < cat.valueIds.Length; i++)
                        if (FindValue(cat.valueIds[i]) != null) n++;
                if (cat.funcIds != null)
                    for (int i = 0; i < cat.funcIds.Length; i++)
                        if (FindFunction(cat.funcIds[i]) != null) n++;
                return n;
            }
            if (tabIndex == 4)
                return CountAliveBosses();
            if (tabIndex == 6)
                return HotkeyCommandHandler.hotkeyCommands != null ? HotkeyCommandHandler.hotkeyCommands.Count : 0;
            if (tabIndex == 7)
                return ModMenuMain.modMenuItemDeveloperFunctions != null ? ModMenuMain.modMenuItemDeveloperFunctions.Length : 0;
            if (tabIndex == 8)
                return GuideSections.Length;
            return 0;
        }

        private static int CountCategoryActiveBools(int catIndex)
        {
            if (catIndex < 0 || catIndex >= Categories.Length) return 0;
            string[] ids = Categories[catIndex].boolIds;
            if (ids == null) return 0;
            int n = 0;
            for (int i = 0; i < ids.Length; i++)
            {
                ModMenuItemBoolean it = FindBool(ids[i]);
                if (it != null && !it.IsDisabled && it.Value) n++;
            }
            return n;
        }

        private static void DrawCategoryTab(Rect area, string q, CategoryDef cat)
        {
            List<ModMenuItemBoolean> bools = CollectBools(cat.boolIds, q);
            List<ModMenuItemValues> values = CollectValues(cat.valueIds, q);
            List<ModMenuItemFunction> funcs = CollectFunctions(cat.funcIds, q);

            int visibleSections = (bools.Count > 0 ? 1 : 0) + (values.Count > 0 ? 1 : 0) + (funcs.Count > 0 ? 1 : 0);
            if (visibleSections == 0)
            {
                GUI.Label(area, "Không tìm thấy mục phù hợp trong nhóm này.", stSearchPlaceholder);
                return;
            }

            bool showHeaders = visibleSections >= 2;
            float gap = 10f;
            float headerH = 20f;
            float headerGap = 6f;
            float sectionGap = 12f;
            float scrollBarW = 10f;
            float contentW = area.width - scrollBarW;
            int cols = contentW >= 440f ? 2 : 1;
            float colW = (contentW - gap * (cols - 1)) / cols;

            float totalH = 0f;
            int renderedCount = 0;
            for (int s = 0; s < cat.order.Length; s++)
            {
                SectionKind kind = cat.order[s];
                int itemCount = kind == SectionKind.Bools ? bools.Count : (kind == SectionKind.Values ? values.Count : funcs.Count);
                if (itemCount == 0) continue;

                if (renderedCount > 0) totalH += sectionGap;
                if (showHeaders) totalH += headerH + headerGap;

                if (kind == SectionKind.Bools)
                {
                    int rows = Mathf.CeilToInt(bools.Count / (float)cols);
                    totalH += rows * 62f + Mathf.Max(0, rows - 1) * gap;
                }
                else if (kind == SectionKind.Values)
                {
                    totalH += values.Count * 60f + Mathf.Max(0, values.Count - 1) * gap;
                }
                else
                {
                    int rows = Mathf.CeilToInt(funcs.Count / (float)cols);
                    totalH += rows * 64f + Mathf.Max(0, rows - 1) * gap;
                }
                renderedCount++;
            }

            bool showPickHistory = (activeTab == 0);
            List<Mod.PickMob.ItemPickHistory.PickRecord> histFiltered = null;
            float histCardH = 0f;
            int histRows = 0;
            if (showPickHistory)
            {
                List<Mod.PickMob.ItemPickHistory.PickRecord> allRecs = Mod.PickMob.ItemPickHistory.Records;
                tmpHistFiltered.Clear();
                for (int i = 0; i < allRecs.Count && tmpHistFiltered.Count < 40; i++)
                {
                    var r = allRecs[i];
                    if (r == null) continue;
                    if (MatchesSearch(r.ItemName, r.MapName, q))
                        tmpHistFiltered.Add(r);
                }
                histFiltered = tmpHistFiltered;
                histRows = histFiltered.Count;
                histCardH = 44f + (histRows == 0 ? 28f : histRows * 20f + 8f);
                if (renderedCount > 0) totalH += sectionGap;
                totalH += headerH + headerGap + histCardH;
            }

            bool showBgCard = (activeTab == 5);
            List<string> bgPaths = null;
            int bgFileShowCount = 0;
            float bgCardH = 0f;
            if (showBgCard)
            {
                bgPaths = Mod.Background.CustomBackground.GetOrderedPaths();
                bgFileShowCount = Math.Min(6, bgPaths.Count);
                bgCardH = 128f + (bgFileShowCount > 0 ? (bgFileShowCount * 22f + 8f) : 0f);
                totalH += headerH + headerGap + bgCardH;
                if (renderedCount > 0) totalH += sectionGap;
            }

            float viewH = Mathf.Max(area.height, totalH + 4f);
            HandleScrollDrag(area, Mathf.Max(0f, viewH - area.height));
            float visTop = scrollPos.y - 4f;
            float visBot = scrollPos.y + area.height + 4f;
            scrollPos = GUI.BeginScrollView(area, scrollPos, new Rect(0, 0, contentW, viewH), false, viewH > area.height, GUIStyle.none, stVScroll);
            Vector2 mp = Event.current != null ? Event.current.mousePosition : Vector2.zero;

            float y = 0f;
            int sectionIdx = 0;
            Action pendingAction = null;

            if (showBgCard)
            {
                Rect bHdr = new Rect(2f, y, contentW, headerH);
                if (bHdr.yMax >= visTop && bHdr.y <= visBot)
                    DrawLabel(bHdr, "HÌNH NỀN SAU LƯNG (ĐỔI BACKGROUND)", stSectionHeader);
                y += headerH + headerGap;

                Rect bCard = new Rect(0, y, contentW, bgCardH);
                if (bCard.yMax >= visTop && bCard.y <= visBot)
                {
                    DrawBox(bCard, boxCardIdle);
                    float bx = bCard.x + 10f;
                    float by = bCard.y + 9f;
                    bool bgOn = Mod.Background.CustomBackground.isEnabled;
                    Rect enBtn = new Rect(bx, by, 92f, 26f);
                    Rect pickBtn = new Rect(enBtn.xMax + 6f, by, 146f, 26f);
                    Rect prevBtn = new Rect(pickBtn.xMax + 6f, by, 28f, 26f);
                    Rect nextBtn = new Rect(prevBtn.xMax + 4f, by, 28f, 26f);
                    Rect scaleBtn = new Rect(bCard.xMax - 118f, by, 108f, 26f);

                    DrawBox(enBtn, bgOn ? boxCardOn : boxBtnSubtle);
                    DrawBox(pickBtn, pickBtn.Contains(mp) ? boxBtnAccentHover : boxBtnAccent);
                    DrawBox(prevBtn, prevBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                    DrawBox(nextBtn, nextBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                    DrawBox(scaleBtn, scaleBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);

                    DrawLabel(enBtn, bgOn ? "✓ Đang bật" : "○ Đang tắt", stBtnLabel);
                    DrawLabel(pickBtn, "+ Chọn ảnh/GIF/MP4", stBtnAccentLabel);
                    DrawLabel(prevBtn, "◀", stBtnLabel);
                    DrawLabel(nextBtn, "▶", stBtnLabel);
                    DrawLabel(scaleBtn, "Tỉ lệ: " + Mod.Background.CustomBackground.GetScaleModeShortName(), stBtnLabel);

                    if (ClickRect(enBtn))
                    {
                        bool next = !bgOn;
                        if (next && !Mod.Background.CustomBackground.HasActiveBackground() && Mod.Background.CustomBackground.GetOrderedPaths().Count == 0)
                            Mod.Background.CustomBackground.SelectPreset(1);
                        else
                            Mod.Background.CustomBackground.SetState(next);
                        nextActiveBoolsUpdate = 0f;
                        ShowStatus((next ? "✓ Bật" : "○ Tắt") + " hình nền riêng", false);
                    }
                    else if (ClickRect(pickBtn))
                    {
                        Mod.Background.CustomBackground.SelectBackgrounds();
                        ShowStatus("Đang mở cửa sổ chọn ảnh/GIF/MP4...", false);
                    }
                    else if (ClickRect(prevBtn))
                        Mod.Background.CustomBackground.PrevBackground();
                    else if (ClickRect(nextBtn))
                        Mod.Background.CustomBackground.NextBackground();
                    else if (ClickRect(scaleBtn))
                        Mod.Background.CustomBackground.CycleScaleMode();

                    DrawLabel(new Rect(bx + 2f, by + 31f, bCard.width - 24f, 18f),
                        "Hiện tại: " + Truncate(Mod.Background.CustomBackground.GetCurrentDisplayName(), 60),
                        bgOn ? stCardTitleOn : stCardDesc);

                    // 6 built-in themes (3x2 grid)
                    float gridY = by + 53f;
                    float gGap = 6f;
                    float gW = (bCard.width - 20f - gGap * 2f) / 3f;
                    int curPreset = Mod.Background.CustomBackground.ActivePresetId;
                    for (int pi = 0; pi < Mod.Background.CustomBackground.PresetNames.Length; pi++)
                    {
                        int col = pi % 3;
                        int row = pi / 3;
                        Rect pBtn = new Rect(bx + col * (gW + gGap), gridY + row * 31f, gW, 26f);
                        bool isActive = (pi == 0) ? (!bgOn || (curPreset == 0 && bgPaths.Count == 0)) : (bgOn && curPreset == pi);
                        DrawBox(pBtn, isActive ? boxCardOn : (pBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle));
                        DrawLabel(pBtn, (isActive ? "✓ " : "") + Mod.Background.CustomBackground.PresetNames[pi], stBtnLabel);
                        if (ClickRect(pBtn))
                        {
                            Mod.Background.CustomBackground.SelectPreset(pi);
                            nextActiveBoolsUpdate = 0f;
                            ShowStatus("✓ Nền: " + Mod.Background.CustomBackground.PresetNames[pi], false);
                        }
                    }

                    // User custom files list (if any)
                    if (bgFileShowCount > 0)
                    {
                        float fy = gridY + 66f;
                        for (int fi = 0; fi < bgFileShowCount; fi++)
                        {
                            string fPath = bgPaths[fi];
                            string fName = Truncate(System.IO.Path.GetFileName(fPath), 46);
                            bool isCur = bgOn && curPreset == 0 && Mod.Background.CustomBackground.CurrentCustomIndex == fi;
                            Rect rowSel = new Rect(bx, fy, bCard.width - 54f, 19f);
                            Rect rowDel = new Rect(rowSel.xMax + 4f, fy, 30f, 19f);
                            DrawBox(rowSel, isCur ? boxCardOn : (rowSel.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle));
                            DrawBox(rowDel, rowDel.Contains(mp) ? boxBtnCloseHover : boxBtnSubtle);
                            DrawLabel(rowSel, (isCur ? "✓ " : "• ") + fName, stBtnLabel);
                            DrawLabel(rowDel, "×", stBtnLabel);
                            if (ClickRect(rowSel))
                            {
                                Mod.Background.CustomBackground.SelectCustomAt(fi);
                                nextActiveBoolsUpdate = 0f;
                            }
                            else if (ClickRect(rowDel))
                            {
                                Mod.Background.CustomBackground.RemoveCustomAt(fi);
                                nextActiveBoolsUpdate = 0f;
                                break;
                            }
                            fy += 22f;
                        }
                    }
                }
                y += bgCardH;
                sectionIdx++;
            }

            for (int s = 0; s < cat.order.Length; s++)
            {
                SectionKind kind = cat.order[s];
                if (kind == SectionKind.Bools && bools.Count > 0)
                {
                    if (sectionIdx > 0) y += sectionGap;
                    if (showHeaders)
                    {
                        Rect hdr = new Rect(2f, y, contentW, headerH);
                        if (hdr.yMax >= visTop && hdr.y <= visBot)
                            DrawLabel(hdr, "BẬT / TẮT", stSectionHeader);
                        y += headerH + headerGap;
                    }
                    int rows = Mathf.CeilToInt(bools.Count / (float)cols);
                    for (int i = 0; i < bools.Count; i++)
                    {
                        int col = i % cols;
                        int row = i / cols;
                        Rect card = new Rect(col * (colW + gap), y + row * (62f + gap), colW, 62f);
                        if (card.yMax < visTop || card.y > visBot) continue;
                        DrawBoolCard(card, bools[i], mp);
                    }
                    y += rows * 62f + Mathf.Max(0, rows - 1) * gap;
                    sectionIdx++;
                }
                else if (kind == SectionKind.Values && values.Count > 0)
                {
                    if (sectionIdx > 0) y += sectionGap;
                    if (showHeaders)
                    {
                        Rect hdr = new Rect(2f, y, contentW, headerH);
                        if (hdr.yMax >= visTop && hdr.y <= visBot)
                            DrawLabel(hdr, "ĐIỀU CHỈNH", stSectionHeader);
                        y += headerH + headerGap;
                    }
                    for (int i = 0; i < values.Count; i++)
                    {
                        Rect card = new Rect(0, y + i * (60f + gap), contentW, 60f);
                        if (card.yMax < visTop || card.y > visBot) continue;
                        Action act = DrawValueCard(card, values[i], mp);
                        if (act != null && pendingAction == null)
                            pendingAction = act;
                    }
                    y += values.Count * 60f + Mathf.Max(0, values.Count - 1) * gap;
                    sectionIdx++;
                }
                else if (kind == SectionKind.Functions && funcs.Count > 0)
                {
                    if (sectionIdx > 0) y += sectionGap;
                    if (showHeaders)
                    {
                        Rect hdr = new Rect(2f, y, contentW, headerH);
                        if (hdr.yMax >= visTop && hdr.y <= visBot)
                            DrawLabel(hdr, "MENU MỞ RỘNG", stSectionHeader);
                        y += headerH + headerGap;
                    }
                    int rows = Mathf.CeilToInt(funcs.Count / (float)cols);
                    for (int i = 0; i < funcs.Count; i++)
                    {
                        int col = i % cols;
                        int row = i / cols;
                        Rect card = new Rect(col * (colW + gap), y + row * (64f + gap), colW, 64f);
                        if (card.yMax < visTop || card.y > visBot) continue;
                        Action act = DrawFunctionCard(card, funcs[i], mp);
                        if (act != null && pendingAction == null)
                            pendingAction = act;
                    }
                    y += rows * 64f + Mathf.Max(0, rows - 1) * gap;
                    sectionIdx++;
                }
            }

            if (showPickHistory && histFiltered != null)
            {
                if (sectionIdx > 0) y += sectionGap;
                int totalHist = Mod.PickMob.ItemPickHistory.Records.Count;
                Rect hHdr = new Rect(2f, y, contentW, headerH);
                if (hHdr.yMax >= visTop && hHdr.y <= visBot)
                    DrawLabel(hHdr, "LỊCH SỬ NHẶT ĐỒ (" + totalHist + " món)", stSectionHeader);
                y += headerH + headerGap;

                Rect hCard = new Rect(0, y, contentW, histCardH);
                if (hCard.yMax >= visTop && hCard.y <= visBot)
                {
                    DrawBox(hCard, boxCardIdle);
                    float bx = hCard.x + 10f;
                    float by = hCard.y + 8f;
                    Rect bEn = new Rect(bx, by, 108f, 26f);
                    Rect bGG = new Rect(bEn.xMax + 6f, by, 130f, 26f);
                    Rect bExp = new Rect(bGG.xMax + 6f, by, 84f, 26f);
                    Rect bClr = new Rect(hCard.xMax - 92f, by, 82f, 26f);

                    DrawBox(bEn, Mod.PickMob.ItemPickHistory.IsEnabled ? boxCardOn : boxBtnSubtle);
                    DrawBox(bGG, Mod.PickMob.ItemPickHistory.IncludeGoldGem ? boxCardOn : boxBtnSubtle);
                    DrawBox(bExp, bExp.Contains(mp) ? boxBtnAccentHover : boxBtnSubtle);
                    DrawBox(bClr, bClr.Contains(mp) ? boxBtnCloseHover : boxBtnSubtle);

                    DrawLabel(bEn, (Mod.PickMob.ItemPickHistory.IsEnabled ? "✓ " : "○ ") + "Ghi lịch sử", stBtnLabel);
                    DrawLabel(bGG, (Mod.PickMob.ItemPickHistory.IncludeGoldGem ? "✓ " : "○ ") + "Gồm Vàng/Ngọc", stBtnLabel);
                    DrawLabel(bExp, "Xuất .txt", stBtnLabel);
                    DrawLabel(bClr, "Xóa lịch sử", stBtnLabel);

                    if (ClickRect(bEn)) { bool next = !Mod.PickMob.ItemPickHistory.IsEnabled; Mod.PickMob.ItemPickHistory.SetEnabled(next); ShowStatus((next ? "✓ Bật" : "○ Tắt") + " ghi lịch sử nhặt đồ", false); }
                    else if (ClickRect(bGG)) { bool next = !Mod.PickMob.ItemPickHistory.IncludeGoldGem; Mod.PickMob.ItemPickHistory.SetIncludeGoldGem(next); ShowStatus(next ? "✓ Ghi cả Vàng/Ngọc" : "○ Bỏ qua Vàng/Ngọc", false); }
                    else if (ClickRect(bExp)) { string fp = Mod.PickMob.ItemPickHistory.ExportToTxt(); ShowStatus(!string.IsNullOrEmpty(fp) ? "✓ Đã xuất LichSuNhatDo.txt" : "Lỗi xuất file lịch sử", string.IsNullOrEmpty(fp)); }
                    else if (ClickRect(bClr)) { Mod.PickMob.ItemPickHistory.Clear(); ShowStatus("✓ Đã xóa lịch sử nhặt đồ", false); }

                    float ry = by + 34f;
                    if (histFiltered.Count == 0)
                    {
                        DrawLabel(new Rect(hCard.x + 12f, ry, hCard.width - 24f, 22f),
                            "Chưa nhặt vật phẩm nào (đang ghi tự động khi nhặt đồ).", stCardDesc);
                    }
                    else
                    {
                        for (int i = 0; i < histFiltered.Count; i++)
                        {
                            var r = histFiltered[i];
                            Rect rowR = new Rect(hCard.x + 10f, ry, hCard.width - 20f, 18f);
                            if (rowR.yMax >= visTop && rowR.y <= visBot)
                            {
                                string line = "[" + r.Time + "] " + r.ItemName + " x" + r.Quantity + "  ·  " + r.MapName + " (K" + r.ZoneId + ")";
                                DrawLabel(rowR, Truncate(line, 76), i == 0 ? stCardTitleOn : stCardDesc);
                            }
                            ry += 20f;
                        }
                    }
                }
                y += histCardH;
            }

            GUI.EndScrollView();

            if (pendingAction != null)
            {
                Close();
                pendingAction();
            }
        }

        private static void DrawBoolCard(Rect card, ModMenuItemBoolean it, Vector2 mp)
        {
            bool disabled = it.IsDisabled;
            bool isOn = !disabled && it.Value;

            if (isRepaintFrame)
            {
                bool hover = !disabled && card.Contains(mp);
                BoxSpec bg = disabled ? boxCardDisabled : (isOn ? (hover ? boxCardOnHover : boxCardOn) : (hover ? boxCardHover : boxCardIdle));
                DrawBox(card, bg);

                if (isOn)
                    DrawBox(new Rect(card.x + 1f, card.y + 12f, 3f, card.height - 24f), boxOnStripe);

                float textW = card.width - 74f;
                DrawLabel(new Rect(card.x + 13f, card.y + 10f, textW, 20f), Truncate(it.Title, 28), disabled ? stCardTitleDim : (isOn ? stCardTitleOn : stCardTitle));
                string boolSub = (disabled && !string.IsNullOrEmpty(it.DisabledReason)) ? it.DisabledReason : it.Description;
                DrawLabel(new Rect(card.x + 13f, card.y + 31f, textW, 20f), Truncate(boolSub, 40), disabled ? stCardDescDim : stCardDesc);

                string animKey = it.ID ?? it.Title;
                DrawAnimatedToggle(animKey, new Rect(card.xMax - 49f, card.y + 21f, 36f, 20f), isOn, disabled);
            }

            if (ClickRect(card))
            {
                if (disabled)
                {
                    if (!string.IsNullOrEmpty(it.DisabledReason))
                        ShowStatus(it.DisabledReason, true);
                }
                else
                {
                    it.SwitchSelection();
                    nextActiveBoolsUpdate = 0f;
                    ShowStatus((it.Value ? "✓ Bật " : "○ Tắt ") + it.Title, false);
                }
            }
        }

        private static Action DrawValueCard(Rect card, ModMenuItemValues it, Vector2 mp)
        {
            bool disabled = it.IsDisabled;
            bool isEditing = !disabled && editingValueId == it.ID;

            if (isRepaintFrame)
            {
                bool hover = !disabled && card.Contains(mp);
                DrawBox(card, disabled ? boxCardDisabled : (isEditing ? boxCardOn : (hover ? boxCardHover : boxCardIdle)));

                float rightControlsW = it.Values != null ? 198f : 204f;
                float textW = card.width - rightControlsW - 24f;
                DrawLabel(new Rect(card.x + 13f, card.y + 9f, textW, 20f), it.Title, disabled ? stCardTitleDim : (isEditing ? stCardTitleOn : stCardTitle));

                string sub;
                if (disabled && !string.IsNullOrEmpty(it.DisabledReason))
                    sub = it.DisabledReason;
                else if (it.Values != null)
                    sub = it.getSelectedValue();
                else
                    sub = it.Description + (it.MinValue != it.MaxValue ? $" ({it.MinValue:0.##}–{it.MaxValue:0.##})" : "");
                DrawLabel(new Rect(card.x + 13f, card.y + 30f, textW, 20f), Truncate(sub, 56), disabled ? stCardDescDim : stCardDesc);
            }

            if (it.Values != null)
            {
                Rect prevR = new Rect(card.xMax - 196f, card.y + 16f, 26f, 28f);
                Rect valR = new Rect(prevR.xMax + 4f, card.y + 16f, 124f, 28f);
                Rect nextR = new Rect(valR.xMax + 4f, card.y + 16f, 26f, 28f);

                if (isRepaintFrame)
                {
                    DrawBox(prevR, prevR.Contains(mp) && !disabled ? boxBtnSubtleHover : boxBtnSubtle);
                    DrawBox(valR, boxKeycap);
                    DrawBox(nextR, nextR.Contains(mp) && !disabled ? boxBtnSubtleHover : boxBtnSubtle);

                    DrawLabel(prevR, "◀", stBtnLabel);
                    DrawLabel(valR, Truncate(it.getSelectedValue(), 18), stValueChip);
                    DrawLabel(nextR, "▶", stBtnLabel);
                }

                if (!disabled && ClickRect(prevR))
                {
                    double idx = it.SelectedValue - 1;
                    if (idx < 0) idx = it.Values.Length - 1;
                    it.SelectedValue = idx;
                    ShowStatus("✓ " + it.Title + ": " + it.getSelectedValue(), false);
                }
                else if (!disabled && (ClickRect(nextR) || ClickRect(valR)))
                {
                    it.SwitchSelection();
                    ShowStatus("✓ " + it.Title + ": " + it.getSelectedValue(), false);
                }
                else if (disabled && ClickRect(card) && !string.IsNullOrEmpty(it.DisabledReason))
                {
                    ShowStatus(it.DisabledReason, true);
                }
            }
            else if (isEditing)
            {
                Rect inputR = new Rect(card.xMax - 204f, card.y + 16f, 108f, 28f);
                Rect saveR = new Rect(inputR.xMax + 6f, card.y + 16f, 50f, 28f);
                Rect cancelR = new Rect(saveR.xMax + 4f, card.y + 16f, 26f, 28f);

                if (isRepaintFrame)
                {
                    DrawBox(inputR, boxSearch);
                    DrawBox(saveR, saveR.Contains(mp) ? boxBtnAccentHover : boxBtnAccent);
                    DrawBox(cancelR, cancelR.Contains(mp) ? boxBtnCloseHover : boxBtnSubtle);
                }

                GUI.SetNextControlName("CyberInlineValue");
                editingValueText = GUI.TextField(new Rect(inputR.x + 8f, inputR.y + 4f, inputR.width - 16f, 20f), editingValueText, 12, stSearch);
                if (focusInlineNextFrame)
                {
                    GUI.FocusControl("CyberInlineValue");
                    focusInlineNextFrame = false;
                }

                DrawLabel(saveR, "Lưu", stBtnAccentLabel);
                DrawLabel(cancelR, "✕", stBtnLabel);

                if (ClickRect(saveR))
                    CommitInlineEdit();
                else if (ClickRect(cancelR))
                {
                    CancelInlineEdit();
                    GUI.FocusControl(null);
                }
            }
            else
            {
                Rect minusR = new Rect(card.xMax - 204f, card.y + 16f, 26f, 28f);
                Rect valR = new Rect(minusR.xMax + 4f, card.y + 16f, 64f, 28f);
                Rect plusR = new Rect(valR.xMax + 4f, card.y + 16f, 26f, 28f);
                Rect editR = new Rect(plusR.xMax + 6f, card.y + 16f, 54f, 28f);

                if (isRepaintFrame)
                {
                    DrawBox(minusR, minusR.Contains(mp) && !disabled ? boxBtnSubtleHover : boxBtnSubtle);
                    DrawBox(valR, boxKeycap);
                    DrawBox(plusR, plusR.Contains(mp) && !disabled ? boxBtnSubtleHover : boxBtnSubtle);
                    DrawBox(editR, editR.Contains(mp) && !disabled ? boxBtnAccentHover : (disabled ? boxBadgeMuted : boxBtnAccent));

                    DrawLabel(minusR, "−", stBtnLabel);
                    DrawLabel(valR, it.SelectedValue.ToString(it.IsFloatingPoint ? "0.##" : "0"), stValueChip);
                    DrawLabel(plusR, "+", stBtnLabel);
                    DrawLabel(editR, disabled ? "Khóa" : "Sửa", disabled ? stTabCount : stBtnAccentLabel);
                }

                if (!disabled)
                {
                    double step = GetStepForValue(it);
                    if (ClickRect(minusR))
                    {
                        double next = Math.Max(it.MinValue, Math.Round(it.SelectedValue - step, 2));
                        if (!it.IsFloatingPoint) next = Math.Round(next);
                        it.SelectedValue = next;
                        ShowStatus("✓ Đã lưu " + it.Title + ": " + it.SelectedValue.ToString(it.IsFloatingPoint ? "0.##" : "0"), false);
                    }
                    else if (ClickRect(plusR))
                    {
                        double next = Math.Min(it.MaxValue, Math.Round(it.SelectedValue + step, 2));
                        if (!it.IsFloatingPoint) next = Math.Round(next);
                        it.SelectedValue = next;
                        ShowStatus("✓ Đã lưu " + it.Title + ": " + it.SelectedValue.ToString(it.IsFloatingPoint ? "0.##" : "0"), false);
                    }
                    else if (ClickRect(editR) || ClickRect(valR))
                    {
                        editingValueId = it.ID;
                        editingValueText = it.SelectedValue.ToString(it.IsFloatingPoint ? "0.##" : "0", System.Globalization.CultureInfo.InvariantCulture);
                        focusInlineNextFrame = true;
                    }
                }
                else if (ClickRect(card) && !string.IsNullOrEmpty(it.DisabledReason))
                {
                    ShowStatus(it.DisabledReason, true);
                }
            }
            return null;
        }

        private static Action DrawFunctionCard(Rect card, ModMenuItemFunction it, Vector2 mp)
        {
            bool disabled = it.IsDisabled;

            if (isRepaintFrame)
            {
                bool hover = !disabled && card.Contains(mp);
                bool isAdminItem = it.ID == "DynamicLinkWebAdmin";

                BoxSpec bg = disabled ? boxCardDisabled : (hover ? boxCardHover : boxCardIdle);
                DrawBox(card, bg);

                if (isAdminItem && !disabled)
                    DrawBox(new Rect(card.x + 1f, card.y + 12f, 3f, card.height - 24f), boxOnStripe);

                float textW = card.width - 74f;
                DrawLabel(new Rect(card.x + 13f, card.y + 11f, textW, 20f), Truncate(it.Title, 28), disabled ? stCardTitleDim : (isAdminItem ? stCardTitleOn : stCardTitle));
                DrawLabel(new Rect(card.x + 13f, card.y + 32f, textW, 20f), Truncate(it.Description, 38), disabled ? stCardDescDim : stCardDesc);

                Rect pillBtn = new Rect(card.xMax - 55f, card.y + 20f, 44f, 24f);
                DrawBox(pillBtn, disabled ? boxBadgeMuted : (isAdminItem ? boxBtnAccent : (hover ? boxBtnAccentHover : boxBtnSubtle)));
                DrawLabel(pillBtn, disabled ? "Khóa" : "Mở", disabled ? stTabCount : stBtnAccentLabel);
            }

            if (ClickRect(card))
            {
                if (disabled)
                {
                    if (!string.IsNullOrEmpty(it.DisabledReason))
                        GameScr.info1.addInfo(it.DisabledReason, 0);
                }
                else
                {
                    return it.Action;
                }
            }
            return null;
        }

        private static void DrawHotkeysTab(Rect area, string q)
        {
            List<HotkeyCommand> list = HotkeyCommandHandler.hotkeyCommands;
            if (list == null) return;

            tmpHotkeys.Clear();
            foreach (var h in list)
            {
                string label = GetFriendlyHotkeyName(h.fullCommand);
                string keyStr = h.key.ToString().ToUpperInvariant();
                if (MatchesSearch(label, keyStr + " " + h.fullCommand, q))
                    tmpHotkeys.Add(h);
            }

            float gap = 10f;
            float cardH = 52f;
            int cols = area.width >= 440f ? 2 : 1;
            float scrollBarW = 10f;
            float colW = (area.width - scrollBarW - gap * (cols - 1)) / cols;
            int rows = Mathf.CeilToInt(tmpHotkeys.Count / (float)cols);
            float viewH = Mathf.Max(area.height, rows * (cardH + gap));

            HandleScrollDrag(area, Mathf.Max(0f, viewH - area.height));
            float visTop = scrollPos.y - 4f;
            float visBot = scrollPos.y + area.height + 4f;
            scrollPos = GUI.BeginScrollView(area, scrollPos, new Rect(0, 0, area.width - scrollBarW, viewH), false, viewH > area.height, GUIStyle.none, stVScroll);
            Vector2 mp = Event.current != null ? Event.current.mousePosition : Vector2.zero;

            Action pendingAction = null;
            for (int i = 0; i < tmpHotkeys.Count; i++)
            {
                int col = i % cols;
                int row = i / cols;
                Rect card = new Rect(col * (colW + gap), row * (cardH + gap), colW, cardH);
                if (card.yMax < visTop || card.y > visBot) continue;
                HotkeyCommand hk = tmpHotkeys[i];

                if (isRepaintFrame)
                {
                    bool hover = card.Contains(mp);
                    DrawBox(card, hover ? boxCardHover : boxCardIdle);

                    Rect capR = new Rect(card.x + 10f, card.y + 12f, 34f, 28f);
                    DrawBox(capR, boxKeycap);
                    DrawLabel(capR, hk.key.ToString().ToUpperInvariant(), stKeycap);

                    string label = GetFriendlyHotkeyName(hk.fullCommand);
                    DrawLabel(new Rect(capR.xMax + 10f, card.y + 8f, card.width - 62f, 20f), Truncate(label, 28), stCardTitle);
                    DrawLabel(new Rect(capR.xMax + 10f, card.y + 27f, card.width - 62f, 18f), "Nhấn phím hoặc chạm để chạy", stCardDesc);
                }

                if (ClickRect(card) && pendingAction == null)
                {
                    HotkeyCommand capHk = hk;
                    pendingAction = () =>
                    {
                        try { capHk.execute(); }
                        catch (Exception ex) { Debug.LogException(ex); }
                    };
                }
            }
            GUI.EndScrollView();

            if (pendingAction != null)
            {
                Close();
                pendingAction();
            }
        }

        private static void DrawBossTab(Rect area, string q)
        {
            List<ModMenuItemBoolean> bossBools = CollectBools(BossBoolIds, "");
            tmpBosses.Clear();
            int aliveCount = 0;
            int totalCount = Boss.listBosses != null ? Boss.listBosses.Count : 0;
            if (Boss.listBosses != null)
            {
                for (int i = Boss.listBosses.Count - 1; i >= 0; i--)
                {
                    Boss b = Boss.listBosses[i];
                    if (b == null) continue;
                    if (!b.isDied) aliveCount++;
                    if (MatchesSearch(b.name, (b.map ?? "") + " " + (b.killer ?? ""), q))
                        tmpBosses.Add(b);
                }
            }
            // Sort alive bosses first, newest first within each group
            tmpBosses.Sort((a, b) =>
            {
                if (a.isDied != b.isDied) return a.isDied ? 1 : -1;
                return b.AppearTime.CompareTo(a.AppearTime);
            });

            float gap = 10f;
            float scrollBarW = 10f;
            float contentW = area.width - scrollBarW;
            int cols = contentW >= 440f ? 2 : 1;
            float colW = (contentW - gap * (cols - 1)) / cols;
            int boolRows = Mathf.CeilToInt(bossBools.Count / (float)cols);

#if ENABLE_BOSS_COMBO || !PROD_BUILD
            Char meCombo = Char.myCharz();
            tmpPickableSkills.Clear();
            List<Skill> pickableSkills = tmpPickableSkills;
            if (meCombo != null && meCombo.vSkillFight != null)
            {
                for (int i = 0; i < meCombo.vSkillFight.size(); i++)
                {
                    Skill sk = meCombo.vSkillFight.elementAt(i) as Skill;
                    if (sk == null || sk.template == null) continue;
                    if (sk.template.maxPoint > 0 && sk.point <= 0) continue;
                    if (sk.template.id == 10 || sk.template.id == 11 || sk.template.id == 14) continue;
                    pickableSkills.Add(sk);
                }
            }
            int skillCols = 3;
            int skillRows = Mathf.Max(1, Mathf.CeilToInt(pickableSkills.Count / (float)skillCols));
            float comboPanelH = 44f + 34f + skillRows * 26f + Mathf.Max(0, skillRows - 1) * 6f + 16f + 38f + 20f;
            float totalH = 26f + comboPanelH + 12f + 26f + boolRows * 62f + Mathf.Max(0, boolRows - 1) * gap + 12f + 32f + 12f + 26f;
#else
            float totalH = 26f + boolRows * 62f + Mathf.Max(0, boolRows - 1) * gap + 12f + 32f + 12f + 26f;
#endif
            if (tmpBosses.Count == 0)
                totalH += 64f;
            else
                totalH += tmpBosses.Count * 58f + Mathf.Max(0, tmpBosses.Count - 1) * gap;

            float viewH = Mathf.Max(area.height, totalH + 4f);
            HandleScrollDrag(area, Mathf.Max(0f, viewH - area.height));
            float visTop = scrollPos.y - 4f;
            float visBot = scrollPos.y + area.height + 4f;
            scrollPos = GUI.BeginScrollView(area, scrollPos, new Rect(0, 0, contentW, viewH), false, viewH > area.height, GUIStyle.none, stVScroll);
            Vector2 mp = Event.current != null ? Event.current.mousePosition : Vector2.zero;

            float y = 0f;
            Action pendingAction = null;

            // Dedicated configurable Boss Combo + Custom Hotkey card (inline smooth editor)
#if ENABLE_BOSS_COMBO || !PROD_BUILD
            Mod.Auto.BossComboMacro.EnsurePrefsLoaded();
            DrawLabel(new Rect(2f, y, contentW, 20f), "COMBO KS BOSS 100% (1 BẤM TỰ ĂN BOSS)", stSectionHeader);
            y += 26f;
            Rect comboCard = new Rect(0, y, contentW, comboPanelH);
            if (comboCard.yMax >= visTop && comboCard.y <= visBot)
            {
                DrawBox(comboCard, Mod.Auto.BossComboMacro.IsRunning ? boxCardOn : boxCardIdle);

                // Row 1: Hotkey + Rebind + Preset + Clear + Delay Stepper + Run
                float r1y = comboCard.y + 10f;
                string hkLabel = Mod.Auto.BossComboMacro.IsWaitingForKeyBind ? "Nhấn phím..." : Mod.Auto.BossComboMacro.GetHotkeyLabel();
                Rect hkCap = new Rect(comboCard.x + 10f, r1y, 70f, 26f);
                Rect rebindBtn = new Rect(hkCap.xMax + 6f, r1y, 72f, 26f);
                Rect presetBtn = new Rect(rebindBtn.xMax + 6f, r1y, 58f, 26f);
                Rect clrBtn = new Rect(presetBtn.xMax + 6f, r1y, 46f, 26f);
                Rect runBtn = new Rect(comboCard.xMax - 104f, r1y, 94f, 26f);
                Rect delayPlus = new Rect(runBtn.x - 28f, r1y, 22f, 26f);
                Rect delayVal = new Rect(delayPlus.x - 48f, r1y, 46f, 26f);
                Rect delayMinus = new Rect(delayVal.x - 24f, r1y, 22f, 26f);

                DrawBox(hkCap, Mod.Auto.BossComboMacro.IsWaitingForKeyBind ? boxBtnAccent : boxKeycap);
                DrawBox(rebindBtn, rebindBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawBox(presetBtn, presetBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawBox(clrBtn, clrBtn.Contains(mp) ? boxBtnCloseHover : boxBtnSubtle);
                DrawBox(delayMinus, delayMinus.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawBox(delayVal, boxKeycap);
                DrawBox(delayPlus, delayPlus.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawBox(runBtn, Mod.Auto.BossComboMacro.IsRunning ? boxCardOn : (runBtn.Contains(mp) ? boxBtnAccentHover : boxBtnAccent));

                DrawLabel(hkCap, hkLabel, stKeycap);
                DrawLabel(rebindBtn, "Đổi phím", stBtnLabel);
                DrawLabel(presetBtn, "Gợi ý", stBtnLabel);
                DrawLabel(clrBtn, "Xóa", stBtnLabel);
                DrawLabel(delayMinus, "−", stBtnLabel);
                DrawLabel(delayVal, Mod.Auto.BossComboMacro.StepDelayMs + "ms", stValueChip);
                DrawLabel(delayPlus, "+", stBtnLabel);
                DrawLabel(runBtn, Mod.Auto.BossComboMacro.IsRunning ? "✓ Đang bật" : "Bật KS", stBtnAccentLabel);

                if (ClickRect(rebindBtn)) Mod.Auto.BossComboMacro.BeginKeyBind();
                else if (ClickRect(presetBtn)) { Mod.Auto.BossComboMacro.LoadSmartPreset(false); ShowStatus("✓ Đã nạp Combo gợi ý!", false); }
                else if (ClickRect(clrBtn)) { Mod.Auto.BossComboMacro.ClearCombo(); ShowStatus("Đã xóa chuỗi Combo!", false); }
                else if (ClickRect(delayMinus)) Mod.Auto.BossComboMacro.AdjustDelay(-15);
                else if (ClickRect(delayPlus)) Mod.Auto.BossComboMacro.AdjustDelay(15);
                else if (ClickRect(runBtn)) Mod.Auto.BossComboMacro.ToggleRun();

                // Row 2: Active ordered Combo chips (click any chip to remove)
                float r2y = r1y + 34f;
                int stepCnt = Mod.Auto.BossComboMacro.ComboSkillIds.Count;
                if (stepCnt == 0)
                {
                    DrawLabel(new Rect(comboCard.x + 12f, r2y, comboCard.width - 24f, 24f),
                        "Bấm các skill bên dưới để xếp chuỗi Combo (tối đa 8 bước)...", stCardDesc);
                }
                else
                {
                    float cx = comboCard.x + 10f;
                    float availW = comboCard.width - 20f;
                    float chipGap = 5f;
                    float maxChipW = stepCnt <= 4 ? 136f : 108f;
                    float chipW = Mathf.Min(maxChipW, (availW - chipGap * Math.Max(0, stepCnt - 1)) / Math.Max(1, stepCnt));
                    for (int i = 0; i < stepCnt; i++)
                    {
                        sbyte sid = Mod.Auto.BossComboMacro.ComboSkillIds[i];
                        string nm = Truncate(Mod.Auto.BossComboMacro.GetSkillShortName(meCombo, sid), stepCnt <= 4 ? 13 : 9);
                        Rect chip = new Rect(cx, r2y, chipW, 24f);
                        DrawBox(chip, chip.Contains(mp) ? boxBtnCloseHover : boxCardOn);
                        DrawLabel(chip, (i + 1) + "." + nm + " ×", stBtnLabel);
                        if (ClickRect(chip))
                        {
                            Mod.Auto.BossComboMacro.RemoveSkillAt(i);
                            break;
                        }
                        cx += chipW + chipGap;
                    }
                }

                // Row 3: Inline learned-skills picker grid (click to append)
                float r3y = r2y + 34f;
                if (pickableSkills.Count == 0)
                {
                    DrawLabel(new Rect(comboCard.x + 12f, r3y, comboCard.width - 24f, 22f),
                        "Chưa tải danh sách kỹ năng nhân vật.", stCardDesc);
                }
                else
                {
                    float skGap = 6f;
                    float skW = (comboCard.width - 20f - skGap * (skillCols - 1)) / skillCols;
                    for (int i = 0; i < pickableSkills.Count; i++)
                    {
                        Skill sk = pickableSkills[i];
                        int col = i % skillCols;
                        int row = i / skillCols;
                        Rect skBtn = new Rect(comboCard.x + 10f + col * (skW + skGap), r3y + row * (26f + 6f), skW, 26f);
                        bool inCombo = Mod.Auto.BossComboMacro.ComboSkillIds.Contains(sk.template.id);
                        DrawBox(skBtn, skBtn.Contains(mp) ? boxBtnAccentHover : (inCombo ? boxTabActive : boxBtnSubtle));
                        DrawLabel(skBtn, "+ " + Truncate(sk.template.name, 19), stBtnLabel);
                        if (ClickRect(skBtn))
                        {
                            Mod.Auto.BossComboMacro.AddSkillToCombo(sk.template.id);
                            ShowStatus("✓ Đã thêm " + sk.template.name + " vào Combo", false);
                        }
                    }
                }

                // Row 4: Live armed status + burst estimator + Option toggles
                float optY = comboCard.yMax - 36f;
                string infoState = Mod.Auto.BossComboMacro.IsRunning
                    ? (Mod.Auto.BossComboMacro.IsEngagingBoss ? "● ĐANG KHÓA BOSS [" : "● ĐANG CANH BOSS [") + Mod.Auto.BossComboMacro.GetHotkeyLabel() + "]"
                    : "○ Sẵn sàng — Cấu hình xong bấm [" + Mod.Auto.BossComboMacro.GetHotkeyLabel() + "] hoặc Bật KS";
                DrawLabel(new Rect(comboCard.x + 12f, optY - 21f, comboCard.width - 24f, 18f),
                    infoState + "  ·  " + Mod.Auto.BossComboMacro.GetEstimatedBurstLabel(),
                    Mod.Auto.BossComboMacro.IsRunning ? stCardTitleOn : stCardDesc);
                float optW = (comboCard.width - 20f - 16f) / 3f;
                Rect ksBtn = new Rect(comboCard.x + 10f, optY, optW, 26f);
                Rect cnBtn = new Rect(ksBtn.xMax + 8f, optY, optW, 26f);
                Rect tlBtn = new Rect(cnBtn.xMax + 8f, optY, optW, 26f);

                DrawBox(ksBtn, Mod.Auto.BossComboMacro.SmartKsFinish ? boxCardOn : boxBtnSubtle);
                DrawBox(cnBtn, Mod.Auto.BossComboMacro.AutoCuongNo ? boxCardOn : boxBtnSubtle);
                DrawBox(tlBtn, Mod.Auto.BossComboMacro.AutoTeleToBoss ? boxCardOn : boxBtnSubtle);
                DrawLabel(ksBtn, (Mod.Auto.BossComboMacro.SmartKsFinish ? "✓ " : "○ ") + "Tự canh KS 100%", stBtnLabel);
                DrawLabel(cnBtn, (Mod.Auto.BossComboMacro.AutoCuongNo ? "✓ " : "○ ") + "Tự Cuồng nộ", stBtnLabel);
                DrawLabel(tlBtn, (Mod.Auto.BossComboMacro.AutoTeleToBoss ? "✓ " : "○ ") + "Tự áp sát Boss", stBtnLabel);

                if (ClickRect(ksBtn)) { Mod.Auto.BossComboMacro.SmartKsFinish = !Mod.Auto.BossComboMacro.SmartKsFinish; Mod.Auto.BossComboMacro.SavePrefs(); }
                else if (ClickRect(cnBtn)) { Mod.Auto.BossComboMacro.AutoCuongNo = !Mod.Auto.BossComboMacro.AutoCuongNo; Mod.Auto.BossComboMacro.SavePrefs(); }
                else if (ClickRect(tlBtn)) { Mod.Auto.BossComboMacro.AutoTeleToBoss = !Mod.Auto.BossComboMacro.AutoTeleToBoss; Mod.Auto.BossComboMacro.SavePrefs(); }
            }
            y += comboPanelH + 12f;
#endif

            DrawLabel(new Rect(2f, y, contentW, 20f), "TÙY CHỈNH SĂN BOSS", stSectionHeader);
            y += 26f;
            for (int i = 0; i < bossBools.Count; i++)
            {
                Rect card = new Rect((i % cols) * (colW + gap), y + (i / cols) * (62f + gap), colW, 62f);
                if (card.yMax >= visTop && card.y <= visBot)
                    DrawBoolCard(card, bossBools[i], mp);
            }
            y += boolRows * 62f + Mathf.Max(0, boolRows - 1) * gap + 12f;

            // Quick action bar
            Rect syncBtn = new Rect(0, y, 80f, 28f);
            Rect zoneBtn = new Rect(syncBtn.xMax + 8f, y, 92f, 28f);
            Rect clrDeadBtn = new Rect(zoneBtn.xMax + 8f, y, 92f, 28f);
            Rect clrAllBtn = new Rect(clrDeadBtn.xMax + 8f, y, 78f, 28f);
            if (isRepaintFrame)
            {
                DrawBox(syncBtn, syncBtn.Contains(mp) ? boxBtnAccentHover : boxBtnAccent);
                DrawBox(zoneBtn, zoneBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawBox(clrDeadBtn, clrDeadBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawBox(clrAllBtn, clrAllBtn.Contains(mp) ? boxBtnCloseHover : boxBtnSubtle);
                DrawLabel(syncBtn, "Làm mới", stBtnAccentLabel);
                DrawLabel(zoneBtn, "Đổi khu [M]", stBtnLabel);
                DrawLabel(clrDeadBtn, "Xóa đã chết", stBtnLabel);
                DrawLabel(clrAllBtn, "Xóa tất cả", stBtnLabel);
                DrawLabel(new Rect(clrAllBtn.xMax + 8f, y, contentW - clrAllBtn.xMax - 10f, 28f),
                    aliveCount + " còn sống · " + totalCount + " tổng", stFooterRight);
            }

            if (ClickRect(syncBtn))
            {
                DynamicLinkManager.RequestBossSync();
                ShowStatus("✓ Đã gửi yêu cầu đồng bộ danh sách Boss...", false);
            }
            else if (ClickRect(zoneBtn) && pendingAction == null)
                pendingAction = Utils.menuZone;
            else if (ClickRect(clrDeadBtn))
            {
                Boss.ClearDeadBosses();
                ShowStatus("✓ Đã xóa các Boss đã chết khỏi danh sách.", false);
            }
            else if (ClickRect(clrAllBtn))
            {
                Boss.ClearAllBosses();
                ShowStatus("✓ Đã xóa toàn bộ danh sách Boss.", false);
            }
            y += 40f;

            DrawLabel(new Rect(2f, y, contentW, 20f), "DANH SÁCH BOSS", stSectionHeader);
            y += 26f;

            if (tmpBosses.Count == 0)
            {
                Rect emptyCard = new Rect(0, y, contentW, 58f);
                DrawBox(emptyCard, boxCardIdle);
                DrawLabel(new Rect(14f, y + 10f, contentW - 28f, 38f),
                    string.IsNullOrEmpty(q)
                        ? "Chưa ghi nhận Boss nào. Khi máy chủ thông báo Boss xuất hiện, danh sách sẽ tự cập nhật tại đây."
                        : "Không tìm thấy Boss phù hợp với từ khóa \"" + searchText + "\".",
                    stGuideBody);
            }
            else
            {
                for (int i = 0; i < tmpBosses.Count; i++)
                {
                    Boss b = tmpBosses[i];
                    Rect card = new Rect(0, y, contentW, 58f);
                    if (card.yMax >= visTop && card.y <= visBot)
                    {
                        bool sameMap = b.mapId >= 0 && TileMap.mapID == b.mapId;
                        Rect btnR = new Rect(card.xMax - 92f, card.y + 16f, 80f, 26f);

                        if (isRepaintFrame)
                        {
                            bool hover = !b.isDied && card.Contains(mp);
                            DrawBox(card, b.isDied ? boxCardDisabled : (sameMap ? (hover ? boxCardOnHover : boxCardOn) : (hover ? boxCardHover : boxCardIdle)));

                            if (!b.isDied && sameMap)
                                DrawBox(new Rect(card.x + 1f, card.y + 10f, 3f, card.height - 20f), boxOnStripe);

                            float textW = card.width - 114f;
                            string mapText = string.IsNullOrEmpty(b.map) ? "Chưa rõ map" : (b.map + (b.mapId >= 0 ? $" [{b.mapId}]" : ""));
                            string subText;
                            if (b.isDied)
                                subText = mapText + " · " + (string.IsNullOrEmpty(b.killer) ? "Đã chết" : ("Bị " + b.killer + " tiêu diệt"));
                            else
                                subText = mapText + " · " + Boss.FormatElapsed(b);

                            DrawLabel(new Rect(card.x + 13f, card.y + 9f, textW, 20f), Truncate(b.name, 34),
                                b.isDied ? stCardTitleDim : (sameMap ? stCardTitleOn : stCardTitle));
                            DrawLabel(new Rect(card.x + 13f, card.y + 30f, textW, 18f), Truncate(subText, 64),
                                b.isDied ? stCardDescDim : stCardDesc);

                            if (b.isDied)
                            {
                                DrawBox(btnR, boxBadgeMuted);
                                DrawLabel(btnR, "Đã chết", stTabCount);
                            }
                            else
                            {
                                DrawBox(btnR, sameMap ? (hover ? boxCardOnHover : boxCardOn) : (hover ? boxBtnAccentHover : boxBtnAccent));
                                DrawLabel(btnR, sameMap ? "Tìm / Tele" : "Đi tới", stBtnAccentLabel);
                            }
                        }

                        if (!b.isDied && (ClickRect(btnR) || ClickRect(card)) && pendingAction == null)
                        {
                            Boss target = b;
                            pendingAction = () => Boss.GoToBoss(target);
                        }
                    }
                    y += 58f + gap;
                }
            }

            GUI.EndScrollView();

            if (pendingAction != null)
            {
                Close();
                pendingAction();
            }
        }

        private static void DrawShadowedLabel(Rect r, string text, GUIStyle baseStyle, Color fg, TextAnchor align)
        {
            if (string.IsNullOrEmpty(text)) return;
            GUIStyle s = stBossHudText ?? baseStyle;
            if (s == null) return;
            s.alignment = align;
            Color prev = s.normal.textColor;
            s.normal.textColor = new Color(0f, 0f, 0f, 0.90f);
            tmpMeasureContent.text = text;
            GUI.Label(new Rect(r.x + 1f, r.y + 1f, r.width, r.height), tmpMeasureContent, s);
            GUI.Label(new Rect(r.x - 0.5f, r.y + 0.5f, r.width, r.height), tmpMeasureContent, s);
            s.normal.textColor = fg;
            GUI.Label(r, tmpMeasureContent, s);
            s.normal.textColor = prev;
        }

        private static void DrawBossOverlay(float uiW)
        {
            tmpBosses.Clear();
            if (Boss.listBosses != null)
            {
                for (int i = Boss.listBosses.Count - 1; i >= 0; i--)
                {
                    Boss b = Boss.listBosses[i];
                    if (b == null || !b.isLiveSpawn || b.isDied) continue;
                    tmpBosses.Add(b);
                }
            }
            if (tmpBosses.Count == 0)
            {
                lastBossHudRect = Rect.zero;
                return;
            }
            tmpBosses.Sort((a, b) => b.AppearTime.CompareTo(a.AppearTime));
            int showCount = Math.Min(5, tmpBosses.Count);

            float w = 216f;
            float rowH = 18f;
            float h = showCount * rowH;
            Rect panel = new Rect(uiW - w - 10f, 66f, w, h);
            lastBossHudRect = panel;

            Vector2 mp = Event.current != null ? Event.current.mousePosition : Vector2.zero;
            float y = panel.y;
            for (int i = 0; i < showCount; i++)
            {
                Boss b = tmpBosses[i];
                Rect row = new Rect(panel.x, y, w, rowH);
                if (isRepaintFrame)
                {
                    bool sameMap = b.mapId >= 0 && TileMap.mapID == b.mapId;
                    bool hover = row.Contains(mp);
                    Color fg = hover
                        ? new Color(0.22f, 0.74f, 0.97f, 1f)
                        : (sameMap ? new Color(0.29f, 0.87f, 0.50f, 1f) : new Color(0.99f, 0.90f, 0.54f, 1f));
                    string label = (sameMap ? "★ " : "") + Truncate(b.name, 20) + " - " + Boss.FormatElapsed(b);
                    DrawShadowedLabel(row, label, stCardTitle, fg, TextAnchor.MiddleRight);
                }
                if (ClickRect(row))
                {
                    Boss.GoToBoss(b);
                    return;
                }
                y += rowH;
            }
        }

        private static void DrawSystemTab(Rect area, string q)
        {
            float scrollBarW = 10f;
            float w = area.width - scrollBarW;
            ModMenuItemFunction[] devs = ModMenuMain.modMenuItemDeveloperFunctions;
            tmpDevs.Clear();
            if (devs != null)
            {
                for (int i = 0; i < devs.Length; i++)
                {
                    if (devs[i] != null && MatchesSearch(devs[i].Title, devs[i].Description, q))
                        tmpDevs.Add(devs[i]);
                }
            }

            float totalH = 118f + 14f + 128f + 14f + (tmpDevs.Count > 0 ? (22f + tmpDevs.Count * 66f) : 0f);
            float viewH = Mathf.Max(area.height, totalH + 4f);
            HandleScrollDrag(area, Mathf.Max(0f, viewH - area.height));
            scrollPos = GUI.BeginScrollView(area, scrollPos, new Rect(0, 0, w, viewH), false, viewH > area.height, GUIStyle.none, stVScroll);
            Vector2 mp = Event.current != null ? Event.current.mousePosition : Vector2.zero;

            float y = 0f;
            Action pendingAction = null;

            Rect infoCard = new Rect(0, y, w, 118f);
            Rect openWebBtn = new Rect(w - 108f, 79f, 94f, 26f);
            Rect editLinkBtn = new Rect(openWebBtn.x - 110f, 79f, 102f, 26f);

            if (isRepaintFrame)
            {
                DrawBox(infoCard, boxCardIdle);
                DrawLabel(new Rect(14f, 10f, w - 28f, 18f), "THÔNG TIN PHIÊN CHƠI · " + BRAND_NAME.ToUpperInvariant(), stSectionHeader);

                string charName = Char.myCharz() != null ? Char.myCharz().cName : "—";
                string svName = (ServerListScreen.nameServer != null && ServerListScreen.ipSelect >= 0 && ServerListScreen.ipSelect < ServerListScreen.nameServer.Length)
                    ? ServerListScreen.nameServer[ServerListScreen.ipSelect] : "NgocRong";

                DrawLabel(new Rect(14f, 34f, w * 0.48f, 18f), "Nhân vật: " + charName, stCardTitle);
                DrawLabel(new Rect(w * 0.52f, 34f, w * 0.45f, 18f), "Máy chủ: " + svName, stCardTitle);
                DrawLabel(new Rect(14f, 55f, w * 0.48f, 18f), "Map: " + TileMap.mapName + " (ID " + TileMap.mapID + ")", stCardDesc);
                DrawLabel(new Rect(w * 0.52f, 55f, w * 0.45f, 18f), "Khu: " + TileMap.zoneID + "  ·  FPS: " + Mathf.RoundToInt(smoothFps), stCardDesc);
                DrawLabel(new Rect(14f, 82f, w - 242f, 20f), Truncate("Link web: " + DynamicLinkManager.CurrentLink, 44), stCardTitleOn);

                DrawBox(openWebBtn, openWebBtn.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(openWebBtn, "Mở Web", stBtnLabel);

                if (DynamicLinkManager.IsAdmin)
                {
                    DrawBox(editLinkBtn, editLinkBtn.Contains(mp) ? boxBtnAccentHover : boxBtnAccent);
                    DrawLabel(editLinkBtn, "Đổi link (ADM)", stBtnAccentLabel);
                }
            }

            if (ClickRect(openWebBtn))
            {
                Application.OpenURL(DynamicLinkManager.CurrentLink);
            }

            if (DynamicLinkManager.IsAdmin && ClickRect(editLinkBtn) && pendingAction == null)
                pendingAction = DynamicLinkManager.OpenEditLinkDialog;

            y += 132f;

            // Quick QoL chat commands & Web/Zalo shortcuts
            Rect qolCard = new Rect(0, y, w, 128f);
            float padX = 14f;
            float innerW = w - padX * 2f;
            float gap3 = 8f;
            float btnW3 = (innerW - gap3 * 2f) / 3f;
            float gap4 = 6f;
            float btnW4 = (innerW - gap4 * 3f) / 4f;

            Rect qCheckSet = new Rect(padX, y + 32f, btnW3, 26f);
            Rect qBossTime = new Rect(padX + btnW3 + gap3, y + 32f, btnW3, 26f);
            Rect qUnstuck = new Rect(padX + (btnW3 + gap3) * 2f, y + 32f, btnW3, 26f);

            Rect qHuongDan = new Rect(padX, y + 63f, btnW3, 26f);
            Rect qDapDo = new Rect(padX + btnW3 + gap3, y + 63f, btnW3, 26f);
            Rect qBongTai = new Rect(padX + (btnW3 + gap3) * 2f, y + 63f, btnW3, 26f);

            Rect wAura = new Rect(padX, y + 94f, btnW4, 26f);
            Rect wTool = new Rect(padX + btnW4 + gap4, y + 94f, btnW4, 26f);
            Rect wPass = new Rect(padX + (btnW4 + gap4) * 2f, y + 94f, btnW4, 26f);
            Rect wZalo = new Rect(padX + (btnW4 + gap4) * 3f, y + 94f, btnW4, 26f);

            if (isRepaintFrame)
            {
                DrawBox(qolCard, boxCardIdle);
                DrawLabel(new Rect(padX, y + 10f, innerW, 18f), "TIỆN ÍCH & LỆNH NHANH", stSectionHeader);

                DrawBox(qCheckSet, qCheckSet.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(qCheckSet, "Check Set", stBtnLabel);
                DrawBox(qBossTime, qBossTime.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(qBossTime, "Boss Time", stBtnLabel);
                DrawBox(qUnstuck, qUnstuck.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(qUnstuck, "Gỡ Kẹt", stBtnLabel);

                DrawBox(qHuongDan, qHuongDan.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(qHuongDan, "Hướng Dẫn", stBtnLabel);
                DrawBox(qDapDo, qDapDo.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(qDapDo, "Đập Đồ", stBtnLabel);
                DrawBox(qBongTai, qBongTai.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(qBongTai, "Bông Tai", stBtnLabel);

                DrawBox(wAura, wAura.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(wAura, "Hào Quang", stBtnLabel);
                DrawBox(wTool, wTool.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(wTool, "Công Cụ", stBtnLabel);
                DrawBox(wPass, wPass.Contains(mp) ? boxBtnSubtleHover : boxBtnSubtle);
                DrawLabel(wPass, "Hộ Chiếu", stBtnLabel);
                DrawBox(wZalo, wZalo.Contains(mp) ? boxBtnAccentHover : boxBtnAccent);
                DrawLabel(wZalo, "Box Zalo", stBtnAccentLabel);
            }

            if (pendingAction == null)
            {
                if (ClickRect(qCheckSet)) pendingAction = () => RunQuickChatCommand("checkset");
                else if (ClickRect(qBossTime)) pendingAction = () => RunQuickChatCommand("bosstime");
                else if (ClickRect(qUnstuck)) pendingAction = () => RunQuickChatCommand("unstuck");
                else if (ClickRect(qHuongDan)) pendingAction = () => RunQuickChatCommand("huongdan");
                else if (ClickRect(qDapDo)) pendingAction = () => RunQuickChatCommand("dapdo");
                else if (ClickRect(qBongTai)) pendingAction = () => RunQuickChatCommand("bongtai");
                else if (ClickRect(wAura)) Application.OpenURL(BuildWebUrl("/hao-quang.php"));
                else if (ClickRect(wTool)) Application.OpenURL(BuildWebUrl("/cong-cu.php"));
                else if (ClickRect(wPass)) Application.OpenURL(BuildWebUrl("/ho-chieu.php"));
                else if (ClickRect(wZalo)) Application.OpenURL(ZALO_BOX_URL);
            }

            y += 142f;

            if (tmpDevs.Count > 0)
            {
                DrawLabel(new Rect(2f, y, w, 18f), "CÔNG CỤ NHÀ PHÁT TRIỂN", stSectionHeader);
                y += 22f;
                for (int i = 0; i < tmpDevs.Count; i++)
                {
                    ModMenuItemFunction it = tmpDevs[i];
                    Rect card = new Rect(0, y, w, 58f);
                    if (isRepaintFrame)
                    {
                        bool hover = card.Contains(mp);
                        DrawBox(card, hover ? boxCardHover : boxCardIdle);
                        DrawLabel(new Rect(13f, y + 9f, w - 80f, 18f), it.Title, stCardTitle);
                        DrawLabel(new Rect(13f, y + 29f, w - 80f, 18f), Truncate(it.Description, 68), stCardDesc);
                        Rect btnR = new Rect(w - 58f, y + 17f, 46f, 24f);
                        DrawBox(btnR, hover ? boxBtnAccentHover : boxBtnSubtle);
                        DrawLabel(btnR, "Mở", stBtnAccentLabel);
                    }
                    if (ClickRect(card) && pendingAction == null)
                        pendingAction = it.Action;
                    y += 66f;
                }
            }

            GUI.EndScrollView();

            if (pendingAction != null)
            {
                Close();
                pendingAction();
            }
        }

        private static void DrawGuideTab(Rect area, string q)
        {
            tmpGuide.Clear();
            for (int i = 0; i < GuideSections.Length; i++)
            {
                GuideSection sec = GuideSections[i];
                if (MatchesSearch(sec.title, sec.body + " " + sec.badge, q))
                    tmpGuide.Add(sec);
            }

            if (tmpGuide.Count == 0)
            {
                DrawLabel(area, "Không tìm thấy mục hướng dẫn phù hợp.", stSearchPlaceholder);
                return;
            }

            float gap = 10f;
            float scrollBarW = 10f;
            float cardW = area.width - scrollBarW;
            float textW = cardW - 28f;

            if (Mathf.Abs(lastGuideTextW - textW) > 0.5f || lastGuideQuery != q || cachedGuideBodyHeights == null || cachedGuideBodyHeights.Length != tmpGuide.Count)
            {
                lastGuideTextW = textW;
                lastGuideQuery = q;
                cachedGuideBodyHeights = new float[tmpGuide.Count];
                cachedGuideBadgeWidths = new float[tmpGuide.Count];
                cachedGuideBodyContents = new GUIContent[tmpGuide.Count];
                cachedGuideBadgeContents = new GUIContent[tmpGuide.Count];
                float total = 0f;
                for (int i = 0; i < tmpGuide.Count; i++)
                {
                    cachedGuideBodyContents[i] = new GUIContent(tmpGuide[i].body);
                    cachedGuideBadgeContents[i] = new GUIContent(tmpGuide[i].badge);
                    float bh = stGuideBody.CalcHeight(cachedGuideBodyContents[i], textW);
                    cachedGuideBodyHeights[i] = Mathf.Ceil(bh) + 4f;
                    cachedGuideBadgeWidths[i] = Mathf.Max(58f, Mathf.Ceil(stGuideBadge.CalcSize(cachedGuideBadgeContents[i]).x) + 14f);
                    total += 38f + cachedGuideBodyHeights[i] + 10f + (i < tmpGuide.Count - 1 ? gap : 0f);
                }
                cachedGuideTotalH = total;
            }

            float viewH = Mathf.Max(area.height, cachedGuideTotalH);
            HandleScrollDrag(area, Mathf.Max(0f, viewH - area.height));
            float visTop = scrollPos.y - 4f;
            float visBot = scrollPos.y + area.height + 4f;
            scrollPos = GUI.BeginScrollView(area, scrollPos, new Rect(0, 0, cardW, viewH), false, viewH > area.height, GUIStyle.none, stVScroll);

            if (isRepaintFrame)
            {
                float y = 0f;
                for (int i = 0; i < tmpGuide.Count; i++)
                {
                    GuideSection sec = tmpGuide[i];
                    float cardH = 38f + cachedGuideBodyHeights[i] + 10f;
                    Rect card = new Rect(0, y, cardW, cardH);
                    if (card.yMax >= visTop && card.y <= visBot)
                    {
                        DrawBox(card, boxCardIdle);

                        float badgeW = cachedGuideBadgeWidths[i];
                        Rect badgeR = new Rect(card.x + 12f, card.y + 10f, badgeW, 19f);
                        DrawBox(badgeR, boxKeycap);
                        GUI.Label(badgeR, cachedGuideBadgeContents[i], stGuideBadge);

                        float titleX = badgeR.xMax + 9f;
                        DrawLabel(new Rect(titleX, card.y + 9f, card.xMax - titleX - 12f, 21f), sec.title, stGuideTitle);
                        GUI.Label(new Rect(card.x + 14f, card.y + 34f, textW, cachedGuideBodyHeights[i]), cachedGuideBodyContents[i], stGuideBody);
                    }
                    y += cardH + gap;
                }
            }
            GUI.EndScrollView();
        }

        private static void DrawFooter(Rect r)
        {
            if (!isRepaintFrame)
                return;
            if (!string.IsNullOrEmpty(statusBannerText) && Time.unscaledTime < statusBannerUntil)
            {
                DrawLabel(new Rect(r.x + 14f, r.y, r.width - 200f, r.height), statusBannerText, statusBannerIsError ? stFooterErr : stFooterOk);
            }
            else
            {
                string left = BRAND_NAME + "  ·  " + TileMap.mapName + "  ·  Khu " + TileMap.zoneID + "  ·  " + DynamicLinkManager.CurrentLink;
                DrawLabel(new Rect(r.x + 14f, r.y, r.width - 200f, r.height), left, stFooter);
            }
            DrawLabel(new Rect(r.xMax - 190f, r.y, 176f, r.height), !string.IsNullOrEmpty(editingValueId) ? "Enter để lưu · ESC hủy" : "Bấm X hoặc ESC để đóng", stFooterRight);
        }

        private static void DrawAnimatedToggle(string key, Rect r, bool isOn, bool disabled)
        {
            if (!isRepaintFrame)
                return;
            float target = isOn ? 1f : 0f;
            if (!toggleAnim.TryGetValue(key, out float t))
                t = target;
            else if (Mathf.Abs(t - target) > 0.001f)
                t = Mathf.MoveTowards(t, target, Time.unscaledDeltaTime * 9f);
            else
                t = target;
            toggleAnim[key] = t;

            // Smooth track color lerp
            Color offTrack = new Color(0.22f, 0.27f, 0.35f, 1f);
            Color onTrack = new Color(0.063f, 0.725f, 0.506f, 1f);
            Color curFill = Color.Lerp(offTrack, onTrack, t);
            Color curBorder = Color.Lerp(new Color(1f, 1f, 1f, 0.14f), new Color(0.45f, 0.95f, 0.75f, 0.38f), t);

            GUI.DrawTexture(r, Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0f, curFill, 0f, 10f);
            GUI.DrawTexture(r, Texture2D.whiteTexture, ScaleMode.StretchToFill, true, 0f, curBorder, 1f, 10f);

            float knobSize = 16f;
            float knobX = Mathf.Lerp(r.x + 2f, r.xMax - knobSize - 2f, t);
            Color prev = GUI.color;
            if (disabled) GUI.color = new Color(1f, 1f, 1f, 0.45f);
            DrawTex(new Rect(knobX, r.y + 2f, knobSize, knobSize), texKnob);
            GUI.color = prev;
        }

        private static int ComputeActiveBools()
        {
            if (ModMenuMain.modMenuItemBools == null) return 0;
            int n = 0;
            for (int i = 0; i < ModMenuMain.modMenuItemBools.Length; i++)
            {
                var it = ModMenuMain.modMenuItemBools[i];
                if (it != null && !it.IsDisabled && it.Value) n++;
            }
            return n;
        }

        private static bool MatchesSearch(string title, string desc, string q)
        {
            if (string.IsNullOrEmpty(q)) return true;
            if (!string.IsNullOrEmpty(title) && title.IndexOf(q, StringComparison.OrdinalIgnoreCase) >= 0) return true;
            if (!string.IsNullOrEmpty(desc) && desc.IndexOf(q, StringComparison.OrdinalIgnoreCase) >= 0) return true;
            return false;
        }

        private static string GetFriendlyHotkeyName(string fullCommand)
        {
            if (!string.IsNullOrEmpty(fullCommand) && HotkeyNames.TryGetValue(fullCommand, out string name))
                return name;
            if (string.IsNullOrEmpty(fullCommand)) return "Lệnh phím tắt";
            int dot = fullCommand.LastIndexOf('.');
            return dot >= 0 ? fullCommand.Substring(dot + 1) : fullCommand;
        }

        private static string Truncate(string s, int maxLen)
        {
            if (string.IsNullOrEmpty(s)) return "";
            if (s.Length <= maxLen && s.IndexOf('\n') < 0 && s.IndexOf('\r') < 0)
                return s;
            if (truncateCache.Count > 256)
                truncateCache.Clear();
            TruncKey key = new TruncKey(s, maxLen);
            if (truncateCache.TryGetValue(key, out string cached))
                return cached;
            string clean = s.Replace('\n', ' ').Replace('\r', ' ');
            string res = clean.Length <= maxLen ? clean : clean.Substring(0, maxLen - 1) + "…";
            truncateCache[key] = res;
            return res;
        }

        private static void EnsureResources()
        {
            if (initialized)
                return;
            initialized = true;

            // Load Trả Thù Tuổi Thơ emblem packed under Assets/Resources/Brand/logo_emblem.png
            texBrandLogo = Resources.Load<Texture2D>("Brand/logo_emblem");

            try
            {
                fontRegular = Font.CreateDynamicFontFromOSFont(new[] { "Segoe UI", "Inter", "Tahoma", "Arial" }, 12);
                fontSemiBold = Font.CreateDynamicFontFromOSFont(new[] { "Segoe UI Semibold", "Segoe UI", "Tahoma", "Arial" }, 13);
                fontMono = Font.CreateDynamicFontFromOSFont(new[] { "Cascadia Mono", "Consolas", "Courier New" }, 12);
            }
            catch
            {
                fontRegular = null;
                fontSemiBold = null;
                fontMono = null;
            }
            if (fontRegular == null)
                fontRegular = Resources.Load<Font>("FontSys/x2/chelthm");
            if (fontSemiBold == null)
                fontSemiBold = fontRegular;
            if (fontMono == null)
                fontMono = fontRegular;

            // Procedural crisp monochrome 16x16 UI icons (tinted dynamically via GUI.color)
            texIconSearch = MakeSearchIcon(24);
            texTabIcons = new Texture2D[]
            {
                MakeTargetIcon(24),
                MakeBoltIcon(24),
                MakeBeanIcon(24),
                MakeCompassIcon(24),
                MakeBossIcon(24),
                MakeSlidersIcon(24),
                MakeKeycapIcon(24),
                MakeShieldIcon(24),
                MakeBookIcon(24),
            };

            texScrim = MakeSolidTex(new Color(0.015f, 0.025f, 0.048f, 0.58f));
            texHeaderSep = MakeSolidTex(new Color(1f, 1f, 1f, 0.085f));
            texHeaderBand = MakeSolidTex(new Color(1f, 1f, 1f, 0.022f));
            texAccentBar = MakeSolidTex(new Color(0.22f, 0.74f, 0.97f, 0.95f));
            texSidebarBg = MakeSolidTex(new Color(0.031f, 0.043f, 0.071f, 0.80f));

            boxShadow3 = new BoxSpec(new Color(0f, 0f, 0f, 0.14f), Color.clear, 26f, 0f);
            boxShadow2 = new BoxSpec(new Color(0f, 0f, 0f, 0.22f), Color.clear, 19f, 0f);
            boxShadow1 = new BoxSpec(new Color(0f, 0f, 0f, 0.30f), Color.clear, 15f, 0f);

            boxModal = new BoxSpec(
                new Color(0.059f, 0.082f, 0.125f, 0.95f),
                new Color(0.62f, 0.72f, 0.84f, 0.24f),
                12f, 1f, new Color(1f, 1f, 1f, 0.14f));

            boxLogoFrame = new BoxSpec(
                new Color(0.03f, 0.045f, 0.07f, 0.90f),
                new Color(0.42f, 0.78f, 0.96f, 0.36f),
                8f, 1f);

            boxPill = new BoxSpec(
                new Color(0.051f, 0.072f, 0.114f, 0.92f),
                new Color(0.62f, 0.72f, 0.84f, 0.26f),
                15f, 1f, new Color(1f, 1f, 1f, 0.10f));

            boxPillHover = new BoxSpec(
                new Color(0.075f, 0.106f, 0.165f, 0.96f),
                new Color(0.22f, 0.74f, 0.97f, 0.56f),
                15f, 1f, new Color(1f, 1f, 1f, 0.16f));

            boxFpsBadge = new BoxSpec(
                new Color(0.045f, 0.065f, 0.105f, 0.88f),
                new Color(0.62f, 0.72f, 0.84f, 0.24f),
                13f, 1f, new Color(1f, 1f, 1f, 0.08f));

            boxMapStrip = new BoxSpec(
                new Color(0.045f, 0.068f, 0.110f, 0.86f),
                new Color(0.62f, 0.72f, 0.84f, 0.24f),
                12f, 1f, new Color(1f, 1f, 1f, 0.08f));

            boxCardIdle = new BoxSpec(
                new Color(0.110f, 0.145f, 0.208f, 0.80f),
                new Color(1f, 1f, 1f, 0.085f),
                9f, 1f, new Color(1f, 1f, 1f, 0.05f));

            boxCardHover = new BoxSpec(
                new Color(0.149f, 0.196f, 0.278f, 0.92f),
                new Color(0.38f, 0.68f, 0.92f, 0.38f),
                9f, 1f, new Color(1f, 1f, 1f, 0.10f));

            boxCardOn = new BoxSpec(
                new Color(0.051f, 0.184f, 0.149f, 0.88f),
                new Color(0.18f, 0.78f, 0.56f, 0.50f),
                9f, 1f, new Color(0.55f, 0.96f, 0.80f, 0.11f));

            boxCardOnHover = new BoxSpec(
                new Color(0.067f, 0.224f, 0.184f, 0.94f),
                new Color(0.24f, 0.85f, 0.64f, 0.70f),
                9f, 1f, new Color(0.65f, 0.98f, 0.85f, 0.15f));

            boxCardDisabled = new BoxSpec(
                new Color(0.075f, 0.094f, 0.133f, 0.44f),
                new Color(1f, 1f, 1f, 0.05f),
                9f, 1f);

            boxOnStripe = new BoxSpec(new Color(0.20f, 0.85f, 0.58f, 0.95f), Color.clear, 2f, 0f);

            boxTabActive = new BoxSpec(
                new Color(0.11f, 0.25f, 0.38f, 0.74f),
                new Color(0.22f, 0.74f, 0.97f, 0.36f),
                8f, 1f);

            boxTabHover = new BoxSpec(new Color(1f, 1f, 1f, 0.07f), Color.clear, 8f, 0f);

            boxSearch = new BoxSpec(
                new Color(0.024f, 0.035f, 0.059f, 0.88f),
                new Color(1f, 1f, 1f, 0.16f),
                8f, 1f);

            boxBtnSubtle = new BoxSpec(
                new Color(0.16f, 0.20f, 0.28f, 0.90f),
                new Color(1f, 1f, 1f, 0.14f),
                6f, 1f, new Color(1f, 1f, 1f, 0.06f));

            boxBtnSubtleHover = new BoxSpec(
                new Color(0.22f, 0.27f, 0.36f, 0.95f),
                new Color(1f, 1f, 1f, 0.24f),
                6f, 1f, new Color(1f, 1f, 1f, 0.09f));

            boxBtnAccent = new BoxSpec(
                new Color(0.10f, 0.50f, 0.74f, 0.95f),
                new Color(0.42f, 0.82f, 1f, 0.48f),
                7f, 1f, new Color(1f, 1f, 1f, 0.14f));

            boxBtnAccentHover = new BoxSpec(
                new Color(0.14f, 0.58f, 0.84f, 0.98f),
                new Color(0.58f, 0.89f, 1f, 0.70f),
                7f, 1f, new Color(1f, 1f, 1f, 0.18f));

            boxBtnCloseHover = new BoxSpec(
                new Color(0.75f, 0.20f, 0.22f, 0.94f),
                new Color(1f, 0.55f, 0.55f, 0.48f),
                6f, 1f);

            boxKeycap = new BoxSpec(
                new Color(0.032f, 0.048f, 0.078f, 0.94f),
                new Color(0.36f, 0.72f, 0.92f, 0.46f),
                6f, 1f, new Color(1f, 1f, 1f, 0.08f));

            boxBadgeAdmin = new BoxSpec(
                new Color(0.72f, 0.44f, 0.06f, 0.40f),
                new Color(0.96f, 0.70f, 0.24f, 0.65f),
                5f, 1f);

            boxBadgeMuted = new BoxSpec(new Color(1f, 1f, 1f, 0.10f), Color.clear, 7f, 0f);

            boxToggleOn = new BoxSpec(
                new Color(0.063f, 0.725f, 0.506f, 1f),
                new Color(0.45f, 0.95f, 0.75f, 0.35f),
                10f, 1f);

            boxToggleOff = new BoxSpec(
                new Color(0.22f, 0.27f, 0.35f, 1f),
                new Color(1f, 1f, 1f, 0.14f),
                10f, 1f);

            texKnob = MakeCircleTex(24, new Color(0.97f, 0.98f, 1f, 1f));
            texDotGreen = MakeCircleTex(14, new Color(0.20f, 0.85f, 0.56f, 1f));
            texDotSky = MakeCircleTex(14, new Color(0.22f, 0.74f, 0.97f, 1f));
            texScrollThumb = MakeRoundedTex(10, 24, 5,
                new Color(0.58f, 0.67f, 0.78f, 0.44f),
                new Color(0.50f, 0.60f, 0.72f, 0.44f),
                Color.clear,
                Color.clear);

            stTitle = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 15,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.95f, 0.97f, 1f, 1f) }
            };
            stLoginBrand = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.92f, 0.95f, 0.99f, 1f) }
            };
            stBrandSub = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.58f, 0.67f, 0.78f, 1f) }
            };
            stCardTitle = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 12,
                alignment = TextAnchor.MiddleLeft,
                clipping = TextClipping.Clip,
                normal = { textColor = new Color(0.93f, 0.95f, 0.99f, 1f) }
            };
            stCardTitleOn = new GUIStyle(stCardTitle)
            {
                normal = { textColor = new Color(0.65f, 0.98f, 0.82f, 1f) }
            };
            stCardTitleDim = new GUIStyle(stCardTitle)
            {
                normal = { textColor = new Color(0.52f, 0.58f, 0.66f, 0.9f) }
            };
            stCardDesc = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 11,
                alignment = TextAnchor.UpperLeft,
                clipping = TextClipping.Clip,
                normal = { textColor = new Color(0.62f, 0.70f, 0.80f, 1f) }
            };
            stCardDescDim = new GUIStyle(stCardDesc)
            {
                normal = { textColor = new Color(0.45f, 0.50f, 0.58f, 0.8f) }
            };
            stPillText = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.90f, 0.93f, 0.97f, 1f) }
            };
            stPillMeta = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 11,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.45f, 0.53f, 0.64f, 1f) }
            };
            stPillFps = new GUIStyle(stPillText)
            {
                font = fontMono,
                fontSize = 11,
                normal = { textColor = new Color(0.42f, 0.92f, 0.70f, 1f) }
            };
            stMapName = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                clipping = TextClipping.Clip,
                normal = { textColor = new Color(0.99f, 0.84f, 0.35f, 1f) }
            };
            stMapZone = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.49f, 0.83f, 0.99f, 1f) }
            };
            stMapCoord = new GUIStyle(GUIStyle.none)
            {
                font = fontMono,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.91f, 0.94f, 0.98f, 1f) }
            };
            stMapTime = new GUIStyle(GUIStyle.none)
            {
                font = fontMono,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.76f, 0.86f, 0.96f, 1f) }
            };
            stPillBtn = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 11,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = Color.white }
            };
            stTabText = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 12,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.73f, 0.79f, 0.88f, 1f) }
            };
            stTabTextActive = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 12,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.55f, 0.88f, 1f, 1f) }
            };
            stTabCount = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 10,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.72f, 0.79f, 0.88f, 1f) }
            };
            stSearch = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 12,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.95f, 0.97f, 1f, 1f) },
                focused = { textColor = new Color(0.95f, 0.97f, 1f, 1f) }
            };
            stSearchPlaceholder = new GUIStyle(stSearch)
            {
                normal = { textColor = new Color(0.50f, 0.58f, 0.69f, 1f) }
            };
            stKeycap = new GUIStyle(GUIStyle.none)
            {
                font = fontMono,
                fontSize = 12,
                fontStyle = FontStyle.Bold,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.58f, 0.89f, 1f, 1f) }
            };
            stBadgeAdmin = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 9,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.98f, 0.80f, 0.36f, 1f) }
            };
            stBtnLabel = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 11,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.88f, 0.92f, 0.97f, 1f) }
            };
            stBtnAccentLabel = new GUIStyle(stBtnLabel)
            {
                normal = { textColor = Color.white }
            };
            stFooter = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 11,
                alignment = TextAnchor.MiddleLeft,
                clipping = TextClipping.Clip,
                normal = { textColor = new Color(0.54f, 0.62f, 0.72f, 1f) }
            };
            stFooterOk = new GUIStyle(stFooter)
            {
                font = fontSemiBold,
                normal = { textColor = new Color(0.42f, 0.94f, 0.70f, 1f) }
            };
            stFooterErr = new GUIStyle(stFooter)
            {
                font = fontSemiBold,
                normal = { textColor = new Color(0.99f, 0.56f, 0.42f, 1f) }
            };
            stFooterRight = new GUIStyle(stFooter)
            {
                alignment = TextAnchor.MiddleRight
            };
            stValueChip = new GUIStyle(GUIStyle.none)
            {
                font = fontMono,
                fontSize = 11,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.58f, 0.89f, 1f, 1f) }
            };
            stBossHudText = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 12,
                fontStyle = FontStyle.Bold,
                alignment = TextAnchor.MiddleRight,
                wordWrap = false,
                clipping = TextClipping.Overflow,
                normal = { textColor = Color.white }
            };
            stSectionHeader = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 10,
                alignment = TextAnchor.MiddleLeft,
                normal = { textColor = new Color(0.52f, 0.62f, 0.74f, 1f) }
            };
            stCloseText = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 13,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.86f, 0.90f, 0.96f, 1f) }
            };
            stFpsText = new GUIStyle(GUIStyle.none)
            {
                font = fontMono,
                fontSize = 10,
                fontStyle = FontStyle.Bold,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.42f, 0.92f, 0.70f, 1f) }
            };
            stGuideTitle = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 12,
                alignment = TextAnchor.MiddleLeft,
                clipping = TextClipping.Clip,
                normal = { textColor = new Color(0.49f, 0.83f, 0.99f, 1f) }
            };
            stGuideBody = new GUIStyle(GUIStyle.none)
            {
                font = fontRegular,
                fontSize = 11,
                wordWrap = true,
                richText = false,
                alignment = TextAnchor.UpperLeft,
                normal = { textColor = new Color(0.796f, 0.835f, 0.882f, 1f) }
            };
            stGuideBadge = new GUIStyle(GUIStyle.none)
            {
                font = fontSemiBold,
                fontSize = 9,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(0.58f, 0.89f, 1f, 1f) }
            };
            stVScroll = new GUIStyle(GUIStyle.none)
            {
                name = "verticalscrollbar",
                fixedWidth = 6f,
                normal = { background = null }
            };
            stVThumb = new GUIStyle(GUIStyle.none)
            {
                name = "verticalscrollbarthumb",
                fixedWidth = 6f,
                border = new RectOffset(0, 0, 5, 5),
                normal = { background = texScrollThumb }
            };
            GUI.skin.verticalScrollbar = stVScroll;
            GUI.skin.verticalScrollbarThumb = stVThumb;
            GUI.skin.verticalScrollbarUpButton = GUIStyle.none;
            GUI.skin.verticalScrollbarDownButton = GUIStyle.none;
        }

        // ============================================================
        // Procedural crisp anti-aliased vector icons (white + alpha)
        // ============================================================
        private static Texture2D MakeIconCanvas(int size)
        {
            Texture2D t = new Texture2D(size, size, TextureFormat.RGBA32, false)
            {
                wrapMode = TextureWrapMode.Clamp,
                filterMode = FilterMode.Bilinear
            };
            Color[] clear = new Color[size * size];
            t.SetPixels(clear);
            return t;
        }

        private static void BlendPx(Texture2D t, int x, int y, float alpha)
        {
            if (x < 0 || y < 0 || x >= t.width || y >= t.height || alpha <= 0f) return;
            Color cur = t.GetPixel(x, y);
            float a = Mathf.Clamp01(Mathf.Max(cur.a, alpha));
            t.SetPixel(x, y, new Color(1f, 1f, 1f, a));
        }

        private static void DrawDisc(Texture2D t, float cx, float cy, float r)
        {
            for (int y = 0; y < t.height; y++)
                for (int x = 0; x < t.width; x++)
                    BlendPx(t, x, y, r + 0.6f - Vector2.Distance(new Vector2(x + 0.5f, y + 0.5f), new Vector2(cx, cy)));
        }

        private static void DrawRing(Texture2D t, float cx, float cy, float r, float thickness)
        {
            for (int y = 0; y < t.height; y++)
            {
                for (int x = 0; x < t.width; x++)
                {
                    float d = Mathf.Abs(Vector2.Distance(new Vector2(x + 0.5f, y + 0.5f), new Vector2(cx, cy)) - r);
                    BlendPx(t, x, y, thickness * 0.5f + 0.6f - d);
                }
            }
        }

        private static void DrawLine(Texture2D t, float x1, float y1, float x2, float y2, float thickness)
        {
            Vector2 a = new Vector2(x1, y1), b = new Vector2(x2, y2), ab = b - a;
            float lenSq = Mathf.Max(0.0001f, ab.sqrMagnitude);
            for (int y = 0; y < t.height; y++)
            {
                for (int x = 0; x < t.width; x++)
                {
                    Vector2 p = new Vector2(x + 0.5f, y + 0.5f);
                    float u = Mathf.Clamp01(Vector2.Dot(p - a, ab) / lenSq);
                    float d = Vector2.Distance(p, a + u * ab);
                    BlendPx(t, x, y, thickness * 0.5f + 0.6f - d);
                }
            }
        }

        private static void DrawRoundedRectOutline(Texture2D t, float cx, float cy, float hw, float hh, float r, float thickness)
        {
            for (int y = 0; y < t.height; y++)
            {
                for (int x = 0; x < t.width; x++)
                {
                    float px = Mathf.Abs((x + 0.5f) - cx) - (hw - r);
                    float py = Mathf.Abs((y + 0.5f) - cy) - (hh - r);
                    float sd = Vector2.Distance(new Vector2(Mathf.Max(px, 0f), Mathf.Max(py, 0f)), Vector2.zero) + Mathf.Min(Mathf.Max(px, py), 0f) - r;
                    BlendPx(t, x, y, thickness * 0.5f + 0.6f - Mathf.Abs(sd));
                }
            }
        }

        private static void DrawRoundedRectFill(Texture2D t, float cx, float cy, float hw, float hh, float r)
        {
            for (int y = 0; y < t.height; y++)
            {
                for (int x = 0; x < t.width; x++)
                {
                    float px = Mathf.Abs((x + 0.5f) - cx) - (hw - r);
                    float py = Mathf.Abs((y + 0.5f) - cy) - (hh - r);
                    float sd = Vector2.Distance(new Vector2(Mathf.Max(px, 0f), Mathf.Max(py, 0f)), Vector2.zero) + Mathf.Min(Mathf.Max(px, py), 0f) - r;
                    BlendPx(t, x, y, 0.6f - sd);
                }
            }
        }

        private static Texture2D MakeToggleIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRoundedRectOutline(t, s * 0.5f, s * 0.5f, s * 0.40f, s * 0.25f, s * 0.24f, 1.8f);
            DrawDisc(t, s * 0.64f, s * 0.5f, s * 0.14f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeSlidersIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawLine(t, s * 0.18f, s * 0.34f, s * 0.82f, s * 0.34f, 1.8f);
            DrawDisc(t, s * 0.38f, s * 0.34f, s * 0.11f);
            DrawLine(t, s * 0.18f, s * 0.66f, s * 0.82f, s * 0.66f, 1.8f);
            DrawDisc(t, s * 0.64f, s * 0.66f, s * 0.11f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeGridIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRoundedRectFill(t, s * 0.32f, s * 0.68f, s * 0.14f, s * 0.14f, 2f);
            DrawRoundedRectFill(t, s * 0.68f, s * 0.68f, s * 0.14f, s * 0.14f, 2f);
            DrawRoundedRectFill(t, s * 0.32f, s * 0.32f, s * 0.14f, s * 0.14f, 2f);
            DrawRoundedRectFill(t, s * 0.68f, s * 0.32f, s * 0.14f, s * 0.14f, 2f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeKeycapIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRoundedRectOutline(t, s * 0.5f, s * 0.5f, s * 0.36f, s * 0.34f, 3.5f, 1.8f);
            DrawLine(t, s * 0.36f, s * 0.38f, s * 0.64f, s * 0.62f, 1.6f);
            DrawLine(t, s * 0.36f, s * 0.62f, s * 0.64f, s * 0.38f, 1.6f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeShieldIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            // Crisp geometric shield (distinct from MakeTargetIcon crosshair)
            DrawLine(t, s * 0.20f, s * 0.78f, s * 0.80f, s * 0.78f, 1.8f);
            DrawLine(t, s * 0.20f, s * 0.78f, s * 0.20f, s * 0.44f, 1.8f);
            DrawLine(t, s * 0.80f, s * 0.78f, s * 0.80f, s * 0.44f, 1.8f);
            DrawLine(t, s * 0.20f, s * 0.44f, s * 0.50f, s * 0.14f, 1.8f);
            DrawLine(t, s * 0.80f, s * 0.44f, s * 0.50f, s * 0.14f, 1.8f);
            DrawDisc(t, s * 0.50f, s * 0.50f, s * 0.08f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeSearchIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRing(t, s * 0.44f, s * 0.56f, s * 0.24f, 2.0f);
            DrawLine(t, s * 0.61f, s * 0.39f, s * 0.82f, s * 0.18f, 2.2f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeTargetIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRing(t, s * 0.5f, s * 0.5f, s * 0.27f, 1.8f);
            DrawDisc(t, s * 0.5f, s * 0.5f, s * 0.08f);
            DrawLine(t, s * 0.5f, s * 0.12f, s * 0.5f, s * 0.27f, 1.8f);
            DrawLine(t, s * 0.5f, s * 0.73f, s * 0.5f, s * 0.88f, 1.8f);
            DrawLine(t, s * 0.12f, s * 0.5f, s * 0.27f, s * 0.5f, 1.8f);
            DrawLine(t, s * 0.73f, s * 0.5f, s * 0.88f, s * 0.5f, 1.8f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeBoltIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawLine(t, s * 0.58f, s * 0.86f, s * 0.30f, s * 0.48f, 2.0f);
            DrawLine(t, s * 0.30f, s * 0.48f, s * 0.70f, s * 0.48f, 2.0f);
            DrawLine(t, s * 0.70f, s * 0.48f, s * 0.42f, s * 0.14f, 2.0f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeBeanIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRoundedRectOutline(t, s * 0.5f, s * 0.5f, s * 0.35f, s * 0.35f, s * 0.18f, 1.8f);
            DrawLine(t, s * 0.5f, s * 0.31f, s * 0.5f, s * 0.69f, 2.0f);
            DrawLine(t, s * 0.31f, s * 0.5f, s * 0.69f, s * 0.5f, 2.0f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeCompassIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRing(t, s * 0.5f, s * 0.5f, s * 0.35f, 1.8f);
            DrawLine(t, s * 0.36f, s * 0.36f, s * 0.64f, s * 0.64f, 1.9f);
            DrawLine(t, s * 0.64f, s * 0.64f, s * 0.46f, s * 0.60f, 1.8f);
            DrawLine(t, s * 0.64f, s * 0.64f, s * 0.60f, s * 0.46f, 1.8f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeBossIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            // Crisp 3-point crown icon for Săn Boss tab
            DrawLine(t, s * 0.16f, s * 0.28f, s * 0.84f, s * 0.28f, 1.8f);
            DrawLine(t, s * 0.16f, s * 0.28f, s * 0.14f, s * 0.68f, 1.8f);
            DrawLine(t, s * 0.84f, s * 0.28f, s * 0.86f, s * 0.68f, 1.8f);
            DrawLine(t, s * 0.14f, s * 0.68f, s * 0.34f, s * 0.48f, 1.8f);
            DrawLine(t, s * 0.86f, s * 0.68f, s * 0.66f, s * 0.48f, 1.8f);
            DrawLine(t, s * 0.34f, s * 0.48f, s * 0.50f, s * 0.78f, 1.8f);
            DrawLine(t, s * 0.66f, s * 0.48f, s * 0.50f, s * 0.78f, 1.8f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeBookIcon(int s)
        {
            Texture2D t = MakeIconCanvas(s);
            DrawRoundedRectOutline(t, s * 0.5f, s * 0.5f, s * 0.33f, s * 0.38f, 2.6f, 1.8f);
            DrawLine(t, s * 0.34f, s * 0.62f, s * 0.66f, s * 0.62f, 1.6f);
            DrawLine(t, s * 0.34f, s * 0.44f, s * 0.66f, s * 0.44f, 1.6f);
            DrawLine(t, s * 0.34f, s * 0.28f, s * 0.54f, s * 0.28f, 1.6f);
            t.Apply();
            return t;
        }

        private static Texture2D MakeSolidTex(Color c)
        {
            Texture2D t = new Texture2D(1, 1, TextureFormat.RGBA32, false);
            t.SetPixel(0, 0, c);
            t.Apply();
            return t;
        }

        private static Texture2D MakeCircleTex(int size, Color c)
        {
            Texture2D t = new Texture2D(size, size, TextureFormat.RGBA32, false)
            {
                wrapMode = TextureWrapMode.Clamp,
                filterMode = FilterMode.Bilinear
            };
            float half = size * 0.5f;
            float r = half - 0.8f;
            for (int y = 0; y < size; y++)
            {
                for (int x = 0; x < size; x++)
                {
                    float dx = (x + 0.5f) - half;
                    float dy = (y + 0.5f) - half;
                    float dist = Mathf.Sqrt(dx * dx + dy * dy);
                    float a = Mathf.Clamp01(r + 0.6f - dist);
                    t.SetPixel(x, y, new Color(c.r, c.g, c.b, c.a * a));
                }
            }
            t.Apply();
            return t;
        }

        private static Texture2D MakeRoundedTex(int w, int h, int radius, Color topCol, Color botCol, Color borderCol, Color topHighlight)
        {
            Texture2D t = new Texture2D(w, h, TextureFormat.RGBA32, false)
            {
                wrapMode = TextureWrapMode.Clamp,
                filterMode = FilterMode.Bilinear
            };
            float hw = w * 0.5f;
            float hh = h * 0.5f;
            float r = Mathf.Min(radius, Mathf.Min(hw, hh) - 0.5f);

            for (int y = 0; y < h; y++)
            {
                float grad = 1f - (y / (float)(h - 1));
                Color fill = Color.Lerp(topCol, botCol, grad);
                for (int x = 0; x < w; x++)
                {
                    float px = Mathf.Abs((x + 0.5f) - hw) - (hw - r - 0.5f);
                    float py = Mathf.Abs((y + 0.5f) - hh) - (hh - r - 0.5f);
                    float sd = Mathf.Sqrt(Mathf.Max(px, 0f) * Mathf.Max(px, 0f) + Mathf.Max(py, 0f) * Mathf.Max(py, 0f)) + Mathf.Min(Mathf.Max(px, py), 0f) - r;
                    float fillAlpha = Mathf.Clamp01(0.55f - sd);
                    t.SetPixel(x, y, new Color(fill.r, fill.g, fill.b, fill.a * fillAlpha));
                }
            }
            t.Apply();
            return t;
        }
    }
}
