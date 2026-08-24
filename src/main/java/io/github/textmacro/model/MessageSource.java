package io.github.textmacro.model;

@FunctionalInterface
public interface MessageSource {
    String next();
}
