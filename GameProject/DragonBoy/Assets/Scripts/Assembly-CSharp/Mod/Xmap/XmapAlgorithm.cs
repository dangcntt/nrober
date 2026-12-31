using System;
using System.Collections.Generic;

namespace Mod.Xmap
{
    internal class XmapAlgorithm
    {
        internal static XmapData xmapData;

        internal static List<MapNext> findWay(int mapStart, int mapEnd)
        {
            LogMod.writeLine($"[xmap][dbg] Bắt đầu tìm đường từ {mapStart} tới {mapEnd}");
            if (xmapData == null)
            {
                throw new Exception("xmapData is null");
            }

            int length = xmapData.links.Length;
            if (mapStart < 0 || mapStart >= length || mapEnd < 0 || mapEnd >= length)
                return null;
            if (mapStart == mapEnd)
                return new List<MapNext>();

            var prev = new MapNext[length];
            var hasPrev = new bool[length];
            var visited = new bool[length];
            var dist = new int[length];
            for (int i = 0; i < length; i++)
                dist[i] = int.MaxValue;
            dist[mapStart] = 0;

            for (int _ = 0; _ < length; _++)
            {
                var cmap = -1;
                for (int i = 0; i < length; i++)
                    if (!visited[i] && (cmap == -1 || dist[i] < dist[cmap]))
                        cmap = i;

                if (cmap == -1 || dist[cmap] == int.MaxValue)
                    break;

                var neighbors = xmapData.links[cmap];
                if (neighbors == null)
                {
                    visited[cmap] = true;
                    continue;
                }
                var count = neighbors.Count;
                for (int i = 0; i < count; i++)
                {
                    var mapNext = neighbors[i];
                    var cost = 1;
                    if (mapNext.type == TypeMapNext.NpcMenu && mapNext.info != null && mapNext.info.Length > 0 && mapNext.info[0] == 38)
                        cost = 100;

                    int tentative = dist[cmap] + cost;
                    if (mapNext.to >= 0 && mapNext.to < length && tentative < dist[mapNext.to])
                    {
                        dist[mapNext.to] = tentative;
                        prev[mapNext.to] = mapNext;
                        hasPrev[mapNext.to] = true;
                    }
                }

                visited[cmap] = true;
            }

            if (!hasPrev[mapEnd])
                return null;

            var way = new List<MapNext>();
            var index = mapEnd;
            int steps = 0;
            while (index != mapStart)
            {
                if (!hasPrev[index] || steps >= length)
                    return null;
                way.Add(prev[index]);
                index = prev[index].mapStart;
                steps++;
            }
            way.Reverse();

            if (way.Count > 0 && way[0].mapStart == mapStart)
                return way;
            return null;
        }
    }
}
