package com.smartscanner.tasks;

import android.content.Context;
import android.os.AsyncTask;
import android.widget.Toast;

import com.smartscanner.R;
import com.smartscanner.db.AppDatabase;
import com.smartscanner.db.ScanHistory;

import java.lang.ref.WeakReference;

/**
 * AsyncTask to insert a new scan into the database
 */
public class InsertScanTask extends AsyncTask<ScanHistory, Void, Long> {
    private final WeakReference<Context> contextRef;
    private final InsertScanListener listener;
    private Exception exception;

    public InsertScanTask(Context context, InsertScanListener listener) {
        this.contextRef = new WeakReference<>(context);
        this.listener = listener;
    }

    @Override
    protected Long doInBackground(ScanHistory... scanHistories) {
        try {
            Context context = contextRef.get();
            if (context != null && scanHistories.length > 0) {
                return AppDatabase.getInstance(context).scanHistoryDao().insert(scanHistories[0]);
            }
            return -1L;
        } catch (Exception e) {
            exception = e;
            return -1L;
        }
    }

    @Override
    protected void onPostExecute(Long result) {
        if (listener != null) {
            listener.onScanInserted(result);
        }
        
        // Show toast message
        Context context = contextRef.get();
        if (context != null) {
            String message = result > 0 
                    ? context.getString(R.string.scan_saved)
                    : context.getString(R.string.scan_save_failed);
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Listener interface for scan insertion events
     */
    public interface InsertScanListener {
        /**
         * Called when a scan has been inserted into the database
         * @param id The ID of the inserted scan, or -1 if insertion failed
         */
        void onScanInserted(Long id);
    }
}
