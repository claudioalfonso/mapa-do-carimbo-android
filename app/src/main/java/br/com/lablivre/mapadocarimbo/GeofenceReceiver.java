package br.com.lablivre.mapadocarimbo;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

public class GeofenceReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        GeofencingEvent event = GeofencingEvent.fromIntent(intent);
        if (event == null || event.hasError() || event.getGeofenceTransition() != Geofence.GEOFENCE_TRANSITION_ENTER) return;
        for (Geofence fence : event.getTriggeringGeofences()) {
            String id = fence.getRequestId().replace("mcar_", "");
            String title = context.getSharedPreferences("mcar", Context.MODE_PRIVATE).getString("title_" + id, "Referência do Carimbó");
            String url = context.getSharedPreferences("mcar", Context.MODE_PRIVATE).getString("url_" + id, "");
            Intent open = new Intent(context, MainActivity.class); open.putExtra("url", url);
            PendingIntent pending = PendingIntent.getActivity(context, id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) manager.createNotificationChannel(new NotificationChannel("carimbo_proximity", "Alertas de proximidade", NotificationManager.IMPORTANCE_HIGH));
            manager.notify(id.hashCode(), new NotificationCompat.Builder(context, "carimbo_proximity").setSmallIcon(android.R.drawable.ic_dialog_map).setContentTitle("Carimbó por perto").setContentText(title + " está a até 1 km de você.").setStyle(new NotificationCompat.BigTextStyle().bigText(title + " está a até 1 km de você. Toque para abrir a ficha no Mapa do Carimbó.")).setAutoCancel(true).setContentIntent(pending).build());
        }
    }
}
