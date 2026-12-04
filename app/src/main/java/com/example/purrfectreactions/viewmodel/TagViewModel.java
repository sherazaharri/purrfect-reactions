package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TagViewModel extends BaseViewModel {

    // Every tag in the database (loaded once, in the background)
    private final MutableLiveData<List<String>> allTags = new MutableLiveData<>(new ArrayList<>());
    // Tags the user has picked so far
    private final MutableLiveData<List<String>> selectedTags = new MutableLiveData<>(new ArrayList<>());
    // What's currently typed in the filter box
    private final MutableLiveData<String> filterText = new MutableLiveData<>("");
    // allTags minus selected, narrowed by filterText. Recomputed when any of the three change.
    private final MediatorLiveData<List<String>> suggestions = new MediatorLiveData<>();

    public TagViewModel(@NonNull Application app) {
        super(app);

        suggestions.addSource(allTags, t -> updateSuggestions());
        suggestions.addSource(selectedTags, t -> updateSuggestions());
        suggestions.addSource(filterText, t -> updateSuggestions());

        // Queued behind initDatabase() (started in BaseViewModel) on the single-thread executor.
        // No initial image search: results stay empty until the user presses search.
        executor.execute(() -> allTags.postValue(model.getAllTags()));
    }

    // ---- Read-only views for the fragment ----

    public LiveData<List<String>> getSuggestions() {
        return suggestions;
    }

    public LiveData<List<String>> getSelectedTags() {
        return selectedTags;
    }

    // ---- Tag selection (call from the main thread) ----

    // Live filter while typing, e.g. "chu" narrows the suggestions
    public void setTagFilter(String text) {
        filterText.setValue(text == null ? "" : text);
    }

    public void addTag(String tag) {
        List<String> current = new ArrayList<>(selectedTags.getValue());
        if (containsIgnoreCase(current, tag)) return;
        current.add(tag);
        selectedTags.setValue(current);
    }

    public void removeTag(String tag) {
        List<String> updated = new ArrayList<>();
        for (String t : selectedTags.getValue()) {
            if (!t.equalsIgnoreCase(tag)) updated.add(t);
        }
        selectedTags.setValue(updated);
    }

    // ---- Searching ----

    // Search button: runs the image search with the currently selected tags
    public void searchSelectedTags() {
        search(selectedTags.getValue());
    }

    // An image must have ALL the given tags. null or empty returns every image.
    public void search(String[] tags) {
        executor.execute(() -> postImages(limit(model.tagFilteredSearch(tags))));
    }

    // Convenience overload for when the fragment keeps selected tags in a List
    public void search(List<String> tags) {
        search(tags == null ? null : tags.toArray(new String[0]));
    }

    // ---- Helpers ----

    private void updateSuggestions() {
        List<String> all = allTags.getValue();
        List<String> picked = selectedTags.getValue();
        String typed = filterText.getValue();
        String query = typed == null ? "" : typed.trim().toLowerCase(Locale.ROOT);

        List<String> result = new ArrayList<>();
        if (all != null) {
            for (String tag : all) {
                if (picked != null && containsIgnoreCase(picked, tag)) continue;
                if (query.isEmpty() || tag.toLowerCase(Locale.ROOT).contains(query)) {
                    result.add(tag);
                }
            }
        }
        suggestions.setValue(result);
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) {
            if (s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }
}