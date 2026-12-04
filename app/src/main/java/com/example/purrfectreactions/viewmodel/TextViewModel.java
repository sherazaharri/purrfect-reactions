package com.example.purrfectreactions.viewmodel;

import android.app.Application;
import com.example.purrfectreactions.ImageResource;

import androidx.annotation.NonNull;

public class TextViewModel extends BaseViewModel {
    // Last message searched, so the input box can be refilled after a tab switch
    private String lastMessage = "";

    public TextViewModel(@NonNull Application app) { super(app); }

    public String getLastMessage() {
        return lastMessage;
    }

    // Embeds the message and shows images ranked by similarity (call from the main thread)
    public void search(String message) {
        if (message == null || message.trim().isEmpty()) return;
        lastMessage = message;
        executor.execute(() -> postImages(limit(model.messageContextSearch(message))));
    }
}