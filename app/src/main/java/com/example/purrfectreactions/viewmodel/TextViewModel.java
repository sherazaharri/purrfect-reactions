package com.example.purrfectreactions.viewmodel;

import android.app.Application;
import com.example.purrfectreactions.ImageResource;

import androidx.annotation.NonNull;

public class TextViewModel extends BaseViewModel {
    public TextViewModel(@NonNull Application app) { super(app); }

    // Embeds the message and shows images ranked by similarity
    public void search(String message) {
        if (message == null || message.trim().isEmpty()) return;
        executor.execute(() -> postImages(model.messageContextSearch(message)));
    }
}
