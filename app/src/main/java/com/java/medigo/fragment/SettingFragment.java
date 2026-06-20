package com.java.medigo.fragment;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.java.medigo.Activity.MainActivity;
import com.java.medigo.R;

public class SettingFragment extends Fragment {

    private SharedPreferences sharedPreferences;
    private SharedPreferences.Editor editor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_setting, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sharedPreferences = getActivity().getSharedPreferences("Settings", Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();


        SwitchCompat switchDarkMode = view.findViewById(R.id.switchDarkMode);
        boolean isDarkMode = sharedPreferences.getBoolean("DarkMode", false);
        if (switchDarkMode != null) {
            switchDarkMode.setChecked(isDarkMode);
            switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    editor.putBoolean("DarkMode", true);
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    editor.putBoolean("DarkMode", false);
                }
                editor.apply();
            });
        }


        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> navigateTo(new EditProfileFragment()));


        view.findViewById(R.id.btnSecurity).setOnClickListener(v -> navigateTo(new SecurityFragment()));


        view.findViewById(R.id.btnLanguage).setOnClickListener(v -> navigateTo(new LanguageFragment()));


        view.findViewById(R.id.btnHelp).setOnClickListener(v -> navigateTo(new HelpSupportFragment()));


        SwitchCompat switchNotif = view.findViewById(R.id.switchNotifications);
        if (switchNotif != null) {
            switchNotif.setOnCheckedChangeListener((buttonView, isChecked) -> {
                String msg = isChecked ? "Notifications Enabled" : "Notifications Disabled";
                Toast.makeText(getActivity(), msg, Toast.LENGTH_SHORT).show();
            });
        }

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToHome();
            }
        });
    }

    private void navigateToHome() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateToHome();
        }
    }

    private void navigateTo(Fragment fragment) {
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack("settings")
                .commit();
    }
}
