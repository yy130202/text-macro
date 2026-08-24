package io.github.textmacro.ui;

public enum UiLanguage {
    ZH_CN("zh-CN", "简体中文"),
    ENGLISH("en", "English");

    private final String code;
    private final String displayName;

    UiLanguage(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String code() {
        return code;
    }

    public static UiLanguage fromCode(String code) {
        return "en".equalsIgnoreCase(code) ? ENGLISH : ZH_CN;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
