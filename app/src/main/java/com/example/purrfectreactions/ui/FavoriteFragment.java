package com.example.purrfectreactions.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.example.purrfectreactions.R;
import com.example.purrfectreactions.viewmodel.FavViewModel;

public class FavoriteFragment extends Fragment {

    private FavViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_favorite, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(FavViewModel.class);

        RecyclerView recycler = view.findViewById(R.id.resultsRecycler);

        // Same card as the search screens. Tapping the heart here unfavorites, and
        // FavViewModel removes that card from the list right away.
        ImageResultAdapter adapter = new ImageResultAdapter(
                viewModel::toggleFavorite,
                viewModel::copyImage,
                viewModel::saveImage);
        recycler.setAdapter(adapter);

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

    // Reload every time the tab is shown, so images favorited on the Search or Lucky
    // tabs appear here
    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) viewModel.loadFavorites();
    }
}