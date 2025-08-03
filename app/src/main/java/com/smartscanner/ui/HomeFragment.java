package com.smartscanner.ui;

import android.os.Bundle;
import android.content.Intent;
import com.smartscanner.ui.BarcodeScannerActivity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.smartscanner.R;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.smartscanner.repository.ScanRepository;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.ui.adapter.HistoryAdapter;
import com.smartscanner.model.ScanResult;
import java.util.ArrayList;
import java.util.List;
import android.widget.TextView;
import android.widget.ProgressBar;

public class HomeFragment extends Fragment {
    
    private MaterialButton btnScan;
    private MaterialButton btnScanNow;
    private View layoutEmptyState;
    private RecyclerView recyclerRecentScans;
    private TextView textViewAll;
    private TextView statTotalScans;
    private TextView statUniqueCodes;
    private ProgressBar progressBar;
    private HistoryAdapter recentAdapter;
    private ScanRepository scanRepository;
    private static final int RECENT_SCAN_LIMIT = 5;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home_new, container, false);
        
        // Initialize views
        btnScan = view.findViewById(R.id.btn_scan);
        btnScanNow = view.findViewById(R.id.btn_scan_now);
        layoutEmptyState = view.findViewById(R.id.layout_empty_state);
        recyclerRecentScans = view.findViewById(R.id.recycler_recent_scans);
        textViewAll = view.findViewById(R.id.text_view_all);
        statTotalScans = view.findViewById(R.id.stat_total_scans);
        statUniqueCodes = view.findViewById(R.id.stat_unique_codes);
        progressBar = view.findViewById(R.id.progress_bar);

        // Set click listeners
        btnScan.setOnClickListener(v -> startScan());
        btnScanNow.setOnClickListener(v -> startScan());
        textViewAll.setOnClickListener(v -> openHistory());

        // Initialize repository and adapter
        scanRepository = new ScanRepository(requireActivity().getApplication());
        recentAdapter = new HistoryAdapter(getContext(), new HistoryAdapter.OnScanItemClickListener() {
            @Override
            public void onScanItemClick(ScanResult scanResult) {
                // Launch ScanViewActivity with scan details
                Intent intent = new Intent(requireContext(), ScanViewActivity.class);
                try {
                    // Convert String ID to int for ScanViewActivity
                    int scanId = Integer.parseInt(scanResult.getId());
                    intent.putExtra(ScanViewActivity.EXTRA_SCAN_ID, scanId);
                    startActivity(intent);
                } catch (NumberFormatException e) {
                    // Fallback: show error message if ID parsing fails
                    Toast.makeText(getContext(), "Invalid scan data", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onScanItemMoreClick(ScanResult scanResult, View view) {
                // Show the same menu as in HistoryFragment
                androidx.appcompat.widget.PopupMenu popup = new androidx.appcompat.widget.PopupMenu(requireContext(), view);
                popup.getMenuInflater().inflate(R.menu.menu_scan_item, popup.getMenu());

                // Only show Copy if content is a valid URL
                String content = scanResult.getContent();
                boolean isLink = content != null && android.util.Patterns.WEB_URL.matcher(content).matches();
                if (!isLink) {
                    popup.getMenu().findItem(R.id.action_copy).setVisible(false);
                }

                popup.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == R.id.action_delete) {
                        // Show a toast instead of deleting, since Home only previews
                        Toast.makeText(requireContext(), R.string.delete_from_history, Toast.LENGTH_SHORT).show();
                        return true;
                    } else if (item.getItemId() == R.id.action_share) {
                        String shareText = String.format("%s: %s\n%s",
                                scanResult.getType(),
                                scanResult.getTitle(),
                                scanResult.getContent());
                        Intent shareIntent = new Intent(Intent.ACTION_SEND);
                        shareIntent.setType("text/plain");
                        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Scan Result");
                        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                        startActivity(Intent.createChooser(shareIntent, "Share scan via"));
                        return true;
                    } else if (item.getItemId() == R.id.action_copy && isLink) {
                        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                        android.content.ClipData clip = android.content.ClipData.newPlainText("Scan Link", content);
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(requireContext(), R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show();
                        return true;
                    }
                    return false;
                });
                popup.show();
            }
        });
        
        // Set up RecyclerView
        recyclerRecentScans.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerRecentScans.setAdapter(recentAdapter);
        // Set layout animation for item appearance
        android.view.animation.LayoutAnimationController controller = android.view.animation.AnimationUtils.loadLayoutAnimation(requireContext(), R.anim.slide_in_bottom_layout);
        recyclerRecentScans.setLayoutAnimation(controller);
        
        // Load data
        observeStatsAndRecentScans();
        
        return view;
    }
    
    private void startScan() {
        if (getActivity() != null) {
            Intent intent = new Intent(getActivity(), BarcodeScannerActivity.class);
            startActivity(intent);
        }
    }
    
    private void showEmptyState(boolean show) {
        if (layoutEmptyState != null) {
            layoutEmptyState.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (recyclerRecentScans != null) {
            recyclerRecentScans.setVisibility(show ? View.GONE : View.VISIBLE);
        }
    }

    private void observeStatsAndRecentScans() {
        // Observe total scan count
        scanRepository.getTotalScanCount().observe(getViewLifecycleOwner(), new Observer<Integer>() {
            @Override
            public void onChanged(Integer count) {
                if (statTotalScans != null) {
                    statTotalScans.setText(String.valueOf(count != null ? count : 0));
                }
            }
        });
        // Observe unique code type count
        scanRepository.getUniqueCodeTypeCount().observe(getViewLifecycleOwner(), new Observer<Integer>() {
            @Override
            public void onChanged(Integer count) {
                if (statUniqueCodes != null) {
                    statUniqueCodes.setText(String.valueOf(count != null ? count : 0));
                }
            }
        });
        // Observe recent scans
        scanRepository.getRecentScans(RECENT_SCAN_LIMIT).observe(getViewLifecycleOwner(), new Observer<List<ScanHistory>>() {
            @Override
            public void onChanged(List<ScanHistory> scanHistories) {
                List<ScanResult> results = new ArrayList<>();
                if (scanHistories != null) {
                    for (ScanHistory history : scanHistories) {
                        ScanResult result = new ScanResult();
                        result.setId(String.valueOf(history.getId()));
                        result.setTitle(history.getTitle());
                        result.setContent(history.getValue());
                        result.setType(history.getFormat());
                        result.setFavorite(history.isFavorite());
                        results.add(result);
                    }
                }
                recentAdapter.submitList(results);
                showEmptyState(results.isEmpty());
            }
        });
    }

    private void openHistory() {
        // Open full history (navigate to HistoryFragment or Activity)
        // Example: ((MainActivity)getActivity()).navigateToHistory();
        Toast.makeText(getContext(), "Show all history", Toast.LENGTH_SHORT).show();
    }

    private void openScanDetail(ScanResult scanResult) {
        // Open scan detail screen (implement navigation as needed)
        Toast.makeText(getContext(), "Scan: " + scanResult.getTitle(), Toast.LENGTH_SHORT).show();
    }
}

