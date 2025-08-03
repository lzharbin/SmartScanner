package com.smartscanner.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

// Glide import removed as it's not being used
import com.google.android.material.button.MaterialButton;
import com.smartscanner.R;
import com.smartscanner.model.ScanResult;
import com.smartscanner.util.DateUtils;
import com.smartscanner.util.CategoryManager;

public class HistoryAdapter extends ListAdapter<ScanResult, ScanViewHolder> {
    
    public interface OnScanItemClickListener {
        void onScanItemClick(ScanResult scanResult);
        void onScanItemMoreClick(ScanResult scanResult, View view);
    }
    
    private final OnScanItemClickListener listener;
    private final CategoryManager categoryManager;
    public HistoryAdapter(Context context, OnScanItemClickListener listener) {
        super(new DiffUtil.ItemCallback<ScanResult>() {
            @Override
            public boolean areItemsTheSame(@NonNull ScanResult oldItem, @NonNull ScanResult newItem) {
                return oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull ScanResult oldItem, @NonNull ScanResult newItem) {
                return oldItem.equals(newItem);
            }
        });
        this.listener = listener;
        this.categoryManager = new CategoryManager(context);
    }

    @NonNull
    @Override
    public ScanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_scan, parent, false);
        return new ScanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ScanViewHolder holder, int position) {
        ScanResult scanResult = getItem(position);
        
        // Set icon based on assigned category
        int iconRes = categoryManager.getIconForCategory(scanResult.getCategory());
        holder.icon.setImageResource(iconRes);
        
        // Set title and content
        holder.title.setText(scanResult.getTitle());
        holder.content.setText(scanResult.getContent());
        
        // Format and set timestamp
        String timeAgo = DateUtils.getTimeAgo(scanResult.getCreatedAt().getTime());
        holder.timestamp.setText(timeAgo);
        
        // Set click listeners
        holder.itemView.setOnClickListener(v -> 
            listener.onScanItemClick(scanResult));
            
        holder.moreButton.setOnClickListener(v -> 
            listener.onScanItemMoreClick(scanResult, v));
            

    }


}

class ScanViewHolder extends RecyclerView.ViewHolder {
    final ImageView icon;
    final TextView title;
    final TextView content;
    final TextView timestamp;

    final View moreButton;

    public ScanViewHolder(@NonNull View itemView) {
        super(itemView);
        icon = itemView.findViewById(R.id.icon);
        title = itemView.findViewById(R.id.title);
        content = itemView.findViewById(R.id.content);
        timestamp = itemView.findViewById(R.id.timestamp);

        moreButton = itemView.findViewById(R.id.more);
    }
}
