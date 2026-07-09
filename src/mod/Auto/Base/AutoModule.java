package mod.Auto.Base;

import mod.Core.IGameModule;
import nro.mSystem;

public abstract class AutoModule implements IGameModule {
    protected boolean enabled = false;
    protected boolean autoEnabled = false;
    protected long lastActionTime = 0L;
    protected long cooldown = 0L;

    public void init() {
        this.enabled = true;
        this.onInit();
    }

    public void update() {
        if (this.enabled) {
            if (this.autoEnabled) {
                long now = mSystem.currentTimeMillis();
                if (now - this.lastActionTime >= this.cooldown) {
                    this.lastActionTime = now;
                    this.performAuto();
                }
            }
        }
    }

    public void dispose() {
        this.stopAuto();
        this.onDispose();
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public String getName() {
        String fullName = this.getClass().getName();
        int lastDot = fullName.lastIndexOf(46);
        return lastDot >= 0 ? fullName.substring(lastDot + 1) : fullName;
    }

    public void startAuto() {
        this.autoEnabled = true;
        this.lastActionTime = 0L;
        this.onAutoStart();
    }

    public void stopAuto() {
        this.autoEnabled = false;
        this.onAutoStop();
    }

    public void toggleAuto() {
        if (this.autoEnabled) {
            this.stopAuto();
        } else {
            this.startAuto();
        }

    }

    public boolean isAutoEnabled() {
        return this.autoEnabled;
    }

    public void setCooldown(long ms) {
        this.cooldown = ms > 0L ? ms : 0L;
    }

    protected abstract void onInit();

    protected abstract void onDispose();

    protected abstract void performAuto();

    protected abstract void onAutoStart();

    protected abstract void onAutoStop();
}
