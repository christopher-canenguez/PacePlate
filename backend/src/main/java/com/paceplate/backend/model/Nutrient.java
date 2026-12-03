package com.paceplate.backend.model;

import java.util.List;

public enum Nutrient {

    CALORIES("KCAL", 1008, 2048, 2047),
    PROTEIN("G", 1003),
    CARBOHYDRATES("G", 1005),
    FAT("G", 1004);

    private final String unit;
    private final List<Integer> ids;

    Nutrient(String unit, Integer... ids) {
        this.unit = unit;
        this.ids = List.of(ids);
    }

    public String getUnit() {
        return unit;
    }

    public List<Integer> getIds() {
        return ids;
    }
}
