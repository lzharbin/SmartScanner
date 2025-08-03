package com.smartscanner.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.concurrent.TimeUnit;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.smartscanner.R;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.repository.ScanRepository;
import com.smartscanner.util.CategoryManager;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class BarcodeScannerFragment extends Fragment {
    private PreviewView previewView;
    private Button scanButton;
    private TextView scanResultTextView;
    private TextView scanCategoryTextView;
    private ExecutorService cameraExecutor;
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private int currentRetryAttempt = 0;
    private boolean isScanning = false;
    private long lastScanTime = 0;
    private static final long SCAN_COOLDOWN_MS = 2000; // 2 seconds between scans
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ScanRepository scanRepository;

    @Nullable
    @androidx.camera.core.ExperimentalGetImage
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_barcode_scanner, container, false);
        previewView = view.findViewById(R.id.previewView);
        scanButton = view.findViewById(R.id.button_start_barcode_scan);
        scanResultTextView = view.findViewById(R.id.text_scan_result);
        scanCategoryTextView = view.findViewById(R.id.text_scan_category);
        cameraExecutor = Executors.newSingleThreadExecutor();

        // Initialize repository
        scanRepository = new ScanRepository(requireActivity().getApplication());

        // Initialize permission launcher
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        startCamera();
                        scanButton.setVisibility(View.GONE); // Hide button when camera is active
                    } else {
                        Toast.makeText(requireContext(), "Camera permission is required", Toast.LENGTH_SHORT).show();
                        scanButton.setVisibility(View.VISIBLE); // Show button if permission denied
                    }
                }
        );

        // Check for camera permission when view is created
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
            scanButton.setVisibility(View.GONE); // Hide button if we have permission
        } else {
            scanButton.setVisibility(View.VISIBLE); // Show button to request permission
        }

        scanButton.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                startCamera();
                scanButton.setVisibility(View.GONE);
            } else {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        return view;
    }

    @androidx.camera.core.ExperimentalGetImage
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext());
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                // Create a separate executor for image analysis
                ExecutorService imageAnalysisExecutor = Executors.newSingleThreadExecutor();
                imageAnalysis.setAnalyzer(imageAnalysisExecutor, this::analyzeImage);

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(getViewLifecycleOwner(), cameraSelector, preview, imageAnalysis);
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                isScanning = true;
            } catch (ExecutionException | InterruptedException e) {
                Log.e("BarcodeScanner", "Error starting camera", e);
                // Notify user of the error
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(), "Error starting camera: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
                }
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    @androidx.camera.core.ExperimentalGetImage
    private void analyzeImage(ImageProxy imageProxy) {
        if (!isScanning) {
            imageProxy.close();
            return;
        }

        // Apply cooldown to prevent rapid multiple scans
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastScanTime < SCAN_COOLDOWN_MS) {
            imageProxy.close();
            return;
        }

        android.media.Image mediaImage = imageProxy.getImage();
        if (mediaImage == null) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
        BarcodeScanner scanner = BarcodeScanning.getClient();

        scanner.process(image)
            .addOnSuccessListener(barcodes -> {
                if (!isAdded()) return;

                if (barcodes.isEmpty()) {
                    handleNoBarcodeDetected();
                    return;
                }

                Barcode barcode = barcodes.get(0);
                String value = barcode.getDisplayValue();
                if (value == null || value.trim().isEmpty()) {
                    handleInvalidBarcode();
                    return;
                }

                // Reset retry counter on successful detection
                currentRetryAttempt = 0;
                lastScanTime = currentTime;

                // Process the valid barcode
                processDetectedBarcode(barcode, value);
            })
            .addOnFailureListener(e -> {
                if (!isAdded()) return;
                handleScanError(e);
            })
            .addOnCompleteListener(task -> imageProxy.close());
    }

    private void processDetectedBarcode(Barcode barcode, String value) {
        String category = getBarcodeCategory(barcode);
        String title = String.format(Locale.getDefault(), "%s %tF %tT",
            category, System.currentTimeMillis(), System.currentTimeMillis());

        // Save to database
        scanRepository.insertScan(value, category, title);

        // Update UI and navigate
        requireActivity().runOnUiThread(() -> {
            showScanResult(value, category);
            navigateToScanDetail(value, category, title);
        });
    }

    private void showScanResult(String value, String category) {
        scanResultTextView.setText(value);
        scanCategoryTextView.setText(category);
        scanCategoryTextView.setVisibility(View.VISIBLE);

        // Show success feedback
        Toast.makeText(requireContext(),
             getString(R.string.scan_success, value, category),
            Toast.LENGTH_SHORT).show();
    }

    private void handleNoBarcodeDetected() {
        if (currentRetryAttempt < MAX_RETRY_ATTEMPTS) {
            currentRetryAttempt++;
            return;
        }

        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;

            new AlertDialog.Builder(requireContext())
                .setTitle(R.string.no_barcode_detected)
                .setMessage(R.string.no_barcode_detected_message)
                .setPositiveButton(R.string.retry, (dialog, which) -> {
                    currentRetryAttempt = 0;
                    isScanning = true;
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    isScanning = false;
                    scanButton.setVisibility(View.VISIBLE);
                })
                .setOnDismissListener(dialog -> isScanning = false)
                .show();
        });
    }

    private void handleInvalidBarcode() {
        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;

            Toast.makeText(requireContext(),
                R.string.invalid_barcode,
                Toast.LENGTH_SHORT).show();

            if (currentRetryAttempt < MAX_RETRY_ATTEMPTS) {
                currentRetryAttempt++;
            } else {
                isScanning = false;
                scanButton.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleScanError(Throwable error) {
        Log.e("BarcodeScanner", "Error scanning barcode", error);

        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;

            String errorMessage = getString(R.string.scan_error, error.getMessage());
            new AlertDialog.Builder(requireContext())
                .setTitle(R.string.scan_error_title)
                .setMessage(errorMessage)
                .setPositiveButton(R.string.retry, (dialog, which) -> {
                    currentRetryAttempt = 0;
                    isScanning = true;
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    isScanning = false;
                    scanButton.setVisibility(View.VISIBLE);
                })
                .setOnDismissListener(dialog -> isScanning = false)
                .show();
        });
    }

    private String getBarcodeCategory(Barcode barcode) {
        // Use CategoryManager for consistent categorization
        CategoryManager categoryManager = new CategoryManager(requireContext());

        // First, try to determine category based on barcode type
        String category;
        switch (barcode.getValueType()) {
            case Barcode.TYPE_URL:
                category = "URL";
                break;
            case Barcode.TYPE_EMAIL:
                category = "Email";
                break;
            case Barcode.TYPE_PHONE:
                category = "Contact";
                break;
            case Barcode.TYPE_CONTACT_INFO:
                category = "Contact";
                break;
            case Barcode.TYPE_WIFI:
                category = "WiFi";
                break;
            case Barcode.TYPE_GEO:
                category = "Location";
                break;
            case Barcode.TYPE_CALENDAR_EVENT:
                category = "Event";
                break;
            case Barcode.TYPE_DRIVER_LICENSE:
                category = "ID";
                break;
            case Barcode.TYPE_PRODUCT:
                category = "Product";
                break;
            case Barcode.TYPE_TEXT:
                String text = barcode.getDisplayValue();
                if (text != null) {
                    // Use content-based detection for text barcodes
                    category = categoryManager.detectCategory(text);
                } else {
                    category = "Text";
                }
                break;
            default:
                category = "Other";
        }

        // Return the display name for consistent formatting
        return categoryManager.getDisplayNameForCategory(category);
    }

    private void navigateToScanDetail(String value, String category, String title) {
        // Pass scan result to detail fragment for editing/saving
        Bundle args = new Bundle();
        args.putString("scan_value", value);
        args.putString("scan_category", category);
        args.putString("scan_title", title);

        ScanDetailFragment detailFragment = new ScanDetailFragment();
        detailFragment.setArguments(args);

        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, detailFragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onPause() {
        super.onPause();
        isScanning = false;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Reset scanning state when coming back to the fragment
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            isScanning = true;
            scanButton.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        isScanning = false;
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
            try {
                if (!cameraExecutor.awaitTermination(500, TimeUnit.MILLISECONDS)) {
                    cameraExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                cameraExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    // Removed redundant inner ScanResult class - using shared model.ScanResult instead
}

