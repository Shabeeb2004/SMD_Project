package com.example.pennytrack.utils;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public final class DataEvents {
    private static final MutableLiveData<Long> CHANGED = new MutableLiveData<>(0L);

    private DataEvents() {}

    public static LiveData<Long> get() {
        return CHANGED;
    }

    public static void notifyChanged() {
        CHANGED.postValue(System.nanoTime());
    }
}
