using System;

public class TileMap
{
	public const int T_EMPTY = 0;

	public const int T_TOP = 2;

	public const int T_LEFT = 4;

	public const int T_RIGHT = 8;

	public const int T_TREE = 16;

	public const int T_WATERFALL = 32;

	public const int T_WATERFLOW = 64;

	public const int T_TOPFALL = 128;

	public const int T_OUTSIDE = 256;

	public const int T_DOWN1PIXEL = 512;

	public const int T_BRIDGE = 1024;

	public const int T_UNDERWATER = 2048;

	public const int T_SOLIDGROUND = 4096;

	public const int T_BOTTOM = 8192;

	public const int T_DIE = 16384;

	public const int T_HEBI = 32768;

	public const int T_BANG = 65536;

	public const int T_JUM8 = 131072;

	public const int T_NT0 = 262144;

	public const int T_NT1 = 524288;

	public const int T_CENTER = 1;

	public static int tmw;

	public static int tmh;

	public static int pxw;

	public static int pxh;

	public static int tileID;

	public static int lastTileID = -1;

	public static int[] maps;

	public static int[] types;

	public static Image[] imgTile;

	public static Image imgTileSmall;

	public static Image imgMiniMap;

	public static Image imgWaterfall;

	public static Image imgTopWaterfall;

	public static Image imgWaterflow;

	public static Image imgWaterlowN;

	public static Image imgWaterlowN2;

	public static Image imgWaterF;

	public static Image imgLeaf;

	public static sbyte size = 24;

	internal static int bx;

	internal static int dbx;

	internal static int fx;

	internal static int dfx;

	public static string[] instruction;

	public static int[] iX;

	public static int[] iY;

	public static int[] iW;

	public static int iCount;

	public static bool isMapDouble = false;

	public static string mapName = string.Empty;

	public static sbyte versionMap = 1;

	public static int mapID;

	public static int lastBgID = -1;

	public static int zoneID;

	public static int bgID;

	public static int bgType;

	public static int lastType = -1;

	public static int typeMap;

	public static sbyte planetID;

	public static sbyte lastPlanetId = -1;

	public static long timeTranMini;

	public static MyVector vGo = new MyVector();

	public static MyVector vItemBg = new MyVector();

	public static MyVector vCurrItem = new MyVector();

	public static string[] mapNames;

	public static sbyte MAP_NORMAL = 0;

	public static Image bong;

	public const int TRAIDAT_DOINUI = 0;

	public const int TRAIDAT_RUNG = 1;

	public const int TRAIDAT_DAORUA = 2;

	public const int TRAIDAT_DADO = 3;

	public const int NAMEK_THUNGLUNG = 5;

	public const int NAMEK_DOINUI = 4;

	public const int NAMEK_RUNG = 6;

	public const int NAMEK_DAO = 7;

	public const int SAYAI_DOINUI = 8;

	public const int SAYAI_RUNG = 9;

	public const int SAYAI_CITY = 10;

	public const int SAYAI_NIGHT = 11;

	public const int KAMISAMA = 12;

	public const int TIME_ROOM = 13;

	public const int HELL = 15;

	public const int BEERUS = 16;

	public const int THE_HELL = 19;

	public static Image[] bgItem = new Image[8];

	public static MyVector vObject = new MyVector();

	public static int[] offlineId = new int[6] { 21, 22, 23, 39, 40, 41 };

	public static int[] highterId = new int[6] { 21, 22, 23, 24, 25, 26 };

	public static int[] toOfflineId = new int[3] { 0, 7, 14 };

	public static int[][] tileType;

	public static int[][][] tileIndex;

	public static Image imgLight = GameCanvas.loadImage("/bg/light.png");

	public static int sizeMiniMap = 2;

	public static int gssx;

	public static int gssxe;

	public static int gssy;

	public static int gssye;

	public static int countx;

	public static int county;

	internal static int[] colorMini = new int[2] { 5257738, 8807192 };

