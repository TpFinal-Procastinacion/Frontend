package com.launcher.antiadiccion.domain.account;

public interface Subscription {
    Subscription NOOP = () -> { };

    void cancel();
}
