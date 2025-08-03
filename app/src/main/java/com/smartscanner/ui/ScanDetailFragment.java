package com.smartscanner.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.smartscanner.R;

public class ScanDetailFragment extends Fragment {
    private EditText editTitle, editTags, editNotes;
    private TextView textValue, textCategory;
    private Button saveButton;
    private String scanValue, scanCategory;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_scan_detail, container, false);
        editTitle = view.findViewById(R.id.edit_scan_title);
        editTags = view.findViewById(R.id.edit_scan_tags);
        editNotes = view.findViewById(R.id.edit_scan_notes);
        textValue = view.findViewById(R.id.text_scan_value);
        textCategory = view.findViewById(R.id.text_scan_category);
        saveButton = view.findViewById(R.id.button_save_scan);

        if (getArguments() != null) {
            scanValue = getArguments().getString("scan_value", "");
            scanCategory = getArguments().getString("scan_category", "Other");
            textValue.setText(scanValue);
            textCategory.setText(scanCategory);
        }

        saveButton.setOnClickListener(v -> {
            String title = editTitle.getText().toString();
            String tags = editTags.getText().toString();
            String notes = editNotes.getText().toString();
            if (TextUtils.isEmpty(title)) {
                editTitle.setError("Title required");
                return;
            }
            // Save scan result to persistent history (Room DB)
            new Thread(() -> {
                com.smartscanner.db.AppDatabase db = com.smartscanner.db.AppDatabase.getInstance(requireContext());
                com.smartscanner.db.ScanHistory scan = new com.smartscanner.db.ScanHistory();
                scan.setValue(scanValue);
                scan.setCategory(scanCategory);
                scan.setTitle(title);
                scan.setTags(tags);
                scan.setNotes(notes);
                scan.setTimestamp(System.currentTimeMillis());
                db.scanHistoryDao().insert(scan);
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "Scan saved!", Toast.LENGTH_SHORT).show();
                    requireActivity().getSupportFragmentManager().popBackStack();
                });
            }).start();
        });

        return view;
    }
}
