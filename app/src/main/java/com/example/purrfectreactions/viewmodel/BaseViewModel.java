package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.purrfectreactions.ImageResource;
import com.example.purrfectreactions.backend.Model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BaseViewModel extends AndroidViewModel {
    protected static final Model model = new Model();
    // Required to run DB separate background processes
    protected static final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Search screens (text and tag) show at most this many results
    protected static final int MAX_SEARCH_RESULTS = 10;

    // The list the fragment displays
    private final MutableLiveData<List<ImageResource>> images =
            new MutableLiveData<>(new ArrayList<>());

    // Success/failure of the last copy, delivered once
    private final MutableLiveData<Event<Boolean>> copyResult = new MutableLiveData<>();

    // Success/failure of the last save to the gallery, delivered once
    private final MutableLiveData<Event<Boolean>> saveResult = new MutableLiveData<>();

    public BaseViewModel(@NonNull Application application) {
        super(application);
        // Creates the table, loads the embedder and seeds from the CSV (slow on first launch)
        executor.execute(() -> model.initDatabase(application));
    }

    // Read-only view for fragments
    public LiveData<List<ImageResource>> getImages() {
        return images;
    }

    public LiveData<Event<Boolean>> getCopyResult() {
        return copyResult;
    }

    public LiveData<Event<Boolean>> getSaveResult() {
        return saveResult;
    }

    // Keeps only the first MAX_SEARCH_RESULTS items (lists are already sorted best-first)
    protected static List<ImageResource> limit(List<ImageResource> list) {
        if (list.size() <= MAX_SEARCH_RESULTS) return list;
        return new ArrayList<>(list.subList(0, MAX_SEARCH_RESULTS));
    }

    // Call from the main thread
    protected void setImages(List<ImageResource> list) {
        images.setValue(list);
    }

    // Call from the background thread (inside executor.execute)
    protected void postImages(List<ImageResource> list) {
        images.postValue(list);
    }

    public void toggleFavorite(ImageResource img) {
        setFavorite(img, !img.isFavorite());
    }

    public void setFavorite(ImageResource img, boolean fav) {
        final int id = img.getImageID();

        // 1. Update the UI immediately with a new list
        List<ImageResource> current = images.getValue();
        if (current != null) {
            images.setValue(applyFavorite(current, id, fav));
        }

        // 2. Persist to SQLite off the main thread
        executor.execute(() -> model.setFavorite(id, fav));
    }

    // Returns a NEW list with a NEW ImageResource for the changed image.
    // New objects are what lets ListAdapter/DiffUtil notice the change.
    protected List<ImageResource> applyFavorite(List<ImageResource> current, int id, boolean fav) {
        List<ImageResource> updated = new ArrayList<>(current.size());
        for (ImageResource old : current) {
            if (old.getImageID() == id) {
                ImageResource copy = new ImageResource(old.getImageID(), old.getTags(), fav);
                copy.setSimilarity(old.getSimilarity());
                updated.add(copy);
            } else {
                updated.add(old);
            }
        }
        return updated;
    }

    public void copyImage(ImageResource img) {
        final Application app = getApplication(); // application context, so no Activity leak
        executor.execute(() -> {
            boolean ok = model.copyImageToClipboard(app, img);
            copyResult.postValue(new Event<>(ok));
        });
    }

    // Saves the image into the phone's gallery
    public void saveImage(ImageResource img) {
        final Application app = getApplication();
        executor.execute(() -> {
            boolean ok = model.saveImageToGallery(app, img);
            saveResult.postValue(new Event<>(ok));
        });
    }
}