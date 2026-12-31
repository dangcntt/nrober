using System;
using System.Linq;
using Mod.AccountManager;
using Mod.Auto;
using Mod.Auto.AutoChat;
using Mod.Background;
using Mod.CharEffect;
using Mod.CustomPanel;
using Mod.DeveloperFunctions;
using Mod.Graphics;
using Mod.ModHelper.CommandMod.Hotkey;
using Mod.PickMob;
using Mod.R;
using Mod.Set;
using Mod.TeleportMenu;
using Mod.Xmap;
using UnityEngine;

namespace Mod.ModMenu
{
    internal static class ModMenuMain
    {
        class ModMenuMainActionListener : IActionListener
        {
            public void perform(int idAction, object p)
            {
                if (idAction == 1)
                    ShowPanel();
            }
        }

        internal static Panel currentPanel
        {
            get => GameCanvas.panel2;
            set => GameCanvas.panel2 = value;
        }

        internal static bool IsLoadingData { get; private set; }

        internal static ModMenuItemBoolean[] modMenuItemBools;
        internal static ModMenuItemValues[] modMenuItemValues;
        internal static ModMenuItemFunction[] modMenuItemFunctions;
        internal static ModMenuItemFunction[] modMenuItemDeveloperFunctions;

        internal static Texture2D imgMenu;

        static ModMenuMainActionListener actionListener = new ModMenuMainActionListener();
        static sbyte lastLanguage = -1;
        static GUIStyle _style;
        static int _styleZoom = -1;
        static GUIStyle style
        {
            get
            {
                int zl = Math.Max(1, mGraphics.zoomLevel);
                if (_style == null || _styleZoom != zl)
                {
                    _styleZoom = zl;
                    _style = new GUIStyle() { font = Resources.Load<Font>($"FontSys/x{zl}/chelthm") };
                }
                return _style;
            }
        }

        //internal static Dictionary<int, string[]> inputModMenuItemValues = new Dictionary<int, string[]>()
        //{
        //    { 7, new string[]{ "Nhập thời gian thay đổi logo", "Thời gian (giây)" } },
        //    { 8, new string[]{ "Nhập chiều cao logo", "Chiều cao logo" } },
        //};

        internal static Command cmdOpenModMenu;

        internal static void Initialize()
        {
            if (cmdOpenModMenu != null)
                return;
            if (GameScr.imgMenu == null || GameScr.imgMenu.texture == null)
                return;
            cmdOpenModMenu = new Command("", actionListener, 1, null);
            cmdOpenModMenu.img = new Image();
            imgMenu = CustomGraphics.FlipTextureHorizontally(GameScr.imgMenu.texture);
            cmdOpenModMenu.img.texture = imgMenu;
            cmdOpenModMenu.img.w = cmdOpenModMenu.img.texture.width;
            cmdOpenModMenu.img.h = cmdOpenModMenu.img.texture.height;
            cmdOpenModMenu.isPlaySoundButton = false;
            cmdOpenModMenu.w = cmdOpenModMenu.img.w / mGraphics.zoomLevel;
            cmdOpenModMenu.h = cmdOpenModMenu.img.h / mGraphics.zoomLevel;
            UpdatePosition();
            LoadModMenuItems();
            LoadData();
        }

        internal static void UpdatePosition()
        {
            if (cmdOpenModMenu == null)
                return;
            cmdOpenModMenu.x = GameCanvas.w - cmdOpenModMenu.w;
            //cmdOpenModMenu.y = GameCanvas.h / 2 - cmdOpenModMenu.h / 2;
            cmdOpenModMenu.y = (int)(mGraphics.getImageHeight(GameScr.imgChat) * 1.5f);
            if (currentPanel != null && currentPanel == GameCanvas.panel2 && currentPanel.type == CustomPanelMenu.TYPE_CUSTOM_PANEL_MENU)
            {
                currentPanel.cmdClose.x = GameCanvas.w - currentPanel.cmdClose.img.getWidth() - 1;
                currentPanel.cmdClose.y = 1;
            }
        }

        internal static void UpdateLanguage(sbyte newLanguage)
        {
            if (newLanguage == lastLanguage)
                return;
            lastLanguage = newLanguage;
            LoadModMenuItems();
        }

