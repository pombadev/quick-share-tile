package local.quicksharetile;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class ShareTileService extends TileService {
    private void setAdded(boolean added) {
        getSharedPreferences("p", 0).edit().putBoolean("added", added).apply();
    }

    @Override public void onTileAdded() { setAdded(true); }

    @Override public void onTileRemoved() { setAdded(false); }

    @Override public void onStartListening() {
        setAdded(true);
        Tile t = getQsTile();
        if (t == null) return;
        t.setLabel("Quick Share");
        t.setIcon(DeviceIcon.get(this));
        t.setState(1); // inactive look, still tappable: this is a shortcut, not a toggle
        t.updateTile();
    }

    @Override public void onClick() {
        Intent i = new Intent(this, OpenActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        } else {
            startActivityAndCollapse(i);
        }
    }
}
