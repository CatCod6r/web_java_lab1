package com.example.lab1.service;

import com.example.lab1.dto.CosmoCatDto;
import com.example.lab1.dto.KittyProductDto;
import com.example.lab1.featuretoggle.Feature;
import com.example.lab1.featuretoggle.FeatureToggle;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Provides space cat crew members and kitten products, each guarded by a feature toggle.
 */
@Service
public class CosmoCatService {

    private static final List<CosmoCatDto> COSMO_CATS = List.of(
            new CosmoCatDto("Captain Whiskers", "Mars", "Navigator"),
            new CosmoCatDto("Luna Purrington", "Moon", "Engineer"),
            new CosmoCatDto("Comet Tailor", "Europa", "Pilot"));

    private static final List<KittyProductDto> KITTY_PRODUCTS = List.of(
            new KittyProductDto("Starter Star Ball", "0-6 months"),
            new KittyProductDto("Mini Moon Milk", "0-3 months"));

    @PreAuthorize("isAuthenticated()")
    @FeatureToggle(Feature.COSMO_CATS)
    public List<CosmoCatDto> getCosmoCats() {
        return COSMO_CATS;
    }

    @PreAuthorize("isAuthenticated()")
    @FeatureToggle(Feature.KITTY_PRODUCTS)
    public List<KittyProductDto> getKittyProducts() {
        return KITTY_PRODUCTS;
    }
}
