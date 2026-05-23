package com.example.schedulemanager.activities;

import android.content.Intent;
import android.os.Bundle;

import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ActivityOnboardingBinding;
import com.example.schedulemanager.utils.PreferenceManager;

public class OnboardingActivity extends BaseActivity {

    private static final String TAG = "OnboardingActivity";
    private ActivityOnboardingBinding binding;
    private PreferenceManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefManager = new PreferenceManager(this);

        binding.nameEditText.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.nameInputLayout.setError(null);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        binding.getStartedButton.setOnClickListener(v -> {
            String name = binding.nameEditText.getText().toString().trim();
            if (name.isEmpty()) {
                binding.nameInputLayout.setError(getString(R.string.name_required));
                binding.nameEditText.requestFocus();
            } else {
                prefManager.setUserName(name);
                navigateToPermissions();
            }
        });
    }

    private void navigateToPermissions() {
        Intent intent = new Intent(this, PermissionActivity.class);
        startActivity(intent);
    }
}
