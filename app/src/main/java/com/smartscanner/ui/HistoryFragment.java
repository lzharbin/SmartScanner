package com.smartscanner.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.search.SearchBar;
import com.google.android.material.snackbar.Snackbar;
import com.smartscanner.R;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.model.ScanResult;
import com.smartscanner.repository.ScanRepository;
import com.smartscanner.ui.adapter.HistoryAdapter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.search.SearchBar;
import com.smartscanner.R;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.repository.ScanRepository;
import com.smartscanner.ui.adapter.HistoryAdapter;
import com.smartscanner.util.DateUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class HistoryFragment extends Fragment implements HistoryAdapter.OnScanItemClickListener {
    @Override
    public void onScanItemClick(ScanResult scanResult) {
        // Launch ScanViewActivity with the scan ID
        try {
            int scanId = Integer.parseInt(scanResult.getId());
            Intent intent = new Intent(requireContext(), ScanViewActivity.class);
            intent.putExtra(ScanViewActivity.EXTRA_SCAN_ID, scanId);
            startActivity(intent);
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Invalid scan data", Toast.LENGTH_SHORT).show();
        }
    }
    private HistoryAdapter adapter;
    private String currentFilter = "all";
    private com.smartscanner.util.CategoryManager categoryManager;
    private String currentQuery = "";
    
    // UI Components
    private com.google.android.material.textfield.TextInputLayout searchBar;
    private ChipGroup chipGroup;
    private RecyclerView recyclerView;
    private View emptyStateView;
    private View progressBar;
    
    // Repository and data
    private ScanRepository scanRepository;
    private List<ScanResult> allScans = new ArrayList<>();

    /**
     * Helper to ensure only the given view is visible among recyclerView, emptyStateView, and progressBar.
     */
    private void showOnly(View visibleView) {
        if (recyclerView != null) recyclerView.setVisibility(visibleView == recyclerView ? View.VISIBLE : View.GONE);
        if (emptyStateView != null) emptyStateView.setVisibility(visibleView == emptyStateView ? View.VISIBLE : View.GONE);
        if (progressBar != null) progressBar.setVisibility(visibleView == progressBar ? View.VISIBLE : View.GONE);
    }
    private Handler searchHandler = new Handler(Looper.getMainLooper());
    private static final int SEARCH_DELAY_MS = 300; // 300ms delay for search debouncing

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);
        
        // Set up toolbar
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        activity.setSupportActionBar(view.findViewById(R.id.toolbar));
        
        // Initialize repository
        scanRepository = new ScanRepository(requireActivity().getApplication());
        
        // Initialize views
        searchBar = view.findViewById(R.id.search_bar);
        chipGroup = view.findViewById(R.id.chip_group);
        recyclerView = view.findViewById(R.id.recycler_view);
        emptyStateView = view.findViewById(R.id.empty_state_view);
        progressBar = view.findViewById(R.id.progress_bar);

        // Initialize CategoryManager
        categoryManager = new com.smartscanner.util.CategoryManager(requireContext());

        // Dynamically populate chipGroup with categories
        chipGroup.removeAllViews();
        // Add 'All' chip
        Chip allChip = new Chip(requireContext());
        allChip.setText(getString(R.string.all));
        allChip.setCheckable(true);
        allChip.setChecked(true);
        chipGroup.addView(allChip);
        // Add chips for each category
        List<String> categories = categoryManager.getAllCategories();
        for (String category : categories) {
            Chip chip = new Chip(requireContext());
            chip.setText(category);
            chip.setCheckable(true);
            chipGroup.addView(chip);
        }
        // Set single selection mode
        chipGroup.setSingleSelection(true);
        // Set listener for chip selection
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int checkedId = checkedIds.get(0);
                Chip chip = group.findViewById(checkedId);
                if (chip != null) {
                    String selected = chip.getText().toString();
                    if (selected.equalsIgnoreCase(getString(R.string.all))) {
                        currentFilter = "all";
                    } else {
                        currentFilter = selected;
                    }
                    filterScans();
                }
            }
        });
        
        // Set up RecyclerView
        adapter = new HistoryAdapter(requireContext(), this);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        // Set layout animation for item appearance
        android.view.animation.LayoutAnimationController controller = android.view.animation.AnimationUtils.loadLayoutAnimation(requireContext(), R.anim.slide_in_bottom_layout);
        recyclerView.setLayoutAnimation(controller);
        
        // Set up search
        searchBar.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            // Handle search focus changes if needed
        });
        
        // Set up search text change listener with debouncing
        // Get the EditText from the TextInputLayout
        com.google.android.material.textfield.TextInputEditText searchEditText = 
            (com.google.android.material.textfield.TextInputEditText) searchBar.getEditText();
        if (searchEditText != null) {
            searchEditText.addTextChangedListener(new TextWatcher() {
            private Runnable searchRunnable;
            
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Remove any pending search runnables
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                
                // Create a new runnable for the search
                searchRunnable = () -> {
                    String query = s.toString().trim().toLowerCase();
                    if (!currentQuery.equals(query)) {
                        currentQuery = query;
                        filterScans();
                    }
                };
                
                // Post the search with a delay
                searchHandler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {}
            });
        }
        
        // Set up filter chips
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int checkedId = checkedIds.get(0);
                Chip chip = group.findViewById(checkedId);
                if (chip != null) {
                    currentFilter = chip.getText().toString().toLowerCase();
                    filterScans();
                }
            }
        });
        
        // Set up FAB
        // FAB removed - using bottom navigation for scanning instead
        /*
        view.findViewById(R.id.fab_scan).setOnClickListener(v -> {
            // TODO: Navigate to barcode scanner (navigation graph not implemented yet)
            Toast.makeText(getContext(), "Scanner feature - Navigation to be implemented", Toast.LENGTH_SHORT).show();
        });
        */
        
        // Load data
        loadHistory();
        
        return view;
    }
    
    @Override
    public void onStart() {
        super.onStart();
        // Refresh data when fragment becomes visible
        loadHistory();
    }

    private void loadHistory() {
        // Show loading state
        showLoading(true);
        
        // Load from database
        scanRepository.getAllScans().observe(getViewLifecycleOwner(), scanHistoryList -> {
            showLoading(false);
            
            if (scanHistoryList == null || scanHistoryList.isEmpty()) {
                showEmptyState(true, getString(R.string.no_scans_found));
                adapter.submitList(new ArrayList<>());
                return;
            }
            
            // Convert to ScanResult list for the adapter
            synchronized (allScans) {
                allScans.clear();
                for (ScanHistory history : scanHistoryList) {
                    ScanResult result = new ScanResult();
                    result.setId(String.valueOf(history.getId()));
                    result.setType(history.getCategory());
                    result.setTitle(history.getTitle());
                    result.setContent(history.getValue());
                    result.setCreatedAt(new Date(history.getTimestamp()));
                    allScans.add(result);
                }
            }
            
            // Apply filters and update UI
            filterScans();
        });
    }
    
    private void showDeleteConfirmationDialog(ScanResult result) {
        new AlertDialog.Builder(requireContext())
            .setTitle("Delete Scan")
            .setMessage("Are you sure you want to delete this scan?")
            .setPositiveButton(android.R.string.yes, (dialog, which) -> deleteScan(result))
            .setNegativeButton(android.R.string.no, null)
            .show();
    }
    
    private void deleteScan(ScanResult result) {
        // Find the scan in the database and delete it
        new Thread(() -> {
            ScanHistory scanToDelete = scanRepository.getScanById(Integer.parseInt(result.getId()));
            if (scanToDelete != null) {
                scanRepository.delete(scanToDelete);
                requireActivity().runOnUiThread(() -> 
                    Snackbar.make(requireView(), "Scan deleted", Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> {
                            // Undo delete
                            scanRepository.insert(scanToDelete);
                        })
                        .show()
                );
            }
        }).start();
    }
    
    private void filterScans() {
        if (allScans == null || allScans.isEmpty()) {
            showEmptyState(true, getString(R.string.no_scans_found));
            adapter.submitList(new ArrayList<>());
            return;
        }
        
        // Filter on a background thread to keep the UI responsive
        new Thread(() -> {
            List<ScanResult> snapshot;
            synchronized (allScans) {
                snapshot = new ArrayList<>(allScans);
            }
            List<ScanResult> filtered = new ArrayList<>();
            
            for (ScanResult result : snapshot) {
                // Normalize strings for case-insensitive comparison
                String type = result.getType() != null ? result.getType().toLowerCase() : "";
                String title = result.getTitle() != null ? result.getTitle().toLowerCase() : "";
                String content = result.getContent() != null ? result.getContent().toLowerCase() : "";
                
                // Apply category filter
                boolean matchesCategory = currentFilter.equals("all") || 
                                        type.contains(currentFilter.toLowerCase());
                
                // Apply search query if not empty
                boolean matchesQuery = currentQuery.isEmpty() ||
                                     title.contains(currentQuery) ||
                                     content.contains(currentQuery);
                
                if (matchesCategory && matchesQuery) {
                    filtered.add(result);
                }
            }
            
            // Update UI on the main thread
            requireActivity().runOnUiThread(() -> {
                if (filtered.isEmpty()) {
                    String message = !currentQuery.isEmpty() ?
                        getString(R.string.no_results_for_query, currentQuery) :
                        getString(R.string.no_scans_found);
                    showEmptyState(true, message);
                } else {
                    showEmptyState(false, "");
                }
                adapter.submitList(filtered);
                if (recyclerView != null) {
                    recyclerView.smoothScrollToPosition(0);
                }
            });
        }).start();
    }
    
    private void showLoading(boolean isLoading) {
        showOnly(isLoading ? progressBar : recyclerView);
    }

    private void showEmptyState(boolean show, String message) {
        if (emptyStateView != null) {
            TextView emptyMessageView = emptyStateView.findViewById(R.id.empty_state_message);
            if (emptyMessageView != null && message != null && !message.isEmpty()) {
                emptyMessageView.setText(message);
            }
        }
        showOnly(show ? emptyStateView : recyclerView);
    }

    private void ensureRecyclerViewVisible() {
        if (recyclerView != null) {
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    @Override
    public void onScanItemMoreClick(ScanResult scanResult, View view) {
        PopupMenu popup = new PopupMenu(requireContext(), view);
        popup.getMenuInflater().inflate(R.menu.menu_scan_item, popup.getMenu());

        // Only show Copy if content is a valid URL
        String content = scanResult.getContent();
        boolean isLink = content != null && android.util.Patterns.WEB_URL.matcher(content).matches();
        if (!isLink) {
            popup.getMenu().findItem(R.id.action_copy).setVisible(false);
        }

        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete) {
                showDeleteConfirmationDialog(scanResult);
                return true;
            } else if (item.getItemId() == R.id.action_share) {
                shareScan(scanResult);
                return true;
            } else if (item.getItemId() == R.id.action_copy && isLink) {
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip = android.content.ClipData.newPlainText("Scan Link", content);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(requireContext(), R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        popup.show();
    }
    
    private void shareScan(ScanResult result) {
        String shareText = String.format("%s: %s\n%s", 
            result.getType(), 
            result.getTitle(), 
            result.getContent());
            
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Scan Result");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, "Share scan via"));
    }
}

