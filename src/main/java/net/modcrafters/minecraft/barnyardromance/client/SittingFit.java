package net.modcrafters.minecraft.barnyardromance.client;

import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;

import java.util.Optional;

// How a hen is drawn in a nesting box: how far her legs sink into the hay, and how much she's shrunk to fit under the
// roof. Most birds are about as tall as their hitbox, and their legs are a share of that.
record SittingFit(double sinkBy, float scale) {
    // The hollow above the hay is ten pixels tall; a hen taller than most of it is drawn smaller.
    private static final double ROOM = 9.0 / 16.0;
    // A chicken's legs are this share of its height; they go in the hay.
    private static final double LEGS = 0.4;

    // henScale is the size she's drawn at outside the box, which hitboxHeight already includes.
    static SittingFit of(String species, double hitboxHeight, double henScale) {
        // A bird drawn far taller than her hitbox (Naturalist's turkey, with her tail fan) sits by the shape her mod's
        // compat provider gives.
        Optional<SpeciesDefaults.SittingShape> shape = FeaturesRepository.speciesDefaults(species).flatMap(SpeciesDefaults::sitting);
        double height = shape.map(drawn -> drawn.tall() * henScale).orElse(hitboxHeight);
        double sink = shape.map(drawn -> drawn.legs() * henScale).orElse(height * LEGS);
        double above = height - sink;
        return new SittingFit(sink, above > ROOM ? (float) (ROOM / above) : 1.0F);
    }
}
