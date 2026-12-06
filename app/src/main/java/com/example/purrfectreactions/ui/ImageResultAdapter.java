package com.example.purrfectreactions.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.purrfectreactions.ImageResource;
import com.example.purrfectreactions.R;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Shows a list of ImageResource cards (item_image_result.xml) with copy and favorite buttons.
// Used by every fragment that has an "Img Result Container".
public class ImageResultAdapter extends ListAdapter<ImageResource, ImageResultAdapter.ViewHolder> {

    public interface OnImageClick {
        void onClick(ImageResource img);
    }

    // ---- Image loading (assets -> Bitmap), off the main thread, with a small memory cache ----
    private static final int TARGET_WIDTH_PX = 800;
    private static final ExecutorService DECODER = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap bitmap) {
                    return bitmap.getByteCount() / 1024; // measured in KB
                }
            };

    private final OnImageClick onFavoriteClick;
    private final OnImageClick onCopyClick;
    private final OnImageClick onSaveClick;

    public ImageResultAdapter(OnImageClick onFavoriteClick, OnImageClick onCopyClick,
                              OnImageClick onSaveClick) {
        super(DIFF);
        this.onFavoriteClick = onFavoriteClick;
        this.onCopyClick = onCopyClick;
        this.onSaveClick = onSaveClick;
    }

    // The ViewModel hands back NEW ImageResource objects when something changes,
    // so comparing the fields that affect what's drawn is enough.
    private static final DiffUtil.ItemCallback<ImageResource> DIFF =
            new DiffUtil.ItemCallback<ImageResource>() {
                @Override
                public boolean areItemsTheSame(@NonNull ImageResource a, @NonNull ImageResource b) {
                    return a.getImageID() == b.getImageID();
                }

                @Override
                public boolean areContentsTheSame(@NonNull ImageResource a, @NonNull ImageResource b) {
                    return a.isFavorite() == b.isFavorite();
                }
            };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_image_result, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView catImage;
        private final ImageButton saveButton;
        private final ImageButton copyButton;
        private final ImageButton favoriteButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            catImage = itemView.findViewById(R.id.catImage);
            saveButton = itemView.findViewById(R.id.saveButton);
            copyButton = itemView.findViewById(R.id.copyButton);
            favoriteButton = itemView.findViewById(R.id.favoriteButton);

            // Set once here; look up the current item at click time so recycling is safe
            saveButton.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) onSaveClick.onClick(getItem(pos));
            });
            copyButton.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) onCopyClick.onClick(getItem(pos));
            });
            favoriteButton.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) onFavoriteClick.onClick(getItem(pos));
            });
        }

        void bind(ImageResource img) {
            loadInto(catImage, img.getAssetPath());

            // Filled heart when favorited, outline heart when not
            if (img.isFavorite()) {
                favoriteButton.setImageResource(R.drawable.heart);
                favoriteButton.setContentDescription("Unfavorite image");
            } else {
                favoriteButton.setImageResource(R.drawable.heart_outline);
                favoriteButton.setContentDescription("Favorite image");
            }
        }
    }

    private static void loadInto(ImageView view, String assetName) {
        view.setTag(assetName); // lets us ignore results for a recycled view

        Bitmap cached = CACHE.get(assetName);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }

        view.setImageDrawable(null);
        Context app = view.getContext().getApplicationContext();
        DECODER.execute(() -> {
            Bitmap bmp = decode(app, assetName);
            if (bmp == null) return;
            CACHE.put(assetName, bmp);
            MAIN.post(() -> {
                if (assetName.equals(view.getTag())) view.setImageBitmap(bmp);
            });
        });
    }

    // Decodes the asset, shrunk by a power of two so big PNGs don't waste memory
    private static Bitmap decode(Context ctx, String assetName) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = ctx.getAssets().open(assetName)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }

            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= TARGET_WIDTH_PX) sample *= 2;

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream in = ctx.getAssets().open(assetName)) {
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (IOException e) {
            return null; // missing asset: the card just shows no picture
        }
    }
}