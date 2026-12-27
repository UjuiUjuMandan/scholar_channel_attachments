package com.multi.app.tools;

import android.content.Context;
import android.util.Log;
import com.lody.virtual.helper.utils.MD5Utils;
import com.multi.app.http.HttpConfig;
import com.multi.app.http.NetworkRequestManager;
import com.multi.app.http.model.DeviceInfoKt;
import com.multi.app.http.model.DeviceInfoModel;
import io.busniess.va.model.InjectorData;
import io.busniess.va.model.InjectorListData;
import io.busniess.va.model.InjectorListResultModel;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.coroutines.CoroutineContext;
import kotlin.io.FilesKt;
import kotlin.jvm.internal.ArrayIteratorKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.CoroutineStart;
import kotlinx.coroutines.Dispatchers;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

/* compiled from: InjectFileTools.kt */
@Metadata(d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\bÇ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u000e\u001a\u00020\u000f2\u0006\u0010\u0010\u001a\u00020\u0011J\u0018\u0010\u0012\u001a\u00020\u00052\u0006\u0010\u0010\u001a\u00020\u00112\u0006\u0010\u0013\u001a\u00020\u0014H\u0002J\u001e\u0010\u0015\u001a\u00020\u000f2\u0006\u0010\u0010\u001a\u00020\u00112\f\u0010\u0016\u001a\b\u0012\u0004\u0012\u00020\u00180\u0017H\u0002J \u0010\u0019\u001a\u00020\u000f2\u0006\u0010\u0010\u001a\u00020\u00112\u0006\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u001a\u001a\u00020\u001bH\u0002R\u0014\u0010\u0004\u001a\u00020\u0005X\u0086D¢\u0006\b\n\u0000\u001a\u0004\b\u0006\u0010\u0007R\u001a\u0010\b\u001a\u00020\tX\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b\n\u0010\u000b\"\u0004\b\f\u0010\r¨\u0006\u001c"}, d2 = {"Lcom/multi/app/tools/InjectFileTools;", "", "<init>", "()V", "TAG", "", "getTAG", "()Ljava/lang/String;", "deviceInfo", "Lcom/multi/app/http/model/DeviceInfoModel;", "getDeviceInfo", "()Lcom/multi/app/http/model/DeviceInfoModel;", "setDeviceInfo", "(Lcom/multi/app/http/model/DeviceInfoModel;)V", "getAllInjectorList", "", "context", "Landroid/content/Context;", "getDexFilePath", "injectorData", "Lio/busniess/va/model/InjectorData;", "checkLocalDexFile", "dataList", "", "Lio/busniess/va/model/InjectorListData;", "startDownload", "file", "Ljava/io/File;", "app_debug"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: classes3.dex */
public final class InjectFileTools {
    public static final InjectFileTools INSTANCE = new InjectFileTools();
    private static final String TAG = "InjectFileTools";
    private static DeviceInfoModel deviceInfo = new DeviceInfoModel(null, null, null, 7, null);
    public static final int $stable = 8;

    private InjectFileTools() {
    }

    public final String getTAG() {
        return TAG;
    }

    public final DeviceInfoModel getDeviceInfo() {
        return deviceInfo;
    }

    public final void setDeviceInfo(DeviceInfoModel deviceInfoModel) {
        Intrinsics.checkNotNullParameter(deviceInfoModel, "<set-?>");
        deviceInfo = deviceInfoModel;
    }

    public final void getAllInjectorList(final Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        Map parameters = DeviceInfoKt.toMap(deviceInfo);
        NetworkRequestManager.postRequest$default(NetworkRequestManager.INSTANCE, HttpConfig.INSTANCE.getGetAllInjectorList(), parameters, null, new Callback() { // from class: com.multi.app.tools.InjectFileTools$getAllInjectorList$1
            public void onFailure(Call call, IOException e) {
                Intrinsics.checkNotNullParameter(call, "call");
                Intrinsics.checkNotNullParameter(e, "e");
                Log.e(InjectFileTools.INSTANCE.getTAG(), "请求失败: " + e.getMessage());
            }

            public void onResponse(Call call, Response response) {
                Intrinsics.checkNotNullParameter(call, "call");
                Intrinsics.checkNotNullParameter(response, "response");
                try {
                    try {
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    if (response.isSuccessful()) {
                        InjectorListResultModel result = (InjectorListResultModel) NetworkRequestManager.INSTANCE.parseJsonResponse(response, InjectorListResultModel.class);
                        if (result != null) {
                            InjectFileTools.INSTANCE.checkLocalDexFile(context, result.getData());
                        }
                    } else {
                        Log.e(InjectFileTools.INSTANCE.getTAG(), "请求失败:response 错误码" + response.code());
                    }
                } finally {
                    DialogUtil.INSTANCE.dissProgress();
                }
            }
        }, 4, null);
    }

    private final String getDexFilePath(Context context, InjectorData injectorData) {
        boolean isSO = Intrinsics.areEqual(injectorData.getExt(), "so");
        if (isSO) {
            String filePath = context.getCacheDir().getAbsolutePath() + "/so/" + injectorData.getPackageName();
            return filePath;
        }
        String filePath2 = context.getCacheDir().getAbsolutePath() + "/dex/" + injectorData.getPackageName();
        return filePath2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void checkLocalDexFile(Context context, List<InjectorListData> dataList) {
        int i;
        Map injectorNameMap = new LinkedHashMap();
        for (InjectorListData data : dataList) {
            for (InjectorData injectorData : data.getInjectorList()) {
                File destFile = new File(getDexFilePath(context, injectorData));
                if (!destFile.exists()) {
                    Log.d("InjectFileTools", destFile.getAbsolutePath() + "不存在，开始创建");
                    destFile.mkdirs();
                }
                File file = new File(getDexFilePath(context, injectorData), injectorData.getOriginalFilename());
                Log.d("InjectFileTools", file.getName() + ":开始检查");
                if (injectorData.getStatus() == 0) {
                    file.deleteOnExit();
                } else {
                    if (file.exists()) {
                        String md5Str = MD5Utils.getFileMD5(file);
                        Log.d("InjectFileTools", file.getName() + ":存在，开始校验MD5:" + md5Str);
                        Log.d("InjectFileTools", file.getName() + ":文件大小:" + file.length());
                        if (StringsKt.equals(injectorData.getMd5(), md5Str, true)) {
                            Log.d("InjectFileTools", file.getName() + ":存在，MD5一致");
                        } else {
                            Log.d("InjectFileTools", file.getName() + ":存在，MD5不一致，开始下载");
                            file.delete();
                        }
                    }
                    startDownload(context, injectorData, file);
                }
            }
            Iterable injectorList = data.getInjectorList();
            Collection arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(injectorList, 10));
            Iterator it = injectorList.iterator();
            while (it.hasNext()) {
                arrayList.add(((InjectorData) it.next()).getOriginalFilename());
            }
            injectorNameMap.put(((InjectorData) CollectionsKt.first(data.getInjectorList())).getPackageName(), (List) arrayList);
        }
        File[] targetDirs = {new File(context.getCacheDir().getAbsolutePath() + "/so"), new File(context.getCacheDir().getAbsolutePath() + "/dex")};
        for (File targetDir : targetDirs) {
            Log.i(TAG, "检查文件夹: " + targetDir.getAbsolutePath());
            File[] packageFileDirs = targetDir.listFiles();
            Iterator it2 = ArrayIteratorKt.iterator(packageFileDirs);
            while (it2.hasNext()) {
                File packageFileDir = (File) it2.next();
                Log.i(TAG, "检查文件夹: " + packageFileDir.getAbsolutePath());
                if (!injectorNameMap.keySet().contains(packageFileDir.getName())) {
                    Intrinsics.checkNotNull(packageFileDir);
                    boolean deleteSucc = FilesKt.deleteRecursively(packageFileDir);
                    Log.i(TAG, "没有包名:删除 " + packageFileDir.getAbsolutePath() + " 删除成功:" + deleteSucc);
                } else {
                    Log.i(TAG, "有包名:获取 " + packageFileDir.getAbsolutePath() + " 下所有的文件");
                    File[] currentLocalFiles = packageFileDir.listFiles();
                    if (currentLocalFiles == null) {
                        i = 0;
                        currentLocalFiles = new File[0];
                    } else {
                        i = 0;
                    }
                    List validRemoteFileNames = (List) injectorNameMap.get(packageFileDir.getName());
                    if (validRemoteFileNames == null) {
                        validRemoteFileNames = CollectionsKt.emptyList();
                    }
                    int length = currentLocalFiles.length;
                    int i2 = i;
                    while (i2 < length) {
                        File file2 = currentLocalFiles[i2];
                        Map injectorNameMap2 = injectorNameMap;
                        Log.i(TAG, "检查文件: " + file2.getName());
                        if (!validRemoteFileNames.contains(file2.getName())) {
                            boolean deleteSuccess = file2.delete();
                            if (deleteSuccess) {
                                Log.i(TAG, "已删除废弃文件: " + file2.getName());
                            } else {
                                Log.d(TAG, "删除失败，可能文件正在被占用: " + file2.getName());
                            }
                        } else {
                            Log.i(TAG, "文件已存在: " + file2.getName());
                        }
                        i2++;
                        injectorNameMap = injectorNameMap2;
                    }
                }
            }
        }
    }

    private final void startDownload(Context context, InjectorData injectorData, File file) {
        BuildersKt.launch$default(CoroutineScopeKt.CoroutineScope(Dispatchers.getIO()), (CoroutineContext) null, (CoroutineStart) null, new InjectFileTools$startDownload$1(file, injectorData, context, null), 3, (Object) null);
    }
}
