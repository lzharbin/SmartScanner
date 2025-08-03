package com.smartscanner.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.smartscanner.R;
import com.smartscanner.db.ScanHistory;
import com.smartscanner.repository.ScanRepository;
import com.smartscanner.util.CategoryManager;
import com.smartscanner.viewmodel.ScanDetailViewModel;
import com.smartscanner.viewmodel.ScanDetailViewModelFactory;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Activity for displaying scan details in a read-only format.
 * Users can view all scan information and navigate to edit mode if needed.
 */
public class ScanViewActivity extends AppCompatActivity {
    
    public static final String EXTRA_SCAN_ID = "extra_scan_id";
    
    private ScanDetailViewModel viewModel;
    private TextView tvScanValue, tvScanType, tvScanDate, tvScanTitle, tvScanTags, tvScanNotes, tvScanCategory;
    private ImageView ivScanTypeIcon;
    private MaterialButton btnEdit, btnShare, btnDelete;
    private int scanId = -1;
    private ScanHistory currentScan;
    private CategoryManager categoryManager;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply Material fade transition for activity enter/exit
        getWindow().setEnterTransition(new com.google.android.material.transition.platform.MaterialFade());
        getWindow().setExitTransition(new com.google.android.material.transition.platform.MaterialFade());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_view);
        
        // Initialize category manager
        categoryManager = new CategoryManager(this);
        
        // Setup views and toolbar
        setupViews();
        setupToolbar();
        setupClickListeners();
        
        // Initialize ViewModel
        ScanRepository repository = new ScanRepository(getApplication());
        ScanDetailViewModelFactory factory = new ScanDetailViewModelFactory(getApplication(), repository);
        viewModel = new ViewModelProvider(this, factory).get(ScanDetailViewModel.class);
        
        // Get scan ID from intent
        Intent intent = getIntent();
        if (intent.hasExtra(EXTRA_SCAN_ID)) {
            scanId = intent.getIntExtra(EXTRA_SCAN_ID, -1);
            if (scanId != -1) {
                loadScanDetails(scanId);
            }
        } else {
            // Invalid state - close activity
            Toast.makeText(this, "Invalid scan data", Toast.LENGTH_SHORT).show();
            finish();
        }
        
        // Observe scan data changes
        observeViewModel();
    }
    
    private void setupViews() {
        tvScanValue = findViewById(R.id.tv_scan_value);
        tvScanType = findViewById(R.id.tv_scan_type);
        tvScanDate = findViewById(R.id.tv_scan_date);
        tvScanTitle = findViewById(R.id.tv_scan_title);
        tvScanTags = findViewById(R.id.tv_scan_tags);
        tvScanNotes = findViewById(R.id.tv_scan_notes);
        tvScanCategory = findViewById(R.id.tv_scan_category);
        ivScanTypeIcon = findViewById(R.id.iv_scan_type_icon);
        btnEdit = findViewById(R.id.btn_edit);
        btnShare = findViewById(R.id.btn_share);
        btnDelete = findViewById(R.id.btn_delete);
    }
    
    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Scan Details");
        }
    }
    
    private void setupClickListeners() {
        btnEdit.setOnClickListener(v -> {
            v.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.button_scale));
            v.postDelayed(this::editScan, 120);
        });
        btnShare.setOnClickListener(v -> {
            v.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.button_scale));
            v.postDelayed(this::shareScan, 120);
        });
        btnDelete.setOnClickListener(v -> {
            v.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.button_scale));
            v.postDelayed(this::showDeleteConfirmation, 120);
        });
    }
    
    private void loadScanDetails(int id) {
        viewModel.loadScanById(id);
    }
    
    private void observeViewModel() {
        viewModel.getScan().observe(this, scan -> {
            if (scan != null) {
                currentScan = scan;
                updateUI(scan);
            }
        });
    }
    
    private void updateUI(ScanHistory scan) {
        // Update scan content and type
        tvScanValue.setText(scan.getValue());
        tvScanType.setText(scan.getFormat());
        tvScanCategory.setText(scan.getCategory());
        
        // Update title, tags, and notes
        tvScanTitle.setText(scan.getTitle() != null && !scan.getTitle().isEmpty() ? 
            scan.getTitle() : "Untitled Scan");
        tvScanTags.setText(scan.getTags() != null && !scan.getTags().isEmpty() ? 
            scan.getTags() : "No tags");
        tvScanNotes.setText(scan.getNotes() != null && !scan.getNotes().isEmpty() ? 
            scan.getNotes() : "No notes");
        
        // Format and display date
        String formattedDate = new SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", 
            Locale.getDefault()).format(new Date(scan.getTimestamp()));
        tvScanDate.setText(String.format("Scanned on %s", formattedDate));
        
        // Set appropriate icon for category
        setCategoryIcon(scan.getCategory());
    }
    
    private void setCategoryIcon(String categoryName) {
        int iconRes = categoryManager.getIconForCategory(categoryName);
        ivScanTypeIcon.setImageResource(iconRes);
    }
    
    private void editScan() {
        if (currentScan != null) {
            Intent intent = new Intent(this, ScanDetailActivity.class);
            intent.putExtra(ScanDetailActivity.EXTRA_SCAN_ID, (int) currentScan.getId()); // always send int
            startActivityForResult(intent, 100);
        } else {
            Toast.makeText(this, "No scan data to edit", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void shareScan() {
        if (currentScan != null) {
            String shareText = String.format("Scan: %s\nContent: %s\nCategory: %s", 
                currentScan.getTitle(), currentScan.getValue(), currentScan.getCategory());
            
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Scan Result");
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(shareIntent, "Share scan via"));
        }
    }
    
    private void showDeleteConfirmation() {
        if (currentScan != null) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete Scan")
                .setMessage("Are you sure you want to delete this scan?")
                .setPositiveButton("Delete", (dialog, which) -> deleteScan())
                .setNegativeButton("Cancel", null)
                .show();
        }
    }
    
    private void deleteScan() {
        if (currentScan != null) {
            viewModel.deleteScan((int) currentScan.getId());
            Toast.makeText(this, "Scan deleted", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            // Refresh scan details after editing
            if (scanId != -1) {
                loadScanDetails(scanId);
            }
        }
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_scan_view, menu);
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else if (item.getItemId() == R.id.action_edit) {
            editScan();
            return true;
        } else if (item.getItemId() == R.id.action_share) {
            shareScan();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
