package com.quenan.duji.data.update;

import android.os.ParcelFileDescriptor;

interface IUpdateInstaller {
    void destroy() = 16777114;
    boolean install(in ParcelFileDescriptor apk) = 1;
}
