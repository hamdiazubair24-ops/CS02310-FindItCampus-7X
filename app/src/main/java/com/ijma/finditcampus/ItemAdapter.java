package com.ijma.finditcampus;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.LruCache;
import android.widget.Button;

import androidx.core.util.Consumer;

import com.google.firebase.firestore.FirebaseFirestore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import java.util.ArrayList;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {

    private final Context context;
    private final ArrayList<Item> items;
    private Consumer<Item> deleteAction;
    private static final LruCache<String, byte[]> THUMBNAILS = new LruCache<String, byte[]>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String key, byte[] value) { return value.length; }
    };

    public static void forgetThumbnail(String itemId) {
        if (itemId != null) THUMBNAILS.remove(itemId);
    }

    // Set only on "My reports", where every card belongs to the signed-in user.
    public void setDeleteAction(Consumer<Item> action) {
        deleteAction = action;
    }

    public ItemAdapter(Context context, ArrayList<Item> items) {
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_card, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        Item item = items.get(position);

        holder.name.setText(item.getName());
        holder.type.setText(item.getType() + " • " + item.getStatus());
        holder.category.setText("Category: " + item.getCategory());
        holder.location.setText("Location: " + item.getLocation());
        holder.date.setText("Date: " + item.getDate());

        holder.photo.setTag(item.getFirestoreId());
        Glide.with(context).clear(holder.photo);
        if (item.getImageUri() == null || item.getImageUri().trim().isEmpty()) {
            showSharedThumbnail(holder.photo, item.getFirestoreId());
        } else {
            showItemPhoto(holder.photo, item.getImageUri());
        }

        holder.delete.setVisibility(deleteAction == null ? View.GONE : View.VISIBLE);
        holder.delete.setOnClickListener(view -> {
            if (deleteAction != null) deleteAction.accept(item);
        });

        holder.itemView.setOnClickListener(view -> {
            Intent intent = new Intent(context, ItemDetailsActivity.class);
            intent.putExtra("firestore_item_id", item.getFirestoreId());
            context.startActivity(intent);
        });
    }

    // Uploaded photos live in "itemPhotos", so fetch the first one for the card.
    private void showSharedThumbnail(ImageView imageView, String itemId) {
        imageView.setImageDrawable(null);
        imageView.setVisibility(View.GONE);
        byte[] cached = THUMBNAILS.get(itemId);
        if (cached != null) {
            imageView.setVisibility(View.VISIBLE);
            Glide.with(context).load(cached).centerCrop().into(imageView);
            return;
        }
        FirebaseFirestore.getInstance().collection("itemPhotos")
                .whereEqualTo("reportId", itemId).whereEqualTo("position", 0).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty() || !itemId.equals(imageView.getTag())) return;
                    String encoded = snapshot.getDocuments().get(0).getString("imageBase64");
                    if (encoded == null) return;
                    byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
                    THUMBNAILS.put(itemId, bytes);
                    imageView.setVisibility(View.VISIBLE);
                    imageView.post(() -> {
                        if (itemId.equals(imageView.getTag())) imageView.setImageBitmap(
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                    });
                });
    }

    private void showItemPhoto(ImageView imageView, String imageValue) {
        imageView.setImageDrawable(null);
        if (imageValue == null || imageValue.trim().isEmpty()) {
            imageView.setVisibility(View.GONE);
            return;
        }

        try {
            if (imageValue.startsWith("http://") || imageValue.startsWith("https://")
                    || imageValue.startsWith("content://") || imageValue.startsWith("file://")
                    || imageValue.startsWith("android.resource://")) {
                imageView.setVisibility(View.VISIBLE);
                Glide.with(context).load(Uri.parse(imageValue)).centerCrop()
                        .listener(new RequestListener<Drawable>() {
                            @Override
                            public boolean onLoadFailed(GlideException e, Object model,
                                                        Target<Drawable> target, boolean first) {
                                imageView.setImageDrawable(null);
                                imageView.setVisibility(View.GONE);
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(Drawable resource, Object model,
                                                           Target<Drawable> target, DataSource source, boolean first) {
                                imageView.setVisibility(View.VISIBLE);
                                return false;
                            }
                        }).into(imageView);
            } else {
                int imageId = context.getResources().getIdentifier(
                        imageValue, "drawable", context.getPackageName());
                if (imageId == 0) {
                    imageView.setVisibility(View.GONE);
                } else {
                    imageView.setImageResource(imageId);
                    imageView.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception ignored) {
            imageView.setImageDrawable(null);
            imageView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateItems(ArrayList<Item> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView name;
        TextView type;
        TextView category;
        TextView location;
        TextView date;
        Button delete;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);

            photo = itemView.findViewById(R.id.imageItem);
            name = itemView.findViewById(R.id.textItemName);
            type = itemView.findViewById(R.id.textItemType);
            category = itemView.findViewById(R.id.textItemCategory);
            location = itemView.findViewById(R.id.textItemLocation);
            date = itemView.findViewById(R.id.textItemDate);
            delete = itemView.findViewById(R.id.buttonCardDelete);
        }
    }
}
