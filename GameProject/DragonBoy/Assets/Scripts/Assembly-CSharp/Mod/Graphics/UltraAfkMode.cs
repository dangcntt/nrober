using Mod.ModMenu;
using UnityEngine;

namespace Mod.Graphics
{
    /// <summary>
    /// One-click Multi-acc Ultra AFK mode: disables VSync, caps FPS at 15, sets ReduceGraphics Level3, and hides UI.
    /// Restores previous settings cleanly when disabled.
    /// </summary>
    internal static class UltraAfkMode
    {
        internal static bool IsEnabled { get; private set; }

        private static int savedVSync = 1;
        private static int savedTargetFps = 60;
        private static ReduceGraphicsLevel savedGraphicsLevel = ReduceGraphicsLevel.Off;
        private static bool savedHideUi = false;

        internal static void SetState(bool enable)
        {
            if (IsEnabled == enable)
                return;
            IsEnabled = enable;
            if (enable)
            {
                savedVSync = QualitySettings.vSyncCount;
                savedTargetFps = Application.targetFrameRate;
                savedGraphicsLevel = GraphicsReducer.Level;
                savedHideUi = HideGameUI.isEnabled;

                QualitySettings.vSyncCount = 0;
                Application.targetFrameRate = 15;
                GraphicsReducer.Level = ReduceGraphicsLevel.Level3;
                HideGameUI.SetState(true);
            }
            else
            {
                QualitySettings.vSyncCount = savedVSync;
                Application.targetFrameRate = savedTargetFps;
                GraphicsReducer.Level = savedGraphicsLevel;
                HideGameUI.SetState(savedHideUi);
            }

            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Chế độ Treo Siêu Nhẹ (AFK): " + (IsEnabled ? "BẬT (15 FPS)" : "TẮT"), 0);
        }

        internal static void Toggle() => SetState(!IsEnabled);
    }
}
