package com.java.medigo.Activity;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.java.medigo.R;
import com.java.medigo.fragment.CategoryFragment;
import com.java.medigo.fragment.EditProfileFragment;
import com.java.medigo.fragment.FindDoctorFragment;
import com.java.medigo.fragment.HomeFragment;
import com.java.medigo.fragment.ListingFragment;
import com.java.medigo.fragment.MyAppointmentFragment;
import com.java.medigo.fragment.MyBookingFragment;
import com.java.medigo.fragment.SettingFragment;
import com.java.medigo.model.User;
import com.java.medigo.utils.BatteryReceiver;
import com.java.medigo.utils.DatabaseHelper;
import com.java.medigo.utils.NetworkChangeReceiver;

import java.util.Locale;

public class MainActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener, NavigationBarView.OnItemSelectedListener {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private BottomNavigationView bottomNavigationView;
    private EditText etSearch;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore db;
    private View headerLayout;
    private DatabaseHelper dbHelper;
    private ListenerRegistration userListener;

    private NetworkChangeReceiver networkReceiver;
    private BatteryReceiver batteryReceiver;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (!isGranted) {
                    Toast.makeText(this, "Please enable notifications to stay updated", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = newBase.getSharedPreferences("Settings", MODE_PRIVATE);
        String lang = prefs.getString("My_Lang", "en");
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Configuration config = newBase.getResources().getConfiguration();
        config.setLocale(locale);
        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("DarkMode", false);
        AppCompatDelegate.setDefaultNightMode(isDarkMode ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        firebaseAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        dbHelper = new DatabaseHelper(this);

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        bottomNavigationView = findViewById(R.id.bottomNavigationView);
        etSearch = findViewById(R.id.etSearch);
        headerLayout = findViewById(R.id.headerLayout);

        networkReceiver = new NetworkChangeReceiver();
        batteryReceiver = new BatteryReceiver();
        
        registerReceiver(networkReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        IntentFilter batteryFilter = new IntentFilter();
        batteryFilter.addAction(Intent.ACTION_BATTERY_LOW);
        batteryFilter.addAction(Intent.ACTION_BATTERY_OKAY);
        registerReceiver(batteryReceiver, batteryFilter);

        createNotificationChannel();
        askNotificationPermission();

        if (firebaseAuth.getCurrentUser() != null) {
            startUserUpdates();
        } else {
            resetUIForLoggedOutUser();
        }

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.drawerLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupSearchBar();
        findViewById(R.id.btnMenu).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
            if (currentFragment != null) {
                updateUIForFragment(currentFragment);
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                        getSupportFragmentManager().popBackStack();
                    } else {
                        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
                        if (currentFragment instanceof HomeFragment) {
                            finish();
                        } else {
                            navigateToHome();
                        }
                    }
                }
            }
        });

