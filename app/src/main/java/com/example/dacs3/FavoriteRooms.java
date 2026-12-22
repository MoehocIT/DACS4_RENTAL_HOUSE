package com.example.dacs3;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Keeps a device cache and synchronizes signed-in users' saved rooms. */
public final class FavoriteRooms {
    private static SharedPreferences prefs;
    private static String uid;
    private static ListenerRegistration registration;
    private static final Set<Runnable> listeners = new HashSet<>();
    private FavoriteRooms() { }

    public static void initialize(Context context) {
        if (prefs != null) return;
        prefs = context.getApplicationContext().getSharedPreferences("favorite_rooms", Context.MODE_PRIVATE);
        FirebaseAuth.getInstance().addAuthStateListener(auth ->
                switchAccount(auth.getCurrentUser() == null ? null : auth.getCurrentUser().getUid()));
    }

    private static String key(String account) { return account == null ? "ids" : "ids_" + account; }
    private static Set<String> read(String account) {
        return new HashSet<>(prefs.getStringSet(key(account), new HashSet<>()));
    }
    private static void store(String account, Set<String> ids) {
        prefs.edit().putStringSet(key(account), new HashSet<>(ids)).apply();
    }
    private static void changed() {
        for (Runnable listener : new ArrayList<>(listeners)) listener.run();
    }
    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }
    public static boolean contains(Context context, String id) { return read(uid).contains(id); }

    private static void switchAccount(String account) {
        if (java.util.Objects.equals(uid, account)) return;
        if (registration != null) { registration.remove(); registration = null; }
        uid = account;
        if (account == null) { changed(); return; }
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        var collection = db.collection("Users").document(account).collection("Favorites");
        Set<String> guest = read(null);
        if (!guest.isEmpty()) {
            Set<String> combined = read(account);
            combined.addAll(guest);
            store(account, combined);
            var ids = new ArrayList<>(guest);
            for (int start = 0; start < ids.size(); start += 400) {
                Set<String> part = new HashSet<>(ids.subList(start, Math.min(start + 400, ids.size())));
                WriteBatch batch = db.batch();
                for (String id : part) {
                    Map<String, Object> data = new HashMap<>();
                    data.put("createdAt", FieldValue.serverTimestamp());
                    batch.set(collection.document(id), data);
                }
                batch.commit().addOnSuccessListener(unused -> {
                    Set<String> remaining = read(null);
                    remaining.removeAll(part);
                    store(null, remaining);
                }).addOnFailureListener(error -> Log.w("FavoriteRooms", "Could not merge saved rooms", error));
            }
        }
        registration = collection.addSnapshotListener((snapshot, error) -> {
            if (!account.equals(uid) || error != null || snapshot == null) return;
            if (snapshot.getMetadata().isFromCache() && !snapshot.getMetadata().hasPendingWrites()) return;
            Set<String> ids = new HashSet<>();
            for (var document : snapshot.getDocuments()) ids.add(document.getId());
            store(account, ids);
            changed();
        });
        changed();
    }

    public static void toggle(Context context, String id) {
        String account = uid;
        Set<String> ids = read(account);
        boolean added = ids.add(id);
        if (!added) ids.remove(id);
        store(account, ids);
        changed();
        if (account == null) return;
        var reference = FirebaseFirestore.getInstance().collection("Users").document(account)
                .collection("Favorites").document(id);
        Map<String, Object> data = new HashMap<>();
        data.put("createdAt", FieldValue.serverTimestamp());
        var write = added ? reference.set(data) : reference.delete();
        write.addOnFailureListener(error -> {
            Set<String> current = read(account);
            if (added) current.remove(id); else current.add(id);
            store(account, current);
            if (java.util.Objects.equals(uid, account)) changed();
            Log.w("FavoriteRooms", "Could not update saved room", error);
        });
    }
}
