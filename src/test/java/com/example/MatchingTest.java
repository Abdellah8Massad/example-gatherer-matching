package com.example;

import org.junit.jupiter.api.Test;

public class MatchingTest {

    sealed interface Shape permits Circle, Rectangle, Square {
    }

    record Circle(double radius) implements Shape {
    }

    record Rectangle(double width, double height) implements Shape {
    }

    record Square(double side) implements Shape {
    }

    // record Other(double value) implements Shape {}

    void describeNoMatching(Shape shape) {
        if (shape instanceof Circle) {
            Circle c = (Circle) shape;
            System.out.println("Cercle de rayon " + c.radius());
        } else if (shape instanceof Rectangle) {
            Rectangle r = (Rectangle) shape;
            System.out.println("Rectangle de " + r.width() + " x " + r.height());
        } else if (shape instanceof Square) {
            Square s = (Square) shape;
            System.out.println("Carré de côté " + s.side());
        }
    }

    void describeWithMatching(Shape shape) {
        switch (shape) {
            case Circle c -> System.out.println("Cercle de rayon " + c.radius());
            case Rectangle r -> System.out.println("Rectangle de " + r.width() + " x " + r.height());
            case Square s -> System.out.println("Carré de côté " + s.side());
        }
    }

    @Test
    public void testWithoutPatternMatching() {
        Shape shape1 = new Circle(5.0);
        Shape shape2 = new Rectangle(4.0, 6.0);
        Shape shape3 = new Square(3.0);
        // Other shape3 = new Other(3.0);

        describeWithMatching(shape1); // Cercle de rayon 5.0
        describeWithMatching(shape2); // Rectangle de 4.0 x 6.0
        describeWithMatching(shape3); // Carré de côté 3.0
    }
}
