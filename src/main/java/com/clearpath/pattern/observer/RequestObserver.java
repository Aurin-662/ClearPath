package com.clearpath.pattern.observer;

public interface RequestObserver {
    void onStatusChange(RequestSubject.StatusChange event);
}
