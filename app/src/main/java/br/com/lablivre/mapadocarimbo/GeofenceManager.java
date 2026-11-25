package br.com.lablivre.mapadocarimbo;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class GeofenceManager {
    private static final String PREFS = "mcar";
    private static final String PLACES = "places_json";
    private GeofenceManager() {}
    public static void savePlaces(Context context, String json) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(PLACES, json).apply(); }
    public static void registerSaved(Context context) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PLACES, "[]");
        List<Geofence> fences = new ArrayList<>();
        try {
            JSONArray places = new JSONArray(json);
            for (int i = 0; i < places.length() && fences.size() < 100; i++) {
                JSONObject place = places.getJSONObject(i);
                String type = place.optString("tipo");
                if (!("lugar".equals(type) || "celebracao".equals(type))) continue;
                String id = String.valueOf(place.getInt("id"));
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("title_" + id, place.optString("titulo", "Referência do Carimbó")).putString("url_" + id, place.optString("url", "")).apply();
                fences.add(new Geofence.Builder().setRequestId("mcar_" + id).setCircularRegion(place.getDouble("lat"), place.getDouble("lng"), 1000f).setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER).setExpirationDuration(Geofence.NEVER_EXPIRE).build());
            }
        } catch (Exception ignored) { return; }
        GeofencingClient client = LocationServices.getGeofencingClient(context);
        client.removeGeofences(getPendingIntent(context)).addOnSuccessListener(unused -> { if (!fences.isEmpty()) client.addGeofences(new GeofencingRequest.Builder().setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER).addGeofences(fences).build(), getPendingIntent(context)); });
    }
    static PendingIntent getPendingIntent(Context context) {
        Intent intent = new Intent(context, GeofenceReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_MUTABLE : 0);
        return PendingIntent.getBroadcast(context, 7001, intent, flags);
    }
}
