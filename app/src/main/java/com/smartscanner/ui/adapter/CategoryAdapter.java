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

import com.google.android.material.button.MaterialButton;
import com.smartscanner.R;
import com.smartscanner.util.CategoryManager;

public class CategoryAdapter extends ListAdapter<CategoryAdapter.CategoryItem, CategoryAdapter.CategoryViewHolder> {

    public interface OnCategoryActionListener {
        void onDeleteCategory(String categoryName);
    }

    private final OnCategoryActionListener listener;
    private final CategoryManager categoryManager;

    public CategoryAdapter(Context context, OnCategoryActionListener listener) {
        super(new DiffUtil.ItemCallback<CategoryItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull CategoryItem oldItem, @NonNull CategoryItem newItem) {
                return oldItem.name.equals(newItem.name);
            }

            @Override
            public boolean areContentsTheSame(@NonNull CategoryItem oldItem, @NonNull CategoryItem newItem) {
                return oldItem.equals(newItem);
            }
        });
        this.listener = listener;
        this.categoryManager = new CategoryManager(context);
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        CategoryItem item = getItem(position);
        
        // Set category name
        holder.tvCategoryName.setText(item.name);
        
        // Set category type indicator
        holder.tvCategoryType.setText(item.isCustom ? "Custom" : "Default");
        holder.tvCategoryType.setTextColor(
            holder.itemView.getContext().getColor(
                item.isCustom ? R.color.accent : R.color.primary
            )
        );
        
        // Set icon
        int iconRes = item.isCustom ? R.drawable.ic_category : 
                     categoryManager.getIconForCategory(item.name);
        holder.ivCategoryIcon.setImageResource(iconRes);
        
        // Show/hide delete button (only for custom categories)
        if (item.isCustom) {
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteCategory(item.name);
                }
            });
        } else {
            holder.btnDelete.setVisibility(View.GONE);
        }
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCategoryIcon;
        final TextView tvCategoryName;
        final TextView tvCategoryType;
        final MaterialButton btnDelete;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            tvCategoryType = itemView.findViewById(R.id.tv_category_type);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }

    public static class CategoryItem {
        public final String name;
        public final boolean isCustom;

        public CategoryItem(String name, boolean isCustom) {
            this.name = name;
            this.isCustom = isCustom;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            CategoryItem that = (CategoryItem) obj;
            return isCustom == that.isCustom && name.equals(that.name);
        }

        @Override
        public int hashCode() {
            return name.hashCode() + (isCustom ? 1 : 0);
        }
    }
}