	public static int yWater = 0;

	public static void loadBg()
	{
		bong = GameCanvas.loadImage("/mainImage/myTexture2dbong.png");
		if (mGraphics.zoomLevel != 1 && !Main.isIpod && !Main.isIphone4)
			imgLight = GameCanvas.loadImage("/bg/light.png");
	}

	public static bool isVoDaiMap()
	{
		if (mapID == 51 || mapID == 103 || mapID == 112 || mapID == 113 || mapID == 129 || mapID == 130)
			return true;
		return false;
	}

	public static bool isTrainingMap()
	{
		if (mapID == 39 || mapID == 40 || mapID == 41)
			return true;
		return false;
	}

	public static bool mapPhuBang()
	{
		if (GameScr.phuban_Info != null && mapID == GameScr.phuban_Info.idmapPaint)
			return true;
		return false;
	}

	public static BgItem getBIById(int id)
	{
		for (int i = 0; i < vItemBg.size(); i++)
		{
			BgItem bgItem = (BgItem)vItemBg.elementAt(i);
			if (bgItem.id == id)
				return bgItem;
		}
		return null;
	}

	public static bool isOfflineMap()
	{
		for (int i = 0; i < offlineId.Length; i++)
		{
			if (mapID == offlineId[i])
				return true;
		}
		return false;
	}

	public static bool isHighterMap()
	{
		if (highterId == null)
			return false;
		for (int i = 0; i < highterId.Length; i++)
		{
			if (mapID == highterId[i])
				return true;
		}
		return false;
	}

	public static bool isToOfflineMap()
	{
		for (int i = 0; i < toOfflineId.Length; i++)
		{
			if (mapID == toOfflineId[i])
				return true;
		}
		return false;
	}

	private const int MAX_CACHED_TILESETS = 6;

	private static readonly System.Collections.Generic.Dictionary<int, Image[]> tileSetCache = new System.Collections.Generic.Dictionary<int, Image[]>();

	private static readonly System.Collections.Generic.List<int> tileSetLru = new System.Collections.Generic.List<int>();

	public static void freeTilemap()
	{
		imgTile = null;
		lastTileID = -1;
	}

	public static void loadTileCreatChar()
	{
	}

	public static bool isExistMoreOne(int id)
	{
		if (id == 156 || id == 330 || id == 345 || id == 334)
			return false;
		if (mapID == 54 || mapID == 55 || mapID == 56 || mapID == 57 || mapID == 58 || mapID == 59 || mapID == 103)
			return false;
		int num = 0;
		for (int i = 0; i < vCurrItem.size(); i++)
		{
			if (((BgItem)vCurrItem.elementAt(i)).id == id)
				num++;
		}
		if (num > 2)
			return true;
		return false;
	}

	public static void loadTileImage()
	{
		if (imgWaterfall == null)
			imgWaterfall = GameCanvas.loadImageRMS("/tWater/wtf.png");
		if (imgTopWaterfall == null)
			imgTopWaterfall = GameCanvas.loadImageRMS("/tWater/twtf.png");
		if (imgWaterflow == null)
			imgWaterflow = GameCanvas.loadImageRMS("/tWater/wts.png");
		if (imgWaterlowN == null)
			imgWaterlowN = GameCanvas.loadImageRMS("/tWater/wtsN.png");
		if (imgWaterlowN2 == null)
			imgWaterlowN2 = GameCanvas.loadImageRMS("/tWater/wtsN2.png");
	}

	public static void setTile(int index, int[] mapsArr, int type)
	{
		for (int i = 0; i < mapsArr.Length; i++)
		{
			if (maps[index] == mapsArr[i])
			{
				types[index] |= type;
				break;
			}
		}
	}

