package com.example;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale.Category;
import java.util.Map;
import java.util.stream.Gatherer;
import java.util.stream.Gatherer.Integrator;
import java.util.stream.Gatherers;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class GathererTest {

    @Test
    public void testStream() {
        var list = Stream.of("Paris", "Lyon", "Marseille", "Cheverny")
                .filter(str -> str.contains("a"))
                .map(String::toUpperCase)
                .toList();

        System.out.println(list);
    }

    @Test
    public void testSequentialVsParallelStream() {
        var numbers = IntStream.rangeClosed(1, 10).boxed().toList();

        long startSeq = System.currentTimeMillis();
        numbers.stream()
                .map(n -> slowSquare(n))
                .forEach(System.out::println);
        long durationSeq = System.currentTimeMillis() - startSeq;
        System.out.println("Sequential duration: " + durationSeq + " ms");

        long startPar = System.currentTimeMillis();
        numbers.parallelStream()
                .map(n -> slowSquare(n))
                .forEach(System.out::println);
        long durationPar = System.currentTimeMillis() - startPar;
        System.out.println("Parallel duration: " + durationPar + " ms");
    }

    private static int slowSquare(int n) {
        try {
            Thread.sleep(200); // Simulate slow operation
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return n * n;
    }

    @Test
    public void testStreamWithPersonalOperation() {
        record Hero(String firstName, String lastName) {
        }
        var names = Stream.of("Duke", "Skydancer", "Hank", "Solau").toList();

        // opération intermédiaire personnalisée
        var heroes = IntStream.range(0, names.size() / 2)
                .mapToObj(i -> new Hero(names.get(i * 2), names.get(i * 2 + 1)))
                .toList();

        System.out.println(heroes);

    }

    @Test
    public void testSimpleGatherer() {
        // Définition de l'intégrateur
        Integrator<Void, String, String> integrator = (_, element, downstream) -> {
            downstream.push(element.toUpperCase());
            return true;
        };

        // Création de l'instance de Gatherer
        Gatherer<String, Void, String> mapper = Gatherer.of(integrator);

        // Utilisation de Gatherer pour transformer et collecter les éléments
        Stream.of("this", "is", "the", "way")
                .gather(mapper)
                .forEach(System.out::println);
    }

    @Test
    public void testGathererWithState() {
        class State {
            String firstName;
        }

        record Hero(String firstName, String lastName) {
        }

        // Définition de l'intégrateur avec état
        Integrator<State, String, Hero> heroIntegrator = (state, element, downstream) -> {
            if (state.firstName == null) {
                state.firstName = element;
            } else {
                downstream.push(new Hero(state.firstName, element));
                state.firstName = null;
            }
            return true;
        };

        // Utilisation de l'intégrateur dans le Gatherer
        Gatherer<String, State, Hero> heroGatherer = Gatherer.ofSequential(State::new, heroIntegrator);

        Stream.of("Duke", "Skydancer", "Hank", "Solau")
                .gather(heroGatherer)
                .forEach(System.out::println);
    }

    @Test
    public void testGathererWithFinisher() {
        record Hero(String firstName, String lastName) {
        }

        Gatherer<String, ArrayList<String>, Hero> heroGatherer = Gatherer.ofSequential(
                ArrayList::new,
                (state, element, downstream) -> {
                    if (state.isEmpty()) {
                        state.add(element);
                    } else {
                        downstream.push(new Hero(state.getFirst(), element));
                        state.clear();
                    }
                    return true;
                },
                (state, downstream) -> {
                    if (!state.isEmpty()) {
                        downstream.push(new Hero(state.getFirst(), "TOTO"));
                    }
                });

        Stream.of("Duke", "Skydancer", "Hank", "Solau", "Rando")
                .gather(heroGatherer)
                .forEach(System.out::println);
    }

    @Test
    public void testGathererWithCombiner() {
        enum Strength {
            LOW, MID, HIGH
        }

        record Hero(String firstName, String lastName, Strength strength) {
        }

        Stream<Hero> heroes = Stream.of(
                new Hero("Duke", "Skydancer", Strength.HIGH),
                new Hero("Léa", "Origami", Strength.HIGH),
                new Hero("Hank", "Solau", Strength.MID),
                new Hero("Obi-Two", "Kanobi", Strength.HIGH),
                new Hero("Yoga", "", Strength.HIGH),
                new Hero("Chewbarka", "", Strength.MID),
                new Hero("Rando", "Galrissian", Strength.MID),
                new Hero("Vedge", "Antillus", Strength.MID),
                new Hero("C-4PA", "", Strength.LOW),
                new Hero("R3-D3", "", Strength.LOW));

        record Category(Strength strength, List<String> firstNames) {
        }

        Gatherer<Hero, Map<Strength, List<String>>, Category> rebellionGatherer = Gatherer.of(
                // Initializer
                HashMap::new,

                // Integrator
                (state, hero, _) -> {
                    state.computeIfAbsent(hero.strength, _ -> new ArrayList<>()).add(hero.firstName);
                    System.out.println("Current state: " + state);
                    return true;
                },

                // Combiner
                (left, right) -> {
                    right.forEach((key, value) -> left.computeIfAbsent(key, _ -> new ArrayList<>()).addAll(value));
                    System.out.println("left states: " + left);
                    return left;
                },

                // Finisher
                (state, downstream) -> state.forEach((strength, names) -> {
                    Category category = new Category(strength, names);
                    downstream.push(category);
                }));

        heroes
                .parallel()
                .gather(rebellionGatherer)
                .forEach(System.out::println);
    }

    @Test
    public void testGathererWithRejecting() {
        // Exemple : on ne veut garder que les prénoms qui commencent par 'D' ou 'H'
        Gatherer<String, Void, String> rejectingGatherer = Gatherer.of(
                (state, element, downstream) -> {
                    if (element.startsWith("D") || element.startsWith("H")) {
                        return downstream.push(element);
                    } else {
                        return downstream.isRejecting(); // Indique au Gatherer de rejeter l'élément
                    }
                });

        Stream.of("Duke", "Skydancer", "Hank", "Solau", "Rando")
                .gather(rejectingGatherer)
                .forEach(System.out::println);
    }

    @Test
    public void testGathererOtherOptions() {
        record Hero(String firstName, String lastName) {
        }

        Stream.of("Duke", "Skydancer", "Hank", "Solau")
                .gather(Gatherers.windowFixed(2))
                .map(list -> new Hero(list.getFirst(), list.getLast()))
                .forEach(System.out::println);

        Stream.of(1, 2, 3, 4, 5, 6, 7)
                .gather(Gatherers.windowSliding(3))
                .forEach(System.out::println);

        System.out.println("Scan example:");
        Stream.of(1, 2, 3, 4, 5, 6, 7)
                .gather(Gatherers.scan(
                        () -> "0",
                        (state, element) -> state + element))
                .forEach(System.out::println);

        System.out.println("Folded result:");
        Stream.of(1, 2, 3, 4, 5, 6, 7)
                .gather(Gatherers.fold(
                        () -> "0",
                        (state, element) -> state + element))
                .forEach(System.out::println);
    }

}
