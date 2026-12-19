package com.ijma.finditcampus;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Shared list behavior for the public dashboard and My Reports tab.
public abstract class ItemListFragment extends Fragment {
    private FirebaseRepository repository;
    private ItemAdapter adapter;
    private final ArrayList<Item> allItems = new ArrayList<>();
    private EditText search;
    private Spinner type, category;
    private TextView empty;

    protected abstract boolean isMyReports();

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle state) {
        View view = inflater.inflate(R.layout.fragment_items, parent, false);
        repository = new FirebaseRepository();
        search = view.findViewById(R.id.editSearch);
        type = view.findViewById(R.id.spinnerTypeFilter);
        category = view.findViewById(R.id.spinnerCategoryFilter);
        empty = view.findViewById(R.id.textEmptyItems);
        TextView heading = view.findViewById(R.id.textListHeading);
        heading.setText(isMyReports() ? "Your reports" : "Lost something? Found something?");
        RecyclerView list = view.findViewById(R.id.recyclerItems);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ItemAdapter(requireContext(), new ArrayList<>());
        list.setAdapter(adapter);
        if (isMyReports()) adapter.setDeleteAction(this::confirmDelete);

        view.findViewById(R.id.buttonReportItem).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ReportItemActivity.class)));
        view.findViewById(R.id.buttonApplyFilters).setOnClickListener(v -> filter());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        return view;
    }

    @Override public void onStart() {
        super.onStart();
        FirebaseRepository.ItemsCallback callback = new FirebaseRepository.ItemsCallback() {
            @Override public void onItemsLoaded(List<Item> items) {
                allItems.clear();
                allItems.addAll(items);
                filter();
            }
            @Override public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), "Could not load reports: " + message,
                        Toast.LENGTH_LONG).show();
            }
        };
        if (isMyReports()) repository.listenForMyItems(callback);
        else repository.listenForAllItems(callback);
    }

    @Override public void onStop() {
        super.onStop();
        if (repository != null) repository.removeItemListener();
    }

    private void confirmDelete(Item item) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete \"" + item.getName() + "\"?")
                .setMessage("This permanently removes the post and its photos for everyone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> repository.deleteItem(item.getFirestoreId(),
                        (ok, message) -> {
                            if (isAdded()) Toast.makeText(requireContext(),
                                    ok ? "Post deleted." : "Could not delete: " + message,
                                    Toast.LENGTH_LONG).show();
                        }))
                .show();
    }

    private void filter() {
        if (adapter == null || search == null || type.getSelectedItem() == null
                || category.getSelectedItem() == null) return;
        String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        String chosenType = type.getSelectedItem().toString();
        String chosenCategory = category.getSelectedItem().toString();
        ArrayList<Item> result = new ArrayList<>();
        for (Item item : allItems) {
            boolean matchesText = lower(item.getName()).contains(query)
                    || lower(item.getLocation()).contains(query)
                    || lower(item.getDescription()).contains(query);
            boolean matchesType = chosenType.equalsIgnoreCase("All")
                    || lower(item.getType()).equals(chosenType.toLowerCase(Locale.ROOT));
            boolean matchesCategory = chosenCategory.equalsIgnoreCase("All")
                    || lower(item.getCategory()).equals(chosenCategory.toLowerCase(Locale.ROOT));
            boolean statusAllowed = isMyReports()
                    || !"Resolved".equalsIgnoreCase(item.getStatus());
            if (matchesText && matchesType && matchesCategory && statusAllowed) result.add(item);
        }
        adapter.updateItems(result);
        empty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(isMyReports() ? "You have not reported any items yet."
                : "No open reports match. Try another search or filter.");
    }

    private String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
