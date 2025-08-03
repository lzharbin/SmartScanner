package com.smartscanner;

import android.app.Application;
import android.content.Context;
import android.util.Log;


import com.smartscanner.db.AppDatabase;
import com.smartscanner.util.CategoryManager;

import com.smartscanner.util.LanguageHelper;

/**
 * Main application class for SmartScanner.
 * Initializes application-wide components and provides global context.
 */
public class SmartScannerApp extends Application {
    private static final String TAG = "SmartScannerApp";
    private static SmartScannerApp instance;
    private static Context appContext;
    private static AppDatabase database;

    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize static instance and context
        instance = this;
        appContext = getApplicationContext();
        
        // Initialize Room database
        database = AppDatabase.getInstance(this);
        
        // Initialize CategoryManager with application context
        CategoryManager.DefaultCategory.initialize(appContext);
        
        // Initialize default language
        LanguageHelper.setLocale(this);
    }
    

    
    /**
     * Get the application instance
     */
    public static synchronized SmartScannerApp getInstance() {
        return instance;
    }
    
    /**
     * Get the application context
     */
    public static Context getAppContext() {
        return appContext;
    }
    
    /**
     * Get the application's database instance
     */
    public static AppDatabase getDatabase() {
        return database;
    }
    
    @Override
    public void onTerminate() {
        // Close database connections when app is terminated
        if (database != null && database.isOpen()) {
            database.close();
        }
        super.onTerminate();
    }
}
