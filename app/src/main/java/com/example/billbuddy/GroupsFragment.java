package com.example.billbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * GroupsFragment lists all roommate groups with real-time updates from Firestore.
 */
public class GroupsFragment extends Fragment implements GroupAdapter.OnGroupClickListener {

    private RecyclerView rvGroups;
    private View tvEmptyGroups;
    private ExtendedFloatingActionButton fabAddGroup;

    private GroupAdapter adapter;
    private List<Group> groupList;

    private FirebaseFirestore db;
    private ListenerRegistration groupsListener;

    public GroupsFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_groups, container, false);

        db = FirebaseFirestore.getInstance();
        groupList = new ArrayList<>();

        rvGroups = view.findViewById(R.id.rvGroups);
        tvEmptyGroups = view.findViewById(R.id.tvEmptyGroups);
        fabAddGroup = view.findViewById(R.id.fabAddGroup);

        rvGroups.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GroupAdapter(groupList, this);
        rvGroups.setAdapter(adapter);

        fabAddGroup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getActivity(), AddGroupActivity.class);
                startActivity(intent);
            }
        });

        listenForGroups();

        return view;
    }

    /**
     * Listens for real-time changes in Firestore "groups" collection.
     */
    private void listenForGroups() {
        // Only show groups that belong to the signed-in user
        groupsListener = db.collection("groups")
                .whereEqualTo("createdBy", UiUtils.currentUid())
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot value, @Nullable FirebaseFirestoreException error) {
                        if (!isAdded()) return;
                        if (error != null) {
                            if (getContext() != null) {
                                Toast.makeText(getContext(), "Error loading groups: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }

                        groupList.clear();
                        if (value != null) {
                            for (DocumentSnapshot doc : value.getDocuments()) {
                                Group group = doc.toObject(Group.class);
                                if (group != null) {
                                    groupList.add(group);
                                }
                            }
                        }

                        java.util.Collections.sort(groupList, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                        adapter.updateList(groupList);

                        if (groupList.isEmpty()) {
                            tvEmptyGroups.setVisibility(View.VISIBLE);
                            rvGroups.setVisibility(View.GONE);
                        } else {
                            tvEmptyGroups.setVisibility(View.GONE);
                            rvGroups.setVisibility(View.VISIBLE);
                        }
                    }
                });
    }

    @Override
    public void onGroupClick(Group group) {
        // Tapping a group starts a new expense in that group (group id passed as a String extra)
        Intent intent = new Intent(getActivity(), AddExpenseActivity.class);
        intent.putExtra(AddExpenseActivity.EXTRA_GROUP_ID, group.getId());
        startActivity(intent);
    }

    @Override
    public void onGroupEditClick(Group group) {
        // Open EditGroupActivity when edit icon is tapped
        Intent intent = new Intent(getActivity(), EditGroupActivity.class);
        intent.putExtra("group", group);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Detach Firestore snapshot listener to avoid memory leaks
        if (groupsListener != null) {
            groupsListener.remove();
        }
    }
}
