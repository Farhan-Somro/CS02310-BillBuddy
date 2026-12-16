package com.example.billbuddy;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

/**
 * HomeActivity serves as the principal dashboard of BillBuddy.
 * It hosts the BottomNavigationView and handles fragment switching via FragmentManager.
 */
public class HomeActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;

    /**
     * Initializes activity views and loads default ExpensesFragment into the container.
     *
     * @param savedInstanceState Saved instance state bundle.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Set default fragment if launching clean
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new ExpensesFragment())
                    .commit();
        }

        // Tapping the tab that is already open should not rebuild it
        bottomNavigationView.setOnItemReselectedListener(item -> { });

        // Setup bottom navigation listener to swap fragments
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selectedFragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_expenses) {
                    selectedFragment = new ExpensesFragment();
                } else if (itemId == R.id.nav_groups) {
                    selectedFragment = new GroupsFragment();
                } else if (itemId == R.id.nav_balances) {
                    selectedFragment = new BalancesFragment();
                } else if (itemId == R.id.nav_profile) {
                    selectedFragment = new ProfileFragment();
                }

                if (selectedFragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, selectedFragment)
                            .commit();
                    return true;
                }
                return false;
            }
        });
    }
}
