package com.java.medigo.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.java.medigo.R;
import com.java.medigo.model.Product;

import java.util.List;

public class SectionAdapter extends RecyclerView.Adapter<SectionAdapter.ViewHolder> {

    private List<Product> products;
    private OnListingClickListener listener;

    public SectionAdapter(List<Product> products, OnListingClickListener listener) {
        this.products = products;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SectionAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_similar_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SectionAdapter.ViewHolder holder, int position) {
        Product product = products.get(position);

        holder.itemName.setText(product.getName());
        holder.itemExp.setText(String.valueOf(product.getExperience()));
        holder.itemRating.setText(String.valueOf(product.getRating()));
        holder.itemPrice.setText(String.valueOf(product.getPrice()));



        if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(product.getImageUrl().get(0))
                    .placeholder(R.drawable.person)
                    .into(holder.itemImg);
        }



        holder.itemView.setOnClickListener(v -> {
            Animation animation = AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.click_animation);
            v.startAnimation(animation);

            if (listener != null) {
                listener.onListingClick(product);
            }
        });
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView itemName, itemExp, itemRating, itemSpecialty, itemPrice;
        ImageView itemImg;


        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            itemName = itemView.findViewById(R.id.similar_doctor_name);
            itemImg = itemView.findViewById(R.id.item_product_img);
            itemExp = itemView.findViewById(R.id.similar_doctor_exp);
            itemPrice = itemView.findViewById(R.id.similar_doctor_price_hint);
            itemRating = itemView.findViewById(R.id.similar_doctor_rating);
            itemSpecialty = itemView.findViewById(R.id.similar_doctor_specialty);
        }
    }

    public interface OnListingClickListener {
        void onListingClick(Product product);
    }
}