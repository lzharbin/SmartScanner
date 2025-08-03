package com.smartscanner.tasks;

import android.content.Context;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.google.android.material.snackbar.Snackbar;
import com.smartscanner.R;
import com.smartscanner.db.AppDatabase;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.model.ScanResult;
import com.smartscanner.ui.adapter.HistoryAdapter;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.ArrayList;

/**
 * AsyncTask to delete a scan from the database
 */
public class DeleteScanTask extends BaseDatabaseTask<ScanResult, Void, Boolean> {
    private final WeakReference<HistoryAdapter> adapterReference;
    private final int position;
    private ScanResult deletedScan;

    public DeleteScanTask(Context context, ProgressBar progressBar, HistoryAdapter adapter, int position) {
        super(context, progressBar);
        this.adapterReference = new WeakReference<>(adapter);
        this.position = position;
    }

    @Override
    protected Boolean doInBackground(ScanResult... scanResults) {
        try {
            if (scanResults.length > 0) {
                deletedScan = scanResults[0];
                // Convert ScanResult to ScanHistory for database operation
                ScanHistory scanHistory = new ScanHistory();
                scanHistory.setId(Long.parseLong(deletedScan.getId()));
                AppDatabase.getInstance(context).scanHistoryDao().delete(scanHistory);
                return true;
            }
            return false;
        } catch (Exception e) {
            exception = e;
            return false;
        }
    }

    @Override
    protected void onSuccess(Boolean success) {
        HistoryAdapter adapter = adapterReference.get();
        if (adapter != null) {
            if (success) {
                // Remove item from adapter's list
                List<ScanResult> currentList = new ArrayList<>(adapter.getCurrentList());
                if (position < currentList.size()) {
                    currentList.remove(position);
                    adapter.submitList(currentList);
                }
                showUndoSnackbar(adapter, deletedScan, position);
            } else {
                showError("Failed to delete scan");
            }
        }
    }

    private void showUndoSnackbar(HistoryAdapter adapter, ScanResult deletedScan, int position) {
        if (context instanceof android.app.Activity) {
            android.view.View rootView = ((android.app.Activity) context).findViewById(android.R.id.content);
            if (rootView != null) {
                Snackbar.make(rootView, R.string.scan_deleted, Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo, v -> {
                        // Reinsert the item at its original position
                        List<ScanResult> currentList = new ArrayList<>(adapter.getCurrentList());
                        currentList.add(position, deletedScan);
                        adapter.submitList(currentList);
                        
                        // Convert ScanResult back to ScanHistory for database insertion
                        ScanHistory scanHistory = new ScanHistory();
                        scanHistory.setId(Long.parseLong(deletedScan.getId()));
                        scanHistory.setTitle(deletedScan.getTitle());
                        scanHistory.setValue(deletedScan.getContent());
                        scanHistory.setCategory(deletedScan.getType()); // Use type as category
                        scanHistory.setFormat(deletedScan.getType());
                        scanHistory.setTimestamp(deletedScan.getCreatedAt().getTime());
                        
                        // Reinsert into database
                        new InsertScanTask(context, null).execute(scanHistory);
                    })
                    .show();
            }
        }
    }
}
