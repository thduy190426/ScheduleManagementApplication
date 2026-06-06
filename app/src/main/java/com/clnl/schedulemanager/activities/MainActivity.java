package com.clnl.schedulemanager.activities;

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
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.customview.widget.ViewDragHelper;
import java.lang.reflect.Field;
import java.util.Collections;
import android.graphics.Rect;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.adapters.SearchSuggestionAdapter;
import com.clnl.schedulemanager.databinding.ActivityMainBinding;
import com.clnl.schedulemanager.fragments.AllSchedulesFragment;
import com.clnl.schedulemanager.fragments.DailyFragment;
import com.clnl.schedulemanager.fragments.MonthlyFragment;
import com.clnl.schedulemanager.fragments.SearchableFragment;
import com.clnl.schedulemanager.fragments.TodayFragment;
import com.clnl.schedulemanager.fragments.WeeklyFragment;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.PreferenceManager;
import com.clnl.schedulemanager.utils.QuickAddParser;
import com.clnl.schedulemanager.utils.ShortcutHelper;
import com.clnl.schedulemanager.utils.WorkManagerHelper;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.snackbar.Snackbar;

import android.widget.EditText;
import java.util.Locale;

import timber.log.Timber;

public class MainActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityMainBinding binding;
    private boolean shouldOpenDrawerOnResume = false;
    private boolean isShortcutHandled = false;
    private String cachedGreeting = null;
    private SearchSuggestionAdapter searchSuggestionAdapter;

    private final ActivityResultLauncher<Intent> subActivityLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> shouldOpenDrawerOnResume = false);

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Timber.d("Notification permission granted!");
                } else {
                    Timber.d("Notification permission denied!");
                }
            });

    private final ActivityResultLauncher<Intent> voiceSearchLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    java.util.ArrayList<String> matches = result.getData().getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty()) {
                        String voiceQuery = matches.get(0);
                        MenuItem searchItem = binding.toolbar.getMenu().findItem(R.id.action_search);
                        if (searchItem != null) {
                            SearchView searchView = (SearchView) searchItem.getActionView();
                            if (searchView != null) {
                                searchView.setQuery(voiceQuery, true);
                            }
                        }
                    }
                }
            });

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        isShortcutHandled = false;
        handleShortcutIntent(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        ViewCompat.setOnApplyWindowInsetsListener(binding.drawerLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            return insets;
        });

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
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        binding.drawerLayout.setScrimColor(Color.parseColor("#80000000"));
        binding.drawerLayout.setDrawerElevation(8 * getResources().getDisplayMetrics().density);
        binding.navView.setNavigationItemSelectedListener(this);

        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
        setDrawerEdgeSize(binding.drawerLayout, 0.15f);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.toolbar, R.string.nav_home, R.string.nav_home);
        toggle.getDrawerArrowDrawable().setColor(getColorFromAttr(com.google.android.material.R.attr.colorOnPrimary));
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        setupViewPager();
        setupToolbarDropdown();

        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                binding.viewPager.setUserInputEnabled(false);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                binding.viewPager.setUserInputEnabled(true);
            }
        });

        handleShortcutIntent(getIntent());

        updateDynamicShortcuts();
        
        initializeWorkManager();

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

        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.Theme_ScheduleManager_QuickAddDialog)
                .setTitle(R.string.quick_add_title)
                .setView(dialogView)
                .setPositiveButton(R.string.quick_add_positive, (d, which) -> {
                    String text = input.getText().toString();
                    processQuickAdd(text);
                })
                .setNegativeButton(R.string.quick_add_negative, null)
                .create();

        dialog.setOnShowListener(d -> {
            android.widget.Button addButton = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
            addButton.setEnabled(false);

            input.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    addButton.setEnabled(!s.toString().trim().isEmpty());
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });
        });

        dialog.show();
    }

    private void processQuickAdd(String text) {
        PreferenceManager prefManager = new PreferenceManager(this);
        String language = prefManager.getLanguage();
        
        QuickAddParser.parse(text, language, new QuickAddParser.OnParseResultListener() {
            @Override
            public void onResult(QuickAddParser.Result result) {
                Intent intent = new Intent(MainActivity.this, AddEditScheduleActivity.class);
                intent.putExtra(com.clnl.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_TITLE, result.title);
                intent.putExtra(com.clnl.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_TIME, result.startTime.getTimeInMillis());
                if (result.endTime != null) {
                    intent.putExtra(com.clnl.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_END_TIME, result.endTime.getTimeInMillis());
                }
                intent.putExtra(com.clnl.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_PRIORITY, result.priority.toInt());
                intent.putExtra(com.clnl.schedulemanager.utils.IntentKeys.EXTRA_QUICK_ADD_CATEGORY, result.category.toInt());
                subActivityLauncher.launch(intent);
            }

            @Override
            public void onError(Exception e) {
                Timber.e(e, "Quick add parsing error");
            }
        });
    }

    private int lastGreetingPeriod = -1;
    private boolean lastWasSpecial = false;

    private void updateGreeting() {
        com.clnl.schedulemanager.database.DatabaseHelper dbHelper = com.clnl.schedulemanager.database.DatabaseHelper.getInstance(this);
        String today = com.clnl.schedulemanager.utils.DateTimeUtils.getCurrentDate(this);
        java.util.List<Schedule> todaySchedules = dbHelper.getSchedulesByDate(today);
        boolean hasSpecialDay = false;
        String specialTitle = "";
        for (Schedule s : todaySchedules) {
            if (s.isSpecialDay()) {
                hasSpecialDay = true;
                specialTitle = s.getTitle();
                break;
            }
        }

        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        int period;
        int arrayResId;

        if (hour >= 5 && hour < 12) {
            period = 0;
            arrayResId = R.array.greetings_morning;
        } else if (hour >= 12 && hour < 18) {
            period = 1;
            arrayResId = R.array.greetings_afternoon;
        } else if (hour >= 18 && hour < 22) {
            period = 2;
            arrayResId = R.array.greetings_evening;
        } else {
            period = 3;
            arrayResId = R.array.greetings_night;
        }

        if (cachedGreeting == null || period != lastGreetingPeriod || hasSpecialDay != lastWasSpecial) {
            PreferenceManager prefManager = new PreferenceManager(this);
            String name = prefManager.getUserName();
            if (name == null || name.isEmpty()) {
                name = getString(R.string.app_name);
            }
            
            if (hasSpecialDay) {
                cachedGreeting = String.format(Locale.getDefault(), "✨ %s ✨\n%s", specialTitle, getString(R.string.nav_header_greeting, name));
            } else {
                String[] greetings = getResources().getStringArray(arrayResId);
                String randomGreeting = greetings[new java.util.Random().nextInt(greetings.length)];
                cachedGreeting = String.format(randomGreeting, name);
            }
            lastGreetingPeriod = period;
            lastWasSpecial = hasSpecialDay;
        }

        View headerView = binding.navView.getHeaderView(0);
        if (headerView != null) {
            TextView navHeaderName = headerView.findViewById(R.id.nav_header_name);
            if (navHeaderName != null) {
                navHeaderName.setText(cachedGreeting);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreeting();
        handleShortcutIntent(getIntent());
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
            Timber.e(e, "Error setting drawer edge size");
        }
    }

    private void setupViewPager() {
        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case 1: return new DailyFragment();
                    case 2: return new WeeklyFragment();
                    case 3: return new MonthlyFragment();
                    case 4: return new AllSchedulesFragment();
                    default: return new TodayFragment();
                }
            }

            @Override
            public int getItemCount() {
                return 5;
            }
        });

        binding.viewPager.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateToolbarTitle(position);
            }
        });
    }

    private void setupToolbarDropdown() {
        binding.toolbarTitleContainer.setOnClickListener(v -> {
            androidx.appcompat.widget.PopupMenu popup = new androidx.appcompat.widget.PopupMenu(this, v);
            popup.getMenu().add(0, 0, 0, R.string.tab_today);
            popup.getMenu().add(0, 1, 1, R.string.tab_daily);
            popup.getMenu().add(0, 2, 2, R.string.tab_weekly);
            popup.getMenu().add(0, 3, 3, R.string.tab_monthly);
            popup.getMenu().add(0, 4, 4, R.string.tab_all);

            popup.setOnMenuItemClickListener(item -> {
                binding.viewPager.setCurrentItem(item.getItemId(), true);
                return true;
            });
            popup.show();
        });
    }

    private void updateToolbarTitle(int position) {
        int titleRes;
        switch (position) {
            case 1: titleRes = R.string.tab_daily; break;
            case 2: titleRes = R.string.tab_weekly; break;
            case 3: titleRes = R.string.tab_monthly; break;
            case 4: titleRes = R.string.tab_all; break;
            default: titleRes = R.string.tab_today; break;
        }
        binding.toolbarTitle.setText(titleRes);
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
                searchView.setMaxWidth(Integer.MAX_VALUE); 

                searchSuggestionAdapter = new SearchSuggestionAdapter(this, null, query -> {
                    new PreferenceManager(this).removeSearchQuery(query);
                    updateSearchSuggestions(searchView, searchView.getQuery().toString());
                });
                searchView.setSuggestionsAdapter(searchSuggestionAdapter);

                @SuppressLint("DiscouragedApi") int closeButtonId = searchView.getContext().getResources().getIdentifier("androidx.appcompat:id/search_close_btn", null, null);
                android.widget.ImageView closeButton = searchView.findViewById(closeButtonId);
                if (closeButton != null) {
                    closeButton.setColorFilter(getColorFromAttr(com.google.android.material.R.attr.colorOnPrimary));
                }

                @SuppressLint("DiscouragedApi") int voiceButtonId = searchView.getContext().getResources().getIdentifier("androidx.appcompat:id/search_voice_btn", null, null);
                android.widget.ImageView voiceButton = searchView.findViewById(voiceButtonId);
                if (voiceButton != null) {
                    voiceButton.setVisibility(View.VISIBLE);
                    voiceButton.setImageResource(android.R.drawable.ic_btn_speak_now);
                    voiceButton.setColorFilter(getColorFromAttr(com.google.android.material.R.attr.colorOnPrimary));
                    voiceButton.setOnClickListener(v -> {
                        Intent voiceIntent = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                        voiceIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                        voiceIntent.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_search_prompt));
                        try {
                            voiceSearchLauncher.launch(voiceIntent);
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this, "Voice search not supported", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
                    @Override
                    public boolean onMenuItemActionExpand(@NonNull MenuItem item) {
                        binding.toolbar.setNavigationIcon(android.R.drawable.ic_menu_close_clear_cancel);
                        if (binding.toolbar.getNavigationIcon() != null) {
                            binding.toolbar.getNavigationIcon().setTint(getColorFromAttr(com.google.android.material.R.attr.colorOnPrimary));
                        }
                        binding.toolbar.setNavigationOnClickListener(v -> searchItem.collapseActionView());
                        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
                        binding.viewPager.setAlpha(0.3f);
                        binding.fabAdd.hide();
                        updateSearchSuggestions(searchView, "");
                        return true;
                    }

                    @Override
                    public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
                        binding.toolbar.setNavigationOnClickListener(v -> binding.drawerLayout.openDrawer(GravityCompat.START));

                        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                                MainActivity.this, binding.drawerLayout, binding.toolbar, R.string.nav_home, R.string.nav_home);
                        toggle.getDrawerArrowDrawable().setColor(getColorFromAttr(com.google.android.material.R.attr.colorOnPrimary));
                        binding.drawerLayout.addDrawerListener(toggle);
                        toggle.syncState();
                        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED);
                        binding.viewPager.setAlpha(1.0f);
                        binding.fabAdd.show();
                        return true;
                    }
                });


                searchView.setOnSearchClickListener(v -> {
                    Intent voiceIntent = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    voiceIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    voiceIntent.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_search_prompt));
                    
                    PackageManager pm = getPackageManager();
                    if (voiceIntent.resolveActivity(pm) != null) {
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
                        if (cursor != null) {
                            @SuppressLint("Range") long id = cursor.getLong(cursor.getColumnIndex(BaseColumns._ID));
                            @SuppressLint("Range") String query = cursor.getString(cursor.getColumnIndex("history"));
                            
                            if (id == -1) {
                                new PreferenceManager(MainActivity.this).clearSearchHistory();
                                updateSearchSuggestions(searchView, "");
                            } else {
                                searchView.setQuery(query, true);
                            }
                        }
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
        
        if (!history.isEmpty() && query.isEmpty()) {
            cursor.addRow(new Object[]{-1, getString(R.string.clear_history)});
        }

        if (searchSuggestionAdapter != null) {
            searchSuggestionAdapter.changeCursor(cursor);
        } else {
            searchView.getSuggestionsAdapter().changeCursor(cursor);
        }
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

    private void handleShortcutIntent(Intent intent) {
        if (intent == null || isShortcutHandled) return;

        String action = ShortcutHelper.getActionFromIntent(intent);
        if (action == null) return;

        isShortcutHandled = true;
        binding.drawerLayout.postDelayed(() -> {
            switch (action) {
                case ShortcutHelper.ACTION_ADD_SCHEDULE:
                    reportShortcutUsed("add_schedule");
                    openAddSchedule();
                    break;

                case ShortcutHelper.ACTION_VIEW_TODAY:
                    reportShortcutUsed("view_today");
                    navigateToTab(0);
                    break;

                case ShortcutHelper.ACTION_OPEN_CALENDAR:
                    reportShortcutUsed("open_calendar");
                    openCalendar();
                    break;

                case ShortcutHelper.ACTION_SEARCH_SCHEDULES:
                    reportShortcutUsed("search_schedules");
                    openSearch();
                    break;

                case ShortcutHelper.ACTION_VIEW_STATISTICS:
                    reportShortcutUsed("statistics");
                    openStatistics();
                    break;
            }
        }, 300);
    }

    private void openAddSchedule() {
        Intent intent = new Intent(this, AddEditScheduleActivity.class);
        subActivityLauncher.launch(intent);
    }

    private void navigateToTab(int position) {
        if (binding.viewPager != null && position >= 0 && position < 5) {
            binding.viewPager.setCurrentItem(position, true);
        }
    }

    private void openCalendar() {
        Intent intent = new Intent(this, CalendarActivity.class);
        subActivityLauncher.launch(intent);
    }

    private void openSearch() {
        if (binding.toolbar.getMenu().findItem(R.id.action_search) != null) {
            binding.toolbar.getMenu().findItem(R.id.action_search).expandActionView();
        }
    }

    private void openStatistics() {
        Intent intent = new Intent(this, StatisticsActivity.class);
        subActivityLauncher.launch(intent);
    }

    private void updateDynamicShortcuts() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            ShortcutHelper shortcutHelper = new ShortcutHelper(this);
            shortcutHelper.updateDynamicShortcuts();
        }
    }

    private void reportShortcutUsed(String shortcutId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            ShortcutHelper shortcutHelper = new ShortcutHelper(this);
            shortcutHelper.reportShortcutUsed(shortcutId);
        }
    }

    private void initializeWorkManager() {
        WorkManagerHelper.scheduleAllPeriodicTasks(this);
        Timber.d("WorkManager periodic tasks initialized");
    }
}
