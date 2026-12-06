package com.example.purrfectreactions.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.example.purrfectreactions.R;
import com.example.purrfectreactions.viewmodel.TagViewModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

public class TagSearchFragment extends Fragment {

    private TagViewModel viewModel;
    private TextInputEditText tagInput;
    private ChipGroup suggestionChips;
    private ChipGroup selectedChips;

    // Set when a search is fired; the next results scroll the list back to the top.
    // (Favorite toggles also update the list, and must NOT scroll.)
    private boolean scrollToTopAfterSearch = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_tag_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Scoped to the parent (SearchFragment) so selected tags and results survive
        // switching to the Text tab and back. SearchFragment swaps in a fresh
        // TagSearchFragment each time, which would otherwise wipe a fragment-scoped ViewModel.
        viewModel = new ViewModelProvider(requireParentFragment()).get(TagViewModel.class);

        TextInputLayout inputLayout = view.findViewById(R.id.tagInputLayout);
        tagInput = view.findViewById(R.id.tagInput);
        suggestionChips = view.findViewById(R.id.suggestionChipGroup);
        selectedChips = view.findViewById(R.id.selectedChipGroup);
        RecyclerView recycler = view.findViewById(R.id.resultsRecycler);

        // Results list. Favorite and copy go straight to the ViewModel.
        // NOTE: assumes an adapter taking (onFavoriteClick, onCopyClick); adjust to match yours.
        ImageResultAdapter adapter = new ImageResultAdapter(
                viewModel::toggleFavorite,
                viewModel::copyImage,
                viewModel::saveImage);
        recycler.setAdapter(adapter);

        // The view is new but the ViewModel may remember an old filter; start clean.
        // (On rotation the restored EditText text re-fires the watcher below, so it still syncs.)
        viewModel.setTagFilter("");

        // Live filtering while typing
        tagInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setTagFilter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Search fires from the end icon or the keyboard's search key
        inputLayout.setEndIconOnClickListener(v -> runSearch());
        tagInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch();
                return true;
            }
            return false;
        });

        // Observe state from the backend
        viewModel.getSuggestions().observe(getViewLifecycleOwner(),
                tags -> showChips(suggestionChips, tags, false));
        viewModel.getSelectedTags().observe(getViewLifecycleOwner(),
                tags -> showChips(selectedChips, tags, true));
        viewModel.getImages().observe(getViewLifecycleOwner(), list ->
                adapter.submitList(list, () -> {
                    // runs after the adapter has applied the new list
                    if (scrollToTopAfterSearch) {
                        recycler.scrollToPosition(0);
                        scrollToTopAfterSearch = false;
                    }
                }));

        // Save result is a one-shot Event too
        viewModel.getSaveResult().observe(getViewLifecycleOwner(), event -> {
            Boolean ok = event.getContentIfNotHandled();
            if (ok == null) return;
            Toast.makeText(requireContext(),
                    ok ? "Saved to Pictures/PurrfectReactions" : "Couldn't save image",
                    Toast.LENGTH_SHORT).show();
        });

        // Copy result is a one-shot Event, so rotation / tab switches won't re-toast
        viewModel.getCopyResult().observe(getViewLifecycleOwner(), event -> {
            Boolean ok = event.getContentIfNotHandled();
            if (ok == null) return;
            Toast.makeText(requireContext(),
                    ok ? "Copied!" : "Couldn't copy image",
                    Toast.LENGTH_SHORT).show();
        });
    }

    private void runSearch() {
        scrollToTopAfterSearch = true;
        viewModel.searchSelectedTags();
        hideKeyboard();
    }

    // Rebuilds a chip group. Suggestion chips add a tag when tapped; selected chips
    // show an X that removes the tag.
    private void showChips(ChipGroup group, List<String> tags, boolean removable) {
        group.removeAllViews();
        for (String tag : tags) {
            Chip chip = new Chip(requireContext());
            chip.setText(tag);
            if (removable) {
                chip.setCloseIconVisible(true);
                chip.setOnCloseIconClickListener(v -> viewModel.removeTag(tag));
            } else {
                chip.setOnClickListener(v -> {
                    viewModel.addTag(tag);
                    tagInput.setText(""); // clears the filter so suggestions reset
                });
            }
            group.addView(chip);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(tagInput.getWindowToken(), 0);
        tagInput.clearFocus();
    }
}