package com.smartscanner.repository;

import android.app.Application;
import android.os.AsyncTask;

import androidx.lifecycle.LiveData;

import com.smartscanner.db.AppDatabase;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.db.ScanHistoryDao;
import com.smartscanner.tasks.DeleteScanTask;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ScanRepository {
    private final ScanHistoryDao scanHistoryDao;
    private final LiveData<List<ScanHistory>> allScans;

    public ScanRepository(Application application) {
        AppDatabase database = AppDatabase.getInstance(application);
        scanHistoryDao = database.scanHistoryDao();
        allScans = scanHistoryDao.getAll();
    }

    public void insert(ScanHistory scan) {
        new AsyncTask<ScanHistory, Void, Void>() {
            @Override
            protected Void doInBackground(ScanHistory... params) {
                scanHistoryDao.insert(params[0]);
                return null;
            }
        }.execute(scan);
    }

    public void update(ScanHistory scan) {
        new AsyncTask<ScanHistory, Void, Void>() {
            @Override
            protected Void doInBackground(ScanHistory... params) {
                scanHistoryDao.update(params[0]);
                return null;
            }
        }.execute(scan);
    }

    public void delete(ScanHistory scan) {
        new AsyncTask<ScanHistory, Void, Void>() {
            @Override
            protected Void doInBackground(ScanHistory... params) {
                scanHistoryDao.delete(params[0]);
                return null;
            }
        }.execute(scan);
    }

    public void deleteAll() {
        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... params) {
                scanHistoryDao.deleteAll();
                return null;
            }
        }.execute();
    }

    public LiveData<List<ScanHistory>> getAllScans() {
        return allScans;
    }

    // HomeFragment: Get most recent N scans
    public LiveData<List<ScanHistory>> getRecentScans(int limit) {
        return scanHistoryDao.getRecentScans(limit);
    }

    // HomeFragment: Get total scan count
    public LiveData<Integer> getTotalScanCount() {
        return scanHistoryDao.getTotalScanCount();
    }

    // HomeFragment: Get unique code type count
    public LiveData<Integer> getUniqueCodeTypeCount() {
        return scanHistoryDao.getUniqueCodeTypeCount();
    }

    public ScanHistory getScanById(int id) {
        try {
            return scanHistoryDao.getScanById(id);
        } catch (Exception e) {
            return null;
        }
    }

    public void insertScan(String value, String category, String title) {
        ScanHistory scan = new ScanHistory(
            value,
            category,
            title != null ? title : category + " Scan",
            "UNKNOWN", // format
            "", // tags
            "", // notes
            "", // extraData
            System.currentTimeMillis()
        );
        insert(scan);
    }
}