	public static void loadMap(int tileId)
	{
		pxh = tmh * size;
		pxw = tmw * size;
		Res.outz("load tile ID= " + tileID);
		if (tileType == null || tileType.Length == 0 || tileIndex == null || tileIndex.Length == 0 || maps == null || types == null)
		{
			Res.outz("TileMap.loadMap skipped: missing tile metadata for tileId=" + tileId);
			return;
		}
		int num = tileId - 1;
		if (num < 0 || num >= tileType.Length || num >= tileIndex.Length)
		{
			Res.outz("TileMap.loadMap fallback: unknown tileId=" + tileId + " -> 1");
			num = 0;
		}
		int cellCount = System.Math.Min(tmw * tmh, System.Math.Min(maps.Length, types.Length));
		int[] tTypes = tileType[num];
		int[][] tIndices = tileIndex[num];
		if (tTypes == null || tIndices == null)
		{
			Res.outz("TileMap.loadMap skipped: null tile table for tileId=" + tileId);
			return;
		}
		int ruleCount = System.Math.Min(tTypes.Length, tIndices.Length);
		try
		{
			for (int i = 0; i < cellCount; i++)
			{
				for (int j = 0; j < ruleCount; j++)
				{
					if (tIndices[j] != null)
						setTile(i, tIndices[j], tTypes[j]);
				}
			}
		}
		catch (Exception ex)
		{
			Res.outz("TileMap.loadMap error for tileId=" + tileId + ": " + ex.Message);
		}
	}

	public static bool isInAirMap()
	{
		if (mapID == 45 || mapID == 46 || mapID == 48)
			return true;
		return false;
	}

	public static bool isDoubleMap()
	{
		if (isMapDouble || mapID == 45 || mapID == 46 || mapID == 48 || mapID == 51 || mapID == 52 || mapID == 103 || mapID == 112 || mapID == 113 || mapID == 115 || mapID == 117 || mapID == 118 || mapID == 119 || mapID == 120 || mapID == 121 || mapID == 125 || mapID == 129 || mapID == 130)
			return true;
		return false;
	}

	public static void ClearTileSetCache()
	{
		foreach (var kv in tileSetCache)
		{
			Image[] arr = kv.Value;
			if (arr != null && arr != imgTile)
			{
				for (int m = 0; m < arr.Length; m++)
				{
					if (arr[m] != null)
						mGraphics.QueueDestroyImage(arr[m]);
				}
			}
		}
		tileSetCache.Clear();
		tileSetLru.Clear();
		imgTile = null;
		lastTileID = -1;
	}

