package com.example.purrfectreactions.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.purrfectreactions.ImageResource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class LuckyViewModel extends BaseViewModel {
    private final MutableLiveData<String> tag = new MutableLiveData<>();

    private final Random random = new Random();
    private List<String> allTags;

    public LuckyViewModel(@NonNull Application app) { super(app); }

    public LiveData<String> getTag() {
        return tag;
    }

    // "Feelin' Lucky": picks a random tag, THEN a random image that has that tag.
    public void roll() {
        executor.execute(() -> {
            try {
                if (allTags == null) allTags = model.getAllTags();
                if (allTags.isEmpty()) {
                    postNothing();
                    return;
                }

                String chosenTag = allTags.get(random.nextInt(allTags.size()));
                ArrayList<ImageResource> matches = model.tagFilteredSearch(new String[]{ chosenTag });
                if (matches.isEmpty()) {
                    postNothing();
                    return;
                }

                ImageResource chosenImage = matches.get(random.nextInt(matches.size()));
                tag.postValue(chosenTag);
                postImages(new ArrayList<>(Collections.singletonList(chosenImage)));
            } catch (RuntimeException e) {
                postNothing();
            }
        });
    }

    private void postNothing() {
        tag.postValue(null);
        postImages(new ArrayList<>());
    }
}