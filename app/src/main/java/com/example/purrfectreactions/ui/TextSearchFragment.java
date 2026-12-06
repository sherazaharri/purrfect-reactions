package com.example.purrfectreactions.ui;

import android.content.Context;
import android.os.Bundle;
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
import com.example.purrfectreactions.viewmodel.TextViewModel;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class TextSearchFragment extends Fragment {

    private TextViewModel viewModel;
    private TextInputEditText messageInput;

    // Set when a search is fired; the next results scroll the list back to the top.
    // (Favorite toggles also update the list, and must NOT scroll.)
    private boolean scrollToTopAfterSearch = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_text_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Scoped to the parent (SearchFragment) so the last query and its results survive
        // switching to the Tag tab and back (SearchFragment creates a new child each switch).
        viewModel = new ViewModelProvider(requireParentFragment()).get(TextViewModel.class);

        TextInputLayout inputLayout = view.findViewById(R.id.messageInputLayout);
        messageInput = view.findViewById(R.id.messageInput);
        RecyclerView recycler = view.findViewById(R.id.resultsRecycler);

        // Put the last query back so the box matches the results being shown
        // (on rotation the restored EditText state simply sets the same text again)
        String last = viewModel.getLastMessage();
        if (!last.isEmpty()) messageInput.setText(last);

        // Results list. Favorite and copy go straight to the ViewModel.
        // NOTE: assumes an adapter taking (onFavoriteClick, onCopyClick); adjust to match yours.
        ImageResultAdapter adapter = new ImageResultAdapter(
                viewModel::toggleFavorite,
                viewModel::copyImage,
                viewModel::saveImage);
        recycler.setAdapter(adapter);

        // Search fires from the end icon or ENTER / the keyboard's search key
        inputLayout.setEndIconOnClickListener(v -> runSearch());
        messageInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch();
                return true;
            }
            return false;
        });

        // Observe state from the backend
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
        String message = messageInput.getText() == null ? "" : messageInput.getText().toString();
        if (message.trim().isEmpty()) return; // blank searches do nothing, so don't arm the scroll
        scrollToTopAfterSearch = true;
        viewModel.search(message);
        hideKeyboard();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
        messageInput.clearFocus();
    }
}