package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.purrfectreactions.backend.Model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BaseViewModel extends AndroidViewModel {
    protected static final Model model = new Model();
    // Required to run DB separate background processes
    protected static final ExecutorService executor = Executors.newSingleThreadExecutor();

    // The list the fragment displays
    private final MutableLiveData<List<Model.ImageResource>> images =
            new MutableLiveData<>(new ArrayList<>());

    // Success/failure of the last copy, delivered once
    private final MutableLiveData<Event<Boolean>> copyResult = new MutableLiveData<>();

    public BaseViewModel(@NonNull Application application) {
        super(application);
        // Creates the table, loads the embedder and seeds from the CSV (slow on first launch)
        executor.execute(() -> model.initDatabase(application));
    }

    // Read-only view for fragments
    public LiveData<List<Model.ImageResource>> getImages() {
        return images;
    }

    public LiveData<Event<Boolean>> getCopyResult() {
        return copyResult;
    }

    // Call from the main thread
    protected void setImages(List<Model.ImageResource> list) {
        images.setValue(list);
    }

    // Call from the background thread (inside executor.execute)
    protected void postImages(List<Model.ImageResource> list) {
        images.postValue(list);
    }

    public void toggleFavorite(Model.ImageResource img) {
        setFavorite(img, !img.isFavorite());
    }

    public void setFavorite(Model.ImageResource img, boolean fav) {
        final int id = img.getImageID();

        // 1. Update the UI immediately with a new list
        List<Model.ImageResource> current = images.getValue();
        if (current != null) {
            images.setValue(applyFavorite(current, id, fav));
        }

        // 2. Persist to SQLite off the main thread
        executor.execute(() -> model.setFavorite(id, fav));
    }

    // Returns a NEW list with a NEW ImageResource for the changed image.
    // New objects are what lets ListAdapter/DiffUtil notice the change.
    protected List<Model.ImageResource> applyFavorite(List<Model.ImageResource> current, int id, boolean fav) {
        List<Model.ImageResource> updated = new ArrayList<>(current.size());
        for (Model.ImageResource old : current) {
            if (old.getImageID() == id) {
                Model.ImageResource copy = new Model.ImageResource(old.getImageID(), old.getTags(), fav);
                copy.setSimilarity(old.getSimilarity());
                updated.add(copy);
            } else {
                updated.add(old);
            }
        }
        return updated;
    }

    public void copyImage(Model.ImageResource img) {
        final Application app = getApplication(); // application context, so no Activity leak
        executor.execute(() -> {
            boolean ok = model.copyImageToClipboard(app, img);
            copyResult.postValue(new Event<>(ok));
        });
    }
}
