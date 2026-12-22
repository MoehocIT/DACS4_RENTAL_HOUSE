package com.example.dacs3;

import android.app.Application;
import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;

public class Dacs3Application extends Application {
    @Override public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
        AppCheckInitializer.install(FirebaseAppCheck.getInstance());
        FavoriteRooms.initialize(this);
    }
}
