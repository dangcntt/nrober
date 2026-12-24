public class EffecMn
{
	public static MyVector vEff = new MyVector();

	private const int MAX_ACTIVE_EFFECTS = 120;

	public static void addEff(Effect me)
	{
		if (me == null)
			return;
		if (vEff.size() >= MAX_ACTIVE_EFFECTS)
			vEff.removeElementAt(0);
		vEff.addElement(me);
	}

	public static void removeEff(int id)
	{
		Effect eff = getEffById(id);
		if (eff != null)
			vEff.removeElement(eff);
	}

	public static Effect getEffById(int id)
	{
		for (int i = 0; i < vEff.size(); i++)
		{
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null && effect.effId == id)
				return effect;
		}
		return null;
	}

	public static void paintBackGroundUnderLayer(mGraphics g, int x, int y, int layer)
	{
		for (int i = 0; i < vEff.size(); i++)
		{
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null && effect.layer == -layer)
				effect.paintUnderBackground(g, x, y);
		}
	}

	public static void paintLayer1(mGraphics g)
	{
		for (int i = 0; i < vEff.size(); i++)
		{
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null && effect.layer == 1)
				effect.paint(g);
		}
	}

	public static void paintLayer2(mGraphics g)
	{
		for (int i = 0; i < vEff.size(); i++)
		{
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null && effect.layer == 2)
				effect.paint(g);
		}
	}

	public static void paintLayer3(mGraphics g)
	{
		for (int i = 0; i < vEff.size(); i++)
		{
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null && effect.layer == 3)
				effect.paint(g);
		}
	}

	public static void paintLayer4(mGraphics g)
	{
		for (int i = 0; i < vEff.size(); i++)
		{
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null && effect.layer == 4)
				effect.paint(g);
		}
	}

	public static void update()
	{
		for (int i = vEff.size() - 1; i >= 0; i--)
		{
			if (i >= vEff.size())
				continue;
			Effect effect = (Effect)vEff.elementAt(i);
			if (effect != null)
				effect.update();
			else
				vEff.removeElementAt(i);
		}
	}
}
