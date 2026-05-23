package com.example.schedulemanager.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ActivityPinLockBinding;
import com.example.schedulemanager.utils.PreferenceManager;

import java.util.ArrayList;
import java.util.List;

public class PinLockActivity extends BaseActivity {

    public static final String EXTRA_MODE = "extra_mode";
    public static final int MODE_UNLOCK = 0;
    public static final int MODE_SETUP = 1;
    public static final int MODE_CHANGE = 2;
    public static final int MODE_VERIFY_ONLY = 3;

    private ActivityPinLockBinding binding;
    private int currentMode = MODE_UNLOCK;
    private boolean isVerifyingOldPin = false;
    private PreferenceManager prefManager;
    private int pinLength = 4;
    private String firstPin = "";
    private StringBuilder inputPin = new StringBuilder();
    private List<View> dotViews;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPinLockBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefManager = new PreferenceManager(this);
        pinLength = prefManager.getPinLength();
        currentMode = getIntent().getIntExtra(EXTRA_MODE, MODE_UNLOCK);
        
        if (currentMode == MODE_CHANGE) {
            String savedPin = prefManager.getAppPin();
            if (savedPin.isEmpty()) {
                currentMode = MODE_SETUP;
            } else {
                isVerifyingOldPin = true;
                // Important: Use length of saved PIN for verification
                pinLength = savedPin.length();
            }
        } else if (currentMode == MODE_UNLOCK || currentMode == MODE_VERIFY_ONLY) {
            String savedPin = prefManager.getAppPin();
            if (!savedPin.isEmpty()) {
                pinLength = savedPin.length();
            }
        }

        initDots();
        initKeypad();

