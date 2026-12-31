using System.Collections.Generic;
using Mod.CustomPanel;

namespace Mod.Xmap
{
    internal static class XmapPanel
    {
        static List<int> currentMaps = new List<int>();

        internal static void Show(List<int> maps)
        {
            currentMaps = maps;
            CustomPanelMenu.Show(new CustomPanelMenuConfig()
            {
                SetTabAction = SetTab, 
                DoFireItemAction = DoFire,
                PaintTabHeaderAction = PaintTabHeader,
                PaintAction = Paint
            });
        }

        static void Paint(Panel panel, mGraphics g)
        {
            PaintPanelTemplates.PaintCollectionCaptionAndDescriptionTemplate(panel, g, currentMaps, mapID => XmapUtils.GetMapNameById(mapID), mapID => $"ID: {mapID}");
        }

        static void PaintTabHeader(Panel panel, mGraphics g)
        {
            PaintPanelTemplates.PaintTabHeaderTemplate(panel, g, "Xmap · Trả Thù Tuổi Thơ");
        }

        static void SetTab(Panel panel)
        {
            SetTabPanelTemplates.setTabListTemplate(panel, currentMaps);
        }

        static void DoFire(Panel panel)
        {
            InfoDlg.hide();
            panel.hide();
            if (currentMaps == null || panel.selected < 0 || panel.selected >= currentMaps.Count)
                return;
            XmapController.start(currentMaps[panel.selected]);
        }
    }
}
