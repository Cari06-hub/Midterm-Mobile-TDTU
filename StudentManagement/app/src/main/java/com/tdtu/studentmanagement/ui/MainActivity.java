package com.tdtu.studentmanagement.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.ActivityMainBinding;
import com.tdtu.studentmanagement.ui.profile.ProfileFragment;
import com.tdtu.studentmanagement.ui.students.StudentsFragment;
import com.tdtu.studentmanagement.ui.users.UsersFragment;

/** Home screen: Students / Users (admin only) / Profile tabs. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding b;
    private ListenerRegistration userListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppUser user = Session.getCurrentUser();
        if (user == null) {
            LoginActivity.open(this, null);
            finish();
            return;
        }

        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setSupportActionBar(b.toolbar);
        // Each tab draws its own large title; the toolbar only holds the menu actions.
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayShowTitleEnabled(false);
        applyRole();

        b.bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        b.bottomNav.setOnItemReselectedListener(item -> { /* ignore */ });
        if (savedInstanceState == null) showTab(R.id.nav_students);

        // Realtime: if the admin locks, deletes or changes the role of this account, react immediately.
        userListener = UserRepository.listenUser(user.getUid(), updated -> {
            if (updated == null) {
                forceLogout("Your account has been removed by the administrator.");
            } else if (updated.isLocked()) {
                forceLogout("Your account has been locked by the administrator.");
            } else {
                AppUser old = Session.getCurrentUser();
                boolean roleChanged = old == null || !updated.getRole().equals(old.getRole());
                Session.setCurrentUser(updated);
                applyRole();
                if (roleChanged) showTab(b.bottomNav.getSelectedItemId());
            }
        }, e -> { /* the listener stops when signed out */ });
    }

    private void applyRole() {
        AppUser user = Session.getCurrentUser();
        if (user == null) return;
        b.bottomNav.getMenu().findItem(R.id.nav_users).setVisible(Session.isAdmin());
        if (!Session.isAdmin() && b.bottomNav.getSelectedItemId() == R.id.nav_users) {
            b.bottomNav.setSelectedItemId(R.id.nav_students);
        }
    }

    private void showTab(int itemId) {
        Fragment fragment;
        if (itemId == R.id.nav_users) {
            fragment = new UsersFragment();
        } else if (itemId == R.id.nav_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new StudentsFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void forceLogout(String message) {
        if (userListener != null) {
            userListener.remove();
            userListener = null;
        }
        LoginActivity.logout(this, message);
    }

    @Override
    protected void onDestroy() {
        if (userListener != null) userListener.remove();
        super.onDestroy();
    }
}
