package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;

import com.example.purrfectreactions.backend.Model;

import java.util.ArrayList;
import java.util.List;

public class FavViewModel extends BaseViewModel{
    public FavViewModel(@NonNull Application app) {
        super(app);
        loadFavorites();
    }

    // Call from the fragment's onResume() so favorites made on other tabs show up
    public void loadFavorites() {
        executor.execute(() -> postImages(model.favoritedImagesSearch()));
    }

    // Unfavoriting here removes the image from the list instead of just un-hearting it
    @Override
    protected List<Model.ImageResource> applyFavorite(List<Model.ImageResource> current, int id, boolean fav) {
        List<Model.ImageResource> updated = new ArrayList<>();
        for (Model.ImageResource img : current) {
            if (img.getImageID() != id || fav) updated.add(img);
        }
        return updated;
    }
}
