package com.smartscanner.ui;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartscanner.R;
import com.smartscanner.ui.adapter.CategoryAdapter;
import com.smartscanner.util.CategoryManager;
import com.smartscanner.util.LanguageHelper;

import java.util.ArrayList;
import java.util.List;

public class CategoryManagementActivity extends AppCompatActivity implements CategoryAdapter.OnCategoryActionListener {

    private CategoryManager categoryManager;
    private CategoryAdapter adapter;
    private RecyclerView recyclerCategories;
    private View layoutEmptyState;
    private ProgressBar progressBar;
    private TextInputEditText etCategoryName;
    private TextInputLayout tilCategoryName;
    private MaterialButton btnAddCategory;

    @Override
    protected void attachBaseContext(Context newBase) {
        // Apply the selected language to the context
        super.attachBaseContext(LanguageHelper.setLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Apply the current language
        LanguageHelper.setLocale(this);
        
        setContentView(R.layout.activity_category_management);

        // Initialize CategoryManager
        categoryManager = new CategoryManager(this);

        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        // Initialize views
        initViews();
        
        // Set up RecyclerView
        setupRecyclerView();
        
        // Set up add category functionality
        setupAddCategory();
        
        // Load categories
        loadCategories();
    }

    private void initViews() {
        recyclerCategories = findViewById(R.id.recycler_categories);
        layoutEmptyState = findViewById(R.id.layout_empty_state);
        progressBar = findViewById(R.id.progress_bar);
        etCategoryName = findViewById(R.id.et_category_name);
        tilCategoryName = findViewById(R.id.til_category_name);
        btnAddCategory = findViewById(R.id.btn_add_category);
    }

    private void setupRecyclerView() {
        adapter = new CategoryAdapter(this, this);
        recyclerCategories.setLayoutManager(new LinearLayoutManager(this));
        recyclerCategories.setAdapter(adapter);
    }

    private void setupAddCategory() {
        btnAddCategory.setOnClickListener(v -> addCategory());
        
        // Clear error when user starts typing
        etCategoryName.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                tilCategoryName.setError(null);
            }
        });
    }

    private void addCategory() {
        String categoryName = etCategoryName.getText() != null ? 
                etCategoryName.getText().toString().trim() : "";

        if (TextUtils.isEmpty(categoryName)) {
            tilCategoryName.setError(getString(R.string.error_category_name_required));
            return;
        }

        // Check if category already exists (both default and custom)
        List<String> allCategories = categoryManager.getAllCategories();
        for (String existingCategory : allCategories) {
            if (existingCategory.equalsIgnoreCase(categoryName)) {
                tilCategoryName.setError(getString(R.string.error_category_exists));
                return;
            }
        }

        // Add the category using AsyncTask
        new AddCategoryTask().execute(categoryName);
    }

    private void loadCategories() {
        new LoadCategoriesTask().execute();
    }

    private void showEmptyState(boolean show) {
        layoutEmptyState.setVisibility(show ? View.VISIBLE : View.GONE);
        recyclerCategories.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDeleteCategory(String categoryName) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_category)
                .setMessage(getString(R.string.delete_category_message, categoryName))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    new DeleteCategoryTask().execute(categoryName);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // AsyncTask for adding categories
    private class AddCategoryTask extends AsyncTask<String, Void, Boolean> {
        private String categoryName;

        @Override
        protected void onPreExecute() {
            showLoading(true);
            btnAddCategory.setEnabled(false);
        }

        @Override
        protected Boolean doInBackground(String... params) {
            categoryName = params[0];
            try {
                // Add small delay to show progress
                Thread.sleep(500);
                return categoryManager.addCustomCategory(categoryName);
            } catch (InterruptedException e) {
                return false;
            }
        }

        @Override
        protected void onPostExecute(Boolean success) {
            showLoading(false);
            btnAddCategory.setEnabled(true);

            if (success) {
                etCategoryName.setText("");
                tilCategoryName.setError(null);
                Toast.makeText(CategoryManagementActivity.this, 
                    getString(R.string.category_added_successfully, categoryName), 
                    Toast.LENGTH_SHORT).show();
                loadCategories(); // Refresh the list
            } else {
                tilCategoryName.setError(getString(R.string.error_adding_category));
            }
        }
    }

    // AsyncTask for loading categories
    private class LoadCategoriesTask extends AsyncTask<Void, Void, List<CategoryAdapter.CategoryItem>> {

        @Override
        protected void onPreExecute() {
            showLoading(true);
        }

        @Override
        protected List<CategoryAdapter.CategoryItem> doInBackground(Void... voids) {
            try {
                // Add small delay to show progress
                Thread.sleep(300);
                
                List<CategoryAdapter.CategoryItem> items = new ArrayList<>();
                
                // Add default categories
                for (CategoryManager.DefaultCategory category : CategoryManager.DefaultCategory.values()) {
                    items.add(new CategoryAdapter.CategoryItem(category.getDisplayName(), false));
                }
                
                // Add custom categories
                List<String> customCategories = new ArrayList<>(categoryManager.getCustomCategories());
                for (String customCategory : customCategories) {
                    items.add(new CategoryAdapter.CategoryItem(customCategory, true));
                }
                
                return items;
            } catch (InterruptedException e) {
                return new ArrayList<>();
            }
        }

        @Override
        protected void onPostExecute(List<CategoryAdapter.CategoryItem> items) {
            showLoading(false);
            adapter.submitList(items);
            
            // Show empty state if no custom categories
            boolean hasCustomCategories = items.stream().anyMatch(item -> item.isCustom);
            showEmptyState(!hasCustomCategories);
        }
    }

    // AsyncTask for deleting categories
    private class DeleteCategoryTask extends AsyncTask<String, Void, Boolean> {
        private String categoryName;

        @Override
        protected void onPreExecute() {
            showLoading(true);
        }

        @Override
        protected Boolean doInBackground(String... params) {
            categoryName = params[0];
            try {
                // Add small delay to show progress
                Thread.sleep(300);
                return categoryManager.removeCustomCategory(categoryName);
            } catch (InterruptedException e) {
                return false;
            }
        }

        @Override
        protected void onPostExecute(Boolean success) {
            showLoading(false);

            if (success) {
                Snackbar.make(findViewById(android.R.id.content), 
                    getString(R.string.category_deleted_successfully, categoryName), 
                    Snackbar.LENGTH_LONG).show();
                loadCategories(); // Refresh the list
            } else {
                Toast.makeText(CategoryManagementActivity.this, 
                    getString(R.string.error_deleting_category), 
                    Toast.LENGTH_SHORT).show();
            }
        }
    }
}
