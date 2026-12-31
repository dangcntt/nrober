using System;
using System.Collections.Generic;
using Mod.AStar;
using Mod.AStar.Options;

namespace Mod.Xmap
{
    internal class XmapAStar
    {
        internal static Stack<Tile> FindPath(Tile start, Tile destination)
        {
            if (TileMap.tmw <= 0 || TileMap.tmh <= 0 || TileMap.size <= 0
                || TileMap.maps == null || TileMap.maps.Length < TileMap.tmh * TileMap.tmw)
                return new Stack<Tile>();

            int startX = Math.Max(0, Math.Min(start.x, TileMap.tmw - 1));
            int startY = Math.Max(0, Math.Min(start.y, TileMap.tmh - 1));
            int destX = Math.Max(0, Math.Min(destination.x, TileMap.tmw - 1));
            int destY = Math.Max(0, Math.Min(destination.y, TileMap.tmh - 1));

            PathFinderOptions pathfinderOptions = new PathFinderOptions
            {
                PunishChangeDirection = true,
                UseDiagonals = false,
            };
            short[,] tiles = new short[TileMap.tmh, TileMap.tmw];

            for (int y = 0; y < TileMap.tmh; y++)
            {
                for (int x = 0; x < TileMap.tmw; x++)
                {
                    tiles[y, x] = 1;
                    //if (x < 1 || x >= TileMap.tmw - 1)
                    //tiles[y, x] = 0;
                    //else if (y >= TileMap.tmh - 1)
                    //tiles[y, x] = 0;
                    //else 
                    if (TileMap.maps[y * TileMap.tmw + x] == 0)
                    { }
                    else if (!TileMap.tileTypeAt(x * TileMap.size, y * TileMap.size, 2) && !IsTileMapICantEnter(x * TileMap.size, y * TileMap.size))
                    { }
                    else
                        tiles[y, x] = 0;
                }
            }

            WorldGrid worldGrid = new WorldGrid(tiles);
            PathFinder pathfinder = new PathFinder(worldGrid, pathfinderOptions);
            AStar.Point[] rawPoints = pathfinder.FindPath(new AStar.Point(startX, startY), new AStar.Point(destX, destY));
            if (rawPoints == null || rawPoints.Length == 0)
                return new Stack<Tile>();
            List<AStar.Point> points = new List<AStar.Point>(rawPoints);
#if UNITY_EDITOR
            string str = "path: \r\n<color=black>";
            for (int y = 0; y < TileMap.tmh; y++)
            {
                bool lastWhite = false;
                for (int x = 0; x < TileMap.tmw; x++)
                {
                    string v = "";
                    if (tiles[y, x] == 1)
                    {
                        if (lastWhite)
                            v = "</color>";
                        lastWhite = false;
                    }
                    else
                    {
                        if (!lastWhite)
                            v = "<color=white>";
                        lastWhite = true;
                    }
                    bool inPath = false;
                    for (int pi = 0; pi < points.Count; pi++)
                    {
                        if (points[pi].X == x && points[pi].Y == y)
                        {
                            inPath = true;
                            break;
                        }
                    }
                    if (x == startX && y == startY)
                        v += "<color=yellow>_ </color>";
                    else if (x == destX && y == destY)
                        v += "<color=red>_ </color>";
                    else if (inPath)
                        v += "<color=green>_ </color>";
                    else
                        v += "_ ";
                    str += v;
                }
                if (lastWhite)
                    str += "</color>";
                str += Environment.NewLine;
            }
            str += "</color>";
            UnityEngine.Debug.Log(str);
#endif
            if (points.Count <= 0)
                return new Stack<Tile>();
            for (int i = points.Count - 3; i >= 0; i--)
                if (IsStraightLine(points[i], points[i + 1], points[i + 2]))
                    points.RemoveAt(i + 1);
            points.RemoveAt(0); //start point
            Stack<Tile> stack = new Stack<Tile>(points.Count);
            for (int i = points.Count - 1; i >= 0; i--)
                stack.Push(new Tile(points[i].X, points[i].Y));
            return stack;
        }

        static bool IsTileMapICantEnter(int px, int py) => TileMap.tileTypeAt(px, py, 4) || TileMap.tileTypeAt(px, py, 8) || TileMap.tileTypeAt(px, py, 8192);

        static bool IsStraightLine(AStar.Point a, AStar.Point b, AStar.Point c)
        {
            // Twice signed area of triangle == 0 (avoid integer / 2 truncating ±1 corners to 0!)
            return (a.X * (b.Y - c.Y) + b.X * (c.Y - a.Y) + c.X * (a.Y - b.Y)) == 0;
        }
    }
}