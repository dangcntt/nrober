package mod.UI.Panels;

import mod.Auto.Modules.AutoTrain;
import mod.Auto.Utils.AutoConfig;
import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.StringUtils;
import nro.GameScr;
import nro.IActionListener;

public class SkillPanel implements IActionListener {
   private static SkillPanel instance;
   private static final String CONFIG_KEY = "skills.enabled";
   private static final ArrayList SKILL_MAP = new ArrayList();
   private static final int[] DEFAULT_SKILLS;
   private static final int[] SKILL_ORDER;
   public ArrayList enabledSkills = new ArrayList();

   private static void addSkillMapping(int id, String name) {
      SKILL_MAP.add(new SkillMapping(id, name));
   }

   private SkillPanel() {
      this.loadConfig();
   }

   public static SkillPanel getInstance() {
      if (instance == null) {
         instance = new SkillPanel();
      }
      return instance;
   }

   public static SkillPanel gI() {
      return getInstance();
   }

   public void showMenu() {
      SettingPanel panel = SettingPanel.getInstance().create()
              .title("Cài Đặt Skill");

      for (int i = 0; i < SKILL_ORDER.length; i++) {
         Integer skillId = new Integer(SKILL_ORDER[i]);
         String skillName = this.getSkillName(skillId.intValue());
         String status = this.isEnabled(skillId.intValue()) ? "Bật" : "Tắt";
         panel.addAction(skillName, status, 1, skillId);
      }

      panel.addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            int skillId = ((Integer) p).intValue();
            this.toggleSkill(skillId);
            this.showInfo(this.getSkillName(skillId) + ": " + (this.isEnabled(skillId) ? "Bật" : "Tắt"));
            this.showMenu();
            break;

         case 99:
            AutoTrain.gI().showMenu();
            break;
      }
   }

   public boolean isEnabled(int skillId) {
      return this.containsInt(this.enabledSkills, skillId);
   }

   private boolean containsInt(ArrayList list, int value) {
      for (int i = 0; i < list.size(); i++) {
         Integer val = (Integer) list.get(i);
         if (val.intValue() == value) {
            return true;
         }
      }
      return false;
   }

   public void toggleSkill(int skillId) {
      Integer skillIdObj = new Integer(skillId);
      if (this.isEnabled(skillId)) {
         this.removeInt(this.enabledSkills, skillId);
      } else {
         this.enabledSkills.add(skillIdObj);
      }
      this.saveConfig();
   }

   private void removeInt(ArrayList list, int value) {
      for (int i = 0; i < list.size(); i++) {
         Integer val = (Integer) list.get(i);
         if (val.intValue() == value) {
            list.remove(i);
            return;
         }
      }
   }

   public void enableSkill(int skillId) {
      if (!this.isEnabled(skillId)) {
         this.enabledSkills.add(new Integer(skillId));
         this.saveConfig();
      }
   }

   public void disableSkill(int skillId) {
      if (this.isEnabled(skillId)) {
         this.removeInt(this.enabledSkills, skillId);
         this.saveConfig();
      }
   }

   public String getSkillName(int skillId) {
      for (int i = 0; i < SKILL_MAP.size(); i++) {
         SkillMapping mapping = (SkillMapping) SKILL_MAP.get(i);
         if (mapping.id == skillId) {
            return mapping.name;
         }
      }
      return "Unknown Skill";
   }

   private boolean containsSkillId(int skillId) {
      for (int i = 0; i < SKILL_MAP.size(); i++) {
         SkillMapping mapping = (SkillMapping) SKILL_MAP.get(i);
         if (mapping.id == skillId) {
            return true;
         }
      }
      return false;
   }

   public ArrayList getEnabledSkills() {
      ArrayList copy = new ArrayList();
      for (int i = 0; i < this.enabledSkills.size(); i++) {
         copy.add(this.enabledSkills.get(i));
      }
      return copy;
   }

   public void clearAll() {
      this.enabledSkills.clear();
      this.saveConfig();
   }

   public void resetToDefault() {
      this.enabledSkills.clear();
      for (int i = 0; i < DEFAULT_SKILLS.length; i++) {
         this.enabledSkills.add(new Integer(DEFAULT_SKILLS[i]));
      }
      this.saveConfig();
      this.showInfo("Đã reset về cài đặt mặc định");
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void loadConfig() {
      String saved = AutoConfig.loadString(CONFIG_KEY, "");
      if (StringUtils.isEmpty(saved)) {
         this.resetToDefault();
      } else {
         this.parseSkillIds(saved);
      }
   }

   private void parseSkillIds(String saved) {
      String[] ids = StringUtils.split(saved, ',');
      for (int i = 0; i < ids.length; i++) {
         try {
            int skillId = Integer.parseInt(ids[i].trim());
            if (this.containsSkillId(skillId)) {
               this.enabledSkills.add(new Integer(skillId));
            }
         } catch (Exception e) {
         }
      }
   }

   private void saveConfig() {
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < this.enabledSkills.size(); i++) {
         if (i > 0) {
            sb.append(",");
         }
         sb.append(this.enabledSkills.get(i));
      }
      AutoConfig.saveString(CONFIG_KEY, sb.toString());
   }

   static {
      addSkillMapping(0, "Chiêu đấm Dragon");
      addSkillMapping(1, "Chiêu Kamejoko");
      addSkillMapping(6, "Thái Dương Hạ San");
      addSkillMapping(9, "Kaioken");
      addSkillMapping(10, "Quả cầu kêm khí");
      addSkillMapping(20, "Dịch chuyển tức thời");
      addSkillMapping(22, "Thôi miên");
      addSkillMapping(24, "Super Kamejoko");
      addSkillMapping(19, "Khiên năng lượng");
      addSkillMapping(2, "Chiêu đấm Demon");
      addSkillMapping(3, "Chiêu Masenko");
      addSkillMapping(7, "Trí thương");
      addSkillMapping(11, "Makankosappo");
      addSkillMapping(12, "Đẻ trứng");
      addSkillMapping(17, "Liên hoàn");
      addSkillMapping(18, "Biến Sôcôla");
      addSkillMapping(26, "Ma phong ba");
      addSkillMapping(4, "Chiêu đấm Galick");
      addSkillMapping(5, "Chiêu Antomic");
      addSkillMapping(8, "Tái tạo năng lượng");
      addSkillMapping(13, "Biến hình");
      addSkillMapping(14, "Tự phát nổ");
      addSkillMapping(21, "Huýt sáo");
      addSkillMapping(23, "Trói");
      addSkillMapping(25, "Cadic liên hoàn chưởng");

      DEFAULT_SKILLS = new int[]{17, 7, 4, 13, 12, 0, 2, 9, 19};

      SKILL_ORDER = new int[]{0, 1, 6, 9, 10, 20, 22, 24, 19, 2, 3, 7, 11, 12, 17, 18, 26, 4, 5, 8, 13, 14, 21, 23, 25};
   }

   private static class SkillMapping {
      int id;
      String name;

      SkillMapping(int id, String name) {
         this.id = id;
         this.name = name;
      }
   }
}