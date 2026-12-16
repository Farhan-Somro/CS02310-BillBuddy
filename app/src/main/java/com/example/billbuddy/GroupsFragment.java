package com.example.billbuddy;

import android.content.Context;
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

import java.util.ArrayList;
import java.util.List;

/**
 * GroupsFragment lists every group the user belongs to — their own and ones shared with them —
 * with real-time updates from Firestore.
 */
public class GroupsFragment extends Fragment implements GroupAdapter.OnGroupClickListener {

    private RecyclerView rvGroups;
    private View tvEmptyGroups;

    private GroupAdapter adapter;
    private final List<Group> groupList = new ArrayList<>();
    private SharedData data;

    public GroupsFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_groups, container, false);

        rvGroups = view.findViewById(R.id.rvGroups);
        tvEmptyGroups = view.findViewById(R.id.tvEmptyGroups);
        ExtendedFloatingActionButton fabAddGroup = view.findViewById(R.id.fabAddGroup);

        rvGroups.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GroupAdapter(groupList, this);
        rvGroups.setAdapter(adapter);

        fabAddGroup.setOnClickListener(v -> startActivity(new Intent(getActivity(), AddGroupActivity.class)));
        view.findViewById(R.id.btnJoinGroup).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), JoinGroupActivity.class)));
        view.findViewById(R.id.btnJoinEmpty).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), JoinGroupActivity.class)));

        listenForGroups();
        return view;
    }

    /** Live list of groups where the signed-in account is in memberUids. */
    private void listenForGroups() {
        data = new SharedData(new SharedData.Listener() {
            @Override
            public void onData(List<Group> groups, List<Expense> expenses) {
                if (!isAdded()) return;
                groupList.clear();
                groupList.addAll(groups);
                adapter.updateList(groupList);
                boolean empty = groupList.isEmpty();
                tvEmptyGroups.setVisibility(empty ? View.VISIBLE : View.GONE);
                rvGroups.setVisibility(empty ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(getContext(), "Error loading groups: " + message, Toast.LENGTH_SHORT).show();
            }
        });
        data.start();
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
        Intent intent = new Intent(getActivity(), EditGroupActivity.class);
        intent.putExtra("group", group);
        startActivity(intent);
    }

    @Override
    public void onGroupShareClick(Group group) {
        shareInvite(requireContext(), group);
    }

    /** Opens Android's share sheet (WhatsApp, SMS, …) with the group's invite code. */
    public static void shareInvite(Context ctx, Group group) {
        if (group.getInviteCode() == null) {
            Toast.makeText(ctx, "Invite code is being created, try again in a moment", Toast.LENGTH_SHORT).show();
            return;
        }
        String text = "Join my group \"" + group.getName() + "\" on BillBuddy to split our bills.\n\n"
                + "Open BillBuddy → Groups → Join and enter this code:\n" + group.getInviteCode();
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "BillBuddy invite: " + group.getName());
        send.putExtra(Intent.EXTRA_TEXT, text);
        ctx.startActivity(Intent.createChooser(send, "Share invite code"));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (data != null) data.stop();
    }
}
