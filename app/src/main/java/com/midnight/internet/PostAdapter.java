package com.midnight.internet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {
    private List<Post> posts = new ArrayList<>();
    private final OnMinutesLeftCalculator calculator;

    public interface OnMinutesLeftCalculator {
        int calculate(Post post);
        int getRoomColor(String roomId);
    }

    public PostAdapter(OnMinutesLeftCalculator calculator) {
        this.calculator = calculator;
    }

    public void setPosts(List<Post> posts) {
        this.posts = posts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);
        holder.body.setText(post.text);
        
        String metaText = "anon-" + post.id.substring(0, 4) + "    " + calculator.calculate(post) + "m before vanish";
        holder.meta.setText(metaText);
        holder.meta.setTextColor(calculator.getRoomColor(post.roomId));
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView meta, body;

        PostViewHolder(@NonNull View itemView) {
            super(itemView);
            meta = itemView.findViewById(R.id.postMeta);
            body = itemView.findViewById(R.id.postBody);
        }
    }
}