        updateUI();
    }

    private void initDots() {
        dotViews = new ArrayList<>();
        dotViews.add(binding.dot1);
        dotViews.add(binding.dot2);
        dotViews.add(binding.dot3);
        dotViews.add(binding.dot4);
        dotViews.add(binding.dot5);
        dotViews.add(binding.dot6);

        for (int i = 0; i < dotViews.size(); i++) {
            dotViews.get(i).setVisibility(i < pinLength ? View.VISIBLE : View.GONE);
        }
    }

    private void initKeypad() {
        binding.btn0.setOnClickListener(v -> addDigit("0"));
        binding.btn1.setOnClickListener(v -> addDigit("1"));
        binding.btn2.setOnClickListener(v -> addDigit("2"));
        binding.btn3.setOnClickListener(v -> addDigit("3"));
        binding.btn4.setOnClickListener(v -> addDigit("4"));
        binding.btn5.setOnClickListener(v -> addDigit("5"));
        binding.btn6.setOnClickListener(v -> addDigit("6"));
        binding.btn7.setOnClickListener(v -> addDigit("7"));
        binding.btn8.setOnClickListener(v -> addDigit("8"));
        binding.btn9.setOnClickListener(v -> addDigit("9"));
        
        binding.btnDelete.setOnClickListener(v -> removeDigit());
    }

    private void addDigit(String digit) {
        if (inputPin.length() < pinLength) {
            inputPin.append(digit);
            updateDots();
            if (inputPin.length() == pinLength) {
                setKeypadEnabled(false);
                binding.layoutDots.postDelayed(() -> {
                    handlePinEntry(inputPin.toString());
                }, 200);
            }
        }
    }

    private void removeDigit() {
        if (inputPin.length() > 0) {
            inputPin.deleteCharAt(inputPin.length() - 1);
            updateDots();
        }
    }

    private void updateDots() {
        for (int i = 0; i < dotViews.size(); i++) {
            if (i < pinLength) {
                if (i < inputPin.length()) {
                    dotViews.get(i).setBackgroundResource(R.drawable.pin_dot_filled);
                } else {
                    dotViews.get(i).setBackgroundResource(R.drawable.pin_dot_empty);
                }
            }
        }
    }

    private void handlePinEntry(String pin) {
        if (currentMode == MODE_UNLOCK) {
            handleUnlock(pin);
        } else if (currentMode == MODE_VERIFY_ONLY) {
            handleVerifyOnly(pin);
        } else if (isVerifyingOldPin) {
            handleVerifyOldPin(pin);
        } else {
            handleSetup(pin);
        }
    }

    private void handleVerifyOnly(String pin) {
        String savedPin = prefManager.getAppPin();
        if (pin.equals(savedPin)) {
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, R.string.wrong_pin, Toast.LENGTH_SHORT).show();
            updateUI();
        }
    }

    private void handleVerifyOldPin(String pin) {
        String savedPin = prefManager.getAppPin();
        if (pin.equals(savedPin)) {
            isVerifyingOldPin = false;
            firstPin = "";
            // Reset pinLength to preferred length for the new PIN
            pinLength = prefManager.getPinLength();
            initDots(); 
            Toast.makeText(this, R.string.enter_new_pin, Toast.LENGTH_SHORT).show();
            updateUI();
        } else {
            Toast.makeText(this, R.string.wrong_pin, Toast.LENGTH_SHORT).show();
            updateUI();
        }
    }

    private void updateUI() {
        if (currentMode == MODE_UNLOCK || currentMode == MODE_VERIFY_ONLY) {
            binding.tvTitle.setText(R.string.unlock_title);
        } else if (isVerifyingOldPin) {
            binding.tvTitle.setText(R.string.enter_old_pin);
        } else {
            if (firstPin.isEmpty()) {
                binding.tvTitle.setText(currentMode == MODE_CHANGE ? R.string.enter_new_pin : R.string.setup_pin_title);
            } else {
                binding.tvTitle.setText(currentMode == MODE_CHANGE ? R.string.confirm_new_pin : R.string.confirm_pin);
            }
        }
        inputPin.setLength(0);
        updateDots();
        setKeypadEnabled(true);
    }

    private void setKeypadEnabled(boolean enabled) {
        float alpha = enabled ? 1.0f : 0.5f;
        binding.btn0.setEnabled(enabled); binding.btn0.setAlpha(alpha);
        binding.btn1.setEnabled(enabled); binding.btn1.setAlpha(alpha);
        binding.btn2.setEnabled(enabled); binding.btn2.setAlpha(alpha);
        binding.btn3.setEnabled(enabled); binding.btn3.setAlpha(alpha);
        binding.btn4.setEnabled(enabled); binding.btn4.setAlpha(alpha);
        binding.btn5.setEnabled(enabled); binding.btn5.setAlpha(alpha);
        binding.btn6.setEnabled(enabled); binding.btn6.setAlpha(alpha);
        binding.btn7.setEnabled(enabled); binding.btn7.setAlpha(alpha);
        binding.btn8.setEnabled(enabled); binding.btn8.setAlpha(alpha);
        binding.btn9.setEnabled(enabled); binding.btn9.setAlpha(alpha);
        binding.btnDelete.setEnabled(enabled); binding.btnDelete.setAlpha(alpha);
    }

    private void handleUnlock(String pin) {
        String savedPin = prefManager.getAppPin();
        if (pin.equals(savedPin)) {
            Intent intent;
            String shortcutAction = getIntent().getStringExtra("shortcut_action");
            if ("android.intent.action.VIEW".equals(shortcutAction)) {
                intent = new Intent(this, AddEditScheduleActivity.class);
            } else {
                intent = new Intent(this, MainActivity.class);
            }
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, R.string.wrong_pin, Toast.LENGTH_SHORT).show();
            updateUI();
        }
    }

    private void handleSetup(String pin) {
        if (firstPin.isEmpty()) {
            firstPin = pin;
            updateUI();
        } else {
            if (pin.equals(firstPin)) {
                prefManager.setAppPin(pin);
                prefManager.setPinLockEnabled(true);
                Toast.makeText(this, R.string.pin_saved, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, R.string.pin_mismatch, Toast.LENGTH_SHORT).show();
                firstPin = "";
                updateUI();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (currentMode == MODE_UNLOCK) {
            finishAffinity();
        } else {
            super.onBackPressed();
        }
    }
}
