package com.java.medigo.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;
import com.java.medigo.R;
import com.java.medigo.model.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public static final int TYPE_FULL = 0;
    public static final int TYPE_MINI = 1;

    private List<Category> categories;
    private List<Category> categoriesFull;
    private OnCategoryClickListener listener;
    private int viewType;
    private FirebaseFirestore db;

    public CategoryAdapter(List<Category> categories, OnCategoryClickListener listener) {
        this(categories, TYPE_FULL, listener);
    }

    public CategoryAdapter(List<Category> categories, int viewType, OnCategoryClickListener listener) {
        this.categories = new ArrayList<>(categories);
        this.categoriesFull = new ArrayList<>(categories);
        this.viewType = viewType;
        this.listener = listener;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public CategoryAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutId = (this.viewType == TYPE_MINI) ? R.layout.item_specialty_mini : R.layout.item_category;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryAdapter.ViewHolder holder, int position) {
        Category category = categories.get(position);

        holder.catTxt.setText(category.getName());

        Glide.with(holder.itemView.getContext())
                .load(category.getImageUrl())
                .placeholder(R.drawable.person)
                .into(holder.catImg);


        if (holder.catCount != null) {
            db.collection("products")
                    .whereEqualTo("categoryId", category.getCategoryId())
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        int count = queryDocumentSnapshots.size();
                        holder.catCount.setText(count + (count == 1 ? " Doctor" : " Doctors"));
                    })
                    .addOnFailureListener(e -> {
                        holder.catCount.setText("0 Doctors");
                    });
        }

        if (viewType == TYPE_FULL && holder.catIconBg != null) {
            holder.catIconBg.setBackgroundResource(R.drawable.bg_white_rounded_top);
        }

        holder.itemView.setOnClickListener(v -> {
            Animation animation = AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.click_animation);
            v.startAnimation(animation);

            if (listener != null) {
                listener.onCategoryClick(category);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    public void filter(String text) {
        categories.clear();
        if (text.isEmpty()) {
            categories.addAll(categoriesFull);
        } else {
            String filterPattern = text.toLowerCase().trim();
            for (Category item : categoriesFull) {
                if (item.getName().toLowerCase().contains(filterPattern)) {
                    categories.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView catTxt, catCount;
        ImageView catImg;
        View catIconBg;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            catTxt = itemView.findViewById(R.id.cat_txt);
            catCount = itemView.findViewById(R.id.cat_count);
            catImg = itemView.findViewById(R.id.cat_img);
            catIconBg = itemView.findViewById(R.id.cat_icon_bg);
        }
    }

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
    }
}
