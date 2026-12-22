package server.panel;

import com.google.gson.JsonObject;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Lớp cơ sở chung cho tất cả 15 phân hệ giao diện Swing Control Panel.
 */
public abstract class PanelView extends JPanel {

    protected BiConsumer<String, Boolean> toastCallback;
    protected Runnable telemetryRefreshCallback;
    private boolean activatedOnce = false;

    protected PanelView() {
        super(new BorderLayout(0, 12));
        setBackground(PanelTheme.BG_APP);
        setBorder(new EmptyBorder(14, 16, 16, 16));
    }

    public void attachHost(BiConsumer<String, Boolean> toastCb, Runnable telemetryCb) {
        this.toastCallback = toastCb;
        this.telemetryRefreshCallback = telemetryCb;
    }

    public final void onActivate() {
        if (!activatedOnce) {
            activatedOnce = true;
            onFirstActivate();
        }
        refreshData();
    }

    protected void onFirstActivate() {
    }

    public abstract void refreshData();

    protected void toast(String msg, boolean ok) {
        if (toastCallback != null) {
            toastCallback.accept(msg, ok);
        }
    }

    protected void notifyTelemetryChanged() {
        if (telemetryRefreshCallback != null) {
            telemetryRefreshCallback.run();
        }
    }

    protected void apiGet(String action, JsonObject params, Consumer<JsonObject> onOk) {
        PanelBackend.callAsync("GET", action, params, onOk, err -> toast(err, false));
    }

    protected void apiPost(String action, JsonObject body, Consumer<JsonObject> onOk) {
        PanelBackend.callAsync("POST", action, body, res -> {
            toast(PanelBackend.msg(res, "Thành công."), true);
            if (onOk != null) onOk.accept(res);
        }, err -> toast(err, false));
    }

    protected JPanel buildPaginationBar(JButton btnPrev, JLabel lblPage, JButton btnNext) {
        return PanelTheme.flowRight(btnPrev, lblPage, btnNext);
    }
}
