package fr.gaspard.hurleur;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/** Service de premier plan : Android évite de tuer l'app tant que Hurleur est allumé. */
public class GuardService extends Service {
    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(Notifs.ID_ARMED, Notifs.armed(this));
        if (!Store.isOn(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!TelegramListener.connected) TelegramListener.rebind(this);
        return START_STICKY;
    }

    @Override public void onDestroy() {
        stopForeground(true);
        super.onDestroy();
    }
}
