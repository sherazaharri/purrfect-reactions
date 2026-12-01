package com.example.purrfectreactions.viewmodel;

/**
 * This is a one-shot result wrapper. Aims to prevent refires from screen
 * rotations or when fragments re-observes.
 *
 * @param <T>
 */
public class Event<T> {
    private final T content;
    private boolean handled = false;

    public Event(T content) {
        this.content = content;
    }

    // Returns the content the first time, null afterwards
    public T getContentIfNotHandled() {
        if (handled) return null;
        handled = true;
        return content;
    }
}