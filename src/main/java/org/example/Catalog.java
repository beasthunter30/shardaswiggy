package org.example;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class Catalog {
    record Restaurant(String id, String name, int x, int y) {}
    record MenuItem(String id, String restaurantId, String name, BigDecimal price) {}
    record Line(MenuItem item, int quantity) {
        BigDecimal subtotal() { return item.price().multiply(BigDecimal.valueOf(quantity)); }
    }
    record Order(Restaurant restaurant, List<Line> lines) {
        Order { lines = List.copyOf(lines); }
        BigDecimal total() { return lines.stream().map(Line::subtotal).reduce(new BigDecimal("0.00"), BigDecimal::add); }
    }
    private final Map<String, Restaurant> restaurants;
    private final Map<String, MenuItem> dishes;
    private Catalog(Map<String, Restaurant> restaurants, Map<String, MenuItem> dishes) {
        this.restaurants = Collections.unmodifiableMap(new LinkedHashMap<>(restaurants));
        this.dishes = Collections.unmodifiableMap(new LinkedHashMap<>(dishes));
    }

    static Catalog load(Path dir) throws IOException {
        Map<String, int[]> locations = new LinkedHashMap<>();
        read(dir.resolve("location.csv"), 3, row -> {
            unique(locations, row[0], new int[]{Integer.parseInt(row[1]), Integer.parseInt(row[2])});
        });
        Map<String, Restaurant> restaurants = new LinkedHashMap<>();
        read(dir.resolve("restro.csv"), 2, row -> {
            int[] location = locations.get(row[0]);
            if (location == null) throw new IllegalArgumentException("Missing restaurant location");
            unique(restaurants, row[0], new Restaurant(row[0], row[1], location[0], location[1]));
        });
        if (!restaurants.keySet().containsAll(locations.keySet())) throw new IOException("Location references unknown restaurant.");
        Map<String, MenuItem> dishes = new LinkedHashMap<>();
        read(dir.resolve("Dish.csv"), 4, row -> {
            if (!restaurants.containsKey(row[1])) throw new IllegalArgumentException("Unknown restaurant");
            BigDecimal price = new BigDecimal(row[3]).setScale(2, RoundingMode.UNNECESSARY);
            if (price.signum() <= 0 || price.compareTo(new BigDecimal("1000000")) > 0)
                throw new IllegalArgumentException("Price outside supported range");
            unique(dishes, row[0], new MenuItem(row[0], row[1], row[2], price));
        });
        return new Catalog(restaurants, dishes);
    }

    private static <T> void unique(Map<String,T> map, String key, T value) {
        if (map.putIfAbsent(key, value) != null) throw new IllegalArgumentException("Duplicate id: " + key);
    }
    private static void read(Path path, int fields, java.util.function.Consumer<String[]> consume) throws IOException {
        int line = 0;
        for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            line++;
            if (raw.isBlank()) continue;
            String[] row = Arrays.stream(raw.split(",", -1)).map(String::strip).toArray(String[]::new);
            try {
                if (row.length != fields || Arrays.stream(row).anyMatch(String::isEmpty))
                    throw new IllegalArgumentException("Expected " + fields + " non-empty fields");
                consume.accept(row);
            } catch (RuntimeException e) {
                throw new IOException(path.getFileName() + ":" + line + ": " + e.getMessage(), e);
            }
        }
    }

    List<MenuItem> search(String query) {
        String needle = query.strip().toLowerCase(Locale.ROOT);
        return dishes.values().stream().filter(item -> item.name().toLowerCase(Locale.ROOT).contains(needle)
            || restaurants.get(item.restaurantId()).name().toLowerCase(Locale.ROOT).contains(needle)).toList();
    }
    Restaurant restaurant(String id) { return restaurants.get(id); }

    Order order(String restaurantId, List<String> selections) {
        Restaurant restaurant = restaurants.get(restaurantId);
        if (restaurant == null || selections.isEmpty()) throw new IllegalArgumentException("Select a known restaurant and at least one dish.");
        Map<MenuItem, Integer> quantities = new LinkedHashMap<>();
        for (String selection : selections) {
            String[] pair = selection.split(":", -1);
            if (pair.length != 2) throw new IllegalArgumentException("Use DISH_ID:QUANTITY.");
            MenuItem dish = dishes.get(pair[0]);
            if (dish == null || !dish.restaurantId().equals(restaurantId))
                throw new IllegalArgumentException("Dish is not on the chosen menu.");
            int quantity;
            try { quantity = Integer.parseInt(pair[1]); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Quantity must be a whole number."); }
            if (quantity < 1 || quantity > 99) throw new IllegalArgumentException("Quantity must be 1–99.");
            int combined = quantities.getOrDefault(dish, 0) + quantity;
            if (combined > 99) throw new IllegalArgumentException("Combined quantity exceeds 99.");
            quantities.put(dish, combined);
        }
        return new Order(restaurant, quantities.entrySet().stream().map(e -> new Line(e.getKey(), e.getValue())).toList());
    }
}
