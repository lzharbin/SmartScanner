package com.smartscanner.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.util.Log;

/**
 * Utility class for network-related operations.
 */
public class NetworkUtils {
    private static final String TAG = "NetworkUtils";
    
    /**
     * Check if there is an active network connection.
     * @param context The application context
     * @return true if there is an active network connection, false otherwise
     */
    public static boolean isNetworkAvailable(Context context) {
        if (context == null) {
            return false;
        }
        
        ConnectivityManager connectivityManager = (ConnectivityManager) 
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
                
        if (connectivityManager == null) {
            Log.e(TAG, "ConnectivityManager is null");
            return false;
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // For Android 6.0 (Marshmallow) and above
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) {
                return false;
            }
            
            NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
            return capabilities != null && 
                   (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        } else {
            // For older Android versions
            NetworkInfo activeNetwork = connectivityManager.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
        }
    }
    
    /**
     * Check if the device is connected to a metered network (e.g., mobile data).
     * @param context The application context
     * @return true if connected to a metered network, false otherwise
     */
    public static boolean isMeteredNetwork(Context context) {
        if (context == null) {
            return false;
        }
        
        ConnectivityManager connectivityManager = (ConnectivityManager) 
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
                
        if (connectivityManager == null) {
            return false;
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) {
                return false;
            }
            
            NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
            return capabilities != null && 
                   (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    connectivityManager.isActiveNetworkMetered());
        } else {
            // For older versions, we can only check the network type
            NetworkInfo activeNetwork = connectivityManager.getActiveNetworkInfo();
            return activeNetwork != null && 
                   activeNetwork.isConnected() &&
                   activeNetwork.getType() == ConnectivityManager.TYPE_MOBILE;
        }
    }
    
    /**
     * Check if the device is connected to WiFi.
     * @param context The application context
     * @return true if connected to WiFi, false otherwise
     */
    public static boolean isWifiConnected(Context context) {
        if (context == null) {
            return false;
        }
        
        ConnectivityManager connectivityManager = (ConnectivityManager) 
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
                
        if (connectivityManager == null) {
            return false;
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) {
                return false;
            }
            
            NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
            return capabilities != null && 
                   capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        } else {
            NetworkInfo activeNetwork = connectivityManager.getActiveNetworkInfo();
            return activeNetwork != null && 
                   activeNetwork.isConnected() &&
                   activeNetwork.getType() == ConnectivityManager.TYPE_WIFI;
        }
    }
    
    /**
     * Register a network callback to listen for network changes.
     * @param context The application context
     * @param callback The callback to be called when network status changes
     */
    public static void registerNetworkCallback(Context context, NetworkCallback callback) {
        if (context == null || callback == null) {
            return;
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ConnectivityManager connectivityManager = (ConnectivityManager) 
                    context.getSystemService(Context.CONNECTIVITY_SERVICE);
                    
            if (connectivityManager != null) {
                connectivityManager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(Network network) {
                        callback.onNetworkAvailable(true);
                    }
                    
                    @Override
                    public void onLost(Network network) {
                        callback.onNetworkAvailable(false);
                    }
                });
            }
        } else {
            // For older versions, we can't register a callback
            boolean isConnected = isNetworkAvailable(context);
            callback.onNetworkAvailable(isConnected);
        }
    }
    
    /**
     * Callback interface for network status changes.
     */
    public interface NetworkCallback {
        /**
         * Called when the network status changes.
         * @param isAvailable true if network is available, false otherwise
         */
        void onNetworkAvailable(boolean isAvailable);
    }
}
