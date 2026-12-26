package local.quicksharetile;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Invisible step between the tile and Quick Share, so a missing screen can fall back to the next. */
public class OpenActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!Targets.openBest(this)) {
            startActivity(new Intent(this, MainActivity.class).putExtra("failed", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
        finish();
    }
}
