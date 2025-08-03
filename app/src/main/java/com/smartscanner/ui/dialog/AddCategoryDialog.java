package com.smartscanner.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartscanner.R;
import com.smartscanner.util.CategoryManager;

public class AddCategoryDialog extends DialogFragment {
    
    public interface OnCategoryAddedListener {
        void onCategoryAdded(String categoryName);
    }
    
    private OnCategoryAddedListener listener;
    private TextInputEditText etCategoryName;
    private TextInputLayout tilCategoryName;
    private CategoryManager categoryManager;
    
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        categoryManager = new CategoryManager(requireContext());
        
        // Inflate the custom layout
        View view = LayoutInflater.from(getContext())
                .inflate(R.layout.dialog_add_category, null);
        
        // Initialize views
        etCategoryName = view.findViewById(R.id.etCategoryName);
        tilCategoryName = view.findViewById(R.id.tilCategoryName);
        
        // Set up text change listener for validation
        etCategoryName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilCategoryName.setError(null);
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        // Show keyboard when dialog is shown
        etCategoryName.postDelayed(() -> {
            etCategoryName.requestFocus();
            InputMethodManager imm = (InputMethodManager) requireContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(etCategoryName, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 200);
        
        // Build the dialog
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.add_custom_category)
                .setView(view)
                .setPositiveButton(R.string.add, (dialog, which) -> addCategory())
                .setNegativeButton(android.R.string.cancel, null)
                .create();
    }
    
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (OnCategoryAddedListener) getParentFragment();
            if (listener == null && context instanceof OnCategoryAddedListener) {
                listener = (OnCategoryAddedListener) context;
            }
        } catch (ClassCastException e) {
            throw new ClassCastException("Calling fragment must implement OnCategoryAddedListener");
        }
    }
    
    private void addCategory() {
        String categoryName = etCategoryName.getText() != null ? 
                etCategoryName.getText().toString().trim() : "";
        
        if (TextUtils.isEmpty(categoryName)) {
            tilCategoryName.setError(getString(R.string.error_category_name_required));
            return;
        }
        
        // Check if category already exists
        for (CategoryManager.DefaultCategory cat : CategoryManager.DefaultCategory.values()) {
            if (cat.getDisplayName().equalsIgnoreCase(categoryName)) {
                tilCategoryName.setError(getString(R.string.error_category_exists));
                return;
            }
        }
        
        // Add the category
        if (categoryManager.addCustomCategory(categoryName)) {
            if (listener != null) {
                listener.onCategoryAdded(categoryName);
            }
        } else {
            tilCategoryName.setError(getString(R.string.error_adding_category));
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            View decorView = dialog.getWindow().getDecorView();
            if (decorView != null) {
                decorView.setScaleX(0.85f);
                decorView.setScaleY(0.85f);
                decorView.setAlpha(0f);
                decorView.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(220)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }
        }
    }
}
