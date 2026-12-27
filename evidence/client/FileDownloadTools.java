package com.multi.app.tools;

import android.util.Log;
import com.lody.virtual.server.content.SyncStorageEngine;
import com.multi.app.http.NetworkRequestManager;
import com.multi.app.tools.FileDownloadTools;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONObject;

/* compiled from: FileDownloadTools.kt */
@Metadata(d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\bÇ\u0002\u0018\u00002\u00020\u0001:\u0001\u000fB\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J&\u0010\b\u001a\u00020\t2\u0006\u0010\n\u001a\u00020\u00052\u0006\u0010\b\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\u00052\u0006\u0010\r\u001a\u00020\u000eR\u0014\u0010\u0004\u001a\u00020\u0005X\u0086D¢\u0006\b\n\u0000\u001a\u0004\b\u0006\u0010\u0007¨\u0006\u0010"}, d2 = {"Lcom/multi/app/tools/FileDownloadTools;", "", "<init>", "()V", "Tag", "", "getTag", "()Ljava/lang/String;", "downloadFile", "", "fileUrl", "Ljava/io/File;", "ossId", "callback", "Lcom/multi/app/tools/FileDownloadTools$DownloadCallback;", "DownloadCallback", "app_debug"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: classes3.dex */
public final class FileDownloadTools {
    public static final int $stable = 0;
    public static final FileDownloadTools INSTANCE = new FileDownloadTools();
    private static final String Tag = "FileDownloadTools";

    /* compiled from: FileDownloadTools.kt */
    @Metadata(d1 = {"\u0000\u001c\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0000\bf\u0018\u00002\u00020\u0001J\u001a\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u00052\b\u0010\u0006\u001a\u0004\u0018\u00010\u0007H&¨\u0006\b"}, d2 = {"Lcom/multi/app/tools/FileDownloadTools$DownloadCallback;", "", "onDownloadComplete", "", SyncStorageEngine.MESG_SUCCESS, "", "file", "Ljava/io/File;", "app_debug"}, k = 1, mv = {2, 1, 0}, xi = 48)
    public interface DownloadCallback {
        void onDownloadComplete(boolean success, File file);
    }

    private FileDownloadTools() {
    }

    public final String getTag() {
        return Tag;
    }

    public final void downloadFile(String fileUrl, final File downloadFile, String ossId, final DownloadCallback callback) {
        Intrinsics.checkNotNullParameter(fileUrl, "fileUrl");
        Intrinsics.checkNotNullParameter(downloadFile, "downloadFile");
        Intrinsics.checkNotNullParameter(ossId, "ossId");
        Intrinsics.checkNotNullParameter(callback, "callback");
        OkHttpClient client = NetworkRequestManager.INSTANCE.getClient();
        JSONObject json = new JSONObject();
        json.put("ossId", ossId);
        RequestBody.Companion companion = RequestBody.Companion;
        String jSONObject = json.toString();
        Intrinsics.checkNotNullExpressionValue(jSONObject, "toString(...)");
        RequestBody requestBody = companion.create(jSONObject, MediaType.Companion.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(fileUrl).post(requestBody).build();
        client.newCall(request).enqueue(new Callback() { // from class: com.multi.app.tools.FileDownloadTools$downloadFile$1
            public void onFailure(Call call, IOException e) {
                Intrinsics.checkNotNullParameter(call, "call");
                Intrinsics.checkNotNullParameter(e, "e");
                Log.d(FileDownloadTools.INSTANCE.getTag(), "Download failed: " + e.getMessage());
                FileDownloadTools.DownloadCallback.this.onDownloadComplete(false, null);
            }

            public void onResponse(Call call, Response response) {
                Intrinsics.checkNotNullParameter(call, "call");
                Intrinsics.checkNotNullParameter(response, "response");
                try {
                    if (!response.isSuccessful()) {
                        Log.d(FileDownloadTools.INSTANCE.getTag(), "Download failed with response code: " + response.code());
                        FileDownloadTools.DownloadCallback.this.onDownloadComplete(false, null);
                        return;
                    }
                    try {
                    } catch (Exception e) {
                        Log.d(FileDownloadTools.INSTANCE.getTag(), "Error during download: " + e.getMessage());
                        FileDownloadTools.DownloadCallback.this.onDownloadComplete(false, null);
                    }
                    if (response.body() == null) {
                        throw new IllegalStateException("Required value was null.".toString());
                    }
                    if (!downloadFile.exists()) {
                        downloadFile.createNewFile();
                    }
                    ResponseBody responseBody = response.body();
                    Intrinsics.checkNotNull(responseBody);
                    long contentLength = responseBody.contentLength();
                    if (contentLength < 1024) {
                        Log.e(FileDownloadTools.INSTANCE.getTag(), "apk文件大小异常: " + contentLength + ", 返回内容：" + responseBody.string());
                    }
                    FileOutputStream fos = new FileOutputStream(downloadFile);
                    byte[] buffer = new byte[4096];
                    long bytesRead = 0;
                    while (true) {
                        int read = responseBody.byteStream().read(buffer);
                        if (read == -1) {
                            break;
                        }
                        fos.write(buffer, 0, read);
                        bytesRead += read;
                    }
                    fos.close();
                    Log.d(FileDownloadTools.INSTANCE.getTag(), "File downloaded successfully.");
                    FileDownloadTools.DownloadCallback.this.onDownloadComplete(true, downloadFile);
                } finally {
                    response.close();
                }
            }
        });
    }
}
