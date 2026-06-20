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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ListingAdapter extends RecyclerView.Adapter<ListingAdapter.ViewHolder> {

    private List<Product> products;
    private List<Product> productsFull;
    private OnListingClickListener listener;

    public ListingAdapter(List<Product> products, OnListingClickListener listener) {
        this.products = products;
        this.productsFull = new ArrayList<>(products);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ListingAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_listing, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ListingAdapter.ViewHolder holder, int position) {
        Product product = products.get(position);

        holder.itemTitle.setText(product.getName());
        holder.itemSubtitle.setText(product.getDescription());
        

        holder.itemRating.setText(String.format(Locale.getDefault(), " %.1f (%d Reviews)", product.getRating(), product.getReviewCount()));

        if (product.isStatus()){
            holder.itemStatus.setText("Available Today");
            holder.itemStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.blue_active));
            holder.itemStatus.setBackgroundResource(R.drawable.bg_count_badge);
        } else {
            holder.itemStatus.setText("Not Available");
            holder.itemStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
            holder.itemStatus.setBackgroundResource(R.drawable.bg_status_red);
        }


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

    public void filter(String text) {
        products = new ArrayList<>();
        if (text.isEmpty()) {
            products.addAll(productsFull);
        } else {
            text = text.toLowerCase();
            for (Product item : productsFull) {
                if (item.getName().toLowerCase().contains(text)) {
                    products.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void updateList(List<Product> newList) {
        this.products = newList;
        this.productsFull = new ArrayList<>(newList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView itemTitle, itemSubtitle, itemRating, itemStatus;
        ImageView itemImg;
        CardView itemIconBg;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            itemTitle = itemView.findViewById(R.id.item_title);
            itemImg = itemView.findViewById(R.id.item_img);
            itemSubtitle = itemView.findViewById(R.id.item_subtitle);
            itemRating = itemView.findViewById(R.id.item_rating);
            itemStatus = itemView.findViewById(R.id.item_status);
            itemIconBg = itemView.findViewById(R.id.item_icon_bg);
        }
    }

    public interface OnListingClickListener {
        void onListingClick(Product product);
    }
}
