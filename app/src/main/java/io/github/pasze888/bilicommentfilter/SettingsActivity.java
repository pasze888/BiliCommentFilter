package io.github.pasze888.bilicommentfilter;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;

public final class SettingsActivity extends AppCompatActivity {
    private MaterialSwitch moduleEnableSwitch;
    private MaterialSwitch usernameFilterSwitch;
    private MaterialSwitch keywordFilterSwitch;
    private MaterialSwitch levelFilterSwitch;
    private TextInputEditText usernameInput;
    private TextInputEditText keywordInput;
    private Slider levelSlider;
    private TextView levelValue;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences(FilterConfig.PREFS_NAME, MODE_PRIVATE);

        moduleEnableSwitch = findViewById(R.id.module_enable_switch);
        usernameFilterSwitch = findViewById(R.id.username_filter_switch);
        keywordFilterSwitch = findViewById(R.id.keyword_filter_switch);
        levelFilterSwitch = findViewById(R.id.level_filter_switch);
        usernameInput = findViewById(R.id.username_input);
        keywordInput = findViewById(R.id.keyword_input);
        levelSlider = findViewById(R.id.level_slider);
        levelValue = findViewById(R.id.level_value);
        MaterialButton saveButton = findViewById(R.id.save_button);

        moduleEnableSwitch.setChecked(prefs.getBoolean(FilterConfig.KEY_ENABLED, true));
        usernameFilterSwitch.setChecked(prefs.getBoolean(FilterConfig.KEY_FILTER_USERNAMES, false));
        keywordFilterSwitch.setChecked(prefs.getBoolean(FilterConfig.KEY_FILTER_KEYWORDS, false));
        levelFilterSwitch.setChecked(prefs.getBoolean(FilterConfig.KEY_FILTER_LEVEL, false));
        usernameInput.setText(prefs.getString(FilterConfig.KEY_USERNAMES, ""));
        keywordInput.setText(prefs.getString(FilterConfig.KEY_KEYWORDS, ""));
        levelSlider.setValue(prefs.getInt(FilterConfig.KEY_MIN_LEVEL, FilterConfig.DEFAULT_MIN_LEVEL));

        moduleEnableSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> updateControls());
        usernameFilterSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> updateControls());
        keywordFilterSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> updateControls());
        levelFilterSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> updateControls());
        levelSlider.addOnChangeListener((slider, value, fromUser) -> updateLevelLabel());
        saveButton.setOnClickListener(view -> save());

        updateControls();
        updateLevelLabel();
    }

    private void updateControls() {
        boolean master = moduleEnableSwitch.isChecked();
        usernameFilterSwitch.setEnabled(master);
        keywordFilterSwitch.setEnabled(master);
        levelFilterSwitch.setEnabled(master);

        usernameInput.setEnabled(master && usernameFilterSwitch.isChecked());
        keywordInput.setEnabled(master && keywordFilterSwitch.isChecked());
        levelSlider.setEnabled(master && levelFilterSwitch.isChecked());
    }

    private void updateLevelLabel() {
        levelValue.setText(getString(R.string.level_value, (int) levelSlider.getValue()));
    }

    private void save() {
        prefs.edit()
                .putBoolean(FilterConfig.KEY_ENABLED, moduleEnableSwitch.isChecked())
                .putBoolean(FilterConfig.KEY_FILTER_USERNAMES, usernameFilterSwitch.isChecked())
                .putString(FilterConfig.KEY_USERNAMES, usernameInput.getText() == null
                        ? "" : usernameInput.getText().toString().trim())
                .putBoolean(FilterConfig.KEY_FILTER_KEYWORDS, keywordFilterSwitch.isChecked())
                .putString(FilterConfig.KEY_KEYWORDS, keywordInput.getText() == null
                        ? "" : keywordInput.getText().toString().trim())
                .putBoolean(FilterConfig.KEY_FILTER_LEVEL, levelFilterSwitch.isChecked())
                .putInt(FilterConfig.KEY_MIN_LEVEL, (int) levelSlider.getValue())
                .commit();
        RemoteSettings.push(prefs, ModuleApplication.getService());
        Toast.makeText(this, R.string.saved_toast, Toast.LENGTH_SHORT).show();
    }
}
