package io.github.textmacro.ui;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.util.Objects;

final class LengthDocumentFilter extends DocumentFilter {
    private final int maximumLength;
    private final Runnable limitCallback;

    LengthDocumentFilter(int maximumLength, Runnable limitCallback) {
        this.maximumLength = maximumLength;
        this.limitCallback = Objects.requireNonNull(limitCallback, "limitCallback");
    }

    @Override
    public void insertString(
            FilterBypass bypass,
            int offset,
            String string,
            AttributeSet attributes
    ) throws BadLocationException {
        replace(bypass, offset, 0, string, attributes);
    }

    @Override
    public void replace(
            FilterBypass bypass,
            int offset,
            int length,
            String text,
            AttributeSet attributes
    ) throws BadLocationException {
        String value = text == null ? "" : text;
        int available = maximumLength - (bypass.getDocument().getLength() - length);
        if (value.length() <= available) {
            bypass.replace(offset, length, value, attributes);
            return;
        }
        if (available > 0) {
            bypass.replace(offset, length, value.substring(0, available), attributes);
        }
        limitCallback.run();
    }
}
