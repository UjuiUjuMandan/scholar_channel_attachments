package com.multi.app.tools;

import android.content.Context;
import android.util.Log;
import com.multi.app.http.HttpConfig;
import com.multi.app.tools.FileDownloadTools;
import io.busniess.va.model.InjectorData;
import io.busniess.va.utils.ConfigManager;
import java.io.File;
import kotlin.Metadata;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.DebugMetadata;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import kotlinx.coroutines.CoroutineScope;

/* compiled from: InjectFileTools.kt */
@Metadata(d1 = {"\u0000\n\n\u0000\n\u0002\u0010\u0002\n\u0002\u0018\u0002\u0010\u0000\u001a\u00020\u0001*\u00020\u0002H\n"}, d2 = {"<anonymous>", "", "Lkotlinx/coroutines/CoroutineScope;"}, k = 3, mv = {2, 1, 0}, xi = 48)
@DebugMetadata(c = "com.multi.app.tools.InjectFileTools$startDownload$1", f = "InjectFileTools.kt", i = {}, l = {}, m = "invokeSuspend", n = {}, s = {})
/* loaded from: classes3.dex */
final class InjectFileTools$startDownload$1 extends SuspendLambda implements Function2<CoroutineScope, Continuation<? super Unit>, Object> {
    final /* synthetic */ Context $context;
    final /* synthetic */ File $file;
    final /* synthetic */ InjectorData $injectorData;
    int label;

    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    InjectFileTools$startDownload$1(File file, InjectorData injectorData, Context context, Continuation<? super InjectFileTools$startDownload$1> continuation) {
        super(2, continuation);
        this.$file = file;
        this.$injectorData = injectorData;
        this.$context = context;
    }

    public final Continuation<Unit> create(Object obj, Continuation<?> continuation) {
        return new InjectFileTools$startDownload$1(this.$file, this.$injectorData, this.$context, continuation);
    }

    public final Object invoke(CoroutineScope coroutineScope, Continuation<? super Unit> continuation) {
        return create(coroutineScope, continuation).invokeSuspend(Unit.INSTANCE);
    }

    public final Object invokeSuspend(Object obj) {
        IntrinsicsKt.getCOROUTINE_SUSPENDED();
        switch (this.label) {
            case 0:
                ResultKt.throwOnFailure(obj);
                FileDownloadTools fileDownloadTools = FileDownloadTools.INSTANCE;
                String downloadInjectorFile = HttpConfig.INSTANCE.getDownloadInjectorFile();
                File file = this.$file;
                String ossId = this.$injectorData.getOssId();
                final File file2 = this.$file;
                final Context context = this.$context;
                final InjectorData injectorData = this.$injectorData;
                fileDownloadTools.downloadFile(downloadInjectorFile, file, ossId, new FileDownloadTools.DownloadCallback() { // from class: com.multi.app.tools.InjectFileTools$startDownload$1.1
                    @Override // com.multi.app.tools.FileDownloadTools.DownloadCallback
                    public void onDownloadComplete(boolean success, File downloadFile) {
                        if (success) {
                            Log.d("InjectFileTools", ":下载成功:" + file2.getAbsolutePath());
                            String name = file2.getName();
                            Intrinsics.checkNotNullExpressionValue(name, "getName(...)");
                            if (StringsKt.endsWith$default(name, "dex", false, 2, (Object) null)) {
                                ConfigManager.INSTANCE.saveConfig(context, injectorData.getInitConfig());
                            }
                        }
                    }
                });
                return Unit.INSTANCE;
            default:
                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
        }
    }
}
