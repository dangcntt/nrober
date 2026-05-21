package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
import nro.*;

public class AutoPoint extends AutoModule implements IActionListener, IChatable {
    private static AutoPoint instance;
    private AutoTimerService timerService = new AutoTimerService();
    private boolean isAutoPoint;
    private int damageToAuto;
    private int hpToAuto;
    private int mpToAuto;
    private int defToAuto;
    private int critToAuto;

    private AutoPoint() {
        super();
    }

    public static AutoPoint getInstance() {
        if (instance == null) {
            instance = new AutoPoint();
        }
        return instance;
    }

    public static AutoPoint gI() {
        return getInstance();
    }

    protected void onInit() {
        this.timerService.addTask(new AutoTimerService.Task(1000) {
            protected void execute() {
                if (!isAutoPoint) return;
                doAutoPoint();
            }
        });

        this.startAuto();
    }

    protected void onDispose() {
        this.timerService.clear();
    }

    protected void performAuto() {
        this.timerService.update();
    }

    protected void onAutoStart() {}

    protected void onAutoStop() {}

    public void showMenu() {
        String statusLabel = this.isAutoPoint ? "Bật" : "Tắt";
        String damageLabel = NinjaUtil.getMoneys(this.damageToAuto);
        String hpLabel = NinjaUtil.getMoneys(this.hpToAuto);
        String mpLabel = NinjaUtil.getMoneys(this.mpToAuto);
        String defLabel = NinjaUtil.getMoneys(this.defToAuto);
        String critLabel = NinjaUtil.getMoneys(this.critToAuto);

        SettingPanel.getInstance().create()
                .title("Auto Point")
                .addAction("Cộng tiềm năng", statusLabel, 1, null)
                .addAction("Sức Đánh",  damageLabel, 2, null)
                .addAction("HP", hpLabel, 3, null)
                .addAction("MP", mpLabel, 4, null)
                .addAction("Giáp", defLabel, 5, null)
                .addAction("Chí Mạng", critLabel, 6, null)
                .addAction("Quay lại", "", 99, null)
                .listener(this)
                .show();
    }

    public void perform(int idAction, Object p) {
        switch (idAction) {
            case 1:
                this.toggleAutoPoint();
                break;
            case 2:
                this.openChatInput("Nhập Sức Đánh Mà Bạn Muốn Auto", "Sức Đánh");
                break;
            case 3:
                this.openChatInput("Nhập HP Mà Bạn Muốn Auto", "HP");
                break;
            case 4:
                this.openChatInput("Nhập MP Mà Bạn Muốn Auto", "MP");
                break;
            case 5:
                this.openChatInput("Nhập Giáp Mà Bạn Muốn Auto", "Giáp");
                break;
            case 6:
                this.openChatInput("Nhập Chí Mạng Mà Bạn Muốn Auto", "Chí Mạng");
                break;
            case 99:
                MainMod.gI().ShowMain();
                break;
        }
    }

    private void toggleAutoPoint() {
        this.isAutoPoint = !this.isAutoPoint;
        String status = this.isAutoPoint ? "Bật" : "Tắt";
        this.showInfo("Auto Point: " + status);
        this.showMenu();
    }

    public void onChatFromMe(String text, String to) {
        String input = ChatTextField.gI().tfChat.getText();
        if (StringUtils.isEmpty(input)) {
            this.onCancelChat();
            return;
        }

        String prompt = ChatTextField.gI().strChat;

        if (prompt.equals("Nhập Sức Đánh Mà Bạn Muốn Auto")) {
            this.handleDamageInput(input);
        } else if (prompt.equals("Nhập HP Mà Bạn Muốn Auto")) {
            this.handleHPInput(input);
        } else if (prompt.equals("Nhập MP Mà Bạn Muốn Auto")) {
            this.handleMPInput(input);
        } else if (prompt.equals("Nhập Giáp Mà Bạn Muốn Auto")) {
            this.handleDefInput(input);
        } else if (prompt.equals("Nhập Chí Mạng Mà Bạn Muốn Auto")) {
            this.handleCritInput(input);
        }
    }

