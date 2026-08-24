package io.github.textmacro.model;

public enum SendingMode {
    CLIPBOARD,
    TYPING;

    @Override
    public String toString() {
        return switch (this) {
            case CLIPBOARD -> "复制粘贴模式";
            case TYPING -> "模拟打字模式";
        };
    }
}
