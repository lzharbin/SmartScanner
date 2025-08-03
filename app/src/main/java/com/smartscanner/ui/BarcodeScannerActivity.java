package com.smartscanner.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.util.Log;
import android.util.Rational;
import android.util.Size;
import android.view.Surface;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.common.InputImage;
import com.smartscanner.R;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.tasks.InsertScanTask;
import com.smartscanner.utils.BarcodeUtils;
import com.smartscanner.utils.CategoryUtils;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BarcodeScannerActivity extends AppCompatActivity {
    private static final String TAG = "BarcodeScanner";
    private static final int PERMISSIONS_REQUEST_CODE = 10;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.CAMERA
    };

    private PreviewView viewFinder;
    private ImageView scanFrame;
    private TextView scanInstructions;
    private FloatingActionButton flashButton;
    private FloatingActionButton closeButton;
    private View scanResultLayout;
    private TextView scanResultText;
    private MaterialButton saveScanButton;
    private MaterialButton scanAgainButton;
    private ProgressBar progressBar;

    private ExecutorService cameraExecutor;
    private ProcessCameraProvider cameraProvider;
    private Camera camera;
    private boolean isFlashOn = false;
    private String lastScannedBarcode = "";
    private Barcode currentBarcode = null;
    private BarcodeScanner barcodeScanner;

    @Override
    @ExperimentalGetImage
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barcode_scanner);

        // Initialize camera executor FIRST (required for camera operations)
        cameraExecutor = Executors.newSingleThreadExecutor();
        
        // Initialize views
        initializeViews();
        
        // Set up click listeners
        setupClickListeners();
        
        // Initialize barcode scanner
        initializeBarcodeScanner();
        
        // Request camera permissions and start camera automatically
        if (allPermissionsGranted()) {
            Log.d(TAG, "Camera permissions granted, starting camera automatically");
            startCamera();
        } else {
            Log.d(TAG, "Requesting camera permissions");
            ActivityCompat.requestPermissions(
                    this, REQUIRED_PERMISSIONS, PERMISSIONS_REQUEST_CODE);
        }
    }

    private void initializeViews() {
        viewFinder = findViewById(R.id.viewFinder);
        scanFrame = findViewById(R.id.scanFrame);
        scanInstructions = findViewById(R.id.scanInstructions);
        flashButton = findViewById(R.id.flashButton);
        closeButton = findViewById(R.id.closeButton);
        scanResultLayout = findViewById(R.id.scanResultLayout);
        scanResultText = findViewById(R.id.scanResultText);
        saveScanButton = findViewById(R.id.saveScanButton);
        scanAgainButton = findViewById(R.id.scanAgainButton);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupClickListeners() {
        // Close button
        closeButton.setOnClickListener(v -> finish());
        
        // Flash toggle
        flashButton.setOnClickListener(v -> toggleFlash());
        
        // Save scan
        saveScanButton.setOnClickListener(v -> saveScan());
        
        // Scan again
        scanAgainButton.setOnClickListener(v -> resetScanner());
    }

    private void initializeBarcodeScanner() {
        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                        Barcode.FORMAT_QR_CODE,
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_CODE_39,
                        Barcode.FORMAT_CODE_93,
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_ITF,
                        Barcode.FORMAT_CODABAR,
                        Barcode.FORMAT_PDF417,
                        Barcode.FORMAT_AZTEC,
                        Barcode.FORMAT_DATA_MATRIX)
                .enableAllPotentialBarcodes()
                .build();
                
        barcodeScanner = BarcodeScanning.getClient(options);
    }

    @ExperimentalGetImage
    private void startCamera() {
        Log.d(TAG, "Starting camera initialization...");
        Toast.makeText(this, "startCamera() called", Toast.LENGTH_SHORT).show();
        
        if (cameraExecutor == null) {
            Log.e(TAG, "Camera executor is null! Cannot start camera.");
            return;
        }
        
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = 
                ProcessCameraProvider.getInstance(this);
                
        cameraProviderFuture.addListener(() -> {
            try {
                Log.d(TAG, "Camera provider obtained, binding preview...");
                cameraProvider = cameraProviderFuture.get();
                bindPreview(cameraProvider);
                Log.d(TAG, "Camera started successfully");
                runOnUiThread(() -> Toast.makeText(this, "Camera started successfully", Toast.LENGTH_SHORT).show());
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error initializing camera", e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Camera initialization failed: " + e.getMessage(), 
                            Toast.LENGTH_LONG).show();
                });
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @ExperimentalGetImage
    private void bindPreview(@NonNull ProcessCameraProvider cameraProvider) {
        // Create a preview use case
        Preview preview = new Preview.Builder().build();
        
        // Set up the view finder use case to display camera preview
        preview.setSurfaceProvider(viewFinder.getSurfaceProvider());
        
        // Set up the image analysis use case for barcode scanning
        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setTargetResolution(new Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
                
        // Set up the image analyzer
        imageAnalysis.setAnalyzer(cameraExecutor, this::analyzeImage);
        
        // Select back camera as default
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .build();
                
        try {
            // Unbind use cases before rebinding
            cameraProvider.unbindAll();
            
            // Bind use cases to lifecycle
            camera = cameraProvider.bindToLifecycle(
                    (LifecycleOwner) this,
                    cameraSelector,
                    preview,
                    imageAnalysis
            );
            
            // Update flash button state
            updateFlashButton();
            
        } catch (Exception e) {
            Log.e(TAG, "Use case binding failed", e);
        }
    }

    @ExperimentalGetImage
    private void analyzeImage(ImageProxy imageProxy) {
        if (imageProxy == null || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }
        
        // Skip processing if we already have a result
        if (scanResultLayout.getVisibility() == View.VISIBLE) {
            imageProxy.close();
            return;
        }
        
        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(), 
                imageProxy.getImageInfo().getRotationDegrees()
        );
        
        barcodeScanner.process(image)
                .addOnSuccessListener(barcodes -> {
                    if (!barcodes.isEmpty()) {
                        for (Barcode barcode : barcodes) {
                            String rawValue = barcode.getRawValue();
                            if (rawValue != null && !rawValue.isEmpty()) {
                                // Process the first valid barcode
                                processBarcode(barcode);
                                break;
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Barcode scanning failed", e);
                })
                .addOnCompleteListener(task -> imageProxy.close());
    }

    private void processBarcode(Barcode barcode) {
        // Show and animate the progress bar while processing
        runOnUiThread(() -> {
            progressBar.setAlpha(0f);
            progressBar.setVisibility(View.VISIBLE);
            progressBar.animate()
                .alpha(1f)
                .setDuration(250)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
        });
        String rawValue = barcode.getRawValue();
        if (rawValue == null || rawValue.isEmpty()) {
            return;
        }
        
        // Skip if we already processed this barcode
        if (rawValue.equals(lastScannedBarcode)) {
            return;
        }
        
        // Update the current barcode
        currentBarcode = barcode;
        lastScannedBarcode = rawValue;
        
        // Update UI on the main thread
        runOnUiThread(() -> {
            try {
                // Show the scan result
                String formattedResult = formatBarcodeResult(barcode);
                scanResultText.setText(formattedResult);
                scanResultLayout.setVisibility(View.VISIBLE);
                // Hide and animate out the progress bar when done
                progressBar.animate()
                    .alpha(0f)
                    .setDuration(200)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .withEndAction(() -> progressBar.setVisibility(View.GONE))
                    .start();
                
                // Hide the scan frame and instructions
                scanFrame.setVisibility(View.INVISIBLE);
                scanInstructions.setVisibility(View.INVISIBLE);
                
                // Auto-save option could be added here if desired
                // if (autoSaveEnabled) { saveScan(); }
                
            } catch (Exception e) {
                Log.e(TAG, "Error processing barcode", e);
                Toast.makeText(BarcodeScannerActivity.this, 
                    R.string.scan_failed, Toast.LENGTH_SHORT).show();
                resetScanner();
            }
        });
    }
    
    private String formatBarcodeResult(Barcode barcode) {
        StringBuilder result = new StringBuilder();
        
        // Add the raw value
        result.append(getString(R.string.scan_result)).append("\n\n");
        result.append(BarcodeUtils.formatBarcodeValue(barcode));
        
        return result.toString();
    }
    
    /**
     * Toggles the camera flash on/off
     */
    private void toggleFlash() {
        if (camera == null) return;
        isFlashOn = !isFlashOn;
        camera.getCameraControl().enableTorch(isFlashOn);
        updateFlashButton();
    }
    
    /**
     * Resets the scanner to its initial state, allowing a new scan to be performed.
     * This clears the current scan result and shows the scan frame again.
     */
    private void resetScanner() {
        // Reset the current barcode and last scanned value
        currentBarcode = null;
        lastScannedBarcode = "";
        
        // Reset the UI on the main thread
        runOnUiThread(() -> {
            scanResultText.setText("");
            scanResultLayout.setVisibility(View.GONE);
            scanFrame.setVisibility(View.VISIBLE);
            scanInstructions.setVisibility(View.VISIBLE);
            progressBar.setVisibility(View.GONE);
        });
    }
    
    /**
     * Updates the flash button icon based on the current flash state
     */
    private void updateFlashButton() {
        if (camera == null) return;
        
        boolean hasFlash = camera.getCameraInfo().getTorchState().getValue() != null;
        flashButton.setVisibility(hasFlash ? View.VISIBLE : View.GONE);
        flashButton.setImageResource(isFlashOn ? R.drawable.ic_flash_on : R.drawable.ic_flash_off);
    }
    
    private void saveScan() {
        if (lastScannedBarcode.isEmpty() || currentBarcode == null) {
            Toast.makeText(this, R.string.no_barcode_detected, Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show progress
        progressBar.setVisibility(View.VISIBLE);
        
        // Create a new scan history item
        ScanHistory scan = new ScanHistory();
        
        // Generate a descriptive title based on barcode content
        String title = BarcodeUtils.generateScanTitle(currentBarcode);
        scan.setTitle(title);
        
        // Format the content with detailed barcode information
        String content = BarcodeUtils.formatBarcodeValue(currentBarcode);
        scan.setContent(content);
        
        // Set barcode format/type
        String format = BarcodeUtils.getBarcodeType(currentBarcode.getFormat());
        scan.setFormat(format);
        
        // Set the raw barcode value as extra data
        scan.setExtraData(String.format("{\"raw_value\":\"%s\"}", 
                currentBarcode.getRawValue().replace("\"", "\\\"")));
        
        // Set metadata
        scan.setType(ScanHistory.TYPE_BARCODE);
        scan.setTimestamp(System.currentTimeMillis());
        scan.setCategory(CategoryUtils.detectCategory(scan.getContent()));
        scan.setLastUpdated(System.currentTimeMillis());
        scan.setSynced(false);
        
        // Save to database in background
        new InsertScanTask(this, new InsertScanTask.InsertScanListener() {
            @Override
            public void onScanInserted(Long id) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    if (id != -1) {
                        // Show success message
                        String message = getString(R.string.scan_saved);
                        if (title.length() > 20) {
                            message = String.format("%s: %s...", 
                                getString(R.string.scan_saved), 
                                title.substring(0, 17));
                        } else {
                            message = String.format("%s: %s", 
                                getString(R.string.scan_saved), 
                                title);
                        }
                        
                        Toast.makeText(BarcodeScannerActivity.this, 
                            message, Toast.LENGTH_SHORT).show();
                        
                        // Navigate to ScanViewActivity for the newly created scan
                        Intent viewIntent = new Intent(BarcodeScannerActivity.this, ScanViewActivity.class);
                        viewIntent.putExtra(ScanViewActivity.EXTRA_SCAN_ID, id.intValue());
                        startActivity(viewIntent);
                        
                        // Return the result and finish
                        Intent resultIntent = new Intent();
                        resultIntent.putExtra("scan_id", id);
                        resultIntent.putExtra("scan_title", title);
                        setResult(RESULT_OK, resultIntent);
                        finish();
                    } else {
                        Toast.makeText(BarcodeScannerActivity.this, 
                            R.string.scan_save_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).execute(scan);
    }
    

    
    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != 
                    PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        if (barcodeScanner != null) {
            barcodeScanner.close();
        }
    }
}
