package io.github.textmacro.automation;

@FunctionalInterface
public interface MessageSender {
    void send(String text, boolean restoreClipboard) throws Exception;
}
