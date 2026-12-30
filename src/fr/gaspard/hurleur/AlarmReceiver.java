package fr.gaspard.hurleur;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Alarms.TEST.equals(a)) {
            Store.log(c, "Test du réveil");
            Alarms.trigger(c, "", "Test du réveil", "Si tu entends ça, le réveil fonctionne.");
        } else if (Alarms.REMIND.equals(a)) {
            if (Store.state(c) != Store.IDLE) Alarms.ring(c);
        } else if (Alarms.WATCH.equals(a)) {
            if (Store.isOn(c)) {
                Alarms.startGuard(c);
                checkListener(c);
            }
        } else if (Alarms.END.equals(a)) {
            Store.isOn(c);   // éteint ou reconduit si la plage est finie
        }
    }

    /** L'écoute est coupée ? On la relance ; si elle reste sourde pendant la plage, on sonne plutôt que de se taire. */
    private static void checkListener(Context c) {
        int deaf = 0;
        if (!TelegramListener.connected) {
            TelegramListener.rebind(c);
            deaf = Store.p(c).getInt("deaf", 0) + 1;
            Store.log(c, "Écoute coupée, relance n° " + deaf);
            if (deaf == 3 && Store.isActiveNow(c))
                Alarms.trigger(c, "", "Hurleur n'entend plus Telegram", "Ouvre l'app et vérifie les autorisations.");
        }
        Store.p(c).edit().putInt("deaf", deaf).commit();
    }
}
