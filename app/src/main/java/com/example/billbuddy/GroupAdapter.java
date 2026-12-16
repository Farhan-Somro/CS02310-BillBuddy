package com.example.billbuddy;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.content.res.ColorStateList;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * GroupAdapter manages displaying a list of Group objects inside a RecyclerView.
 */
public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.GroupViewHolder> {

    private List<Group> groupList;
    private OnGroupClickListener listener;

    /**
     * Interface definition for callbacks when a group item or edit button is clicked.
     */
    public interface OnGroupClickListener {
        void onGroupClick(Group group);

        void onGroupEditClick(Group group);

        void onGroupShareClick(Group group);
    }

    /**
     * Constructor initializing adapter with group list and click listener.
     *
     * @param groupList List of groups to display.
     * @param listener  ClickListener callback interface.
     */
    public GroupAdapter(List<Group> groupList, OnGroupClickListener listener) {
        this.groupList = groupList != null ? groupList : new ArrayList<>();
        this.listener = listener;
    }

    /**
     * Updates adapter dataset and notifies RecyclerView of changes.
     *
     * @param newList New list of groups from Firestore.
     */
    public void updateList(List<Group> newList) {
        this.groupList = newList != null ? newList : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.group_item, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        Group group = groupList.get(position);
        holder.bind(group, listener);
    }

    @Override
    public int getItemCount() {
        return groupList.size();
    }

    /**
     * ViewHolder class caching view references for a single group item.
     */
    public static class GroupViewHolder extends RecyclerView.ViewHolder {

        private TextView tvGroupName, tvGroupMembers, tvGroupCount, tvGroupAvatar;
        private ImageButton ivEditGroup, ivShareGroup;

        public GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGroupName = itemView.findViewById(R.id.tvGroupName);
            tvGroupMembers = itemView.findViewById(R.id.tvGroupMembers);
            ivEditGroup = itemView.findViewById(R.id.ivEditGroup);
            ivShareGroup = itemView.findViewById(R.id.ivShareGroup);
            tvGroupCount = itemView.findViewById(R.id.tvGroupCount);
            tvGroupAvatar = itemView.findViewById(R.id.tvGroupAvatar);
        }

        /**
         * Binds group data to views and configures click handlers.
         *
         * @param group    Group data object.
         * @param listener Click listener callback.
         */
        public void bind(final Group group, final OnGroupClickListener listener) {
            tvGroupName.setText(group.getName());

            UiUtils.bindAvatar(tvGroupAvatar, group.getName());
            tvGroupAvatar.setBackgroundTintList(ColorStateList.valueOf(UiUtils.colorFor(group.getName())));

            int count = group.getMembers() != null ? group.getMembers().size() : 0;
            int accounts = group.accountCount();
            String shared = accounts > 1 ? " · shared with " + (accounts - 1) + (accounts == 2 ? " person" : " people") : "";
            tvGroupCount.setText(count + (count == 1 ? " member" : " members") + shared);
            tvGroupMembers.setText(count > 0 ? TextUtils.join(", ", group.getMembers()) : "No members");

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onGroupClick(group);
                    }
                }
            });

            ivShareGroup.setOnClickListener(v -> {
                if (listener != null) listener.onGroupShareClick(group);
            });

            ivEditGroup.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onGroupEditClick(group);
                    }
                }
            });
        }
    }
}
