package io.github.textmacro.automation.script;

/**
 * 脚本动作接口 - 定义可执行的自动化动作
 */
public interface ScriptAction {
    /**
     * 执行动作
     * @throws Exception 如果执行失败
     */
    void execute() throws Exception;

    /**
     * 获取动作描述
     */
    String getDescription();
}
