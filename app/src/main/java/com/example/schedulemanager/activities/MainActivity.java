package com.example.schedulemanager.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.database.MatrixCursor;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.BaseColumns;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.cursoradapter.widget.CursorAdapter;
import androidx.cursoradapter.widget.SimpleCursorAdapter;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.customview.widget.ViewDragHelper;
import java.lang.reflect.Field;
import java.util.Collections;
import android.graphics.Rect;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ActivityMainBinding;
import com.example.schedulemanager.fragments.AllSchedulesFragment;
import com.example.schedulemanager.fragments.SearchableFragment;
import com.example.schedulemanager.fragments.TodayFragment;
import com.example.schedulemanager.fragments.WeeklyFragment;
import com.example.schedulemanager.utils.PreferenceManager;
import com.example.schedulemanager.utils.QuickAddParser;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayoutMediator;

import android.widget.EditText;
import androidx.appcompat.app.AlertDialog;

public class MainActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private static final String TAG = "MainActivity";

    private ActivityMainBinding binding;
    private boolean shouldOpenDrawerOnResume = false;

    private final ActivityResultLauncher<Intent> subActivityLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK) {
                    shouldOpenDrawerOnResume = true;
                } else {
                    shouldOpenDrawerOnResume = false;
                }
            });

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Log.d(TAG, "Notification permission granted!");
                } else {
                    Log.d(TAG, "Notification permission denied!");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        checkNotificationPermission();
        checkExactAlarmPermission();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }

        binding.drawerLayout.setScrimColor(Color.parseColor("#80000000"));
        binding.drawerLayout.setDrawerElevation(8 * getResources().getDisplayMetrics().density);
        binding.navView.setNavigationItemSelectedListener(this);

        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
        setDrawerEdgeSize(binding.drawerLayout, 0.15f); 

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.toolbar, R.string.nav_home, R.string.nav_home);
        toggle.getDrawerArrowDrawable().setColor(Color.WHITE);
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        setupViewPager();

        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                binding.viewPager.setUserInputEnabled(false);
                updateGreeting();
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                binding.viewPager.setUserInputEnabled(true);
            }
        });

        if (getIntent().getBooleanExtra("OPEN_DRAWER", false)) {
            binding.drawerLayout.openDrawer(GravityCompat.START);
        }

        updateGreeting();

        binding.fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditScheduleActivity.class);
            subActivityLauncher.launch(intent);
        });

        binding.fabAdd.setOnLongClickListener(v -> {
            showQuickAddDialog();
            return true;
        });
    }

    private void showQuickAddDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_quick_add, null);
        EditText input = dialogView.findViewById(R.id.etQuickAdd);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.Theme_ScheduleManager_QuickAddDialog)
                .setTitle(R.string.quick_add_title)
                .setView(dialogView)
                .setPositiveButton(R.string.quick_add_positive, (dialog, which) -> {
                    String text = input.getText().toString();
                    if (!text.isEmpty()) {
                        processQuickAdd(text);
                    }
                })
                .setNegativeButton(R.string.quick_add_negative, null)
                .show();
    }

    private void processQuickAdd(String text) {
        PreferenceManager prefManager = new PreferenceManager(this);
        String language = prefManager.getLanguage();
        QuickAddParser.Result result = QuickAddParser.parse(text, language);
        
        Intent intent = new Intent(this, AddEditScheduleActivity.class);
        intent.putExtra(com.example.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_TITLE, result.title);
        intent.putExtra(com.example.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_TIME, result.startTime.getTimeInMillis());
        if (result.endTime != null) {
            intent.putExtra(com.example.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_END_TIME, result.endTime.getTimeInMillis());
        }
        intent.putExtra(com.example.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_PRIORITY, result.priority.toInt());
        subActivityLauncher.launch(intent);
    }

    private void updateGreeting() {
        TextView navHeaderName = binding.navView.getHeaderView(0).findViewById(R.id.nav_header_name);
        if (navHeaderName != null) {
            String userName = new PreferenceManager(this).getUserName();
            int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
            int greetingResId;
            
            if (hour >= 5 && hour < 12) {
                greetingResId = R.string.greeting_morning;
            } else if (hour >= 12 && hour < 18) {
                greetingResId = R.string.greeting_afternoon;
            } else if (hour >= 18 && hour < 22) {
                greetingResId = R.string.greeting_evening;
            } else {
                greetingResId = R.string.greeting_night;
            }
            
            navHeaderName.setText(getString(greetingResId, userName));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreeting();
        if (shouldOpenDrawerOnResume) {
            binding.drawerLayout.postDelayed(() -> binding.drawerLayout.openDrawer(GravityCompat.START), 100);
            shouldOpenDrawerOnResume = false;
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            int edgeWidth = (int) (40 * getResources().getDisplayMetrics().density);
            Rect rect = new Rect(0, 0, edgeWidth, getResources().getDisplayMetrics().heightPixels);
            binding.drawerLayout.setSystemGestureExclusionRects(Collections.singletonList(rect));
        }
    }

    private void setDrawerEdgeSize(DrawerLayout drawerLayout, float displayWidthPercentage) {
        try {
            Field leftDraggerField = drawerLayout.getClass().getDeclaredField("mLeftDragger");
            leftDraggerField.setAccessible(true);
            ViewDragHelper leftDragger = (ViewDragHelper) leftDraggerField.get(drawerLayout);
            if (leftDragger == null) return;

            Field edgeSizeField = leftDragger.getClass().getDeclaredField("mEdgeSize");
            edgeSizeField.setAccessible(true);

            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            getWindowManager().getDefaultDisplay().getMetrics(dm);
            int newEdgeSize = (int) (dm.widthPixels * displayWidthPercentage);
            edgeSizeField.setInt(leftDragger, Math.max(edgeSizeField.getInt(leftDragger), newEdgeSize));
        } catch (Exception e) {
            Log.e("MainActivity", "Error setting drawer edge size", e);
        }
    }

    private void setupViewPager() {
        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case 1: return new WeeklyFragment();
                    case 2: return new AllSchedulesFragment();
                    default: return new TodayFragment();
                }
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText(R.string.tab_today); break;
                case 1: tab.setText(R.string.tab_weekly); break;
                case 2: tab.setText(R.string.tab_all); break;
            }
        }).attach();
    }

    private void checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S ||
                Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                Snackbar.make(binding.getRoot(), R.string.exact_alarm_permission_needed, Snackbar.LENGTH_INDEFINITE)
                        .setAction(R.string.action_grant, v -> {
                            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                            intent.setData(Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        })
                        .show();
            }
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        if (searchItem != null) {
            SearchView searchView = (SearchView) searchItem.getActionView();
            if (searchView != null) {
                searchView.setQueryHint(getString(R.string.search_hint));

                final String[] from = new String[]{"history"};
                final int[] to = new int[]{R.id.tvSearchText};
                SimpleCursorAdapter suggestionAdapter = new SimpleCursorAdapter(this,
                        R.layout.item_search_suggestion, null, from, to, CursorAdapter.FLAG_REGISTER_CONTENT_OBSERVER);
                searchView.setSuggestionsAdapter(suggestionAdapter);

                @SuppressLint("DiscouragedApi") int closeButtonId = searchView.getContext().getResources().getIdentifier("androidx.appcompat:id/search_close_btn", null, null);
                android.widget.ImageView closeButton = searchView.findViewById(closeButtonId);
                if (closeButton != null) {
                    closeButton.setColorFilter(Color.WHITE);
                }

                searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
                    @Override
                    public boolean onMenuItemActionExpand(@NonNull MenuItem item) {
                        binding.toolbar.setNavigationIcon(android.R.drawable.ic_menu_close_clear_cancel);
                        if (binding.toolbar.getNavigationIcon() != null) {
                            binding.toolbar.getNavigationIcon().setTint(Color.WHITE);
                        }
                        binding.toolbar.setNavigationOnClickListener(v -> searchItem.collapseActionView());
                        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
                        updateSearchSuggestions(searchView, "");
                        return true;
                    }

                    @Override
                    public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
                        binding.toolbar.setNavigationOnClickListener(v -> binding.drawerLayout.openDrawer(GravityCompat.START));

                        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                                MainActivity.this, binding.drawerLayout, binding.toolbar, R.string.nav_home, R.string.nav_home);
                        toggle.getDrawerArrowDrawable().setColor(Color.WHITE);
                        binding.drawerLayout.addDrawerListener(toggle);
                        toggle.syncState();
                        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
                        return true;
                    }
                });

                searchView.setOnSuggestionListener(new SearchView.OnSuggestionListener() {
                    @Override
                    public boolean onSuggestionSelect(int position) {
                        return false;
                    }

                    @Override
                    public boolean onSuggestionClick(int position) {
                        android.database.Cursor cursor = (android.database.Cursor) searchView.getSuggestionsAdapter().getItem(position);
                        @SuppressLint("Range") String query = cursor.getString(cursor.getColumnIndex("history"));
                        searchView.setQuery(query, true);
                        return true;
                    }
                });

                searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                    private Runnable searchRunnable;

                    @Override
                    public boolean onQueryTextSubmit(String query) {
                        if (searchRunnable != null) handler.removeCallbacks(searchRunnable);
                        new PreferenceManager(MainActivity.this).addSearchQuery(query);
                        dispatchSearch(query);
                        searchView.clearFocus();
                        return true;
                    }

                    @Override
                    public boolean onQueryTextChange(String newText) {
                        updateSearchSuggestions(searchView, newText);
                        if (searchRunnable != null) handler.removeCallbacks(searchRunnable);
                        searchRunnable = () -> dispatchSearch(newText);
                        handler.postDelayed(searchRunnable, 300); 
                        return true;
                    }
                });
            }
        }

        return true;
    }

    private void updateSearchSuggestions(SearchView searchView, String query) {
        PreferenceManager prefManager = new PreferenceManager(this);
        java.util.List<String> history = prefManager.getSearchHistory();
        
        MatrixCursor cursor = new MatrixCursor(new String[]{BaseColumns._ID, "history"});
        int id = 0;
        for (String item : history) {
            if (query.isEmpty() || item.toLowerCase().contains(query.toLowerCase())) {
                cursor.addRow(new Object[]{id++, item});
            }
        }
        searchView.getSuggestionsAdapter().changeCursor(cursor);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_sort) {
            Fragment currentFragment = getSupportFragmentManager().findFragmentByTag("f" + binding.viewPager.getCurrentItem());
            if (currentFragment instanceof SearchableFragment) {
                ((SearchableFragment) currentFragment).onSortRequested();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void dispatchSearch(String query) {
        Fragment currentFragment = getSupportFragmentManager().findFragmentByTag("f" + binding.viewPager.getCurrentItem());
        if (currentFragment instanceof SearchableFragment) {
            ((SearchableFragment) currentFragment).onSearch(query);
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        Intent intent = null;

        if (id == R.id.nav_calendar) {
            intent = new Intent(this, CalendarActivity.class);
        } else if (id == R.id.nav_statistics) {
            intent = new Intent(this, StatisticsActivity.class);
        } else if (id == R.id.nav_settings) {
            intent = new Intent(this, SettingsActivity.class);
        } else if (id == R.id.nav_backup) {
            intent = new Intent(this, BackupActivity.class);
        } else if (id == R.id.nav_export) {
            intent = new Intent(this, ExportActivity.class);
        } else if (id == R.id.nav_trash) {
            intent = new Intent(this, TrashActivity.class);
        }

        binding.drawerLayout.closeDrawer(GravityCompat.START);

        if (intent != null) {
            Intent finalIntent = intent;
            binding.drawerLayout.postDelayed(() -> subActivityLauncher.launch(finalIntent), 250);
        }

        return true;
    }
}
