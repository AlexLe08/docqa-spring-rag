package dev.alexle.docqa;

/** Builds greetings. */
public final class Greeter {
  private Greeter() {}

  /** Returns a greeting for {@code name}. */
  public static String greet(String name) {
    return "Hello, " + name + "!";
  }
}
