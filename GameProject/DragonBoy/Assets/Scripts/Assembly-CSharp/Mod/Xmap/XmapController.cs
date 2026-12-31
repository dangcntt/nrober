using Mod.ModHelper;
using Mod.ModHelper.CommandMod.Chat;
using Mod.R;
using Newtonsoft.Json;
using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading;

namespace Mod.Xmap
{
    internal class XmapController : ThreadActionUpdate<XmapController>
    {
        internal override int Interval => 100;

        static int mapEnd;
        static List<MapNext> way;
        static int indexWay;
        static bool isNextMapFailed;
        static long lastReturnTownMs;

        protected override void update()
        {
            if (!Session_ME.gI().isConnected() || GameCanvas.currentScreen != GameScr.gI())
            {
                finishXmap();
                return;
            }
            LogMod.writeLine($"[xmap][dbg] update {mapEnd}");
            if (way == null)
            {
                if (!isNextMapFailed)
                {
                    string mapName = XmapUtils.GetMapNameById(mapEnd);
                    MainThreadDispatcher.Dispatch(() =>
                        GameScr.info1.addInfo(Strings.goTo + ": " + mapName, 0));
                }

                LogMod.writeLine($"[xmap][dbg] Đang tạo dữ liệu map");
                XmapAlgorithm.xmapData = new XmapData();
                MainThreadDispatcher.Dispatch(XmapAlgorithm.xmapData.Load);
                int waitMs = 0;
                while (!XmapAlgorithm.xmapData.isLoaded && waitMs < 5000 && gI.IsActing)
                {
                    Thread.Sleep(50);
                    waitMs += 50;
                }
                if (!XmapAlgorithm.xmapData.isLoaded)
                {
                    LogMod.writeLine($"[xmap][err] Timeout tải dữ liệu map");
                    finishXmap();
                    return;
                }
                try
                {
                    XmapAlgorithm.xmapData.LoadLinkMapCapsule();
                }
                catch (Exception ex)
                {
                    LogMod.writeLine($"[xmap][err] Lỗi tải danh sách Capsule\n{ex}");
                }
                try
                {
                    way = XmapAlgorithm.findWay(TileMap.mapID, mapEnd);
                    //if (way != null)
                        //LogMod.writeLine($"[xmap][dbg] bestWay: {JsonConvert.SerializeObject(way.Select(x => x.to).ToArray())}");
                }
                catch (Exception ex)
                {
                    LogMod.writeLine($"[xmap][err] Lỗi tìm đường đi\n{ex}");
                }
                indexWay = 0;

                if (way == null || way.Count == 0 || way[0].type != TypeMapNext.Capsule)
                {
                    MainThreadDispatcher.Dispatch(() =>
                    {
                        if (GameCanvas.panel != null && GameCanvas.panel.isShow)
                            GameCanvas.panel.hide();
                    });
                }

                if (way == null || way.Count == 0)
                {
                    MainThreadDispatcher.Dispatch(() =>
                        GameScr.info1.addInfo(Strings.xmapCantFindWay + '!', 0));
                    finishXmap();
                    return;
                }
            }

            Char me = Char.myCharz();
            if (me == null)
                return;
            if (indexWay < 0 || indexWay >= way.Count)
            {
                finishXmap();
                return;
            }
            if (TileMap.mapID == way[way.Count - 1].to && !me.IsCharDead())
            {
                MainThreadDispatcher.Dispatch(() =>
                    GameScr.info1.addInfo(Strings.xmapDestinationReached + '!', 0));
                finishXmap();
                return;
            }

            if (TileMap.mapID == way[indexWay].mapStart)
            {
                if (me.IsCharDead())
                {
                    long now = mSystem.currentTimeMillis();
                    if (now - lastReturnTownMs >= 4000L)
                    {
                        lastReturnTownMs = now;
                        MainThreadDispatcher.Dispatch(() => Service.gI().returnTownFromDead());
                        isNextMapFailed = true;
                        way = null;
                    }
                }
                else if (Utils.CanNextMap())
                {
                    MainThreadDispatcher.Dispatch(() =>
                        Pk9rXmap.NextMap(way[indexWay]));
                    LogMod.writeLine($"[xmap][dbg] nextMap: {way[indexWay].to}");
                }
                Thread.Sleep(500);
                return;
            }
            else if (TileMap.mapID == way[indexWay].to)
            {
                indexWay++;
                return;
            }
            else
            {
                isNextMapFailed = true;
                way = null;
            }
        }

        [ChatCommand("xmp")]
        internal static void start(int mapId)
        {
            if (mapId < 0)
            {
                GameScr.info1.addInfo("Chưa xác định được ID map!", 0);
                return;
            }
            if (TileMap.mapID == mapId)
            {
                GameScr.info1.addInfo("Bạn đang ở map " + XmapUtils.GetMapNameById(mapId) + "!", 0);
                return;
            }
            if (gI.IsActing)
            {
                finishXmap();
                LogMod.writeLine($"[xmap][info] Hủy xmap tới {XmapUtils.GetMapNameById(mapEnd)} để thực hiện xmap mới");
            }
            mapEnd = mapId;
            gI.toggle(true);
            LogMod.writeLine($"[xmap][info] Bắt đầu xmap tới {XmapUtils.GetMapNameById(mapEnd)}");
        }

        internal static void finishXmap()
        {
            LogMod.writeLine($"[xmap][info] Kết thúc xmap");
            way = null;
            isNextMapFailed = false;
            lastReturnTownMs = 0L;
            Pk9rXmap.ResetPendingState();
            gI.toggle(false);
        }
    }
}
