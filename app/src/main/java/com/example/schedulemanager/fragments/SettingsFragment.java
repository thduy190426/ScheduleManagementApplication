package com.example.schedulemanager.fragments;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.example.schedulemanager.R;
import com.example.schedulemanager.activities.PinLockActivity;
import com.example.schedulemanager.utils.NotificationHelper;
import com.example.schedulemanager.utils.PreferenceManager;

import android.widget.Toast;

public class SettingsFragment extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final int REQUEST_CODE_RINGTONE_PICKER = 1001;
    private boolean isInternalChange = false;

    private final ActivityResultLauncher<Intent> pinSetupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() != Activity.RESULT_OK) {
                    revertPinToggle(false);
                }
            }
    );

    private final ActivityResultLauncher<Intent> pinDisableLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    new PreferenceManager(requireContext()).setPinLockEnabled(false);
                } else {
                    revertPinToggle(true);
                }
            }
    );

    private void revertPinToggle(boolean enabled) {
        androidx.preference.TwoStatePreference pinPref = findPreference("pin_lock_enabled");
        if (pinPref != null) {
            isInternalChange = true;
            pinPref.setChecked(enabled);
            isInternalChange = false;
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        EditTextPreference namePref = findPreference("user_name");
        if (namePref != null) {
            namePref.setOnPreferenceChangeListener((preference, newValue) -> {
                String name = ((String) newValue).trim();
                if (name.isEmpty()) {
                    Toast.makeText(getContext(), R.string.name_required, Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            });
        }

        Preference changePinPref = findPreference("change_pin");
        if (changePinPref != null) {
            changePinPref.setOnPreferenceClickListener(preference -> {
                Intent intent = new Intent(getActivity(), PinLockActivity.class);
                intent.putExtra(PinLockActivity.EXTRA_MODE, PinLockActivity.MODE_CHANGE);
                if (getActivity() != null) {
                    getActivity().startActivity(intent);
                }
                return true;
            });
        }

        ListPreference timezonePref = findPreference("timezone");
        if (timezonePref != null) {
            String[] ids = java.util.TimeZone.getAvailableIDs();
            String[] entries = new String[ids.length + 1];
            String[] values = new String[ids.length + 1];
            
            entries[0] = getString(R.string.timezone_system);
            values[0] = "system";
            
            System.arraycopy(ids, 0, entries, 1, ids.length);
            System.arraycopy(ids, 0, values, 1, ids.length);
            
            timezonePref.setEntries(entries);
            timezonePref.setEntryValues(values);
            if (timezonePref.getValue() == null) {
                timezonePref.setValue("system");
            }
        }

        Preference manageCategoriesPref = findPreference("manage_categories");
        if (manageCategoriesPref != null) {
            manageCategoriesPref.setOnPreferenceClickListener(preference -> {
                Intent intent = new Intent(getActivity(), com.example.schedulemanager.activities.CategoryManagementActivity.class);
                if (getActivity() != null) {
                    getActivity().startActivity(intent);
                }
                return true;
            });
        }

        Preference soundPref = findPreference("select_reminder_sound");
        if (soundPref != null) {
            soundPref.setOnPreferenceClickListener(preference -> {
                Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION);
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, getString(R.string.settings_select_sound));
                
                String currentUri = new PreferenceManager(requireContext()).getReminderSoundUri();
                if (currentUri != null && !currentUri.isEmpty()) {
                    intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(currentUri));
                }
                
                startActivityForResult(intent, REQUEST_CODE_RINGTONE_PICKER);
                return true;
            });
            updateSoundSummary(soundPref);
        }
    }

    private void updateSoundSummary(Preference preference) {
        String uriStr = new PreferenceManager(requireContext()).getReminderSoundUri();
        if (uriStr != null) {
            Uri uri = Uri.parse(uriStr);
            android.media.Ringtone ringtone = RingtoneManager.getRingtone(getContext(), uri);
            if (ringtone != null) {
                preference.setSummary(ringtone.getTitle(getContext()));
            } else {
                preference.setSummary(getString(R.string.default_sound));
            }
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_RINGTONE_PICKER && resultCode == Activity.RESULT_OK) {
            Uri uri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (uri != null) {
                new PreferenceManager(requireContext()).setReminderSoundUri(uri.toString());
                Preference soundPref = findPreference("select_reminder_sound");
                if (soundPref != null) {
                    updateSoundSummary(soundPref);
                }
                NotificationHelper.createNotificationChannel(requireContext());
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        getPreferenceScreen().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if ("theme_mode".equals(key)) {
            String themeValue = sharedPreferences.getString(key, "-1");
            int mode = Integer.parseInt(themeValue);
            AppCompatDelegate.setDefaultNightMode(mode);
        } else if ("language".equals(key)) {
            String languageCode = sharedPreferences.getString(key, "en");
            
            new PreferenceManager(requireContext()).setLanguage(languageCode);

            androidx.core.os.LocaleListCompat appLocales = androidx.core.os.LocaleListCompat.forLanguageTags(languageCode);
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(appLocales);
            
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), com.example.schedulemanager.activities.MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                getActivity().finish();
            }
        } else if ("pin_lock_enabled".equals(key)) {
            if (isInternalChange) return;

            boolean enabled = sharedPreferences.getBoolean(key, false);
            PreferenceManager prefManager = new PreferenceManager(requireContext());
            
            if (enabled) {
                String savedPin = prefManager.getAppPin();
                if (savedPin.isEmpty()) {
                    Intent intent = new Intent(getActivity(), PinLockActivity.class);
                    intent.putExtra(PinLockActivity.EXTRA_MODE, PinLockActivity.MODE_SETUP);
                    pinSetupLauncher.launch(intent);
                }
            } else {
                String savedPin = prefManager.getAppPin();
                if (!savedPin.isEmpty()) {
                    Intent intent = new Intent(getActivity(), PinLockActivity.class);
                    intent.putExtra(PinLockActivity.EXTRA_MODE, PinLockActivity.MODE_VERIFY_ONLY);
                    pinDisableLauncher.launch(intent);
                }
            }
        } else if ("pin_length".equals(key)) {
            PreferenceManager prefManager = new PreferenceManager(requireContext());
            if (prefManager.isPinLockEnabled()) {
                // If already enabled, changing length requires setting up a new PIN
                Intent intent = new Intent(getActivity(), PinLockActivity.class);
                intent.putExtra(PinLockActivity.EXTRA_MODE, PinLockActivity.MODE_SETUP);
                pinSetupLauncher.launch(intent);
                Toast.makeText(getContext(), R.string.setup_pin_title, Toast.LENGTH_LONG).show();
            }
        }
    }
}
