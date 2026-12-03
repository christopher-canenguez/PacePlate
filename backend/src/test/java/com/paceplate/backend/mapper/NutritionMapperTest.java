
package com.paceplate.backend.mapper;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.paceplate.backend.dto.NutritionResponse;
import com.paceplate.backend.dto.usda.UsdaFoodResponse;
import com.paceplate.backend.dto.usda.UsdaNutrientResponse;

import static org.junit.jupiter.api.Assertions.*;

class NutritionMapperTest {

        private final NutritionMapper nutritionMapper = new NutritionMapper();

        private static final double DELTA = 0.000001;

        // Standard nutrient mapping

        @Test
        void shouldMapAllRequiredNutrients() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 1.0),
                                                createNutrient(1004, "G", 2.6)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertAll(
                                () -> assertEquals(120.0, result.calories(), DELTA),
                                () -> assertEquals(22.5, result.protein(), DELTA),
                                () -> assertEquals(1.0, result.carbs(), DELTA),
                                () -> assertEquals(2.6, result.fat(), DELTA));
        }

        @Test
        void shouldAcceptZeroNutrientValues() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertEquals(0.0, result.carbs(), DELTA);
        }

        @Test
        void shouldIgnoreUnnecessaryNutrients() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 1.0),
                                                createNutrient(1004, "G", 2.6),
                                                createNutrient(1087, "MG", 15.0),
                                                createNutrient(1093, "MG", 50.0)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertAll(
                                () -> assertEquals(120.0, result.calories(), DELTA),
                                () -> assertEquals(22.5, result.protein(), DELTA),
                                () -> assertEquals(1.0, result.carbs(), DELTA),
                                () -> assertEquals(2.6, result.fat(), DELTA));
        }

        // Missing or invalid nutrient data

        @Test
        void shouldThrowExceptionWhenProteinIsMissing() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1005, "G", 1.0),
                                                createNutrient(1004, "G", 2.6)));

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> nutritionMapper.toNutritionResponse(food));

                assertEquals(
                                "Missing nutrient: PROTEIN",
                                exception.getMessage());
        }

        @Test
        void shouldThrowExceptionWhenNutrientValueIsNull() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", null),
                                                createNutrient(1005, "G", 1.0),
                                                createNutrient(1004, "G", 2.6)));

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> nutritionMapper.toNutritionResponse(food));

                assertEquals(
                                "Missing nutrient: PROTEIN",
                                exception.getMessage());
        }

        @Test
        void shouldThrowExceptionWhenNutrientUnitIsIncorrect() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "MG", 22500.0),
                                                createNutrient(1005, "G", 1.0),
                                                createNutrient(1004, "G", 2.6)));

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> nutritionMapper.toNutritionResponse(food));

                assertEquals(
                                "Missing nutrient: PROTEIN",
                                exception.getMessage());
        }

        @Test
        void shouldThrowExceptionWhenNutrientListIsEmpty() {

                UsdaFoodResponse food = createFood(List.of());

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> nutritionMapper.toNutritionResponse(food));

                assertEquals(
                                "Food contains no nutritional data",
                                exception.getMessage());
        }

        @Test
        void shouldThrowExceptionWhenNutrientListIsNull() {

                UsdaFoodResponse food = createFood(null);

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> nutritionMapper.toNutritionResponse(food));

                assertEquals(
                                "Food contains no nutritional data",
                                exception.getMessage());
        }

        // Alternative energy identifiers

        @ParameterizedTest
        @ValueSource(ints = { 2047, 2048 })
        void shouldMapAlternativeEnergyIdentifiers(int energyId) {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(energyId, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertEquals(120.0, result.calories(), DELTA);
        }

        @Test
        void shouldPreferStandardEnergyIdentifier() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(2047, "KCAL", 125.0),
                                                createNutrient(2048, "KCAL", 123.0),
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertEquals(120.0, result.calories(), DELTA);
        }

        @Test
        void shouldPreferSpecificAtwaterEnergyOverGeneral() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(2047, "KCAL", 125.0),
                                                createNutrient(2048, "KCAL", 123.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertEquals(123.0, result.calories(), DELTA);
        }

        @Test
        void shouldFallBackWhenPreferredEnergyIsInvalid() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", null),
                                                createNutrient(2048, "KCAL", 123.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                NutritionResponse result = nutritionMapper.toNutritionResponse(food);

                assertEquals(123.0, result.calories(), DELTA);
        }

        // Invalid numerical values

        @ParameterizedTest
        @ValueSource(doubles = {
                        -1.0,
                        -22.5,
                        Double.NaN,
                        Double.POSITIVE_INFINITY,
                        Double.NEGATIVE_INFINITY
        })
        void shouldRejectInvalidNutrientValues(double value) {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", value),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> nutritionMapper.toNutritionResponse(food));

                assertEquals(
                                "Missing nutrient: PROTEIN",
                                exception.getMessage());
        }

        // Nutritional completeness validation

        @Test
        void shouldReturnTrueWhenAllRequiredNutrientsExist() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                assertTrue(
                                nutritionMapper.hasRequiredNutrients(food));
        }

        @Test
        void shouldReturnFalseWhenRequiredNutrientIsMissing() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0)));

                assertFalse(
                                nutritionMapper.hasRequiredNutrients(food));
        }

        @Test
        void shouldAcceptAlternativeEnergyDuringValidation() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(2048, "KCAL", 120.0),
                                                createNutrient(1003, "G", 22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                assertTrue(
                                nutritionMapper.hasRequiredNutrients(food));
        }

        @Test
        void shouldReturnFalseForNullFood() {

                assertFalse(
                                nutritionMapper.hasRequiredNutrients(null));
        }

        @Test
        void shouldReturnFalseForEmptyNutrientList() {

                UsdaFoodResponse food = createFood(List.of());

                assertFalse(
                                nutritionMapper.hasRequiredNutrients(food));
        }

        @Test
        void shouldReturnFalseForNullNutrientList() {

                UsdaFoodResponse food = createFood(null);

                assertFalse(
                                nutritionMapper.hasRequiredNutrients(food));
        }

        @Test
        void shouldReturnFalseForInvalidNutrientValue() {

                UsdaFoodResponse food = createFood(
                                List.of(
                                                createNutrient(1008, "KCAL", 120.0),
                                                createNutrient(1003, "G", -22.5),
                                                createNutrient(1005, "G", 0.0),
                                                createNutrient(1004, "G", 2.6)));

                assertFalse(
                                nutritionMapper.hasRequiredNutrients(food));
        }

        // Helper methods

        private UsdaFoodResponse createFood(
                        List<UsdaNutrientResponse> nutrients) {

                return new UsdaFoodResponse(
                                123456,
                                "Test food",
                                "Foundation",
                                nutrients);
        }

        private UsdaNutrientResponse createNutrient(
                        int id,
                        String unit,
                        Double value) {

                return new UsdaNutrientResponse(
                                id,
                                "Test nutrient",
                                unit,
                                value);
        }
}
