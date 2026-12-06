package com.example.purrfectreactions.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.example.purrfectreactions.R;
import com.example.purrfectreactions.viewmodel.LuckyViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.Locale;

public class LuckyFragment extends Fragment {

    private LuckyViewModel viewModel;
    private MaterialButton luckyButton;

    // True from the moment the button is pressed until its new text has been shown.
    // Tells the tag observer to animate (a fresh press) instead of just setting the text
    // (e.g. coming back after rotation).
    private boolean rolling = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_lucky, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(LuckyViewModel.class);

        luckyButton = view.findViewById(R.id.luckyButton);
        RecyclerView recycler = view.findViewById(R.id.resultsRecycler);

        // Same card as the other screens: favorite and copy still work
        ImageResultAdapter adapter = new ImageResultAdapter(
                viewModel::toggleFavorite,
                viewModel::copyImage,
                viewModel::saveImage);
        recycler.setAdapter(adapter);

        luckyButton.setOnClickListener(v -> {
            rolling = true;
            luckyButton.setEnabled(false); // no double rolls mid-animation
            viewModel.roll();
        });

        // New tag arrives together with its image
        viewModel.getTag().observe(getViewLifecycleOwner(), tag -> {
            if (tag == null) {
                // Nothing found (or the roll failed): just give the button back
                rolling = false;
                luckyButton.setEnabled(true);
                return;
            }

            String text = "I'm feeling " + tag.toLowerCase(Locale.ROOT);
            if (rolling) {
                rolling = false;
                animateButtonText(text);
            } else {
                luckyButton.setText(text); // e.g. after rotation: no animation
            }
        });

        viewModel.getImages().observe(getViewLifecycleOwner(), adapter::submitList);

        // Save result is a one-shot Event too
        viewModel.getSaveResult().observe(getViewLifecycleOwner(), event -> {
            Boolean ok = event.getContentIfNotHandled();
            if (ok == null) return;
            Toast.makeText(requireContext(),
                    ok ? "Saved to Pictures/PurrfectReactions" : "Couldn't save image",
                    Toast.LENGTH_SHORT).show();
        });

        // Copy result is a one-shot Event, so rotation won't re-toast
        viewModel.getCopyResult().observe(getViewLifecycleOwner(), event -> {
            Boolean ok = event.getContentIfNotHandled();
            if (ok == null) return;
            Toast.makeText(requireContext(),
                    ok ? "Copied!" : "Couldn't copy image",
                    Toast.LENGTH_SHORT).show();
        });
    }

    // Old text slides up and fades out, then the new text springs in from below
    private void animateButtonText(String newText) {
        final MaterialButton button = luckyButton;
        final float slide = button.getHeight() / 3f;

        button.animate()
                .alpha(0f)
                .translationY(-slide)
                .setDuration(150)
                .withEndAction(() -> {
                    button.setText(newText);
                    button.setTranslationY(slide);
                    button.animate()
                            .alpha(1f)
                            .translationY(0f)
                            .setInterpolator(new OvershootInterpolator())
                            .setDuration(250)
                            .withEndAction(() -> button.setEnabled(true))
                            .start();
                })
                .start();
    }
}