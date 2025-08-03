package com.smartscanner.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.smartscanner.R;

public class HelpActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showHelpDialog(this);
        finish();
    }

    public static void showHelpDialog(@NonNull Context context) {
        // Inflate the custom layout
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_help, null);
        
        // Get references to views
        TextView tvAuthors = dialogView.findViewById(R.id.tv_authors);
        TextView tvVersion = dialogView.findViewById(R.id.tv_version);
        TextView tvInstructions = dialogView.findViewById(R.id.tv_instructions);
        
        // Set content with proper formatting
        String authors = context.getString(R.string.help_authors, 
            context.getString(R.string.author_details));
        String version = context.getString(R.string.help_version, 
            context.getString(R.string.version_number));
        
        // Make labels bold
        SpannableStringBuilder authorsBuilder = new SpannableStringBuilder(authors);
        SpannableStringBuilder versionBuilder = new SpannableStringBuilder(version);
        
        // Set text with HTML formatting for better readability
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            tvInstructions.setText(Html.fromHtml(
                "<b>" + context.getString(R.string.help_instructions_title) + "</b><br><br>" + 
                context.getString(R.string.help_instructions).replace("\n", "<br>"), 
                Html.FROM_HTML_MODE_LEGACY));
        } else {
            // For older Android versions
            tvInstructions.setText(Html.fromHtml(
                "<b>" + context.getString(R.string.help_instructions_title) + "</b><br><br>" + 
                context.getString(R.string.help_instructions).replace("\n", "<br>")));
        }
        
        // Set author and version with bold labels
        tvAuthors.setText(authors);
        tvVersion.setText(version);
        
        // Create and show the dialog
        new AlertDialog.Builder(context, R.style.Theme_SmartScanner_Dialog)
            .setTitle(R.string.help_dialog_title)
            .setView(dialogView)
            .setPositiveButton(R.string.dialog_ok, null)
            .show();
    }
}