	public static void getTile()
	{
		int cacheKey = mGraphics.zoomLevel * 1000 + tileID;
		if (tileSetCache.TryGetValue(cacheKey, out Image[] cached) && cached != null)
		{
			tileSetLru.Remove(cacheKey);
			tileSetLru.Add(cacheKey);
			imgTile = cached;
			return;
		}
		if (Main.typeClient == 3 || Main.typeClient == 5)
		{
			if (mGraphics.zoomLevel == 1)
			{
				imgTile = new Image[1];
				imgTile[0] = GameCanvas.loadImage("/t/" + tileID + ".png");
			}
			else
			{
				imgTile = new Image[100];
				for (int i = 0; i < imgTile.Length; i++)
				{
					imgTile[i] = GameCanvas.loadImage("/t/" + tileID + "/" + (i + 1) + ".png");
				}
			}
		}
		else if (mGraphics.zoomLevel == 1)
		{
			imgTile = new Image[100];
			string empty = string.Empty;
			for (int k = 0; k < imgTile.Length; k++)
			{
				empty = ((k >= 9) ? ("/t/" + tileID + "/t_" + (k + 1)) : ("/t/" + tileID + "/t_0" + (k + 1)));
				imgTile[k] = GameCanvas.loadImage(empty);
			}
			if (imgTile[0] == null)
			{
				Image rmsFirst = GameCanvas.loadImageRMS("/t/" + tileID + "$1.png");
				if (rmsFirst != null)
				{
					imgTile[0] = rmsFirst;
					for (int l = 1; l < imgTile.Length; l++)
						imgTile[l] = GameCanvas.loadImageRMS("/t/" + tileID + "$" + (l + 1) + ".png");
				}
				else
				{
					Image rmsSingle = GameCanvas.loadImageRMS("/t/" + tileID + ".png");
					if (rmsSingle != null)
						imgTile = new Image[1] { rmsSingle };
				}
			}
		}
		else
		{
			Image firstTile = GameCanvas.loadImageRMS("/t/" + tileID + "$1.png");
			if (firstTile != null)
			{
				if (Rms.loadRMS("x" + mGraphics.zoomLevel + "t" + tileID) != null)
					Rms.DeleteStorage("x" + mGraphics.zoomLevel + "t" + tileID);
				imgTile = new Image[100];
				imgTile[0] = firstTile;
				for (int l = 1; l < imgTile.Length; l++)
				{
					imgTile[l] = GameCanvas.loadImageRMS("/t/" + tileID + "$" + (l + 1) + ".png");
				}
			}
			else
			{
				Image image = GameCanvas.loadImageRMS("/t/" + tileID + ".png");
				if (image != null)
				{
					Rms.DeleteStorage("$");
					imgTile = new Image[1];
					imgTile[0] = image;
				}
			}
		}
		if (imgTile != null)
		{
			tileSetCache[cacheKey] = imgTile;
			tileSetLru.Remove(cacheKey);
			tileSetLru.Add(cacheKey);
			while (tileSetLru.Count > MAX_CACHED_TILESETS)
			{
				int evictKey = tileSetLru[0];
				tileSetLru.RemoveAt(0);
				if (tileSetCache.TryGetValue(evictKey, out Image[] evicted))
				{
					tileSetCache.Remove(evictKey);
					if (evicted != null && evicted != imgTile)
					{
						for (int m = 0; m < evicted.Length; m++)
							mGraphics.QueueDestroyImage(evicted[m]);
					}
				}
			}
		}
	}

	public static void paintTile(mGraphics g, int frame, int indexX, int indexY)
	{
		if (imgTile == null || frame < 0)
			return;
		if (imgTile.Length == 1)
		{
			if (imgTile[0] != null)
				g.drawRegion(imgTile[0], 0, frame * size, size, size, 0, indexX * size, indexY * size, 0);
		}
		else if (frame < imgTile.Length && imgTile[frame] != null)
			g.drawImage(imgTile[frame], indexX * size, indexY * size, 0);
	}

	public static void paintTile(mGraphics g, int frame, int x, int y, int w, int h)
	{
		if (imgTile == null || frame < 0)
			return;
		if (imgTile.Length == 1)
		{
			if (imgTile[0] != null)
				g.drawRegion(imgTile[0], 0, frame * w, w, w, 0, x, y, 0);
		}
		else if (frame < imgTile.Length && imgTile[frame] != null)
			g.drawImage(imgTile[frame], x, y, 0);
	}

