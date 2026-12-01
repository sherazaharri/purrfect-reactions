package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;

import java.util.List;

public class TagViewModel extends BaseViewModel{
    public TagViewModel(@NonNull Application app) {
        super(app);
        search((String[]) null); // start by showing every image
    }

    // An image must have ALL the given tags. null or empty returns every image.
    public void search(String[] tags) {
        executor.execute(() -> postImages(model.tagFilteredSearch(tags)));
    }

    // Convenience overload for when the fragment keeps selected tags in a List
    public void search(List<String> tags) {
        search(tags == null ? null : tags.toArray(new String[0]));
    }
}
