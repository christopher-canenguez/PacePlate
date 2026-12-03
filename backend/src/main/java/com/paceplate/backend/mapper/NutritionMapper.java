package com.paceplate.backend.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.paceplate.backend.dto.usda.UsdaNutrientResponse;
import com.paceplate.backend.model.Nutrient;
import com.paceplate.backend.dto.NutritionResponse;
import com.paceplate.backend.dto.usda.UsdaFoodResponse;

@Component
public class NutritionMapper {

        public NutritionResponse toNutritionResponse(UsdaFoodResponse food) {

                List<UsdaNutrientResponse> nutrients = food.foodNutrients();

                if (nutrients == null || nutrients.isEmpty()) {
                        throw new IllegalArgumentException("Food contains no nutritional data");
                }

                double calories = extractNutrient(nutrients, Nutrient.CALORIES);

                double protein = extractNutrient(nutrients, Nutrient.PROTEIN);

                double carbs = extractNutrient(nutrients, Nutrient.CARBOHYDRATES);

                double fat = extractNutrient(nutrients, Nutrient.FAT);

                return new NutritionResponse(calories, protein, carbs, fat);
        }

        private double extractNutrient(List<UsdaNutrientResponse> nutrients, Nutrient target) {

                for (Integer nutrientId : target.getIds()) {
                        var matchingValue = nutrients.stream()
                                        .filter(nutrient -> nutrient != null)
                                        .filter(nutrient -> nutrientId.equals(nutrient.nutrientId()))
                                        .filter(nutrient -> target.getUnit().equalsIgnoreCase(nutrient.unitName()))
                                        .map(UsdaNutrientResponse::value)
                                        .filter(value -> value != null)
                                        .filter(value -> Double.isFinite(value) && value >= 0)
                                        .findFirst();

                        if (matchingValue.isPresent()) {
                                return matchingValue.get();
                        }
                }

                throw new IllegalArgumentException("Missing nutrient: " + target.name());
        }

        public boolean hasRequiredNutrients(
                        UsdaFoodResponse food) {

                if (food == null || food.foodNutrients() == null || food.foodNutrients().isEmpty()) {
                        return false;
                }

                try {

                        for (Nutrient nutrient : Nutrient.values()) {
                                extractNutrient(food.foodNutrients(), nutrient);
                        }

                        return true;

                } catch (IllegalArgumentException exception) {
                        return false;
                }
        }
}
