package org.example;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CatalogTest {
    @Test void originalCatalogSearchAndTotals() throws IOException {
        Catalog catalog = Catalog.load(Path.of("data"));
        assertEquals(16, catalog.search("").size());
        assertEquals(2, catalog.search("bIRIYANI").size());
        assertTrue(catalog.search("[.*").isEmpty());
        assertEquals(new BigDecimal("660.00"), catalog.order("001", List.of("001:2", "002:1")).total());
        assertEquals(new BigDecimal("720.00"), catalog.order("001", List.of("001:2", "001:1")).total());
    }

    @Test void rejectsCrossRestaurantAndInvalidQuantities() throws IOException {
        Catalog catalog = Catalog.load(Path.of("data"));
        for (String selection : List.of("006:1","001:0","001:-1","001:100","001:no","bad","999:1"))
            assertThrows(IllegalArgumentException.class, () -> catalog.order("001", List.of(selection)));
        assertThrows(IllegalArgumentException.class, () -> catalog.order("001", List.of("001:99","001:1")));
    }

    @Test void validatesCatalogAndPreservesDecimalMoney(@TempDir Path data) throws IOException {
        Files.writeString(data.resolve("location.csv"),"001,1,2");
        Files.writeString(data.resolve("restro.csv"),"001,Demo");
        Files.writeString(data.resolve("Dish.csv"),"001,001,Tea,10.25");
        assertEquals(new BigDecimal("30.75"), Catalog.load(data).order("001", List.of("001:3")).total());
        Files.writeString(data.resolve("Dish.csv"),"001,001,Tea,10.25\n001,001,Tea,10.25");
        assertThrows(IOException.class, () -> Catalog.load(data));
        Files.writeString(data.resolve("Dish.csv"),"001,999,Tea,10.25");
        assertThrows(IOException.class, () -> Catalog.load(data));
    }
}
