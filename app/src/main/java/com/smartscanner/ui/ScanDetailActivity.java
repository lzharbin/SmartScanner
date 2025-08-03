package com.smartscanner.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.smartscanner.R;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.repository.ScanRepository;
import com.smartscanner.util.CategoryManager;
import com.smartscanner.viewmodel.ScanDetailViewModel;
import com.smartscanner.viewmodel.ScanDetailViewModelFactory;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ScanDetailActivity extends AppCompatActivity {
    public static final String EXTRA_SCAN_ID = "extra_scan_id";
    public static final String EXTRA_SCAN_VALUE = "extra_scan_value";
    public static final String EXTRA_SCAN_CATEGORY = "extra_scan_category";
    
    private ScanDetailViewModel viewModel;
    private TextInputEditText etTitle, etTags, etNotes;
    private AutoCompleteTextView actvCategory;
    private TextView tvScanType, tvScanValue, tvScanDate;
    private ImageView ivScanTypeIcon;
    private MaterialButton btnSave;
    private int scanId = -1; // -1 indicates a new scan
    private boolean isEditMode = false;
    
    private CategoryManager categoryManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply Material fade transition for activity enter/exit
        getWindow().setEnterTransition(new com.google.android.material.transition.platform.MaterialFade());
        getWindow().setExitTransition(new com.google.android.material.transition.platform.MaterialFade());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_detail);
        
        // Initialize CategoryManager
        categoryManager = new CategoryManager(this);
        
        // Initialize ViewModel
        ScanRepository repository = new ScanRepository(getApplication());
        ScanDetailViewModelFactory factory = new ScanDetailViewModelFactory(getApplication(), repository);
        viewModel = new ViewModelProvider(this, factory).get(ScanDetailViewModel.class);
        
        setupViews();
        setupToolbar();
        setupCategoryDropdown();
        setupClickListeners();
        
        // Check if we're editing an existing scan or creating a new one
        Intent intent = getIntent();
        if (intent.hasExtra(EXTRA_SCAN_ID)) {
            // Editing existing scan
            scanId = intent.getIntExtra(EXTRA_SCAN_ID, -1);
            if (scanId != -1) {
                loadScanDetails(scanId);
                isEditMode = true;
            }
        } else if (intent.hasExtra(EXTRA_SCAN_VALUE)) {
            // New scan from scanner
            String value = intent.getStringExtra(EXTRA_SCAN_VALUE);
            String category = intent.getStringExtra(EXTRA_SCAN_CATEGORY);
            setupNewScan(value, category);
        } else {
            // Invalid state - close activity
            finish();
        }
        
        // Observe scan data changes
        observeViewModel();
    }
    
    private void setupViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        
        // Enable back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Initialize views
        etTitle = findViewById(R.id.etTitle);
        etTags = findViewById(R.id.etTags);
        etNotes = findViewById(R.id.etNotes);
        actvCategory = findViewById(R.id.actvCategory);
        tvScanType = findViewById(R.id.tvScanType);
        tvScanValue = findViewById(R.id.tvScanValue);
        tvScanDate = findViewById(R.id.tvScanDate);
        ivScanTypeIcon = findViewById(R.id.ivScanTypeIcon);
        btnSave = findViewById(R.id.btnSave);
    }
    
    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupCategoryDropdown() {
        // Get all available categories
        List<String> allCategories = categoryManager.getAllCategories();
        
        // Create adapter with custom layout for dropdown items with icons
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
            this, 
            R.layout.item_category_dropdown, 
            allCategories
        ) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                String categoryName = getItem(position);
                
                // Set text
                textView.setText(categoryName);
                
                // Set icon
                int iconResId = categoryManager.getIconForCategory(categoryName);
                textView.setCompoundDrawablesWithIntrinsicBounds(
                    iconResId, 0, 0, 0
                );
                textView.setCompoundDrawablePadding(16);
                
                return view;
            }
            
            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                return getView(position, convertView, parent);
            }
        };
        
        // Set adapter to AutoCompleteTextView
        actvCategory.setAdapter(adapter);
        
        // Add "Add Custom Category" item at the end
        actvCategory.setOnItemClickListener((parent, view, position, id) -> {
            String selectedItem = parent.getItemAtPosition(position).toString();
            if (selectedItem.equals(getString(R.string.add_custom_category))) {
                showAddCategoryDialog();
            }
        });
    }
    
    private void showAddCategoryDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Category");
        
        // Create EditText for category name input
        final EditText input = new EditText(this);
        input.setHint("Enter category name");
        builder.setView(input);
        
        builder.setPositiveButton("Add", (dialog, which) -> {
            String categoryName = input.getText().toString().trim();
            if (!categoryName.isEmpty()) {
                // Add the new category to the dropdown
                if (categoryManager.addCustomCategory(categoryName)) {
                    // Update the dropdown with the new category
                    setupCategoryDropdown();
                    // Select the new category
                    actvCategory.setText(categoryName, false);
                }
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }
    
    private void setupClickListeners() {
        // Save button
        btnSave.setOnClickListener(v -> saveScan());
        
        // Share FAB
        // FAB removed from layout
        // findViewById(R.id.fabShare).setOnClickListener(v -> shareScan());
    }
    
    private void loadScanDetails(int id) {
        viewModel.loadScanById(id);
    }
    
    private void setupNewScan(String value, String category) {
        // Auto-detect category if not provided
        String detectedCategory = category != null ? category : categoryManager.detectCategory(value);
        String displayCategory = categoryManager.getDisplayNameForCategory(detectedCategory);
        
        // Set default values for new scan
        tvScanValue.setText(value);
        tvScanType.setText(displayCategory);
        
        // Set default title
        String defaultTitle = String.format("%s %s", displayCategory, 
            new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date()));
        etTitle.setText(defaultTitle);
        
        // Set category in dropdown
        actvCategory.setText(displayCategory, false);
        
        // Set appropriate icon based on category
        setCategoryIcon(displayCategory);
    }
    
    private void observeViewModel() {
        viewModel.getScan().observe(this, scan -> {
            if (scan != null) {
                // Update UI with scan details
                etTitle.setText(scan.getTitle());
                etTags.setText(scan.getTags());
                etNotes.setText(scan.getNotes());
                tvScanValue.setText(scan.getValue());
                tvScanType.setText(scan.getCategory());
                actvCategory.setText(scan.getCategory(), false);
                
                // Format date
                String formattedDate = new SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", 
                    Locale.getDefault()).format(new Date(scan.getTimestamp()));
                tvScanDate.setText(String.format("Scanned on %s", formattedDate));
                
                // Set appropriate icon
                setCategoryIcon(scan.getCategory());
            }
        });
        
        viewModel.getSaveResult().observe(this, success -> {
            if (success) {
                Toast.makeText(this, "Scan saved successfully", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "Failed to save scan", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void setCategoryIcon(String categoryName) {
        int iconResId = categoryManager.getIconForCategory(categoryName);
        ivScanTypeIcon.setImageResource(iconResId);
    }
    
    private void saveScan() {
        String title = etTitle.getText().toString().trim();
        String category = actvCategory.getText().toString().trim();
        String value = tvScanValue.getText().toString().trim();
        String tags = etTags.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();
        
        // Basic validation
        if (title.isEmpty()) {
            etTitle.setError("Title is required");
            return;
        }
        
        if (category.isEmpty()) {
            actvCategory.setError("Category is required");
            return;
        }
        
        // Create or update scan
        ScanHistory scan = new ScanHistory(
            value,
            category,
            title,
            "QR_CODE", // format - default to QR_CODE
            tags,
            notes,
            "", // extraData - empty for now
            System.currentTimeMillis()
        );
        
        // If editing, set the ID
        if (isEditMode) {
            scan.setId(scanId);
            viewModel.updateScan(scan);
        } else {
            viewModel.insertScan(scan);
        }
    }
    
    private void shareScan() {
        String title = etTitle.getText().toString();
        String value = tvScanValue.getText().toString();
        String category = actvCategory.getText().toString();
        
        String shareText = String.format("%s\n%s: %s\n\nShared from Smart Scanner App", 
            title, category, value);
            
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        
        startActivity(Intent.createChooser(shareIntent, "Share scan via"));
    }
    
    private void showDeleteConfirmation() {
        new MaterialAlertDialogBuilder(this)
            .setTitle("Delete Scan")
            .setMessage("Are you sure you want to delete this scan?")
            .setPositiveButton("Delete", (dialog, which) -> deleteScan())
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void deleteScan() {
        if (scanId != -1) {
            viewModel.deleteScan(scanId);
            setResult(RESULT_OK);
            finish();
        }
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_scan_detail, menu);
        // Hide delete option for new scans
        menu.findItem(R.id.action_delete).setVisible(isEditMode);
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.action_delete) {
            showDeleteConfirmation();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }
}
