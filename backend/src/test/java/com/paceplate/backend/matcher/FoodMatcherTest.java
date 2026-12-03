
package com.paceplate.backend.matcher;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.paceplate.backend.dto.usda.UsdaFoodResponse;
import com.paceplate.backend.dto.usda.UsdaNutrientResponse;
import com.paceplate.backend.mapper.NutritionMapper;
import com.paceplate.backend.model.FoodState;

import static org.junit.jupiter.api.Assertions.*;

class FoodMatcherTest {

    private final NutritionMapper nutritionMapper = new NutritionMapper();

    private final FoodMatcher foodMatcher = new FoodMatcher(nutritionMapper);

    // Description matching

    @Test
    void shouldPreferExactDescriptionMatch() {

        UsdaFoodResponse exact = createFood(101, "Chicken breast", "Foundation");

        UsdaFoodResponse partial = createFood(102, "Chicken breast, skinless", "Foundation");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(partial, exact),
                "chicken breast",
                FoodState.UNSPECIFIED);

        assertEquals(exact, result);
    }

    @Test
    void shouldMatchReorderedIngredientWords() {

        UsdaFoodResponse food = createFood(
                101,
                "Chicken, broilers, breast, raw",
                "Foundation");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(food),
                "chicken breast",
                FoodState.RAW);

        assertEquals(food, result);
    }

    @Test
    void shouldRejectIncompleteWordMatches() {

        UsdaFoodResponse thigh = createFood(101, "Chicken thigh, raw", "Foundation");

        UsdaFoodResponse wings = createFood(102, "Chicken wings, raw", "Foundation");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(thigh, wings),
                        "chicken breast",
                        FoodState.RAW));

        assertEquals("No suitable food match found", exception.getMessage());
    }

    @Test
    void shouldNormalizeIngredientDescriptions() {

        UsdaFoodResponse food = createFood(
                101,
                "CHICKEN, BREAST - RAW",
                "Foundation");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(food),
                "  Chicken Breast  ",
                FoodState.RAW);

        assertEquals(food, result);
    }

    // Preparation state matching

    @Test
    void shouldPreferExplicitlyMatchingFoodState() {

        UsdaFoodResponse unknown = createFood(101, "Chicken breast", "Foundation");

        UsdaFoodResponse raw = createFood(
                102,
                "Chicken, broilers, breast, raw",
                "Foundation");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(unknown, raw),
                "chicken breast",
                FoodState.RAW);

        assertEquals(raw, result);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "cooked",
            "roasted",
            "grilled",
            "fried",
            "boiled",
            "baked",
            "steamed",
            "broiled",
            "sauteed"
    })
    void shouldRejectCookedFoodWhenRawRequested(String preparation) {

        UsdaFoodResponse food = createFood(
                101,
                "Chicken breast, " + preparation,
                "Foundation");

        assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(food),
                        "chicken breast",
                        FoodState.RAW));
    }

    @Test
    void shouldSelectDryRiceWhenDryRequested() {

        UsdaFoodResponse cooked = createFood(101, "White rice, cooked", "Foundation");

        UsdaFoodResponse dry = createFood(102, "White rice, uncooked", "Foundation");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(cooked, dry),
                "white rice",
                FoodState.DRY);

        assertEquals(dry, result);
    }

    @Test
    void shouldRejectRawFoodWhenCookedRequested() {

        UsdaFoodResponse raw = createFood(101, "Chicken breast, raw", "Foundation");

        assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(raw),
                        "chicken breast",
                        FoodState.COOKED));
    }

    // USDA data type prioritization

    @Test
    void shouldPreferFoundationDataType() {

        UsdaFoodResponse branded = createFood(101, "Chicken breast, raw", "Branded");

        UsdaFoodResponse survey = createFood(102, "Chicken breast, raw", "Survey (FNDDS)");

        UsdaFoodResponse legacy = createFood(103, "Chicken breast, raw", "SR Legacy");

        UsdaFoodResponse foundation = createFood(104, "Chicken breast, raw", "Foundation");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(branded, survey, legacy, foundation),
                "chicken breast",
                FoodState.RAW);

        assertEquals(foundation, result);
    }

    // Nutritional completeness

    @Test
    void shouldRejectFoodWithMissingNutrients() {

        UsdaFoodResponse incomplete = createFood(
                101,
                "Chicken breast, raw",
                "Foundation",
                List.of(new UsdaNutrientResponse(1008, "Energy", "KCAL", 120.0)));

        UsdaFoodResponse complete = createFood(
                102,
                "Chicken breast, raw",
                "SR Legacy");

        UsdaFoodResponse result = foodMatcher.findBestMatch(
                List.of(incomplete, complete),
                "chicken breast",
                FoodState.RAW);

        assertEquals(complete, result);
    }

    @Test
    void shouldThrowWhenNoNutritionallyCompleteFoodExists() {

        UsdaFoodResponse food = createFood(
                101,
                "Chicken breast, raw",
                "Foundation",
                List.of());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(food),
                        "chicken breast",
                        FoodState.RAW));

        assertEquals(
                "No suitable food match found",
                exception.getMessage());
    }

    // Deterministic tie-breaking

    @Test
    void shouldPreferSmallerFdcIdWhenScoresAreEqual() {

        UsdaFoodResponse higherId = createFood(200, "Chicken breast, raw", "Foundation");

        UsdaFoodResponse lowerId = createFood(100, "Chicken breast, raw", "Foundation");

        UsdaFoodResponse firstResult = foodMatcher.findBestMatch(
                List.of(higherId, lowerId),
                "chicken breast",
                FoodState.RAW);

        UsdaFoodResponse secondResult = foodMatcher.findBestMatch(
                List.of(lowerId, higherId),
                "chicken breast",
                FoodState.RAW);

        assertAll(
                () -> assertEquals(lowerId, firstResult),
                () -> assertEquals(lowerId, secondResult));
    }

    // Invalid inputs

    @Test
    void shouldRejectEmptyCandidateList() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(),
                        "chicken breast",
                        FoodState.RAW));

        assertEquals("No food candidates available", exception.getMessage());
    }

    @Test
    void shouldRejectNullCandidateList() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        null,
                        "chicken breast",
                        FoodState.RAW));

        assertEquals("No food candidates available", exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " ", "   ", "---" })
    void shouldRejectInvalidIngredientName(String name) {

        UsdaFoodResponse food = createFood(101, "Chicken breast, raw", "Foundation");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(food),
                        name,
                        FoodState.RAW));

        assertEquals("Ingredient name must not be blank", exception.getMessage());
    }

    @Test
    void shouldRejectNullFoodState() {

        UsdaFoodResponse food = createFood(101, "Chicken breast, raw", "Foundation");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> foodMatcher.findBestMatch(
                        List.of(food),
                        "chicken breast",
                        null));

        assertEquals("Food state must not be null", exception.getMessage());
    }

    // Helper methods

    private List<UsdaNutrientResponse> createCompleteNutrients() {

        return List.of(
                new UsdaNutrientResponse(1008, "Energy", "KCAL", 120.0),

                new UsdaNutrientResponse(1003, "Protein", "G", 22.5),

                new UsdaNutrientResponse(1005, "Carbohydrates", "G", 0.0),

                new UsdaNutrientResponse(1004, "Fat", "G", 2.6));
    }

    private UsdaFoodResponse createFood(int fdcId, String description, String dataType) {

        return createFood(
                fdcId,
                description,
                dataType,
                createCompleteNutrients());
    }

    private UsdaFoodResponse createFood(int fdcId, String description, String dataType,
            List<UsdaNutrientResponse> nutrients) {

        return new UsdaFoodResponse(
                fdcId,
                description,
                dataType,
                nutrients);
    }
}
