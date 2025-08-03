package com.smartscanner.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import android.os.AsyncTask;

import com.smartscanner.db.ScanHistory;
import com.smartscanner.repository.ScanRepository;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ScanDetailViewModel extends AndroidViewModel {
    private final ScanRepository repository;
    private final MutableLiveData<ScanHistory> scan = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saveResult = new MutableLiveData<>();

    public ScanDetailViewModel(@NonNull Application application, ScanRepository repository) {
        super(application);
        this.repository = repository;
    }

    public LiveData<ScanHistory> getScan() {
        return scan;
    }

    public LiveData<Boolean> getSaveResult() {
        return saveResult;
    }

    public void loadScanById(int id) {
        new AsyncTask<Integer, Void, ScanHistory>() {
            @Override
            protected ScanHistory doInBackground(Integer... params) {
                return repository.getScanById(params[0]);
            }
            @Override
            protected void onPostExecute(ScanHistory result) {
                scan.setValue(result);
            }
        }.execute(id);
    }

    public void insertScan(ScanHistory scanHistory) {
        new AsyncTask<ScanHistory, Void, Boolean>() {
            @Override
            protected Boolean doInBackground(ScanHistory... params) {
                try {
                    repository.insert(params[0]);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }
            @Override
            protected void onPostExecute(Boolean result) {
                saveResult.setValue(result);
            }
        }.execute(scanHistory);
    }

    public void updateScan(ScanHistory scanHistory) {
        new AsyncTask<ScanHistory, Void, Boolean>() {
            @Override
            protected Boolean doInBackground(ScanHistory... params) {
                try {
                    repository.update(params[0]);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }
            @Override
            protected void onPostExecute(Boolean result) {
                saveResult.setValue(result);
            }
        }.execute(scanHistory);
    }

    public void deleteScan(int id) {
        new AsyncTask<Integer, Void, Void>() {
            @Override
            protected Void doInBackground(Integer... params) {
                try {
                    ScanHistory scanToDelete = repository.getScanById(params[0]);
                    if (scanToDelete != null) {
                        repository.delete(scanToDelete);
                    }
                } catch (Exception e) {
                    // Handle error if needed
                }
                return null;
            }
        }.execute(id);
    }
}
