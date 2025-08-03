package com.smartscanner.tasks;

import android.content.Context;
import android.os.AsyncTask;
import android.widget.ProgressBar;
import android.widget.Toast;

/**
 * Base class for database operations using AsyncTask
 * @param <Params> Type of the parameters sent to the task
 * @param <Result> Type of the result of the background computation
 */
public abstract class BaseDatabaseTask<Params, Progress, Result> extends AsyncTask<Params, Progress, Result> {
    protected final Context context;
    protected final ProgressBar progressBar;
    protected Exception exception;

    public BaseDatabaseTask(Context context, ProgressBar progressBar) {
        this.context = context.getApplicationContext();
        this.progressBar = progressBar;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        if (progressBar != null) {
            progressBar.setVisibility(android.view.View.VISIBLE);
        }
    }

    @Override
    protected void onPostExecute(Result result) {
        super.onPostExecute(result);
        if (progressBar != null) {
            progressBar.setVisibility(android.view.View.GONE);
        }
        
        if (exception != null) {
            showError(exception.getMessage());
        } else {
            onSuccess(result);
        }
    }

    protected void showError(String message) {
        if (context != null) {
            Toast.makeText(context, 
                "Error: " + (message != null ? message : "Unknown error"), 
                Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Called when the background computation finishes successfully
     * @param result The result of the background computation
     */
    protected abstract void onSuccess(Result result);
}
