package com.java.medigo.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.java.medigo.Activity.MainActivity;
import com.java.medigo.R;

import java.util.Locale;

public class LanguageFragment extends Fragment {

    private RadioGroup radioGroup;
    private SharedPreferences sharedPreferences;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_language, container, false);

        radioGroup = view.findViewById(R.id.rg_languages);
        sharedPreferences = getActivity().getSharedPreferences("Settings", Context.MODE_PRIVATE);


        String language = sharedPreferences.getString("My_Lang", "en");
        if (language.equals("si")) {
            ((RadioButton) view.findViewById(R.id.rb_sinhala)).setChecked(true);
        } else if (language.equals("ta")) {
            ((RadioButton) view.findViewById(R.id.rb_tamil)).setChecked(true);
        } else {
            ((RadioButton) view.findViewById(R.id.rb_english)).setChecked(true);
        }

        view.findViewById(R.id.btn_save_language).setOnClickListener(v -> {
            int selectedId = radioGroup.getCheckedRadioButtonId();
            String langCode = "en";

            if (selectedId == R.id.rb_sinhala) {
                langCode = "si";
            } else if (selectedId == R.id.rb_tamil) {
                langCode = "ta";
            } else if (selectedId == R.id.rb_english) {
                langCode = "en";
            }

            setLocale(langCode);
        });

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                getParentFragmentManager().popBackStack();
            }
        });

        return view;
    }

    private void setLocale(String lang) {

        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("My_Lang", lang);
        editor.apply();


        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Resources resources = getActivity().getResources();
        Configuration config = resources.getConfiguration();
        config.setLocale(locale);
        resources.updateConfiguration(config, resources.getDisplayMetrics());

        Toast.makeText(getActivity(), "Language Changed!", Toast.LENGTH_SHORT).show();


        Intent intent = new Intent(getActivity(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        getActivity().finish();
    }
}
