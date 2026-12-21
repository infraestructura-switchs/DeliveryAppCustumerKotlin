package com.freshfastfood;

import android.os.Bundle;

import com.freshfastfood.activity.LocaleAwareActivity;

public class MainActivity extends LocaleAwareActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
