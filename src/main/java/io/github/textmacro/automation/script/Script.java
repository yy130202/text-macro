package io.github.textmacro.automation.script;

import java.util.ArrayList;
import java.util.List;

/**
 * 脚本 - 包含多个动作的序列
 */
public class Script {
    private final String name;
    private final List<ScriptAction> actions;

    public Script(String name) {
        this.name = name;
        this.actions = new ArrayList<>();
    }

    public void addAction(ScriptAction action) {
        actions.add(action);
    }

    public void execute() throws Exception {
        for (ScriptAction action : actions) {
            action.execute();
        }
    }

    public String getName() {
        return name;
    }

    public List<ScriptAction> getActions() {
        return new ArrayList<>(actions);
    }

    public boolean isEmpty() {
        return actions.isEmpty();
    }

    @Override
    public String toString() {
        if (actions.isEmpty()) {
            return name + " (空)";
        }
        StringBuilder sb = new StringBuilder(name).append(":\n");
        for (int i = 0; i < actions.size(); i++) {
            sb.append("  ").append(i + 1).append(". ")
              .append(actions.get(i).getDescription()).append("\n");
        }
        return sb.toString();
    }
}
