public class ItemOption
{
	public int param;

	public sbyte active;

	public sbyte activeCard;

	public ItemOptionTemplate optionTemplate;

	public ItemOption()
	{
	}

	public ItemOption(int optionTemplateId, int param)
	{
		if (optionTemplateId == 22)
		{
			optionTemplateId = 6;
			param *= 1000;
		}
		if (optionTemplateId == 23)
		{
			optionTemplateId = 7;
			param *= 1000;
		}
		this.param = param;
		ItemOptionTemplate[] templates = (GameScr.gI() != null) ? GameScr.gI().iOptionTemplates : null;
		if (templates != null && optionTemplateId >= 0 && optionTemplateId < templates.Length && templates[optionTemplateId] != null)
		{
			optionTemplate = templates[optionTemplateId];
		}
		else
		{
			optionTemplate = new ItemOptionTemplate
			{
				id = optionTemplateId,
				name = string.Empty,
				type = 0
			};
		}
	}

	public string getOptionString()
	{
		if (optionTemplate == null || optionTemplate.name == null)
			return string.Empty;
		return NinjaUtil.replace(optionTemplate.name, "#", param + string.Empty);
	}

	public string getOptionName()
	{
		if (optionTemplate == null || optionTemplate.name == null)
			return string.Empty;
		return NinjaUtil.replace(optionTemplate.name, "+#", string.Empty);
	}

	public string getOptiongColor()
	{
		if (optionTemplate == null || optionTemplate.name == null)
			return string.Empty;
		return NinjaUtil.replace(optionTemplate.name, "$", string.Empty);
	}
}
