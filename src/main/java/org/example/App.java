package org.example;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class App {
    public static void main(String[] args) {
        int status = run(args, System.out, System.err);
        if (status != 0) System.exit(status);
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        try {
            String configured = System.getenv("SHARDA_MENU_DIR");
            Catalog catalog = Catalog.load(Path.of(configured == null ? "data" : configured));
            if (args.length == 0) {
                out.println("Sharda Food Ordering | browse, search, quote, quit");
                try (Scanner in = new Scanner(System.in)) {
                    while (in.hasNextLine()) {
                        String line = in.nextLine().strip();
                        if (line.equals("quit")) break;
                        if (line.isEmpty()) continue;
                        try { command(catalog, line.split("\\s+"), out); }
                        catch (IllegalArgumentException ex) { err.println(ex.getMessage()); }
                    }
                }
            } else command(catalog, args, out);
            return 0;
        } catch (IOException | IllegalArgumentException ex) {
            err.println("Error: " + ex.getMessage());
            return 2;
        }
    }

    private static void command(Catalog catalog, String[] args, PrintStream out) {
        switch (args[0]) {
            case "browse", "search" -> {
                if ((args[0].equals("browse") && args.length != 1) || (args[0].equals("search") && args.length < 2))
                    throw new IllegalArgumentException("Use browse or search QUERY.");
                String query = args[0].equals("browse") ? "" : String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                List<Catalog.MenuItem> matches = catalog.search(query);
                if (matches.isEmpty()) out.println("No matching dishes.");
                for (Catalog.MenuItem item : matches) out.printf("%s | %s %s | %s | INR %s%n",
                    item.id(), item.restaurantId(), catalog.restaurant(item.restaurantId()).name(), item.name(), item.price().toPlainString());
            }
            case "quote" -> {
                if (args.length < 3) throw new IllegalArgumentException("Use quote RESTAURANT_ID DISH_ID:QTY [DISH_ID:QTY ...].");
                Catalog.Order order = catalog.order(args[1], Arrays.asList(args).subList(2, args.length));
                out.println(order.restaurant().name());
                for (Catalog.Line line : order.lines())
                    out.printf("%s x%d: INR %s%n", line.item().name(), line.quantity(), line.subtotal().toPlainString());
                out.println("Total: INR " + order.total().toPlainString());
            }
            default -> throw new IllegalArgumentException("Commands: browse, search QUERY, quote RESTAURANT_ID DISH_ID:QTY, quit");
        }
    }
}