    public void onCancelChat() {
        ChatTextField tf = ChatTextField.gI();
        tf.strChat = "Chat";
        tf.tfChat.name = "chat";
        tf.tfChat.setIputType(0);
        tf.tfChat.setText("");
        tf.isShow = false;
        tf.parentScreen = GameScr.gI();
        tf.center = null;
        this.showMenu();
        GameCanvas.panel.show();
    }

    private void handleDamageInput(String input) {
        try {
            this.damageToAuto = Integer.parseInt(input);
            this.showInfo("Auto Cộng Sức Đánh: " + NinjaUtil.getMoneys(this.damageToAuto));
        } catch (NumberFormatException e) {
            this.showInfo("Sức Đánh Không Hợp Lệ, Vui Lòng Nhập Lại!");
        }
        this.onCancelChat();
    }

    private void handleHPInput(String input) {
        try {
            this.hpToAuto = Integer.parseInt(input);
            this.showInfo("Auto Cộng HP: " + NinjaUtil.getMoneys(this.hpToAuto));
        } catch (NumberFormatException e) {
            this.showInfo("HP Không Hợp Lệ, Vui Lòng Nhập Lại!");
        }
        this.onCancelChat();
    }

    private void handleMPInput(String input) {
        try {
            this.mpToAuto = Integer.parseInt(input);
            this.showInfo("Auto Cộng MP: " + NinjaUtil.getMoneys(this.mpToAuto));
        } catch (NumberFormatException e) {
            this.showInfo("MP Không Hợp Lệ, Vui Lòng Nhập Lại!");
        }
        this.onCancelChat();
    }

    private void handleDefInput(String input) {
        try {
            this.defToAuto = Integer.parseInt(input);
            this.showInfo("Auto Cộng Giáp: " + NinjaUtil.getMoneys(this.defToAuto));
        } catch (NumberFormatException e) {
            this.showInfo("Giáp Không Hợp Lệ, Vui Lòng Nhập Lại!");
        }
        this.onCancelChat();
    }

    private void handleCritInput(String input) {
        try {
            this.critToAuto = Integer.parseInt(input);
            this.showInfo("Auto Cộng Chí Mạng: " + NinjaUtil.getMoneys(this.critToAuto));
        } catch (NumberFormatException e) {
            this.showInfo("Chí Mạng Không Hợp Lệ, Vui Lòng Nhập Lại!");
        }
        this.onCancelChat();
    }

    private void doAutoPoint() {
        Char myChar = Char.myCharz();
        if (myChar == null) return;

        if (myChar.cDamGoc < this.damageToAuto) {
            if (myChar.cTiemNang > myChar.cDamGoc * 100) {
                Service.gI().upPotential(2, 1);
            }
        } else if (myChar.cHPGoc < this.hpToAuto) {
            if (myChar.cTiemNang > myChar.cHPGoc + 1000) {
                Service.gI().upPotential(0, 1);
            }
        } else if (myChar.cMPGoc < this.mpToAuto) {
            if (myChar.cTiemNang > myChar.cMPGoc + 1000) {
                Service.gI().upPotential(1, 1);
            }
        } else if (myChar.cDefGoc < this.defToAuto) {
            if (myChar.cTiemNang > myChar.cDefGoc * 100) {
                Service.gI().upPotential(3, 1);
            }
        } else if (myChar.cCriticalGoc < this.critToAuto) {
            if (myChar.cTiemNang > myChar.cCriticalGoc * 100) {
                Service.gI().upPotential(4, 1);
            }
        }
    }

    private void openChatInput(String prompt, String name) {
        GameCanvas.panel.hide();
        ChatTextField.gI().strChat = prompt;
        ChatTextField.gI().tfChat.name = name;
        ChatTextField.gI().startChat("");
        ChatTextField.gI().parentScreen = this;
    }

    private void showInfo(String msg) {
        GameScr.info1.addInfo(msg, 0);
    }
}