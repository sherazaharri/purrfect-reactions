package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;

import com.example.purrfectreactions.ImageResource;
import com.example.purrfectreactions.backend.Model;

import java.util.ArrayList;
import java.util.Collections;

public class LuckyViewModel extends BaseViewModel {
    public LuckyViewModel(@NonNull Application app) { super(app); }

    // "Feelin' Lucky": one random image. The list holds one item so the same adapter works.
    public void roll() {
        executor.execute(() -> {
            ImageResource img = model.randomCatImageSearch();
            postImages(img == null
                    ? new ArrayList<>()
                    : new ArrayList<>(Collections.singletonList(img)));
        });
    }
}