package com.triphtml.viewer;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;

/** A second app process grants its test document to the viewer as a file manager or share source would. */
public final class FixtureSenderActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent request = getIntent();
        String action = request.getStringExtra("action");
        String documentId = request.getStringExtra("document");
        String mimeType = request.getStringExtra("mime");
        if (action == null || documentId == null || mimeType == null) {
            finish();
            return;
        }
        Uri uri = DocumentsContract.buildDocumentUri("com.triphtml.viewer.test.documents", documentId);
        Intent outgoing = new Intent(action).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK
        );
        if (Intent.ACTION_VIEW.equals(action)) {
            outgoing.setDataAndType(uri, mimeType);
        } else if (Intent.ACTION_SEND.equals(action)) {
            outgoing.setType(mimeType);
            outgoing.putExtra(Intent.EXTRA_STREAM, uri);
            outgoing.setClipData(ClipData.newUri(getContentResolver(), documentId, uri));
        } else {
            finish();
            return;
        }
        if (!request.getBooleanExtra("implicit", false)) {
            outgoing.setClassName("com.triphtml.viewer", "com.triphtml.viewer.ViewerActivity");
        }
        startActivity(outgoing);
        finish();
    }
}
