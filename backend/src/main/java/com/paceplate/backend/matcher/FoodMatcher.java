package com.paceplate.backend.matcher;

import java.util.List;
import java.util.Locale;
import java.util.Comparator;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.paceplate.backend.dto.usda.UsdaFoodResponse;
import com.paceplate.backend.model.FoodState;
import com.paceplate.backend.mapper.NutritionMapper;

@Component
public class FoodMatcher {

    private static final int EXACT_MATCH_SCORE = 100;
    private static final int PHRASE_MATCH_SCORE = 50;
    private static final int WORD_MATCH_SCORE = 10;

    private static final int STATE_MATCH_SCORE = 150;
    private static final int STATE_CONFLICT_SCORE = -100;

    private final NutritionMapper nutritionMapper;

    public FoodMatcher(NutritionMapper nutritionMapper) {
        this.nutritionMapper = nutritionMapper;
    }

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
            return EXACT_MATCH_SCORE;
        }

        int score = 0;

        if ((" " + normalizedDescription + " ").contains(" " + normalizedIngredient + " ")) {
            score += PHRASE_MATCH_SCORE;
        }

        List<String> descriptionWords = List.of(normalizedDescription.split(" "));

        for (String word : normalizedIngredient.split(" ")) {

            if (descriptionWords.contains(word)) {
                score += WORD_MATCH_SCORE;
            }
        }

        return score;
    }

    private int scoreFoodState(String description, FoodState foodState) {

        List<String> words = List.of(normalize(description).split(" "));

        boolean isRaw = words.contains("raw");

        boolean isDry = words.contains("dry")
                || words.contains("dried")
                || words.contains("uncooked");

        boolean isCooked = words.contains("cooked")
                || words.contains("roasted")
                || words.contains("grilled")
                || words.contains("fried")
                || words.contains("boiled")
                || words.contains("baked")
                || words.contains("steamed")
                || words.contains("broiled")
                || words.contains("sauteed");

        return switch (foodState) {

            case RAW -> (isCooked || isDry) ? STATE_CONFLICT_SCORE : isRaw ? STATE_MATCH_SCORE : 0;

            case COOKED -> (isRaw || isDry) ? STATE_CONFLICT_SCORE : isCooked ? STATE_MATCH_SCORE : 0;

            case DRY -> (isCooked || isRaw) ? STATE_CONFLICT_SCORE : isDry ? STATE_MATCH_SCORE : 0;

            case UNSPECIFIED -> 0;
        };
    }

    private int calculateScore(UsdaFoodResponse food, String ingredientName, FoodState foodState) {

        int descriptionScore = scoreDescription(food.description(), ingredientName);

        int stateScore = scoreFoodState(food.description(), foodState);

        int dataTypeScore = scoreDataType(food.dataType());

        return descriptionScore + stateScore + dataTypeScore;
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

        Comparator<UsdaFoodResponse> comparator = Comparator
                .comparingInt((UsdaFoodResponse food) -> calculateScore(food, ingredientName, foodState))
                .thenComparing(UsdaFoodResponse::fdcId, Comparator.nullsFirst(Comparator.reverseOrder()));

        return foods.stream()
                .filter(food -> food != null)
                .filter(food -> hasRequiredWords(food.description(), ingredientName))
                .filter(food -> scoreFoodState(food.description(), foodState) >= 0)
                .filter(nutritionMapper::hasRequiredNutrients)
                .max(comparator)
                .orElseThrow(() -> new IllegalArgumentException("No suitable food match found"));
    }

    private boolean hasRequiredWords(String description, String ingredientName) {

        Set<String> descriptionWords = new HashSet<>(Arrays.asList(normalize(description).split(" ")));

        return Arrays.stream(normalize(ingredientName).split(" ")).allMatch(descriptionWords::contains);
    }

    private int scoreDataType(String dataType) {

        return switch (normalize(dataType)) {

            case "foundation" -> 30;

            case "sr legacy" -> 20;

            case "survey fndds" -> 10;

            case "branded" -> 0;

            default -> 0;
        };
    }
}