        navigationView.setNavigationItemSelectedListener(this);
        bottomNavigationView.setOnItemSelectedListener(this);
    }

    private void updateUIForFragment(Fragment fragment) {
        if (headerLayout != null) {
            headerLayout.setVisibility(fragment instanceof HomeFragment ? View.VISIBLE : View.GONE);
        }
        
        if (bottomNavigationView != null) {
            boolean isMainFragment = fragment instanceof HomeFragment || 
                                   fragment instanceof CategoryFragment || 
                                   fragment instanceof MyBookingFragment || 
                                   fragment instanceof EditProfileFragment ||
                                   fragment instanceof ListingFragment;
            bottomNavigationView.setVisibility(isMainFragment ? View.VISIBLE : View.GONE);
        }
        updateMenuSelection(fragment);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (networkReceiver != null) unregisterReceiver(networkReceiver);
        if (batteryReceiver != null) unregisterReceiver(batteryReceiver);
        if (userListener != null) userListener.remove();
    }

    public void navigateToHome() {
        bottomNavigationView.setSelectedItemId(R.id.bottom_nav_home);
    }

    public void navigateToProfile() {
        if (firebaseAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, SignInActivity.class));
        } else {
            bottomNavigationView.setSelectedItemId(R.id.bottom_nav_profile);
        }
    }

    public void hideBottomNav() {
        if (bottomNavigationView != null) {
            bottomNavigationView.setVisibility(View.GONE);
        }
    }

    public void showBottomNav() {
        if (bottomNavigationView != null) {
            bottomNavigationView.setVisibility(View.VISIBLE);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel("medigo_notifications", "MediGo Notifications", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    public void startUserUpdates() {
        if (firebaseAuth.getCurrentUser() == null) return;
        if (userListener != null) userListener.remove();

        String uid = firebaseAuth.getCurrentUser().getUid();
        userListener = db.collection("Users").document(uid)
                .addSnapshotListener((documentSnapshot, e) -> {
                    if (e != null) return;
                    if (documentSnapshot != null && documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null) {
                            dbHelper.saveUser(user);
                            updateUIComponents(user);
                        }
                    }
                });
    }

    public void fetchUserBasicData() {
        startUserUpdates();
    }

    private void updateUIComponents(User user) {
        TextView txtGreetingName = findViewById(R.id.tvGreeting);
        ImageView imgHomeProfile = findViewById(R.id.imgHomeProfile);

        if (txtGreetingName != null) txtGreetingName.setText("Welcome to Medigo,\n" + user.getName());
        
        String imageUrl = user.getProfilePicUrl();

        if (imgHomeProfile != null) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.person)
                    .error(R.drawable.person)
                    .circleCrop()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(imgHomeProfile);
            imgHomeProfile.setOnClickListener(v -> navigateToProfile());
        }

        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            TextView navName = headerView.findViewById(R.id.nav_user_name);
            TextView navEmail = headerView.findViewById(R.id.nav_user_email);
            ImageView navProfilePic = headerView.findViewById(R.id.nav_user_image);
            
            if (navName != null) navName.setText(user.getName());
            if (navEmail != null) navEmail.setText(user.getEmail());
            if (navProfilePic != null) {
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.person)
                        .error(R.drawable.person)
                        .circleCrop()
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(navProfilePic);
            }
        }
        updateMenuVisibility(true);
    }

    public void resetUIForLoggedOutUser() {
        if (userListener != null) userListener.remove();
        dbHelper.clearData();
        TextView txtGreetingName = findViewById(R.id.tvGreeting);
        ImageView imgHomeProfile = findViewById(R.id.imgHomeProfile);
        
        if (txtGreetingName != null) txtGreetingName.setText("Welcome to Medigo");
        if (imgHomeProfile != null) {
            imgHomeProfile.setImageResource(R.drawable.person);
            imgHomeProfile.setOnClickListener(v -> startActivity(new Intent(this, SignInActivity.class)));
        }

        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            TextView navName = headerView.findViewById(R.id.nav_user_name);
            TextView navEmail = headerView.findViewById(R.id.nav_user_email);
            ImageView navProfilePic = headerView.findViewById(R.id.nav_user_image);
            if (navName != null) navName.setText("Guest User");
            if (navEmail != null) navEmail.setText("Please login to continue");
            if (navProfilePic != null) navProfilePic.setImageResource(R.drawable.person);
        }
        updateMenuVisibility(false);
    }

    private void updateMenuVisibility(boolean isLoggedIn) {
        Menu sideMenu = navigationView.getMenu();
        sideMenu.findItem(R.id.side_nav_profile).setVisible(isLoggedIn);
        sideMenu.findItem(R.id.side_nav_my_appointments).setVisible(isLoggedIn);
        sideMenu.findItem(R.id.side_nav_my_bookings).setVisible(isLoggedIn);
        sideMenu.findItem(R.id.side_nav_logout).setVisible(isLoggedIn);
        sideMenu.findItem(R.id.side_nav_login).setVisible(!isLoggedIn);

        Menu bottomMenu = bottomNavigationView.getMenu();
        bottomMenu.findItem(R.id.bottom_nav_profile).setVisible(isLoggedIn);
        bottomMenu.findItem(R.id.bottom_nav_my_bookings).setVisible(isLoggedIn);
    }

    private void setupSearchBar() {
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(etSearch.getText().toString());
                return true;
            }
            return false;
        });
    }

    private void performSearch(String query) {
        if (query.isEmpty()) return;

        String lowerQuery = query.toLowerCase(Locale.ROOT).trim();
        Bundle bundle = new Bundle();

        if (lowerQuery.contains("ambulance") || lowerQuery.contains("emergency")) {
            bundle.putBoolean("isDummy", true);
            bundle.putString("dummyType", "Ambulance");
            ListingFragment fragment = new ListingFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment, true);
        } else if (lowerQuery.contains("home") || lowerQuery.contains("nursing") || lowerQuery.contains("elderly") || lowerQuery.contains("care")) {
            bundle.putBoolean("isDummy", true);
            bundle.putString("dummyType", "HomeCare");
            ListingFragment fragment = new ListingFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment, true);
        } else if (lowerQuery.contains("lab") || lowerQuery.contains("test") || lowerQuery.contains("blood") || lowerQuery.contains("sugar") || lowerQuery.contains("cholesterol")) {
            bundle.putBoolean("isDummy", true);
            bundle.putString("dummyType", "LabTests");
            ListingFragment fragment = new ListingFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment, true);
        } else if (lowerQuery.contains("consultation") || lowerQuery.contains("book") || lowerQuery.contains("visit")) {
            loadFragment(new FindDoctorFragment(), true);
        } else {
            // Default: search for doctors with the query
            bundle.putString("searchQuery", query);
            FindDoctorFragment fragment = new FindDoctorFragment();
            fragment.setArguments(bundle);
            loadFragment(fragment, true);
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        boolean result = true;

        if (itemId == R.id.side_nav_home || itemId == R.id.bottom_nav_home) {
            loadFragment(new HomeFragment());
        } else if (itemId == R.id.side_nav_profile || itemId == R.id.bottom_nav_profile) {
            if (firebaseAuth.getCurrentUser() == null) {
                startActivity(new Intent(this, SignInActivity.class));
                result = false;
            } else {
                loadFragment(new EditProfileFragment());
            }
        } else if (itemId == R.id.side_nav_find_doctor) {
            loadFragment(new FindDoctorFragment());
        } else if (itemId == R.id.side_nav_my_appointments) {
            loadFragment(new MyAppointmentFragment());
        } else if (itemId == R.id.side_nav_my_bookings || itemId == R.id.bottom_nav_my_bookings) {
            if (firebaseAuth.getCurrentUser() == null) {
                startActivity(new Intent(this, SignInActivity.class));
                result = false;
            } else {
                loadFragment(new MyBookingFragment());
            }
        } else if (itemId == R.id.side_nav_settings) {
            loadFragment(new SettingFragment());
        } else if (itemId == R.id.bottom_nav_category) {
            loadFragment(new CategoryFragment());
        } else if (itemId == R.id.side_nav_logout) {
            showLogoutConfirmation();
        } else if (itemId == R.id.side_nav_login) {
            startActivity(new Intent(this, SignInActivity.class));
            result = false;
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return result;
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    firebaseAuth.signOut();
                    resetUIForLoggedOutUser();
                    navigateToHome();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void loadFragment(Fragment fragment) {
        loadFragment(fragment, false);
    }

    public void loadFragment(Fragment fragment, boolean addToBackStack) {
        if (!addToBackStack) {
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }

        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment);
        
        if (addToBackStack) {
            transaction.addToBackStack(null);
        }
        
        transaction.commit();

        updateUIForFragment(fragment);
    }

    private void updateMenuSelection(Fragment fragment) {
        Menu menu = bottomNavigationView.getMenu();
        if (fragment instanceof HomeFragment) {
            menu.findItem(R.id.bottom_nav_home).setChecked(true);
        } else if (fragment instanceof EditProfileFragment) {
            menu.findItem(R.id.bottom_nav_profile).setChecked(true);
        } else if (fragment instanceof MyBookingFragment) {
            menu.findItem(R.id.bottom_nav_my_bookings).setChecked(true);
        } else if (fragment instanceof CategoryFragment) {
            menu.findItem(R.id.bottom_nav_category).setChecked(true);
        } else {
            int size = menu.size();
            for (int i = 0; i < size; i++) {
                menu.getItem(i).setCheckable(false);
                menu.getItem(i).setChecked(false);
                menu.getItem(i).setCheckable(true);
            }
        }
    }
}
