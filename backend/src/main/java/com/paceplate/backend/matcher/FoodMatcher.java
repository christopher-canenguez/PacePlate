package com.paceplate.backend.matcher;

import java.util.List;
import java.util.Locale;
import java.util.Comparator;

import org.springframework.stereotype.Component;

import com.paceplate.backend.dto.usda.UsdaFoodResponse;
import com.paceplate.backend.model.FoodState;

@Component
public class FoodMatcher {

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    private int scoreDescription(String description, String ingredientName) {

        String normalizedDescription = normalize(description);
        String normalizedIngredient = normalize(ingredientName);

        if (normalizedIngredient.isEmpty()) {
            return 0;
        }

        if (normalizedDescription.equals(normalizedIngredient)) {
            return 100;
        }

        int score = 0;

        if ((" " + normalizedDescription + " ")
                .contains(" " + normalizedIngredient + " ")) {
            score += 50;
        }

        List<String> descriptionWords = List.of(normalizedDescription.split(" "));

        for (String word : normalizedIngredient.split(" ")) {

            if (descriptionWords.contains(word)) {
                score += 10;
            }
        }

        return score;
    }

    private int scoreFoodState(String description, FoodState foodState) {

        List<String> words = List.of(normalize(description).split(" "));

        boolean isRaw = words.contains("raw");

        boolean isDry = words.contains("dry")
                || words.contains("uncooked");

        boolean isCooked = words.contains("cooked")
                || words.contains("roasted")
                || words.contains("grilled")
                || words.contains("fried")
                || words.contains("boiled")
                || words.contains("baked")
                || words.contains("steamed");

        return switch (foodState) {

            case RAW -> isCooked ? -100 : isRaw ? 40 : 0;

            case COOKED -> (isRaw || isDry) ? -100 : isCooked ? 40 : 0;

            case DRY -> isCooked ? -100 : isDry ? 40 : 0;

            case UNSPECIFIED -> 0;
        };
    }

    private int calculateScore(UsdaFoodResponse food, String ingredientName, FoodState foodState) {

        int descriptionScore = scoreDescription(food.description(), ingredientName);

        int stateScore = scoreFoodState(food.description(), foodState);

        return descriptionScore + stateScore;
    }

    public UsdaFoodResponse findBestMatch(List<UsdaFoodResponse> foods, String ingredientName, FoodState foodState) {

        if (foods == null || foods.isEmpty()) {
            throw new IllegalArgumentException("No food candidates available");
        }

        if (normalize(ingredientName).isEmpty()) {
            throw new IllegalArgumentException("Ingredient name must not be blank");
        }

        if (foodState == null) {
            throw new IllegalArgumentException("Food state must not be null");
        }

        return foods.stream()
                .filter(food -> food != null)
                .filter(food -> scoreDescription(food.description(), ingredientName) > 0)
                .filter(food -> scoreFoodState(food.description(), foodState) >= 0)
                .max(Comparator.comparingInt(food -> calculateScore(food, ingredientName, foodState)))
                .orElseThrow(() -> new IllegalArgumentException("No suitable food match found"));
    }
}
