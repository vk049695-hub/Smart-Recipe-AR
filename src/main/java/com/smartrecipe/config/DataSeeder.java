package com.smartrecipe.config;

import com.smartrecipe.model.CookingStep;
import com.smartrecipe.model.Ingredient;
import com.smartrecipe.model.Recipe;
import com.smartrecipe.model.RecipeIngredient;
import com.smartrecipe.repository.IngredientRepository;
import com.smartrecipe.repository.RecipeRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds the database with the supported ingredients and 23 sample recipes
 * the first time the application starts on an empty database.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final IngredientRepository ingredientRepository;
    private final RecipeRepository recipeRepository;

    public DataSeeder(IngredientRepository ingredientRepository, RecipeRepository recipeRepository) {
        this.ingredientRepository = ingredientRepository;
        this.recipeRepository = recipeRepository;
    }

    @Override
    public void run(String... args) {
        if (ingredientRepository.count() == 0) {
            seedIngredients();
        }
        if (recipeRepository.count() == 0) {
            seedRecipes();
        }
    }

    private void seedIngredients() {
        String[][] all = {
                // Vegetables (these are the scannable core set)
                {"Tomato", "VEGETABLE"}, {"Onion", "VEGETABLE"}, {"Potato", "VEGETABLE"},
                {"Carrot", "VEGETABLE"}, {"Cabbage", "VEGETABLE"}, {"Cauliflower", "VEGETABLE"},
                {"Capsicum", "VEGETABLE"}, {"Brinjal", "VEGETABLE"}, {"Cucumber", "VEGETABLE"},
                {"Beans", "VEGETABLE"}, {"Spinach", "VEGETABLE"}, {"Peas", "VEGETABLE"},
                // Aromatics and herbs
                {"Green Chili", "AROMATIC"}, {"Garlic", "AROMATIC"}, {"Ginger", "AROMATIC"},
                {"Coriander Leaves", "HERB"},
                // Spices
                {"Salt", "SPICE"}, {"Turmeric Powder", "SPICE"}, {"Red Chili Powder", "SPICE"},
                {"Cumin Seeds", "SPICE"}, {"Coriander Powder", "SPICE"}, {"Garam Masala", "SPICE"},
                {"Mustard Seeds", "SPICE"}, {"Black Pepper", "SPICE"}, {"Curry Leaves", "SPICE"},
                {"Asafoetida", "SPICE"},
                // Oils and fats
                {"Cooking Oil", "OIL"}, {"Butter", "OIL"}, {"Ghee", "OIL"},
                // Grains and flours
                {"Rice", "GRAIN"}, {"Basmati Rice", "GRAIN"}, {"All-Purpose Flour", "GRAIN"},
                {"Cornflour", "GRAIN"},
                // Dairy
                {"Curd", "DAIRY"}, {"Milk", "DAIRY"}, {"Cream", "DAIRY"}, {"Cheese", "DAIRY"},
                // Others
                {"Lemon", "OTHER"}, {"Sugar", "OTHER"}, {"Soy Sauce", "OTHER"},
                {"Vinegar", "OTHER"}, {"Grated Coconut", "OTHER"}, {"Cashew Nuts", "OTHER"}
        };
        for (String[] row : all) {
            ingredientRepository.save(new Ingredient(row[0], row[1]));
        }
    }

    private void seedRecipes() {
        Map<String, Ingredient> byName = new HashMap<>();
        for (Ingredient ingredient : ingredientRepository.findAll()) {
            byName.put(ingredient.getName().toLowerCase(), ingredient);
        }

        List<Recipe> recipes = new ArrayList<>();

        // 1 ------------------------------------------------------------------
        Recipe r = new Recipe("Potato Tomato Curry",
                "A classic homestyle curry where soft potato pieces simmer in a tangy tomato-onion gravy.",
                35, "Medium");
        ri(r, byName, "Tomato", "3", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "Coriander Leaves", "2", "tbsp", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        ri(r, byName, "Garam Masala", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil in a deep pan and add 1/2 teaspoon of cumin seeds.", 60);
        step(r, 2, "Add 1 finely chopped onion and saute until golden.", 240);
        step(r, 3, "Add 3 chopped tomatoes, 1/2 tsp turmeric powder and 1 tsp red chili powder; cook until mushy.", 240);
        step(r, 4, "Add 2 diced potatoes, 1 cup of water and salt; cover and simmer until the potatoes are tender.", 720);
        step(r, 5, "Sprinkle 1/2 tsp garam masala, cook 2 more minutes and garnish with coriander leaves.", 120);
        recipes.add(r);

        // 2 ------------------------------------------------------------------
        r = new Recipe("Aloo Masala",
                "Dry, spicy potato stir-fry with onions - a popular side dish for roti and dosa.",
                25, "Easy");
        ri(r, byName, "Potato", "3", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "Ginger", "0.5", "inch", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil and crackle 1/2 tsp cumin seeds.", 60);
        step(r, 2, "Add 1 chopped onion (and optional ginger and green chili) and fry until soft.", 180);
        step(r, 3, "Add turmeric powder, red chili powder, salt and 3 boiled potato cubes; mix well.", 360);
        step(r, 4, "Slightly mash the potatoes and fry until the edges turn crisp.", 240);
        recipes.add(r);

        // 3 ------------------------------------------------------------------
        r = new Recipe("Mixed Vegetable Curry",
                "A hearty curry loaded with garden vegetables in a mildly spiced gravy.",
                40, "Medium");
        ri(r, byName, "Potato", "1", "piece", false);
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Beans", "8", "piece", false);
        ri(r, byName, "Capsicum", "1", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Tomato", "2", "piece", false);
        ri(r, byName, "Peas", "0.5", "cup", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        ri(r, byName, "Garam Masala", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil and crackle 1/2 tsp cumin seeds.", 60);
        step(r, 2, "Saute 1 chopped onion until translucent.", 180);
        step(r, 3, "Add 2 chopped tomatoes, turmeric powder, red chili powder and salt; cook until soft.", 240);
        step(r, 4, "Add diced potato, carrot, beans, capsicum (and optional peas) with 1.5 cups of water; cover and cook.", 600);
        step(r, 5, "Finish with garam masala and simmer until the gravy thickens.", 240);
        recipes.add(r);

        // 4 ------------------------------------------------------------------
        r = new Recipe("Aloo Gobi",
                "North-Indian favourite of cauliflower florets and potato tossed in aromatic spices.",
                35, "Medium");
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Cauliflower", "0.5", "head", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Tomato", "1", "piece", false);
        ri(r, byName, "Ginger", "1", "inch", true);
        ri(r, byName, "Coriander Leaves", "2", "tbsp", true);
        ri(r, byName, "Cooking Oil", "3", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        ri(r, byName, "Garam Masala", "0.5", "tsp", false);
        step(r, 1, "Heat 3 tablespoons of oil and crackle 1/2 tsp cumin seeds.", 60);
        step(r, 2, "Fry 1 chopped onion with optional ginger until golden.", 180);
        step(r, 3, "Add 1 chopped tomato, turmeric powder and red chili powder; cook until soft.", 180);
        step(r, 4, "Add cauliflower florets and potato cubes with salt; cover and toss occasionally until tender.", 780);
        step(r, 5, "Sprinkle garam masala, garnish with coriander leaves and serve.", 120);
        recipes.add(r);

        // 5 ------------------------------------------------------------------
        r = new Recipe("Cabbage Sabzi",
                "Light everyday stir-fried shredded cabbage with onions and mild spices.",
                20, "Easy");
        ri(r, byName, "Cabbage", "0.25", "head", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil and crackle 1/2 tsp cumin seeds.", 60);
        step(r, 2, "Saute 1 chopped onion and optional green chili until soft.", 180);
        step(r, 3, "Add shredded cabbage, turmeric powder and salt; cover and stir occasionally until cooked.", 600);
        recipes.add(r);

        // 6 ------------------------------------------------------------------
        r = new Recipe("Capsicum Potato Fry",
                "Crunchy capsicum and potatoes pan-fried with garam masala.",
                25, "Easy");
        ri(r, byName, "Capsicum", "1", "piece", false);
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Garam Masala", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil in a wide pan.", 60);
        step(r, 2, "Fry 2 diced potato cubes until half cooked.", 420);
        step(r, 3, "Add 1 chopped onion and saute for 2 minutes.", 120);
        step(r, 4, "Add capsicum cubes, turmeric powder, red chili powder and salt; cook until crisp-tender.", 300);
        step(r, 5, "Finish with garam masala and mix well.", 120);
        recipes.add(r);

        // 7 ------------------------------------------------------------------
        r = new Recipe("Baingan Bharta",
                "Smoky mashed roasted brinjal cooked with onion, tomato and garlic.",
                40, "Medium");
        ri(r, byName, "Brinjal", "1", "large", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Tomato", "2", "piece", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "Cooking Oil", "3", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        ri(r, byName, "Garlic", "4", "clove", false);
        ri(r, byName, "Ginger", "1", "inch", false);
        step(r, 1, "Roast 1 large brinjal over an open flame until charred, then peel and mash it.", 600);
        step(r, 2, "Heat 3 tablespoons of oil; crackle cumin seeds and fry chopped garlic and ginger.", 90);
        step(r, 3, "Add 1 chopped onion and green chili; fry until golden.", 240);
        step(r, 4, "Add 2 chopped tomatoes, turmeric powder, red chili powder and salt; cook until soft.", 240);
        step(r, 5, "Add the mashed brinjal and cook for 7 minutes, stirring occasionally.", 420);
        recipes.add(r);

        // 8 ------------------------------------------------------------------
        r = new Recipe("Carrot Beans Thoran",
                "Kerala-style finely chopped carrot and beans stir-fry with coconut and curry leaves.",
                20, "Easy");
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Beans", "10", "piece", false);
        ri(r, byName, "Onion", "0.5", "piece", false);
        ri(r, byName, "Grated Coconut", "3", "tbsp", true);
        ri(r, byName, "Cooking Oil", "1", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Mustard Seeds", "0.5", "tsp", false);
        ri(r, byName, "Curry Leaves", "8", "leaf", false);
        step(r, 1, "Heat 1 tablespoon of oil and splutter 1/2 tsp mustard seeds with curry leaves.", 60);
        step(r, 2, "Saute 1/2 chopped onion until soft.", 120);
        step(r, 3, "Add finely chopped carrot and beans with salt; cover and cook.", 480);
        step(r, 4, "Add grated coconut, toss for 2 minutes and serve.", 120);
        recipes.add(r);

        // 9 ------------------------------------------------------------------
        r = new Recipe("Cucumber Raita",
                "Cooling yogurt side dish with grated cucumber and roasted cumin.",
                10, "Easy");
        ri(r, byName, "Cucumber", "1", "piece", false);
        ri(r, byName, "Coriander Leaves", "2", "tbsp", false);
        ri(r, byName, "Onion", "0.5", "piece", true);
        ri(r, byName, "Curd", "1.5", "cup", false);
        ri(r, byName, "Salt", "0.5", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        ri(r, byName, "Black Pepper", "0.25", "tsp", false);
        step(r, 1, "Whisk 1.5 cups of curd until smooth.", 60);
        step(r, 2, "Grate 1 cucumber, squeeze out excess water and mix into the curd with salt and pepper.", 180);
        step(r, 3, "Roast 1/2 tsp cumin seeds, crush them, and sprinkle on top with chopped coriander leaves.", 120);
        recipes.add(r);

        // 10 -----------------------------------------------------------------
        r = new Recipe("Kachumber Salad",
                "Fresh Indian-style salad of tomato, onion and cucumber with lemon and pepper.",
                10, "Easy");
        ri(r, byName, "Tomato", "2", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Cucumber", "1", "piece", false);
        ri(r, byName, "Lemon", "0.5", "piece", false);
        ri(r, byName, "Salt", "0.5", "tsp", false);
        ri(r, byName, "Black Pepper", "0.25", "tsp", false);
        step(r, 1, "Dice tomato, onion and cucumber into small cubes.", 180);
        step(r, 2, "Toss with salt, black pepper and fresh lemon juice.", 60);
        recipes.add(r);

        // 11 -----------------------------------------------------------------
        r = new Recipe("Vegetable Pulao",
                "Fragrant one-pot rice pilaf cooked with mixed vegetables and whole spices.",
                40, "Medium");
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Potato", "1", "piece", false);
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Beans", "8", "piece", false);
        ri(r, byName, "Capsicum", "0.5", "piece", true);
        ri(r, byName, "Cashew Nuts", "8", "piece", true);
        ri(r, byName, "Basmati Rice", "1", "cup", false);
        ri(r, byName, "Ghee", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        step(r, 1, "Rinse 1 cup of basmati rice and soak it in water for 10 minutes.", 600);
        step(r, 2, "Heat 2 tablespoons of ghee, crackle 1 tsp cumin seeds and fry 1 sliced onion.", 180);
        step(r, 3, "Add diced potato, carrot, beans (and optional capsicum and cashews); saute for 3 minutes.", 180);
        step(r, 4, "Add the drained rice, 2 cups of water, salt and turmeric powder; cover and cook on low heat.", 720);
        step(r, 5, "Rest for 2 minutes, then fluff gently with a fork.", 120);
        recipes.add(r);

        // 12 -----------------------------------------------------------------
        r = new Recipe("Aloo Carrot Sabzi",
                "Simple dry curry of potato and carrot with everyday masalas.",
                25, "Easy");
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil and crackle 1/2 tsp cumin seeds.", 60);
        step(r, 2, "Saute 1 chopped onion until golden.", 180);
        step(r, 3, "Add diced carrot and potato, turmeric powder, red chili powder and salt; cover and cook, stirring occasionally.", 720);
        recipes.add(r);

        // 13 -----------------------------------------------------------------
        r = new Recipe("Tomato Soup",
                "Creamy blended tomato soup with a hint of garlic and butter.",
                25, "Easy");
        ri(r, byName, "Tomato", "6", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Garlic", "3", "clove", false);
        ri(r, byName, "Cream", "1", "tbsp", true);
        ri(r, byName, "Butter", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Black Pepper", "0.5", "tsp", false);
        ri(r, byName, "Sugar", "0.5", "tsp", false);
        step(r, 1, "Melt 2 tablespoons of butter and saute 1 chopped onion with 3 garlic cloves.", 240);
        step(r, 2, "Add 6 chopped tomatoes and salt; cook until completely soft.", 480);
        step(r, 3, "Cool slightly and blend until smooth.", 180);
        step(r, 4, "Simmer for 5 minutes; season with black pepper and sugar. Drizzle cream before serving.", 300);
        recipes.add(r);

        // 14 -----------------------------------------------------------------
        r = new Recipe("Vegetable Fried Rice",
                "Indo-Chinese wok-tossed rice with crunchy vegetables and soy sauce.",
                30, "Medium");
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Beans", "8", "piece", false);
        ri(r, byName, "Capsicum", "1", "piece", false);
        ri(r, byName, "Cabbage", "1", "cup", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "Rice", "1.5", "cup", false);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Soy Sauce", "1", "tbsp", false);
        ri(r, byName, "Black Pepper", "0.5", "tsp", false);
        ri(r, byName, "Garlic", "3", "clove", false);
        step(r, 1, "Cook 1.5 cups of rice, spread it out and let it cool completely.", 600);
        step(r, 2, "Heat 2 tablespoons of oil and fry 3 chopped garlic cloves on high heat.", 60);
        step(r, 3, "Add diced carrot, beans, capsicum, shredded cabbage, onion (and optional green chili); stir-fry for 5 minutes.", 300);
        step(r, 4, "Add the cooled rice, soy sauce, salt and black pepper; toss well for 4 minutes.", 240);
        recipes.add(r);

        // 15 -----------------------------------------------------------------
        r = new Recipe("Veg Manchurian",
                "Crisp vegetable dumplings tossed in a glossy garlic-soy sauce.",
                45, "Medium");
        ri(r, byName, "Cabbage", "1.5", "cup", false);
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Capsicum", "0.5", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "All-Purpose Flour", "3", "tbsp", false);
        ri(r, byName, "Cornflour", "2", "tbsp", false);
        ri(r, byName, "Garlic", "5", "clove", false);
        ri(r, byName, "Ginger", "1", "inch", false);
        ri(r, byName, "Soy Sauce", "2", "tbsp", false);
        ri(r, byName, "Salt", "1.5", "tsp", false);
        ri(r, byName, "Cooking Oil", "As needed", "-", false);
        step(r, 1, "Grate cabbage, carrot, capsicum and onion; squeeze out the water completely.", 300);
        step(r, 2, "Mix with all-purpose flour, 1 tbsp cornflour and salt; shape into small balls.", 300);
        step(r, 3, "Deep fry the balls until golden and crisp.", 600);
        step(r, 4, "Stir-fry chopped garlic, ginger and onion; add soy sauce, water and remaining cornflour slurry; simmer until glossy.", 300);
        step(r, 5, "Toss the fried balls in the sauce and serve hot.", 120);
        recipes.add(r);

        // 16 -----------------------------------------------------------------
        r = new Recipe("Aloo Beans Sabzi",
                "Everyday potato and green beans stir-fry with cumin tempering.",
                22, "Easy");
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Beans", "12", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil and crackle 1/2 tsp cumin seeds.", 60);
        step(r, 2, "Saute 1 chopped onion until translucent.", 180);
        step(r, 3, "Add chopped beans and potato cubes with the spices and salt; cover and cook until tender.", 600);
        recipes.add(r);

        // 17 -----------------------------------------------------------------
        r = new Recipe("Cauliflower Tomato Curry",
                "Cauliflower florets simmered in a rich tomato-onion masala.",
                30, "Medium");
        ri(r, byName, "Cauliflower", "0.5", "head", false);
        ri(r, byName, "Tomato", "3", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Ginger", "1", "inch", true);
        ri(r, byName, "Coriander Leaves", "2", "tbsp", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Coriander Powder", "1", "tsp", false);
        ri(r, byName, "Garam Masala", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil in a pan.", 60);
        step(r, 2, "Fry 1 chopped onion with optional ginger until golden.", 240);
        step(r, 3, "Add 3 chopped tomatoes, turmeric powder, red chili powder, coriander powder and salt; cook until mushy.", 240);
        step(r, 4, "Add cauliflower florets and 1/2 cup of water; cover and cook until tender.", 600);
        step(r, 5, "Finish with garam masala and coriander leaves.", 120);
        recipes.add(r);

        // 18 -----------------------------------------------------------------
        r = new Recipe("Onion Tomato Chutney",
                "Tangy sauteed chutney that pairs perfectly with idli, dosa or chapati.",
                15, "Easy");
        ri(r, byName, "Tomato", "3", "piece", false);
        ri(r, byName, "Onion", "2", "piece", false);
        ri(r, byName, "Lemon", "0.5", "piece", true);
        ri(r, byName, "Cooking Oil", "1", "tbsp", false);
        ri(r, byName, "Salt", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Mustard Seeds", "0.5", "tsp", false);
        ri(r, byName, "Curry Leaves", "6", "leaf", false);
        step(r, 1, "Heat 1 tablespoon of oil and splutter mustard seeds with curry leaves.", 60);
        step(r, 2, "Fry 2 chopped onions until pink.", 180);
        step(r, 3, "Add 3 chopped tomatoes, salt and red chili powder; cook until mushy.", 360);
        step(r, 4, "Squeeze in lemon juice, cool slightly and blend to a coarse chutney.", 60);
        recipes.add(r);

        // 19 -----------------------------------------------------------------
        r = new Recipe("Brinjal Tomato Curry",
                "Soft brinjal wedges cooked in tangy tomato gravy with curry leaves.",
                30, "Medium");
        ri(r, byName, "Brinjal", "2", "piece", false);
        ri(r, byName, "Tomato", "2", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        ri(r, byName, "Curry Leaves", "8", "leaf", false);
        step(r, 1, "Heat 2 tablespoons of oil; crackle cumin seeds and curry leaves.", 60);
        step(r, 2, "Saute 1 chopped onion until golden.", 180);
        step(r, 3, "Add 2 chopped tomatoes, turmeric powder, red chili powder and salt; cook until soft.", 240);
        step(r, 4, "Add brinjal wedges with 1 cup of water; cover and cook until tender.", 600);
        recipes.add(r);

        // 20 -----------------------------------------------------------------
        r = new Recipe("Peas Potato Curry",
                "Sweet green peas and potato in a homestyle tomato gravy.",
                30, "Medium");
        ri(r, byName, "Peas", "1", "cup", false);
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Tomato", "2", "piece", false);
        ri(r, byName, "Ginger", "0.5", "inch", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        ri(r, byName, "Garam Masala", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil in a pan.", 60);
        step(r, 2, "Fry 1 chopped onion with optional ginger until golden.", 240);
        step(r, 3, "Add 2 chopped tomatoes, turmeric powder, red chili powder and salt; cook until soft.", 240);
        step(r, 4, "Add peas and diced potatoes with 1.5 cups of water; cover and cook until tender.", 600);
        step(r, 5, "Sprinkle garam masala and simmer for 2 minutes.", 120);
        recipes.add(r);

        // 21 -----------------------------------------------------------------
        r = new Recipe("Tomato Rice",
                "South-Indian style rice tossed in a spicy tomato-onion tempering.",
                25, "Easy");
        ri(r, byName, "Tomato", "4", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Peas", "0.5", "cup", true);
        ri(r, byName, "Lemon", "0.5", "piece", true);
        ri(r, byName, "Rice", "1", "cup", false);
        ri(r, byName, "Cooking Oil", "1.5", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Mustard Seeds", "0.5", "tsp", false);
        ri(r, byName, "Curry Leaves", "6", "leaf", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        ri(r, byName, "Red Chili Powder", "1", "tsp", false);
        step(r, 1, "Cook 1 cup of rice, spread it out and let it cool.", 600);
        step(r, 2, "Heat 1.5 tablespoons of oil and splutter mustard seeds with curry leaves.", 60);
        step(r, 3, "Saute 1 chopped onion until soft.", 180);
        step(r, 4, "Add 4 chopped tomatoes, salt, turmeric powder and red chili powder; cook until mushy.", 300);
        step(r, 5, "Add the cooled rice (and optional peas), squeeze in lemon juice and toss for 2 minutes.", 120);
        recipes.add(r);

        // 22 -----------------------------------------------------------------
        r = new Recipe("Palak Aloo",
                "Iron-rich spinach leaves stir-fried with potato and garlic.",
                25, "Easy");
        ri(r, byName, "Spinach", "3", "cup", false);
        ri(r, byName, "Potato", "2", "piece", false);
        ri(r, byName, "Onion", "1", "piece", false);
        ri(r, byName, "Garlic", "3", "clove", false);
        ri(r, byName, "Green Chili", "1", "piece", true);
        ri(r, byName, "Cooking Oil", "2", "tbsp", false);
        ri(r, byName, "Salt", "1", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.25", "tsp", false);
        ri(r, byName, "Cumin Seeds", "0.5", "tsp", false);
        step(r, 1, "Heat 2 tablespoons of oil; crackle cumin seeds and fry 3 chopped garlic cloves.", 90);
        step(r, 2, "Saute 1 chopped onion and optional green chili until soft.", 180);
        step(r, 3, "Add diced potatoes, salt and turmeric powder; cover and cook until nearly done.", 480);
        step(r, 4, "Add chopped spinach and toss until it wilts and blends with the potatoes.", 180);
        recipes.add(r);

        // 23 -----------------------------------------------------------------
        r = new Recipe("Vegetable Biryani",
                "Layered dum-style biryani with vegetables, cooked low and slow.",
                60, "Hard");
        ri(r, byName, "Onion", "2", "piece", false);
        ri(r, byName, "Tomato", "2", "piece", false);
        ri(r, byName, "Potato", "1", "piece", false);
        ri(r, byName, "Carrot", "1", "piece", false);
        ri(r, byName, "Beans", "8", "piece", false);
        ri(r, byName, "Cauliflower", "0.25", "head", false);
        ri(r, byName, "Cashew Nuts", "10", "piece", true);
        ri(r, byName, "Coriander Leaves", "3", "tbsp", true);
        ri(r, byName, "Basmati Rice", "1.5", "cup", false);
        ri(r, byName, "Curd", "0.5", "cup", false);
        ri(r, byName, "Ghee", "2", "tbsp", false);
        ri(r, byName, "Salt", "2", "tsp", false);
        ri(r, byName, "Turmeric Powder", "0.5", "tsp", false);
        ri(r, byName, "Red Chili Powder", "2", "tsp", false);
        ri(r, byName, "Garam Masala", "1", "tsp", false);
        ri(r, byName, "Cumin Seeds", "1", "tsp", false);
        step(r, 1, "Soak 1.5 cups of basmati rice in water for 10 minutes.", 600);
        step(r, 2, "Heat 2 tablespoons of ghee; crackle cumin seeds and brown 2 sliced onions (with optional cashews).", 300);
        step(r, 3, "Add 2 chopped tomatoes, turmeric powder, red chili powder, garam masala, salt and 1/2 cup curd; cook until the oil separates.", 300);
        step(r, 4, "Add diced potato, carrot, beans and cauliflower; cook for 6 minutes.", 360);
        step(r, 5, "Meanwhile parboil the drained rice in salted water until 70% done and drain.", 480);
        step(r, 6, "Layer the rice over the vegetable gravy, cover tightly and cook on the lowest heat (dum) for 15 minutes.", 900);
        step(r, 7, "Rest for 3 minutes, fluff gently and garnish with coriander leaves.", 180);
        recipes.add(r);

        recipeRepository.saveAll(recipes);
    }

    private void ri(Recipe recipe, Map<String, Ingredient> byName, String ingredientName,
                    String quantity, String unit, boolean optional) {
        Ingredient ingredient = byName.get(ingredientName.toLowerCase());
        if (ingredient == null) {
            throw new IllegalStateException("Unknown seed ingredient: " + ingredientName);
        }
        RecipeIngredient link = new RecipeIngredient(recipe, ingredient, quantity, unit, optional);
        recipe.getIngredients().add(link);
    }

    private void step(Recipe recipe, int number, String instruction, int durationSeconds) {
        recipe.getSteps().add(new CookingStep(recipe, number, instruction, durationSeconds));
    }
}