	public static void paintTilemapLOW(mGraphics g)
	{
		if (Char.isLoadingMap || maps == null || tmw <= 0 || tmh <= 0)
			return;
		int sx = GameScr.gssx < 0 ? 0 : GameScr.gssx;
		int ex = GameScr.gssxe > tmw ? tmw : GameScr.gssxe;
		int sy = GameScr.gssy < 0 ? 0 : GameScr.gssy;
		int ey = GameScr.gssye > tmh ? tmh : GameScr.gssye;
		for (int i = sx; i < ex; i++)
		{
			for (int j = sy; j < ey; j++)
			{
				int idx = j * tmw + i;
				if (idx < 0 || idx >= maps.Length)
					continue;
				int num = maps[idx] - 1;
				if (num != -1)
					paintTile(g, num, i, j);
				if ((tileTypeAt(i, j) & 0x20) == 32)
					g.drawRegion(imgWaterfall, 0, 24 * (GameCanvas.gameTick % 4), 24, 24, 0, i * size, j * size, 0);
				else if ((tileTypeAt(i, j) & 0x40) == 64)
				{
					if ((tileTypeAt(i, j - 1) & 0x20) == 32)
						g.drawRegion(imgWaterfall, 0, 24 * (GameCanvas.gameTick % 4), 24, 24, 0, i * size, j * size, 0);
					else if ((tileTypeAt(i, j - 1) & 0x1000) == 4096)
					{
						paintTile(g, 21, i, j);
					}
					Image image = null;
					g.drawRegion((tileID == 5) ? imgWaterlowN : ((tileID != 8) ? imgWaterflow : imgWaterlowN2), 0, (GameCanvas.gameTick % 8 >> 2) * 24, 24, 24, 0, i * size, j * size, 0);
				}
				if ((tileTypeAt(i, j) & 0x800) == 2048)
				{
					if ((tileTypeAt(i, j - 1) & 0x20) == 32)
						g.drawRegion(imgWaterfall, 0, 24 * (GameCanvas.gameTick % 4), 24, 24, 0, i * size, j * size, 0);
					else if ((tileTypeAt(i, j - 1) & 0x1000) == 4096)
					{
						paintTile(g, 21, i, j);
					}
					paintTile(g, maps[idx] - 1, i, j);
				}
			}
		}
	}

	public static void paintTilemap(mGraphics g)
	{
		if (Char.isLoadingMap || maps == null || tmw <= 0 || tmh <= 0)
			return;
		GameScr.gI().paintBgItem(g, 1);
		for (int i = 0; i < GameScr.vItemMap.size(); i++)
		{
			((ItemMap)GameScr.vItemMap.elementAt(i)).paintAuraItemEff(g);
		}
		int sx = GameScr.gssx < 0 ? 0 : GameScr.gssx;
		int ex = GameScr.gssxe > tmw ? tmw : GameScr.gssxe;
		int sy = GameScr.gssy < 0 ? 0 : GameScr.gssy;
		int ey = GameScr.gssye > tmh ? tmh : GameScr.gssye;
		for (int j = sx; j < ex; j++)
		{
			for (int k = sy; k < ey; k++)
			{
				if (j == 0 || j == tmw - 1)
					continue;
				int idx = k * tmw + j;
				if (idx < 0 || idx >= maps.Length)
					continue;
				int num = maps[idx] - 1;
				if ((tileTypeAt(j, k) & 0x100) == 256)
					continue;
				if ((tileTypeAt(j, k) & 0x20) == 32)
					g.drawRegion(imgWaterfall, 0, 24 * (GameCanvas.gameTick % 8 >> 1), 24, 24, 0, j * size, k * size, 0);
				else if ((tileTypeAt(j, k) & 0x80) == 128)
				{
					g.drawRegion(imgTopWaterfall, 0, 24 * (GameCanvas.gameTick % 8 >> 1), 24, 24, 0, j * size, k * size, 0);
				}
				else
				{
					if (tileID == 13 && num != -1)
						continue;
					if (tileID == 2 && (tileTypeAt(j, k) & 0x200) == 512 && num != -1)
					{
						paintTile(g, num, j * size, k * size, 24, 1);
						paintTile(g, num, j * size, k * size + 1, 24, 24);
					}
					if (tileID == 3)
						;
					if ((tileTypeAt(j, k) & 0x10) == 16)
					{
						bx = j * size - GameScr.cmx;
						dbx = bx - GameScr.gW2;
						dfx = (size - 2) * dbx / size;
						fx = dfx + GameScr.gW2;
						paintTile(g, num, fx + GameScr.cmx, k * size, 24, 24);
					}
					else if ((tileTypeAt(j, k) & 0x200) == 512)
					{
						if (num != -1)
						{
							paintTile(g, num, j * size, k * size, 24, 1);
							paintTile(g, num, j * size, k * size + 1, 24, 24);
						}
					}
					else if (num != -1)
					{
						paintTile(g, num, j, k);
					}
				}
			}
		}
		if (GameScr.cmx < 24 && tmw > 1)
		{
			for (int l = sy; l < ey; l++)
			{
				int idx2 = l * tmw + 1;
				if (idx2 < 0 || idx2 >= maps.Length)
					continue;
				int num2 = maps[idx2] - 1;
				if (num2 != -1)
					paintTile(g, num2, 0, l);
			}
		}
		if (tmw < 2 || (GameScr.cmx <= GameScr.cmxLim && GameScr.cmx + GameScr.gW < (tmw - 1) * size))
			return;
		int num3 = tmw - 2;
		for (int m = sy; m < ey; m++)
		{
			int idx4 = m * tmw + num3;
			if (idx4 < 0 || idx4 >= maps.Length)
				continue;
			int num4 = maps[idx4] - 1;
			if (num4 != -1)
				paintTile(g, num4, num3 + 1, m);
		}
	}

