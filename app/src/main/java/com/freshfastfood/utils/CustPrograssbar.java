package com.freshfastfood.utils;

import android.app.ProgressDialog;
import android.content.Context;

import com.freshfastfood.R;

public class CustPrograssbar {
    public static ProgressDialog progressDialog;

    public void prograssCreate(Context context) {
        try {
            if (progressDialog != null && progressDialog.isShowing()) {
                return;
            } else {
                progressDialog = new ProgressDialog(context);
                if (progressDialog != null && !progressDialog.isShowing()) {

                    progressDialog.setMessage(context.getString(R.string.progress_loading));
                    progressDialog.show();
                }
            }
        } catch (Exception e) {

        }
    }

    public void closePrograssBar() {
        if (progressDialog != null) {
            try {
                progressDialog.cancel();
            } catch (Exception e) {
            }
        }
    }
}
