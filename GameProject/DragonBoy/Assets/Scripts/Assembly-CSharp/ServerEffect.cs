public class ServerEffect : Effect2
{
	public EffectCharPaint eff;

	internal int i0;

	internal int dx0;

	internal int dy0;

	internal int x;

	internal int y;

	internal Char c;

	internal Mob m;

	internal short loopCount;

	internal long endTime;

	internal int trans;

	private const int MAX_ACTIVE_EFFECT2 = 160;

	private static EffectCharPaint GetEffSafe(int id)
	{
		if (GameScr.efs == null || id <= 0 || id > GameScr.efs.Length)
			return null;
		return GameScr.efs[id - 1];
	}

	private static void EnqueueServerEffect(ServerEffect se)
	{
		if (se == null || se.eff == null || se.eff.arrEfInfo == null || se.eff.arrEfInfo.Length == 0)
			return;
		if (Effect2.vEffect2.size() >= MAX_ACTIVE_EFFECT2)
			Effect2.vEffect2.removeElementAt(0);
		Effect2.vEffect2.addElement(se);
	}

	public static void addServerEffect(int id, int cx, int cy, int loopCount)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.x = cx;
		serverEffect.y = cy;
		serverEffect.loopCount = (short)loopCount;
		EnqueueServerEffect(serverEffect);
	}

	public static void addServerEffect(int id, int cx, int cy, int loopCount, int trans)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.x = cx;
		serverEffect.y = cy;
		serverEffect.loopCount = (short)loopCount;
		serverEffect.trans = trans;
		EnqueueServerEffect(serverEffect);
	}

	public static void addServerEffect(int id, Mob m, int loopCount)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.m = m;
		serverEffect.loopCount = (short)loopCount;
		EnqueueServerEffect(serverEffect);
	}

	public static void addServerEffect(int id, Char c, int loopCount)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.c = c;
		serverEffect.loopCount = (short)loopCount;
		EnqueueServerEffect(serverEffect);
	}

	public static void addServerEffect(int id, Char c, int loopCount, int trans)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.c = c;
		serverEffect.loopCount = (short)loopCount;
		serverEffect.trans = trans;
		EnqueueServerEffect(serverEffect);
	}

	public static void addServerEffectWithTime(int id, int cx, int cy, int timeLengthInSecond)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.x = cx;
		serverEffect.y = cy;
		serverEffect.endTime = mSystem.currentTimeMillis() + timeLengthInSecond * 1000;
		EnqueueServerEffect(serverEffect);
	}

	public static void addServerEffectWithTime(int id, Char c, int timeLengthInSecond)
	{
		EffectCharPaint effData = GetEffSafe(id);
		if (effData == null)
			return;
		ServerEffect serverEffect = new ServerEffect();
		serverEffect.eff = effData;
		serverEffect.c = c;
		serverEffect.endTime = mSystem.currentTimeMillis() + timeLengthInSecond * 1000;
		EnqueueServerEffect(serverEffect);
	}

	public override void paint(mGraphics g)
	{
		if (eff == null || eff.arrEfInfo == null || i0 < 0 || i0 >= eff.arrEfInfo.Length || eff.arrEfInfo[i0] == null)
			return;
		if (mGraphics.zoomLevel == 1)
			GameScr.countEff++;
		if (GameScr.countEff < 8)
		{
			if (c != null)
			{
				x = c.cx;
				y = c.cy + GameCanvas.transY;
			}
			if (m != null)
			{
				x = m.x;
				y = m.y + GameCanvas.transY;
			}
			int num = x + dx0 + eff.arrEfInfo[i0].dx;
			int num2 = y + dy0 + eff.arrEfInfo[i0].dy;
			if (GameCanvas.isPaint(num, num2))
				SmallImage.drawSmallImage(g, eff.arrEfInfo[i0].idImg, num, num2, trans, mGraphics.VCENTER | mGraphics.HCENTER);
		}
	}

	public override void update()
	{
		if (eff == null || eff.arrEfInfo == null || eff.arrEfInfo.Length == 0)
		{
			Effect2.vEffect2.removeElement(this);
			return;
		}
		if (endTime != 0)
		{
			i0++;
			if (i0 >= eff.arrEfInfo.Length)
				i0 = 0;
			if (mSystem.currentTimeMillis() - endTime > 0)
				Effect2.vEffect2.removeElement(this);
		}
		else
		{
			i0++;
			if (i0 >= eff.arrEfInfo.Length)
			{
				loopCount--;
				if (loopCount <= 0)
					Effect2.vEffect2.removeElement(this);
				else
					i0 = 0;
			}
		}
		if (GameCanvas.gameTick % 11 == 0 && c != null && c != Char.myCharz() && !GameScr.vCharInMap.contains(c))
			Effect2.vEffect2.removeElement(this);
	}
}
