package com.smartscanner.tasks;

import android.content.Context;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.smartscanner.db.AppDatabase;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.model.ScanResult;
import com.smartscanner.ui.adapter.HistoryAdapter;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * AsyncTask to load scan history from the database
 */
public class LoadScansTask extends BaseDatabaseTask<Void, Void, List<ScanHistory>> {
    private final WeakReference<HistoryAdapter> adapterReference;

    public LoadScansTask(Context context, ProgressBar progressBar, HistoryAdapter adapter) {
        super(context, progressBar);
        this.adapterReference = new WeakReference<>(adapter);
    }

    @Override
    protected List<ScanHistory> doInBackground(Void... voids) {
        try {
            return AppDatabase.getInstance(context).scanHistoryDao().getAllScanHistory();
        } catch (Exception e) {
            exception = e;
            return null;
        }
    }

    @Override
    protected void onSuccess(List<ScanHistory> scanHistoryList) {
        HistoryAdapter adapter = adapterReference.get();
        if (adapter != null && scanHistoryList != null) {
            // Convert ScanHistory objects to ScanResult objects
            List<ScanResult> scanResults = new ArrayList<>();
            for (ScanHistory scanHistory : scanHistoryList) {
                ScanResult scanResult = new ScanResult();
                scanResult.setId(String.valueOf(scanHistory.getId()));
                scanResult.setTitle(scanHistory.getTitle());
                scanResult.setContent(scanHistory.getValue());
                scanResult.setType(scanHistory.getFormat());
                scanResult.setCreatedAt(new Date(scanHistory.getTimestamp()));
                scanResults.add(scanResult);
            }
            
            adapter.submitList(scanResults);
            
            if (scanResults.isEmpty()) {
                showMessage("No scan history found");
            }
        }
    }

    private void showMessage(String message) {
        if (context != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        }
    }
}