	public static bool isWaterEff()
	{
		if (mapID == 54 || mapID == 55 || mapID == 56 || mapID == 57 || mapID == 138 || mapID == 167)
			return false;
		return true;
	}

	public static void paintOutTilemap(mGraphics g)
	{
		if (GameCanvas.lowGraphic || maps == null || tmw <= 0 || tmh <= 0)
			return;
		int num = 0;
		int sx = GameScr.gssx < 0 ? 0 : GameScr.gssx;
		int ex = GameScr.gssxe > tmw ? tmw : GameScr.gssxe;
		int sy = GameScr.gssy < 0 ? 0 : GameScr.gssy;
		int ey = GameScr.gssye > tmh ? tmh : GameScr.gssye;
		for (int i = sx; i < ex; i++)
		{
			for (int j = sy; j < ey; j++)
			{
				num++;
				if ((tileTypeAt(i, j) & 0x40) != 64)
					continue;
				Image image = null;
				image = ((tileID == 5) ? imgWaterlowN : ((tileID != 8) ? imgWaterflow : imgWaterlowN2));
				if (!isWaterEff())
				{
					g.drawRegion(image, 0, 0, 24, 24, 0, i * size, j * size - 1, 0);
					g.drawRegion(image, 0, 0, 24, 24, 0, i * size, j * size - 3, 0);
				}
				g.drawRegion(image, 0, (GameCanvas.gameTick % 8 >> 2) * 24, 24, 24, 0, i * size, j * size - 12, 0);
				if (yWater == 0 && isWaterEff())
				{
					yWater = j * size - 12;
					int color = 16777215;
					if (GameCanvas.typeBg == 2)
						color = 10871287;
					else if (GameCanvas.typeBg == 4)
					{
						color = 8111470;
					}
					else if (GameCanvas.typeBg == 7)
					{
						color = 5693125;
					}
					else if (GameCanvas.typeBg == 19)
					{
						color = 16711680;
					}
					BackgroudEffect.addWater(color, yWater + 15);
				}
			}
		}
		BackgroudEffect.paintWaterAll(g);
	}

	public static void loadMapFromResource(int mapID)
	{
		DataInputStream dataInputStream = MyStream.readFile("/mymap/" + mapID);
		if (dataInputStream == null)
			throw new Exception("Missing map resource: " + mapID);
		tmw = (ushort)dataInputStream.read();
		tmh = (ushort)dataInputStream.read();
		int avail = dataInputStream.available();
		int expected = tmw * tmh;
		maps = new int[System.Math.Max(avail, expected)];
		for (int i = 0; i < expected && i < avail; i++)
		{
			maps[i] = (ushort)dataInputStream.read();
		}
		types = new int[maps.Length];
	}

