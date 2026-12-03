package com.example.purrfectreactions;

import java.util.ArrayList;

// Holds the info for one cat image, returned by the search functions
public class ImageResource {
    private final int imageID;
    private final ArrayList<String> tags;
    private boolean isFavorite;
    private double similarity; // only meaningful for messageContextSearch results

    public ImageResource(int imageID, ArrayList<String> tags, boolean isFavorite) {
        this.imageID = imageID;
        this.tags = tags;
        this.isFavorite = isFavorite;
        this.similarity = 0.0;
    }

    public int getImageID() {
        return imageID;
    }

    public ArrayList<String> getTags() {
        return tags;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public double getSimilarity() {
        return similarity;
    }

    public void setSimilarity(double similarity) {
        this.similarity = similarity;
    }

    // Path to the image inside assets, e.g. imageID 1 -> "01.png"
    public String getAssetPath() {
        return String.format(java.util.Locale.US, "%02d.png", imageID);
    }
}