        static void LoadModMenuItems()
        {
            modMenuItemBools = new ModMenuItemBoolean[]
            {
                // Main switches
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "VSync_Toggle",
                    Title = "VSync",
                    Description = Strings.vSyncDescription,
                    GetValueFunc = () => QualitySettings.vSyncCount == 1,
                    SetValueAction = value => QualitySettings.vSyncCount = value ? 1 : 0,
                    RMSName = "enable_vsync"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_Toggle",
                    Title = Strings.pickMobTitle,
                    Description = "Tự động tìm và đánh quái (phím T)",
                    GetValueFunc = () => Pk9rPickMob.IsTanSat,
                    SetValueAction = Pk9rPickMob.SetSlaughter,
                    GetIsDisabled = () => AutoTrainNewAccount.isEnabled,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeDisabled, Strings.autoTrainForNewbieTitle)
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_AutoPickItem_Toggle",
                    Title = Strings.autoPickItemTitle,
                    Description = "Tự động nhặt vật phẩm rơi trong map (phím N; hoạt động cả khi không Tàn sát)",
                    GetValueFunc = () => Pk9rPickMob.IsAutoPickItems,
                    SetValueAction = Pk9rPickMob.SetAutoPickItems,
                    RMSName = "pickmob_auto_pick",
                    GetIsDisabled = () => AutoTrainNewAccount.isEnabled,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeDisabled, Strings.autoTrainForNewbieTitle)
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoTrainForNewbie_Toggle",
                    Title = Strings.autoTrainForNewbieTitle,
                    Description = Strings.autoTrainForNewbieDescription,
                    GetValueFunc = () => AutoTrainNewAccount.isEnabled,
                    SetValueAction = AutoTrainNewAccount.SetState,
                    GetIsDisabled = () => Char.myCharz().taskMaint == null || Char.myCharz().taskMaint.taskId > 11,
                    GetDisabledReason = () => Strings.noLongerNewAccount + '!'
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoSellTrashItems_Toggle",
                    Title = Strings.autoSellTrashItemsTitle,
                    Description = Strings.autoSellTrashItemsDescription,
                    GetValueFunc = () => AutoSellTrashItems.isEnabled,
                    SetValueAction = AutoSellTrashItems.SetState
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoSendAttack_Toggle",
                    Title = Strings.autoAttack,
                    Description = "Tự động gửi lệnh đánh mục tiêu đang chọn (phím A)",
                    GetValueFunc = () => AutoSendAttack.gI.IsActing,
                    SetValueAction = AutoSendAttack.toggle,
                    GetIsDisabled = () => Pk9rPickMob.IsTanSat,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeDisabled, Strings.pickMobTitle) + '!'
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoLogin_Toggle",
                    Title = Strings.autoLoginTitle,
                    Description = Strings.autoLoginDescription,
                    GetValueFunc = () => AutoLogin.isEnabled,
                    SetValueAction = AutoLogin.SetState
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoRevive_Toggle",
                    Title = "Tự hồi sinh bằng ngọc",
                    Description = "Tự động hồi sinh tại chỗ khi chết (phím E; tốn 1 ngọc; tự bỏ qua ĐHVT / nhà / khi hết ngọc)",
                    GetValueFunc = () => AutoRevive.IsEnabled,
                    SetValueAction = AutoRevive.SetState,
                    RMSName = "auto_revive_gem"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoLoadSkillBar_Toggle",
                    Title = "Auto nạp thanh skill",
                    Description = "Tự nạp bố cục 10 ô skill đã lưu mỗi khi đăng nhập (/loadskill)",
                    GetValueFunc = () => AutoLoadSkill.AutoLoadOnLogin,
                    SetValueAction = value => AutoLoadSkill.AutoLoadOnLogin = value,
                    RMSName = "auto_load_skill_bar"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoUseSkill_Toggle",
                    Title = "Auto dùng skill đã chọn",
                    Description = "Tự kích hoạt skill hỗ trợ/combo khi hồi chiêu (/askill)",
                    GetValueFunc = () => AutoLoadSkill.AutoUseSkillEnabled,
                    SetValueAction = AutoLoadSkill.SetAutoUseState,
                    RMSName = "auto_use_skill"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoEatPean_Toggle",
                    Title = "Auto ăn đậu theo % HP/KI",
                    Description = "Tự ăn đậu thần khi HP/KI tụt dưới ngưỡng đặt sẵn (/andau)",
                    GetValueFunc = () => AutoPean.isAutoEatPean,
                    SetValueAction = value => AutoPean.isAutoEatPean = value,
                    RMSName = "auto_eat_pean"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoFeedPet_Toggle",
                    Title = "Auto cho đệ tử ăn đậu",
                    Description = "Tự ăn đậu khi thể lực đệ ≤ 10 hoặc HP đệ ≤ 30%",
                    GetValueFunc = () => AutoPean.isAutoFeedPet,
                    SetValueAction = value => AutoPean.isAutoFeedPet = value,
                    RMSName = "auto_feed_pet",
                    GetIsDisabled = () => !Char.myCharz().havePet,
                    GetDisabledReason = () => Strings.youDontHaveDisciple + '!'
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoItemBuff_Toggle",
                    Title = "Auto dùng vật phẩm Buff",
                    Description = "Tự ăn Cuồng nộ, Bổ huyết, Bổ khí, Giáp xên, Ẩn danh (/abuff)",
                    GetValueFunc = () => AutoItemBuff.IsEnabled,
                    SetValueAction = AutoItemBuff.SetState,
                    RMSName = "auto_item_buff"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoCombine_Toggle",
                    Title = "Auto đập đồ / ép sao",
                    Description = "Tự lặp nâng cấp khi đang mở bảng Bà Hạt Mít (/dapdo)",
                    GetValueFunc = () => AutoCombine.IsEnabled,
                    SetValueAction = AutoCombine.SetState
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoOxy_Toggle",
                    Title = "Auto Bình Oxy (Map 197)",
                    Description = "Tự dùng Bình Oxy (#1898 / #1993) khi Oxy ≤ 25% tại Vực Băng (/aoxy)",
                    GetValueFunc = () => AutoOxy.IsEnabled,
                    SetValueAction = AutoOxy.SetState,
                    RMSName = "auto_oxy_197"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoChat_Toggle",
                    Title = "Auto chat / rao bán",
                    Description = "Tự gửi nội dung rao bán định kỳ (/achat)",
                    GetValueFunc = () => AutoChat.gI.IsActing,
                    SetValueAction = value => AutoChat.gI.toggle(value)
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Boss_ScanZone_Toggle",
                    Title = "Auto dò khu Boss",
                    Description = "Tự nhảy lần lượt các khu để tìm Boss sống (/doboss)",
                    GetValueFunc = () => AutoZone.IsScanningBoss,
                    SetValueAction = AutoZone.SetBossScanState
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "LockTarget_Toggle",
                    Title = "Khóa mục tiêu Boss / Người",
                    Description = "Giữ cứng target đang chọn, không bị nhảy sang quái (/khoa)",
                    GetValueFunc = () => LockTarget.IsLocked,
                    SetValueAction = LockTarget.SetState
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "UltraAfk_Toggle",
                    Title = "Chế độ Treo Siêu Nhẹ (AFK)",
                    Description = "1 nút: 15 FPS, tắt VSync, Giảm đồ họa 3, Ẩn UI (/afk)",
                    GetValueFunc = () => UltraAfkMode.IsEnabled,
                    SetValueAction = UltraAfkMode.SetState
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "ShowSkillCooldown_Toggle",
                    Title = "Hiện giây hồi chiêu skill",
                    Description = "Hiển thị số giây đếm ngược ngay trên ô chiêu",
                    GetValueFunc = () => CombatOverlay.ShowSkillCooldown,
                    SetValueAction = value => CombatOverlay.ShowSkillCooldown = value,
                    RMSName = "show_skill_cd"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "ShowHeadHp_Toggle",
                    Title = "Hiện HP trên đầu Boss / Người",
                    Description = "Hiển thị HP rút gọn (K/M/B) ngay phía trên tên",
                    GetValueFunc = () => CombatOverlay.ShowHeadHp,
                    SetValueAction = value => CombatOverlay.ShowHeadHp = value,
                    RMSName = "show_head_hp"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "ShowTargetInfo_Toggle",
                    Title = Strings.showTargetInfoTitle,
                    Description = Strings.showTargetInfoDescription,
                    GetValueFunc = () => CharEffectMain.isEnabled,
                    SetValueAction = CharEffectMain.setState,
                    RMSName = "show_target_info"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "SkipSpaceship_Toggle",
                    Title = Strings.skipSpaceshipTitle,
                    Description = Strings.skipSpaceshipDescription,
                    GetValueFunc = () => SpaceshipSkip.isEnabled,
                    SetValueAction = value => SpaceshipSkip.isEnabled = value,
                    RMSName = "skip_spaceship"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoAskForPeans_Toggle",
                    Title = Strings.autoAskForPeansTitle,
                    Description = Strings.autoAskForPeansDescription,
                    GetValueFunc = () => AutoPean.isAutoRequest,
                    SetValueAction = value => AutoPean.isAutoRequest = value,
                    RMSName = "auto_ask_for_peans",
                    GetIsDisabled = () => Char.myCharz().clan == null,
                    GetDisabledReason = () => Strings.youAreNotInAClan + '!'
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoDonatePeans_Toggle",
                    Title = Strings.autoDonatePeansTitle,
                    Description = Strings.autoDonatePeansDescription,
                    GetValueFunc = () => AutoPean.isAutoDonate,
                    SetValueAction = value => AutoPean.isAutoDonate = value,
                    RMSName = "auto_donate_peans",
                    GetIsDisabled = () => Char.myCharz().clan == null,
                    GetDisabledReason = () => Strings.youAreNotInAClan + '!'
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "AutoHarvestPeans_Toggle",
                    Title = Strings.autoHarvestPeansTitle,
                    Description = Strings.autoHarvestPeansDescription,
                    GetValueFunc = () => AutoPean.isAutoHarvest,
                    SetValueAction = value => AutoPean.isAutoHarvest = value,
                    RMSName = "auto_harvest_peans"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "CustomBg_Toggle",
                    Title = Strings.customBackgroundTitle,
                    Description = Strings.customBackgroundDescription,
                    GetValueFunc = () => CustomBackground.isEnabled,
                    SetValueAction = CustomBackground.SetState,
                    RMSName = "custom_bg"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "HideGameUI_Toggle",
                    Title = Strings.hideGameUITitle,
                    Description = Strings.hideGameUIDescription,
                    GetValueFunc = () => HideGameUI.isEnabled,
                    SetValueAction = HideGameUI.SetState,
                    RMSName = "hide_game_ui"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Intro_Toggle",
                    Title = Strings.introTitle,
                    Description = Strings.introDescription,
                    GetValueFunc = () => IntroPlayer.isEnabled,
                    SetValueAction = value => IntroPlayer.isEnabled = value,
                    RMSName = "intro_enabled"
                }),
                // Auxiliary switches
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Xmap_UseNormalCapsule_Toggle",
                    Title = Strings.xmapUseNormalCapsule,
                    Description = Strings.xmapUseNormalCapsuleDescription,
                    GetValueFunc = () => Pk9rXmap.isUseCapsuleNormal,
                    SetValueAction = value => Pk9rXmap.isUseCapsuleNormal = value,
                    RMSName = "xmap_use_normal_capsule"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Xmap_UseCapsuleVIP_Toggle",
                    Title = Strings.xmapUseSpecialCapsule,
                    Description = Strings.xmapUseSpecialCapsuleDescription,
                    GetValueFunc = () => Pk9rXmap.isUseCapsuleVip,
                    SetValueAction = value => Pk9rXmap.isUseCapsuleVip = value,
                    RMSName = "xmap_use_capsule_vip"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Xmap_UseAStar_Toggle",
                    Title = Strings.xmapUseAStar,
                    Description = Strings.xmapUseAStarDescription,
                    GetValueFunc = () => Pk9rXmap.isXmapAStar,
                    SetValueAction = value => Pk9rXmap.isXmapAStar = value,
                    RMSName = "xmap_use_astar"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_AvoidSuperMob_Toggle",
                    Title = Strings.pickMobAvoidSuperMobTitle,
                    Description = Strings.avoidSuperMobDescription,
                    GetValueFunc = () => Pk9rPickMob.IsNeSieuQuai,
                    SetValueAction = Pk9rPickMob.SetAvoidSuperMonster,
                    RMSName = "pickmob_avoid_super_mob"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_VDH_Toggle",
                    Title = Strings.pickMobVDHTitle,
                    Description = Strings.pickMobVDHDescription,
                    GetValueFunc = () => Pk9rPickMob.IsVuotDiaHinh,
                    SetValueAction = Pk9rPickMob.SetCrossTerrain,
                    RMSName = "pickmob_cross_terrain"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_TeleportToMob_Toggle",
                    Title = "Dịch tới quái khi tàn sát",
                    Description = "Dịch chuyển thẳng tới quái & vật phẩm khi tàn sát để đánh nhanh, không cần chạy bộ",
                    GetValueFunc = () => Pk9rPickMob.IsTeleportToMob,
                    SetValueAction = Pk9rPickMob.SetTeleportToMob,
                    RMSName = "pickmob_teleport_to_mob"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_AutoTDLT_Toggle",
                    Title = "Tự dùng / kết hợp TĐLT (#521)",
                    Description = "Tự bật Tự động luyện tập (#521) nếu có trong túi khi Tàn sát",
                    GetValueFunc = () => Pk9rPickMob.IsAutoUseTDLT,
                    SetValueAction = Pk9rPickMob.SetAutoUseTDLT,
                    RMSName = "pickmob_auto_tdlt"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickHistory_Toggle",
                    Title = "Lưu lịch sử nhặt đồ",
                    Description = "Ghi lại vật phẩm đã nhặt kèm thời gian, số lượng, map và khu",
                    GetValueFunc = () => ItemPickHistory.IsEnabled,
                    SetValueAction = ItemPickHistory.SetEnabled,
                    RMSName = "pick_history_enabled"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_AttackMonsterBySendCommand_Toggle",
                    Title = Strings.pickMobAttackMonsterBySendCommandTitle,
                    Description = Strings.pickMobAttackMonsterBySendCommandDescription,
                    GetValueFunc = () => Pk9rPickMob.IsAttackMonsterBySendCommand,
                    SetValueAction = Pk9rPickMob.SetAttackMonsterBySendCommand,
                    RMSName = "pickmob_attack_monster_by_send_command"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_PickMyItemOnly_Toggle",
                    Title = Strings.pickMobPickMyItemOnlyTitle,
                    Description = Strings.pickMobPickMyItemOnlyDescription,
                    GetValueFunc = () => Pk9rPickMob.IsItemMe,
                    SetValueAction = Pk9rPickMob.SetAutoPickItemsFromOthers,
                    RMSName = "pickmob_pick_my_item_only"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "PickMob_LimitPickTimes_Toggle",
                    Title = Strings.pickMobLimitPickTimesTitle,
                    Description = Strings.pickMobLimitPickTimesDescription,
                    GetValueFunc = () => Pk9rPickMob.IsLimitTimesPickItem,
                    SetValueAction = Pk9rPickMob.SetPickUpLimited,
                    RMSName = "pickmob_limit_pick_item_times"
                }),
                // Boss hunting tools
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "NotifyBoss_Toggle",
                    Title = Strings.notifyBossTitle,
                    Description = "Hiển thị bảng nổi theo dõi Boss trực tiếp trên màn hình",
                    GetValueFunc = () => Boss.isEnabled,
                    SetValueAction = Boss.setState,
                    RMSName = "notify_boss"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Boss_DrawLine_Toggle",
                    Title = "Kẻ đường tới Boss",
                    Description = "Vẽ đường định vị từ nhân vật tới Boss trong khu",
                    GetValueFunc = () => Boss.isDrawLine,
                    SetValueAction = value => Boss.isDrawLine = value,
                    RMSName = "boss_draw_line"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Boss_AutoFocus_Toggle",
                    Title = "Tự trỏ mục tiêu Boss",
                    Description = "Tự động khóa mục tiêu vào Boss khi vào cùng khu",
                    GetValueFunc = () => Boss.isAutoFocus,
                    SetValueAction = value => Boss.isAutoFocus = value,
                    RMSName = "boss_auto_focus"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "Boss_AutoKs_Toggle",
                    Title = "Auto KS Boss (1-Hit)",
                    Description = "Vẫn đánh bình thường, tự canh HP & giáp Boss để tung 1-hit kết liễu (yêu cầu active = 1)",
                    GetValueFunc = () => AutoKsBoss.IsEnabled,
                    SetValueAction = AutoKsBoss.SetState,
                    GetIsDisabled = () => !AutoKsBoss.CanEnable(),
                    GetDisabledReason = () => "Chỉ dành cho tài khoản đã kích hoạt (active = 1)!",
                    RMSName = "boss_auto_ks"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "ShowCharList_Toggle",
                    Title = Strings.showCharListTitle,
                    Description = Strings.showCharListDescription,
                    GetValueFunc =  () => ListCharsInMap.isEnabled,
                    SetValueAction = ListCharsInMap.setState,
                    RMSName = "show_char_list"
                }),
                new ModMenuItemBoolean(new ModMenuItemBooleanConfig()
                {
                    ID = "ShowPetInCharList_Toggle",
                    Title = Strings.showPetInCharListTitle,
                    Description = Strings.showPetInCharListDescription,
                    GetValueFunc = () => ListCharsInMap.isShowPet,
                    SetValueAction = ListCharsInMap.setStatePet,
                    RMSName = "show_pets_in_char_list",
                    GetIsDisabled = () => !ListCharsInMap.isEnabled,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeEnabled, Strings.showCharListTitle)
                }),
            };
            modMenuItemValues = new ModMenuItemValues[]
            {
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_FPS",
                    Title = "FPS",
                    Description = Strings.setFPSDescription,
                    GetValueFunc = () => Application.targetFrameRate,
                    SetValueAction = value =>
                    {
                        double maxFps = Math.Max(60d, Math.Ceiling(Screen.currentResolution.refreshRateRatio.value));
                        if (value >= 5 && value <= maxFps)
                            Application.targetFrameRate = (int)Math.Round(value);
                    },
                    MinValue = 5,
                    MaxValue = Math.Max(60d, Math.Ceiling(Screen.currentResolution.refreshRateRatio.value)),
                    RMSName = "target_fps",
                    GetIsDisabled = () => QualitySettings.vSyncCount == 1,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeDisabled, "VSync"),
                    TextFieldTitle = Strings.inputFPS,
                    TextFieldHint = "FPS",
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_GameSpeed",
                    Title = Strings.setGameSpeedTitle,
                    Description = Strings.setGameSpeedDescription,
                    IsFloatingPoint = true,
                    GetValueFunc = () => Math.Round(Time.timeScale, 2),
                    SetValueAction = value =>
                    {
                        if (value >= .25d && value <= 20)
                            Time.timeScale = (float)value;
                    },
                    MinValue = 0.25d,
                    MaxValue = 20,
                    RMSName = "game_speed",
                    TextFieldTitle = Strings.inputGameSpeed,
                    TextFieldHint = Strings.inputGameSpeedHint,
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_GameDelay",
                    Title = Strings.setGameDelayTitle,
                    Description = Strings.setGameDelayDescription,
                    IsFloatingPoint = true,
                    GetValueFunc = () => Math.Round(Time.fixedDeltaTime * 100f, 3),
                    SetValueAction = value =>
                    {
                        if (value >= 1 && value <= 5)
                            Time.fixedDeltaTime = (float)value / 100f;
                    },
                    MinValue = 1,
                    MaxValue = 5,
                    RMSName = "game_delay",
                    TextFieldTitle = Strings.inputGameDelay,
                    TextFieldHint = Strings.inputGameDelayHint,
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_ReduceGraphics",
                    Title = Strings.setReduceGraphicsTitle,
                    Values = Strings.setReduceGraphicsChoices,
                    GetValueFunc = () => (int)GraphicsReducer.Level,
                    SetValueAction = level => GraphicsReducer.Level = (ReduceGraphicsLevel)level,
                    RMSName = "reduce_graphics",
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_MyCharSpeed",
                    Title = Strings.setMyCharSpeedTitle,
                    Description = Strings.setMyCharSpeedDescription,
                    GetValueFunc = () => Utils.myCharSpeed,
                    SetValueAction = value => Utils.myCharSpeed = (int)value,
                    RMSName = "my_char_speed",
                    MinValue = 0,
                    MaxValue = 25,
                    TextFieldTitle = Strings.inputMyCharSpeed,
                    TextFieldHint = Strings.inputMyCharSpeedHint,
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_GoBack",
                    Title = "Tự quay lại khi chết",
                    Values = Strings.setGoBackChoices,
                    GetValueFunc = () => (int)AutoGoback.mode,
                    SetValueAction = value => AutoGoback.setState((int)value),
                    GetIsDisabled = () => AutoTrainNewAccount.isEnabled,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeDisabled, Strings.autoTrainForNewbieTitle)
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_AutoTrainPet",
                    Title = Strings.setAutoTrainPetTitle,
                    Values = Strings.setAutoTrainPetChoices,
                    GetValueFunc = () => (int)AutoTrainPet.Mode,
                    SetValueAction = value => AutoTrainPet.SetState((int)value),
                    GetIsDisabled = () => !Char.myCharz().havePet || AutoTrainNewAccount.isEnabled,
                    GetDisabledReason = () =>
                    {
                        if (!Char.myCharz().havePet)
                            return Strings.youDontHaveDisciple + '!';
                        else if (AutoTrainNewAccount.isEnabled)
                            return string.Format(Strings.functionShouldBeDisabled, Strings.autoTrainForNewbieTitle);
                        else
                            return string.Empty;
                    }
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_AutoAttackWhenDiscipleNeed",
                    Title = Strings.setAutoAttackWhenDiscipleNeededTitle,
                    Values = Strings.setAutoAttackWhenDiscipleNeededChoices,
                    GetValueFunc = () => (int)AutoTrainPet.ModeAttackWhenNeeded,
                    SetValueAction = value => AutoTrainPet.SetAttackState((int)value),
                    RMSName = "auto_pet_mode",
                    GetIsDisabled = () => AutoTrainPet.Mode <= AutoTrainPetMode.Disabled,
                    GetDisabledReason = () => string.Format(Strings.functionShouldBeEnabled, Strings.setAutoTrainPetTitle)
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_AutoRescue",
                    Title = Strings.setAutoRescueTitle,
                    Values = Strings.setAutoRescueChoices,
                    GetValueFunc = () => (int)AutoSkill.targetMode,
                    SetValueAction = value => AutoSkill.setReviveTargetMode((int)value),
                    GetIsDisabled = () =>
                    {
                        if (Char.myCharz().cgender != 1)
                            return true;
                        Skill skill = (Skill)Char.myCharz().vSkillFight.elementAt(2);
                        if (skill == null)
                            return true;
                        return !skill.template.isBuffToPlayer();
                    },
                    GetDisabledReason = () =>
                    {
                        if (Char.myCharz().cgender != 1)
                            return Strings.youAreNotNamekian + '!';
                        Skill skill = (Skill)Char.myCharz().vSkillFight.elementAt(2);
                        if (skill == null)
                            return Strings.setAutoRescueSkill3Null + '!';
                        if (!skill.template.isBuffToPlayer())
                            return Strings.setAutoRescueSkill3BuffInvalid + '!';
                        return "";
                    }
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_XmapTimeout",
                    Title = Strings.xmapTimeout,
                    Description = Strings.setXmapTimeoutDescription,
                    GetValueFunc = () => Pk9rXmap.aStarTimeout,
                    SetValueAction = value => Pk9rXmap.aStarTimeout = (int)value,
                    MinValue = 10,
                    MaxValue = 300,
                    RMSName = "xmap_astar_timeout",
                    TextFieldTitle = Strings.xmapTimeout,
                    TextFieldHint = Strings.xmapEditTimeout + " (10-300s)"
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_BgScaleMode",
                    Title = Strings.customBgDefaultScaleModeTitle,
                    Values = new string[3]
                    {
                        ScaleMode.StretchToFill.GetName(),
                        ScaleMode.ScaleAndCrop.GetName(),
                        ScaleMode.ScaleToFit.GetName()
                    },
                    GetValueFunc = () => (int)CustomBackground.DefaultScaleMode,
                    SetValueAction = value =>
                    {
                        CustomBackground.DefaultScaleMode = (ScaleMode)value;
                        if (!IsLoadingData)
                            CustomBackground.SaveData();
                    },
                    //RMSName = "custom_bg_default_scale_mode"
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_TimeChangeBg",
                    Title = Strings.setTimeChangeCustomBgTitle,
                    Description = Strings.setTimeChangeCustomBgDescription,
                    GetValueFunc = () => CustomBackground.intervalChangeBg / 1000,
                    SetValueAction = value =>
                    {
                        CustomBackground.intervalChangeBg = (int)Math.Round(value) * 1000;
                        if (!IsLoadingData)
                            CustomBackground.SaveData();
                    },
                    MinValue = 1,
                    MaxValue = 3600,
                    //RMSName = "custom_bg_interval",
                    TextFieldTitle = Strings.inputTimeChangeBg,
                    TextFieldHint = Strings.inputTimeChangeBgHint
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_IntroVolume",
                    Title = Strings.setIntroVolumeTitle,
                    Description = Strings.setIntroVolumeDescription,
                    GetValueFunc = () => Math.Round(IntroPlayer.volume * 100),
                    SetValueAction = value => IntroPlayer.volume = (float)value / 100f,
                    RMSName = "intro_volume",
                    TextFieldTitle = Strings.introInputVolume,
                    TextFieldHint = Strings.introInputVolumeHint,
                    MinValue = 0,
                    MaxValue = 100
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_AutoEatHpPct",
                    Title = "Ngưỡng % HP ăn đậu",
                    Description = "Tự ăn đậu khi HP ≤ % này",
                    GetValueFunc = () => AutoPean.autoEatHpPct,
                    SetValueAction = value => AutoPean.autoEatHpPct = Math.Max(5, Math.Min(95, (int)value)),
                    MinValue = 5,
                    MaxValue = 95,
                    RMSName = "auto_eat_hp_pct",
                    TextFieldTitle = "Nhập % HP ăn đậu",
                    TextFieldHint = "5 - 95"
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_AutoEatMpPct",
                    Title = "Ngưỡng % KI ăn đậu",
                    Description = "Tự ăn đậu khi KI ≤ % này",
                    GetValueFunc = () => AutoPean.autoEatMpPct,
                    SetValueAction = value => AutoPean.autoEatMpPct = Math.Max(5, Math.Min(95, (int)value)),
                    MinValue = 5,
                    MaxValue = 95,
                    RMSName = "auto_eat_mp_pct",
                    TextFieldTitle = "Nhập % KI ăn đậu",
                    TextFieldHint = "5 - 95"
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_AvoidPlayer",
                    Title = "Né người lạ / PK",
                    Values = new[] { "Đang tắt", "Né người bật cờ", "Né mọi người lạ" },
                    GetValueFunc = () => AutoZone.AvoidPlayerMode,
                    SetValueAction = value => AutoZone.AvoidPlayerMode = (int)value,
                    RMSName = "auto_avoid_player"
                }),
                new ModMenuItemValues(new ModMenuItemValuesConfig()
                {
                    ID = "Set_CombineTargetStar",
                    Title = "Số sao mục tiêu (Đập đồ)",
                    Description = "0 = đập liên tục; 1–10 = dừng khi đạt N sao pha lê",
                    GetValueFunc = () => AutoCombine.TargetStar,
                    SetValueAction = value => AutoCombine.TargetStar = Math.Max(0, Math.Min(10, (int)value)),
                    MinValue = 0,
                    MaxValue = 10,
                    RMSName = "auto_combine_star",
                    TextFieldTitle = "Số sao mục tiêu",
                    TextFieldHint = "0 - 10"
                }),
            };
            modMenuItemFunctions = new ModMenuItemFunction[]
            {
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "DynamicLinkWebAdmin",
                    Title = "Đổi Link Web (Admin)",
                    Description = "Đổi link trang chủ trong game (chỉ tài khoản Admin)",
                    Action = DynamicLinkManager.OpenEditLinkDialog,
                    GetIsDisabled = () => !DynamicLinkManager.IsAdmin,
                    GetDisabledReason = () => "Chỉ tài khoản Admin mới có quyền đổi link!"
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenXmapMenu",
                    Title = Strings.openXmapMenuTitle,
                    Description = Strings.openXmapMenuDescription,
                    Action = Pk9rXmap.ShowXmapMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenPickMobMenu",
                    Title = Strings.openPickMobMenuTitle,
                    Description = Strings.openPickMobMenuDescription,
                    Action = Pk9rPickMob.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenTeleportMenu",
                    Title = Strings.openTeleportMenuTitle,
                    Description = Strings.openTeleportMenuDescription,
                    Action = TeleportMenuMain.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenCustomBackgroundMenu",
                    Title = Strings.openCustomBackgroundMenuTitle,
                    Description = Strings.openCustomBackgroundMenuDescription,
                    Action = CustomBackground.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenIntroMenu",
                    Title = Strings.openIntroMenuTitle,
                    Description = Strings.openIntroMenuDescription,
                    Action = IntroPlayer.ShowMenu,
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenVietnameseInputMenu",
                    Title = Strings.openVietnameseInputMenuTitle,
                    Description = Strings.openVietnameseInputMenuDescription,
                    Action = VietnameseInput.ShowMenu,
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenSetsMenu",
                    Title = Strings.openSetsMenuTitle,
                    Description = Strings.openSetsMenuDescription,
                    Action = SetDo.ShowMenu,
                    GetIsDisabled = () => true,
                    GetDisabledReason = () => "Tính năng này hiện đang trong giai đoạn phát triển"
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenAutoSkillMenu",
                    Title = "Cấu hình Auto Skill",
                    Description = "Chọn skill tự kích hoạt, lưu / nạp thanh skill (/askill)",
                    Action = AutoLoadSkill.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "SaveSkillBarFunc",
                    Title = "Lưu thanh skill hiện tại",
                    Description = "Lưu bố cục 10 ô phím skill hiện tại (/saveskill)",
                    Action = AutoLoadSkill.SaveSkillBarPreset
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "LoadSkillBarFunc",
                    Title = "Nạp thanh skill đã lưu",
                    Description = "Nạp lại bố cục 10 ô skill của nhân vật (/loadskill)",
                    Action = () => AutoLoadSkill.LoadSkillBarPreset(false)
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenAutoItemBuffMenu",
                    Title = "Cấu hình Auto Buff",
                    Description = "Chọn loại bùa / vật phẩm tự dùng (/abuff)",
                    Action = AutoItemBuff.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenAutoOpenBoxMenu",
                    Title = "Auto Mở Hộp / Rương",
                    Description = "Chọn hộp quà, capsule, rương để mở liên tục (/mohop)",
                    Action = AutoOpenBox.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "FindQuietestZoneFunc",
                    Title = "Chuyển khu vắng nhất",
                    Description = "Tự chọn khu ít người nhất trong map (/khuvang)",
                    Action = AutoZone.FindQuietestZone
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenPetQuickMenu",
                    Title = "Điều khiển nhanh Đệ tử",
                    Description = "Đi theo / Bảo vệ / Tấn công / Về nhà / Hợp thể (/detu)",
                    Action = PetQuickControl.ShowMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "OpenAutoChatMenu",
                    Title = "Cấu hình Auto Chat",
                    Description = "Sửa nội dung và độ trễ rao bán (/achat)",
                    Action = AutoChat.showMenu
                }),
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "AddUserAoToAccountManager",
                    Title = Strings.addUserAoToAccountManagerTitle,
                    Description = Strings.addUserAoToAccountManagerDescription,
                    Action = InGameAccountManager.AddUserAoToAccountManager,
                    GetIsDisabled = () =>
                    {
                        if (Utils.IsOpenedByExternalAccountManager)
                            return true;
                        if (InGameAccountManager.SelectedAccount != null)
                            return true;
                        return string.IsNullOrEmpty(Rms.loadRMSString("userAo" + ServerListScreen.ipSelect));
                    },
                    GetDisabledReason = () =>
                    {
                        if (Utils.IsOpenedByExternalAccountManager)
                            return Strings.openedByExternalAccountManager + '!';
                        if (InGameAccountManager.SelectedAccount != null)
                            return Strings.inGameAccountManagerUnregisteredAccountAlreadyAdded + '!';
                        return Strings.accountAlreadyRegistered + '!';
                    }
                }),
                //new ModMenuItemFunction("Menu AutoItem", "Mở menu AutoItem (lệnh \"item\" hoặc bấm nút I)", AutoItem.ShowMenu),
                //new ModMenuItemFunction("Menu Custom Logo", "Mở menu logo tùy chỉnh", CustomLogo.ShowMenu),
                //new ModMenuItemFunction("Menu Custom Cursor", "Mở menu con trỏ tùy chỉnh", CustomCursor.ShowMenu),
            };
            modMenuItemDeveloperFunctions = new ModMenuItemFunction[]
            {
                new ModMenuItemFunction(new ModMenuItemFunctionConfig()
                {
                    ID = "GetGameData",
                    Title = "Trích xuất dữ liệu game",
                    Description = "Xuất dữ liệu game (map, quái, NPC, vật phẩm...) ra JSON",
                    Action = GameData.ShowMenu,
                })
            };
        }

        internal static bool IsShowingPanel =>
            CyberModUI.IsOpen || (currentPanel != null && currentPanel.isShow && currentPanel.type == CustomPanelMenu.TYPE_CUSTOM_PANEL_MENU);

        [HotkeyCommand('x')]
        internal static void TogglePanel()
        {
            CyberModUI.Toggle();
        }

        internal static void ShowPanel()
        {
            CyberModUI.Open();
        }

        internal static void Paint(mGraphics g)
        {
            return;
        }

        internal static void UpdateTouch()
        {
            return;
        }

        internal static void SetTabModMenu(Panel panel)
        {
            SetTabPanelTemplates.setTabListTemplate(panel, modMenuItemBools, modMenuItemValues, modMenuItemFunctions, modMenuItemDeveloperFunctions);
        }

        internal static void DoFireModMenu(Panel panel)
        {
            if (panel.currentTabIndex == 0)
                DoFireModMenuBools(panel);
            else if (panel.currentTabIndex == 1)
                DoFireModMenuValues(panel);
            else if (panel.currentTabIndex == 2)
                DoFireModMenuFunctions(panel);
            else if (panel.currentTabIndex == 3)
                DoFireModMenuDeveloperFunctions(panel);
            NotifySelectDisabledItem(panel);
        }

        static void DoFireModMenuFunctions(Panel panel)
        {
            if (panel.selected < 0 || modMenuItemFunctions == null || panel.selected >= modMenuItemFunctions.Length)
                return;
            if (modMenuItemFunctions[panel.selected].IsDisabled)
                return;
            panel.hide();
            modMenuItemFunctions[panel.selected].Action?.Invoke();
        }

        static void DoFireModMenuDeveloperFunctions(Panel panel)
        {
            if (panel.selected < 0 || modMenuItemDeveloperFunctions == null || panel.selected >= modMenuItemDeveloperFunctions.Length)
                return;
            if (modMenuItemDeveloperFunctions[panel.selected].IsDisabled)
                return;
            panel.hide();
            modMenuItemDeveloperFunctions[panel.selected].Action?.Invoke();
        }

        static void DoFireModMenuBools(Panel panel)
        {
            if (panel.selected < 0 || modMenuItemBools == null || panel.selected >= modMenuItemBools.Length)
                return;
            if (modMenuItemBools[panel.selected].IsDisabled)
                return;
            modMenuItemBools[panel.selected].SwitchSelection();
            GameScr.info1.addInfo(modMenuItemBools[panel.selected].Title + ": " + Strings.OnOffStatus(modMenuItemBools[panel.selected].Value), 0);
        }

        static void DoFireModMenuValues(Panel panel)
        {
            if (panel.selected < 0 || modMenuItemValues == null || panel.selected >= modMenuItemValues.Length)
                return;
            int selected = panel.selected;
            if (modMenuItemValues[selected].IsDisabled)
                return;
            if (modMenuItemValues[selected].Values != null)
                modMenuItemValues[selected].SwitchSelection();
            else
                modMenuItemValues[selected].StartChat(currentPanel.chatTField = new ChatTextField());
        }

        static void NotifySelectDisabledItem(Panel panel)
        {
            int selected = panel.selected;
            if (selected == -1)
                return;
            if (panel.currentTabIndex == 0)
            {
                if (!modMenuItemBools[selected].IsDisabled)
                    return;
                GameScr.info1.addInfo(modMenuItemBools[selected].DisabledReason, 0);
            }
            else if (panel.currentTabIndex == 1)
            {
                if (!modMenuItemValues[selected].IsDisabled)
                    return;
                GameScr.info1.addInfo(modMenuItemValues[selected].DisabledReason, 0);
            }
            else if (panel.currentTabIndex == 2)
            {
                if (!modMenuItemFunctions[selected].IsDisabled)
                    return;
                GameScr.info1.addInfo(modMenuItemFunctions[selected].DisabledReason, 0);
            }
            else if (panel.currentTabIndex == 3)
            {
                if (!modMenuItemDeveloperFunctions[selected].IsDisabled)
                    return;
                GameScr.info1.addInfo(modMenuItemDeveloperFunctions[selected].DisabledReason, 0);
            }
        }

        internal static void PaintModMenu(Panel panel, mGraphics g)
        {
            g.setClip(panel.xScroll, panel.yScroll, panel.wScroll, panel.hScroll);
            g.translate(0, -panel.cmy);
            if (panel.currentTabIndex == 0)
                PaintModMenuBools(panel, g);
            else if (panel.currentTabIndex == 1)
                PaintModMenuValues(panel, g);
            else if (panel.currentTabIndex == 2)
                PaintModMenuFunctions(panel, g);
            else if (panel.currentTabIndex == 3)
                PaintModMenuDeveloperFunctions(panel, g);
        }

        static void PaintModMenuBools(Panel panel, mGraphics g)
        {
            if (modMenuItemBools == null || modMenuItemBools.Length != panel.currentListLength)
                return;
            int offset = Math.Max(panel.cmy / panel.ITEM_HEIGHT, 0);
            bool isReset = true;
            string descriptionTextInfo = string.Empty;
            int x = 0, y = 0;
            for (int i = offset; i < Mathf.Clamp(offset + panel.hScroll / panel.ITEM_HEIGHT + 2, 0, panel.currentListLength); i++)
            {
                int xScroll = panel.xScroll;
                int yScroll = panel.yScroll + i * panel.ITEM_HEIGHT;
                int wScroll = panel.wScroll;
                int itemHeight = panel.ITEM_HEIGHT - 1;
                ModMenuItemBoolean modMenuItem = modMenuItemBools[i];
                if (!modMenuItem.IsDisabled)
                    g.setColor((i != panel.selected) ? 0xE7DFD2 : 0xF9FF4A);
                else
                    g.setColor((i != panel.selected) ? 0xb7afa2 : 0xd0d73b);
                g.fillRect(xScroll, yScroll, wScroll, itemHeight);
                mFont.tahoma_7_green2.drawString(g, i + 1 + ". " + modMenuItem.Title, xScroll + 7, yScroll, 0);
                if (i == panel.selected && mFont.tahoma_7_blue.getWidth(modMenuItem.Description) > panel.wScroll - 20 && !panel.isClose)
                {
                    isReset = false;
                    descriptionTextInfo = modMenuItem.Description;
                    x = xScroll + 7;
                    y = yScroll + 11;
                }
                else
                    mFont.tahoma_7_blue.drawString(g, Utils.TrimUntilFit(modMenuItem.Description, style, panel.wScroll - 5), xScroll + 7, yScroll + 11, 0);
                if (modMenuItem.Value)
                    g.setColor(0x00b000);
                else
                    g.setColor(0xe00000);
                g.fillRect(xScroll, yScroll, 2, itemHeight);
            }
            if (isReset)
                TextInfo.reset();
            else
            {
                TextInfo.paint(g, descriptionTextInfo, x, y, panel.wScroll - 5, 15, mFont.tahoma_7_blue);
                g.setClip(panel.xScroll, panel.yScroll, panel.wScroll, panel.hScroll);
                g.translate(0, -panel.cmy);
            }
            panel.paintScrollArrow(g);
        }

        static void PaintModMenuValues(Panel panel, mGraphics g)
        {
            if (modMenuItemValues == null || modMenuItemValues.Length != panel.currentListLength)
                return;
            int offset = Math.Max(panel.cmy / panel.ITEM_HEIGHT, 0);
            bool isReset = true;
            string descriptionTextInfo = string.Empty;
            int x = 0, y = 0;
            double currSelectedValue = 0;
            for (int i = offset; i < Mathf.Clamp(offset + panel.hScroll / panel.ITEM_HEIGHT + 2, 0, panel.currentListLength); i++)
            {
                int num = panel.xScroll;
                int num2 = panel.yScroll + i * panel.ITEM_HEIGHT;
                int num3 = panel.wScroll;
                int num4 = panel.ITEM_HEIGHT - 1;
                ModMenuItemValues modMenuItem = modMenuItemValues[i];
                if (!modMenuItem.IsDisabled)
                    g.setColor((i != panel.selected) ? 0xE7DFD2 : 0xF9FF4A);
                else
                    g.setColor((i != panel.selected) ? 0xb7afa2 : 0xd0d73b);
                g.fillRect(num, num2, num3, num4);
                string str;
                mFont.tahoma_7_green2.drawString(g, i + 1 + ". " + modMenuItem.Title, num + 5, num2, 0);
                int descWidth;
                if (modMenuItem.Values != null)
                {
                    str = modMenuItem.getSelectedValue();
                    descWidth = panel.wScroll - 5;
                }
                else
                {
                    str = modMenuItem.Description;
                    descWidth = panel.wScroll - 5 - mFont.tahoma_7_blue.getWidth(modMenuItem.SelectedValue.ToString());
                    mFont.tahoma_7b_red.drawString(g, modMenuItem.SelectedValue.ToString(), num + num3 - 2, num2 + panel.ITEM_HEIGHT - 14, mFont.RIGHT);
                }
                if (i == panel.selected && mFont.tahoma_7_blue.getWidth(str) > descWidth && !panel.isClose)
                {
                    isReset = false;
                    descriptionTextInfo = str;
                    currSelectedValue = modMenuItem.SelectedValue;
                    x = num + 5;
                    y = num2 + 11;
                }
                else
                    mFont.tahoma_7_blue.drawString(g, Utils.TrimUntilFit(str, style, descWidth), num + 5, num2 + 11, 0);
            }
            if (isReset)
                TextInfo.reset();
            else
            {
                TextInfo.paint(g, descriptionTextInfo, x, y, panel.wScroll - 10 - mFont.tahoma_7b_red.getWidth(currSelectedValue.ToString()), 15, mFont.tahoma_7_blue);
                g.setClip(panel.xScroll, panel.yScroll, panel.wScroll, panel.hScroll);
                g.translate(0, -panel.cmy);
            }
            panel.paintScrollArrow(g);
        }

        static void PaintModMenuFunctions(Panel panel, mGraphics g)
        {
            if (modMenuItemFunctions == null || modMenuItemFunctions.Length != panel.currentListLength)
                return;
            int offset = Math.Max(panel.cmy / panel.ITEM_HEIGHT, 0);
            bool isReset = true;
            string descriptionTextInfo = string.Empty;
            int x = 0, y = 0;
            for (int i = offset; i < Mathf.Clamp(offset + panel.hScroll / panel.ITEM_HEIGHT + 2, 0, panel.currentListLength); i++)
            {
                int num = panel.xScroll;
                int num2 = panel.yScroll + i * panel.ITEM_HEIGHT;
                int num3 = panel.wScroll;
                int num4 = panel.ITEM_HEIGHT - 1;
                ModMenuItemFunction modMenuItem = modMenuItemFunctions[i];
                if (!modMenuItem.IsDisabled)
                    g.setColor((i != panel.selected) ? 0xE7DFD2 : 0xF9FF4A);
                else
                    g.setColor((i != panel.selected) ? 0xb7afa2 : 0xd0d73b);
                g.fillRect(num, num2, num3, num4);
                mFont.tahoma_7_green2.drawString(g, i + 1 + ". " + modMenuItem.Title, num + 5, num2, 0);
                if (i == panel.selected && mFont.tahoma_7_blue.getWidth(modMenuItem.Description) > panel.wScroll - 5 && !panel.isClose)
                {
                    isReset = false;
                    descriptionTextInfo = modMenuItem.Description;
                    x = num + 5;
                    y = num2 + 11;
                }
                else
                    mFont.tahoma_7_blue.drawString(g, Utils.TrimUntilFit(modMenuItem.Description, style, panel.wScroll - 5), num + 5, num2 + 11, 0);
            }
            if (isReset)
                TextInfo.reset();
            else
            {
                TextInfo.paint(g, descriptionTextInfo, x, y, panel.wScroll - 5, 15, mFont.tahoma_7_blue);
                g.setClip(panel.xScroll, panel.yScroll, panel.wScroll, panel.hScroll);
                g.translate(0, -panel.cmy);
            }
            panel.paintScrollArrow(g);
        }
        
        static void PaintModMenuDeveloperFunctions(Panel panel, mGraphics g)
        {
            if (modMenuItemDeveloperFunctions == null || modMenuItemDeveloperFunctions.Length != panel.currentListLength)
                return;
            int offset = Math.Max(panel.cmy / panel.ITEM_HEIGHT, 0);
            bool isReset = true;
            string descriptionTextInfo = string.Empty;
            int x = 0, y = 0;
            for (int i = offset; i < Mathf.Clamp(offset + panel.hScroll / panel.ITEM_HEIGHT + 2, 0, panel.currentListLength); i++)
            {
                int num = panel.xScroll;
                int num2 = panel.yScroll + i * panel.ITEM_HEIGHT;
                int num3 = panel.wScroll;
                int num4 = panel.ITEM_HEIGHT - 1;
                ModMenuItemFunction modMenuItem = modMenuItemDeveloperFunctions[i];
                if (!modMenuItem.IsDisabled)
                    g.setColor((i != panel.selected) ? 0xE7DFD2 : 0xF9FF4A);
                else
                    g.setColor((i != panel.selected) ? 0xb7afa2 : 0xd0d73b);
                g.fillRect(num, num2, num3, num4);
                mFont.tahoma_7_green2.drawString(g, i + 1 + ". " + modMenuItem.Title, num + 5, num2, 0);
                if (i == panel.selected && mFont.tahoma_7_blue.getWidth(modMenuItem.Description) > panel.wScroll - 5 && !panel.isClose)
                {
                    isReset = false;
                    descriptionTextInfo = modMenuItem.Description;
                    x = num + 5;
                    y = num2 + 11;
                }
                else
                    mFont.tahoma_7_blue.drawString(g, Utils.TrimUntilFit(modMenuItem.Description, style, panel.wScroll - 5), num + 5, num2 + 11, 0);
            }
            if (isReset)
                TextInfo.reset();
            else
            {
                TextInfo.paint(g, descriptionTextInfo, x, y, panel.wScroll - 5, 15, mFont.tahoma_7_blue);
                g.setClip(panel.xScroll, panel.yScroll, panel.wScroll, panel.hScroll);
                g.translate(0, -panel.cmy);
            }
            panel.paintScrollArrow(g);
        }

        internal static void SaveData()
        {
            foreach (ModMenuItemBoolean modMenuItem in modMenuItemBools)
                if (!string.IsNullOrEmpty(modMenuItem.RMSName))
                    Utils.SaveData(modMenuItem.RMSName, modMenuItem.Value);
            foreach (ModMenuItemValues modMenuItem in modMenuItemValues)
            {
                if (string.IsNullOrEmpty(modMenuItem.RMSName))
                    continue;
                if (modMenuItem.IsFloatingPoint)
                    Utils.SaveData(modMenuItem.RMSName, modMenuItem.SelectedValue);
                else 
                    Utils.SaveData(modMenuItem.RMSName, (long)modMenuItem.SelectedValue);
            }
        }

        internal static void LoadData()
        {
            IsLoadingData = true;
            try
            {
                foreach (ModMenuItemBoolean modMenuItem in modMenuItemBools)
                {
                    if (!string.IsNullOrEmpty(modMenuItem.RMSName) && Utils.TryLoadDataBool(modMenuItem.RMSName, out bool value))
                        modMenuItem.Value = value;
                }
                foreach (ModMenuItemValues modMenuItem in modMenuItemValues)
                {
                    if (string.IsNullOrEmpty(modMenuItem.RMSName))
                        continue;
                    if (modMenuItem.IsFloatingPoint && Utils.TryLoadDataDouble(modMenuItem.RMSName, out double data))
                        modMenuItem.SelectedValue = data;
                    else if (Utils.TryLoadDataLong(modMenuItem.RMSName, out long data2))
                        modMenuItem.SelectedValue = data2;
                }
            }
            finally
            {
                IsLoadingData = false;
            }
        }

        internal static ModMenuItem GetModMenuItem(string id) => modMenuItemBools.Concat<ModMenuItem>(modMenuItemValues).Concat(modMenuItemValues).Concat(modMenuItemFunctions).Concat(modMenuItemDeveloperFunctions).FirstOrDefault(item => item.ID == id);

        internal static T GetModMenuItem<T>(string id) where T : ModMenuItem
        {
            if (typeof(T) == typeof(ModMenuItemBoolean))
            return modMenuItemBools.FirstOrDefault(item => item.ID == id) as T;
            if (typeof(T) == typeof(ModMenuItemValues))
                return modMenuItemValues.FirstOrDefault(item => item.ID == id) as T;
            if (typeof(T) == typeof(ModMenuItemFunction))
                return modMenuItemFunctions.FirstOrDefault(item => item.ID == id) as T;
            if (typeof(T) == typeof(ModMenuItemFunction))
                return modMenuItemDeveloperFunctions.FirstOrDefault(item => item.ID == id) as T;
            return null;
        }
    }
}