	public static int findSafeFloorY(int px, int startPy)
	{
		if (types == null || tmw <= 0 || tmh <= 0 || size <= 0)
			return System.Math.Max(size, startPy);
		int tx = px / size;
		if (tx < 0)
			tx = 0;
		else if (tx >= tmw)
			tx = tmw - 1;
		int startTy = startPy / size;
		if (startTy < 0)
			startTy = 0;
		else if (startTy >= tmh)
			startTy = tmh - 1;
		for (int ty = startTy; ty < tmh; ty++)
		{
			int idx = ty * tmw + tx;
			if (idx >= 0 && idx < types.Length && (types[idx] & 0x1002) != 0)
				return ty * size;
		}
		for (int ty = startTy - 1; ty >= 0; ty--)
		{
			int idx = ty * tmw + tx;
			if (idx >= 0 && idx < types.Length && (types[idx] & 0x1002) != 0)
				return ty * size;
		}
		return System.Math.Max(size, pxh - size);
	}

	public static int tileAt(int x, int y)
	{
		if (maps == null || tmw <= 0 || tmh <= 0 || x < 0 || x >= tmw || y < 0 || y >= tmh)
			return 0;
		int idx = y * tmw + x;
		if (idx < 0 || idx >= maps.Length)
			return 0;
		return maps[idx];
	}

	public static int tileTypeAt(int x, int y)
	{
		if (types == null || tmw <= 0 || tmh <= 0)
			return T_TOP | T_SOLIDGROUND;
		if (x < 0)
			return T_RIGHT;
		if (x >= tmw)
			return T_LEFT;
		if (y < 0)
			return T_EMPTY;
		if (y >= tmh)
			return T_TOP | T_SOLIDGROUND;
		int idx = y * tmw + x;
		if (idx < 0 || idx >= types.Length)
			return T_TOP | T_SOLIDGROUND;
		return types[idx];
	}

	public static int tileTypeAtPixel(int px, int py)
	{
		if (size <= 0 || types == null || tmw <= 0 || tmh <= 0)
			return T_TOP | T_SOLIDGROUND;
		if (px < 0)
			return T_RIGHT;
		if (py < 0)
			return T_EMPTY;
		int tx = px / size;
		int ty = py / size;
		return tileTypeAt(tx, ty);
	}

	public static bool tileTypeAt(int px, int py, int t)
	{
		if (size <= 0 || types == null || tmw <= 0 || tmh <= 0)
			return (t & (T_TOP | T_SOLIDGROUND)) != 0;
		return (tileTypeAtPixel(px, py) & t) == t;
	}

	public static void setTileTypeAtPixel(int px, int py, int t)
	{
		if (size <= 0 || types == null || tmw <= 0 || tmh <= 0 || px < 0 || py < 0)
			return;
		int tx = px / size;
		int ty = py / size;
		if (tx >= tmw || ty >= tmh)
			return;
		int idx = ty * tmw + tx;
		if (idx >= 0 && idx < types.Length)
			types[idx] |= t;
	}

	public static void setTileTypeAt(int x, int y, int t)
	{
		if (types == null || tmw <= 0 || tmh <= 0 || x < 0 || x >= tmw || y < 0 || y >= tmh)
			return;
		int idx = y * tmw + x;
		if (idx >= 0 && idx < types.Length)
			types[idx] = t;
	}

	public static void killTileTypeAt(int px, int py, int t)
	{
		if (size <= 0 || types == null || tmw <= 0 || tmh <= 0 || px < 0 || py < 0)
			return;
		int tx = px / size;
		int ty = py / size;
		if (tx >= tmw || ty >= tmh)
			return;
		int idx = ty * tmw + tx;
		if (idx >= 0 && idx < types.Length)
			types[idx] &= ~t;
	}

	public static int tileYofPixel(int py)
	{
		return py / size * size;
	}

	public static int tileXofPixel(int px)
	{
		return px / size * size;
	}

	public static void loadMainTile()
	{
		if (lastTileID != tileID)
		{
			getTile();
			lastTileID = tileID;
		}
	}
}
