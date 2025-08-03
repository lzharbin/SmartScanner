package com.smartscanner.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.smartscanner.R;
import com.smartscanner.util.LanguageHelper;

import java.util.Locale;

public class SettingsFragment extends Fragment {
    private Button btnLanguage;
    private Button btnManageCategories;
    private Button btnAbout;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);
        
        btnLanguage = view.findViewById(R.id.button_language);
        btnManageCategories = view.findViewById(R.id.button_manage_categories);
        btnAbout = view.findViewById(R.id.button_about);
        
        setupLanguageButton();
        setupManageCategoriesButton();
        setupAboutButton();
        
        return view;
    }
    
    private void setupLanguageButton() {
        btnLanguage.setOnClickListener(v -> showLanguageDialog());
    }
    
    private void setupManageCategoriesButton() {
        btnManageCategories.setOnClickListener(v -> showManageCategoriesDialog());
    }
    
    private void setupAboutButton() {
        btnAbout.setOnClickListener(v -> showAboutDialog());
    }
    
    private void showLanguageDialog() {
        String[] languages = {
            getString(R.string.english),
            getString(R.string.french)
        };
        
        int currentLanguageIndex = LanguageHelper.getLanguage(getContext()).equals("en") ? 0 : 1;
        
        new AlertDialog.Builder(requireContext())
            .setTitle(R.string.select_language)
            .setSingleChoiceItems(languages, currentLanguageIndex, (dialog, which) -> {
                String languageCode = (which == 0) ? "en" : "fr";
                LanguageHelper.setLanguage(requireContext(), languageCode);
                dialog.dismiss();
                requireActivity().recreate(); // Restart activity to apply language change
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }
    
    private void showManageCategoriesDialog() {
        // Launch CategoryManagementActivity
        Intent intent = new Intent(requireContext(), CategoryManagementActivity.class);
        startActivity(intent);
    }
    
    private void showAboutDialog() {
        new AlertDialog.Builder(requireContext())
            .setTitle(R.string.about)
            .setMessage(R.string.about_message)
            .setPositiveButton(android.R.string.ok, null)
            .show();
    }
}
