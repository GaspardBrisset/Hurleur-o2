package fr.gaspard.hurleur;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Après un redémarrage du téléphone, reprend la veille et le réveil en cours. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Store.isOn(c)) {
            Alarms.scheduleEnd(c, Store.p(c).getLong("to", 0));
            Alarms.startGuard(c);
        }
        if (Store.state(c) != Store.IDLE) Alarms.ring(c);
    }
}
