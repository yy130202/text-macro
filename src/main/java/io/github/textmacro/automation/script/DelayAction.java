package io.github.textmacro.automation.script;

/**
 * 延迟动作 - 等待指定时间
 */
public class DelayAction implements ScriptAction {
    private final int delayMs;

    public DelayAction(int delayMs) {
        this.delayMs = delayMs;
    }

    @Override
    public void execute() throws Exception {
        Thread.sleep(delayMs);
    }

    @Override
    public String getDescription() {
        return "等待: " + delayMs + "ms";
    }
}
