package com.example.lab1.featuretoggle;

/**
 * Features that can be toggled at the environment level via {@code feature.<key>.enabled}.
 */
public enum Feature {

    COSMO_CATS("cosmoCats"),
    KITTY_PRODUCTS("kittyProducts");

    private final String key;

    Feature(String key) {
        this.key = key;
    }

    /** Configuration key name, e.g. {@code cosmoCats}. */
    public String key() {
        return key;
    }
}
