package com.example.smartscanner.view;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.SearchView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartscanner.R;
import com.example.smartscanner.model.ScanResult;
import com.example.smartscanner.viewmodel.ScanHistoryViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class ScanHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ScanHistoryViewModel viewModel;
    private ScanHistoryAdapter adapter;

    private SearchView searchView;
    private Spinner spinnerFilter;

    private List<ScanResult> allScans = new ArrayList<>(); // All results (unfiltered)

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_history);

        recyclerView = findViewById(R.id.recyclerViewHistory);
        searchView = findViewById(R.id.searchView);
        spinnerFilter = findViewById(R.id.spinnerFilter);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new ScanHistoryAdapter();
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(ScanHistoryViewModel.class);
        viewModel.getAllResults().observe(this, scanResults -> {
            allScans = scanResults;
            applyFilters(); // Filter results based on current UI input
            if (scanResults.isEmpty()) {
                Toast.makeText(this, getString(R.string.no_history), Toast.LENGTH_SHORT).show();
            }
        });

        adapter.setOnItemClickListener(scanResult -> {
            Toast.makeText(this, getString(R.string.clicked_prefix, scanResult.getContent()), Toast.LENGTH_SHORT).show();
            // TODO: Add detail view if needed
        });

        // ** Add long click listener for editing title/tag **
        adapter.setOnItemLongClickListener(this::showEditTitleDialog);

        setupSearchView();
        setupSpinner();

        // Swipe to delete
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(RecyclerView recyclerView,
                                  RecyclerView.ViewHolder viewHolder,
                                  RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                ScanResult item = adapter.getScanAt(pos);

                new AlertDialog.Builder(ScanHistoryActivity.this)
                        .setTitle(R.string.dialog_confirm_title)
                        .setMessage(R.string.dialog_confirm_message)
                        .setPositiveButton(R.string.delete, (dlg, which) -> {
                            viewModel.delete(item);
                            Toast.makeText(ScanHistoryActivity.this, R.string.toast_deleted, Toast.LENGTH_SHORT).show();
                            Snackbar.make(recyclerView, R.string.snackbar_deleted, Snackbar.LENGTH_LONG)
                                    .setAction(R.string.undo, v -> viewModel.insert(item))
                                    .show();
                        })
                        .setNegativeButton(R.string.cancel, (dlg, which) -> adapter.notifyItemChanged(pos))
                        .setCancelable(false)
                        .show();
            }
        }).attachToRecyclerView(recyclerView);
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                applyFilters();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                applyFilters();
                return true;
            }
        });
    }

    private void setupSpinner() {
        String[] types = {"ALL", "URL", "TEXT", "CONTACT", "PRODUCT"};
        android.widget.ArrayAdapter<String> spinnerAdapter = new android.widget.ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, types);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(spinnerAdapter);

        spinnerFilter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void applyFilters() {
        String query = searchView.getQuery() != null ? searchView.getQuery().toString().toLowerCase().trim() : "";
        String typeFilter = spinnerFilter.getSelectedItem().toString();

        List<ScanResult> filtered = new ArrayList<>();
        for (ScanResult result : allScans) {
            boolean matchesQuery = result.getTitle().toLowerCase().contains(query)
                    || result.getContent().toLowerCase().contains(query);

            boolean matchesType = typeFilter.equals("ALL")
                    || result.getType().name().equalsIgnoreCase(typeFilter);

            if (matchesQuery && matchesType) {
                filtered.add(result);
            }
        }

        adapter.setScanList(filtered);
    }

    private void showEditTitleDialog(ScanResult scanResult) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(scanResult.getTitle());

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.edit_title))
                .setView(input)
                .setPositiveButton(getString(R.string.save), (dialog, which) -> {
                    String newTitle = input.getText().toString().trim();
                    if (!newTitle.isEmpty()) {
                        scanResult.setTitle(newTitle);
                        viewModel.update(scanResult);
                        Toast.makeText(this, getString(R.string.title_updated), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, getString(R.string.title_empty_warning), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }
}
