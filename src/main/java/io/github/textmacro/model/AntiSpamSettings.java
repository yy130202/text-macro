package io.github.textmacro.model;

public final class AntiSpamSettings {
    private boolean digitBypass;
    private boolean toTraditionalChinese;
    private boolean englishToCircled;
    private boolean starSeparator;
    private boolean randomSuffix;
    private int randomSuffixLength;
    private boolean randomSuffixAffectedByDigit;
    private boolean randomSuffixAffectedByEnglish;

    public AntiSpamSettings() {
        this.digitBypass = false;
        this.toTraditionalChinese = false;
        this.englishToCircled = false;
        this.starSeparator = false;
        this.randomSuffix = false;
        this.randomSuffixLength = 20;
        this.randomSuffixAffectedByDigit = false;
        this.randomSuffixAffectedByEnglish = false;
    }

    public boolean isDigitBypass() {
        return digitBypass;
    }

    public void setDigitBypass(boolean digitBypass) {
        this.digitBypass = digitBypass;
    }

    public boolean isToTraditionalChinese() {
        return toTraditionalChinese;
    }

    public void setToTraditionalChinese(boolean toTraditionalChinese) {
        this.toTraditionalChinese = toTraditionalChinese;
    }

    public boolean isEnglishToCircled() {
        return englishToCircled;
    }

    public void setEnglishToCircled(boolean englishToCircled) {
        this.englishToCircled = englishToCircled;
    }

    public boolean isStarSeparator() {
        return starSeparator;
    }

    public void setStarSeparator(boolean starSeparator) {
        this.starSeparator = starSeparator;
    }

    public boolean isRandomSuffix() {
        return randomSuffix;
    }

    public void setRandomSuffix(boolean randomSuffix) {
        this.randomSuffix = randomSuffix;
    }

    public int getRandomSuffixLength() {
        return randomSuffixLength;
    }

    public void setRandomSuffixLength(int randomSuffixLength) {
        this.randomSuffixLength = randomSuffixLength;
    }

    public boolean isRandomSuffixAffectedByDigit() {
        return randomSuffixAffectedByDigit;
    }

    public void setRandomSuffixAffectedByDigit(boolean randomSuffixAffectedByDigit) {
        this.randomSuffixAffectedByDigit = randomSuffixAffectedByDigit;
    }

    public boolean isRandomSuffixAffectedByEnglish() {
        return randomSuffixAffectedByEnglish;
    }

    public void setRandomSuffixAffectedByEnglish(boolean randomSuffixAffectedByEnglish) {
        this.randomSuffixAffectedByEnglish = randomSuffixAffectedByEnglish;
    }
}
