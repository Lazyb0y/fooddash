package com.fooddash.order;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Road distances between the centres of the Dhaka areas FoodDash serves, in metres. It stands in
 * for a maps API until FoodDash has one: the numbers are rounded estimates, the same on every
 * laptop.
 */
@Component
class AreaDistanceTable implements DistanceService {

  /** A delivery inside one area. */
  static final int SAME_AREA_METRES = 1_500;

  static final List<String> AREAS =
      List.of("Dhanmondi", "Mohammadpur", "Old Dhaka", "Gulshan", "Banani", "Mirpur", "Uttara");

  private static final Map<Set<String>, Integer> METRES =
      Map.ofEntries(
          Map.entry(Set.of("Dhanmondi", "Mohammadpur"), 3_000),
          Map.entry(Set.of("Dhanmondi", "Old Dhaka"), 5_600),
          Map.entry(Set.of("Dhanmondi", "Gulshan"), 7_800),
          Map.entry(Set.of("Dhanmondi", "Banani"), 8_400),
          Map.entry(Set.of("Dhanmondi", "Mirpur"), 8_900),
          Map.entry(Set.of("Dhanmondi", "Uttara"), 17_500),
          Map.entry(Set.of("Mohammadpur", "Old Dhaka"), 7_200),
          Map.entry(Set.of("Mohammadpur", "Gulshan"), 8_600),
          Map.entry(Set.of("Mohammadpur", "Banani"), 7_900),
          Map.entry(Set.of("Mohammadpur", "Mirpur"), 6_000),
          Map.entry(Set.of("Mohammadpur", "Uttara"), 15_800),
          Map.entry(Set.of("Old Dhaka", "Gulshan"), 10_500),
          Map.entry(Set.of("Old Dhaka", "Banani"), 11_300),
          Map.entry(Set.of("Old Dhaka", "Mirpur"), 12_400),
          Map.entry(Set.of("Old Dhaka", "Uttara"), 20_800),
          Map.entry(Set.of("Gulshan", "Banani"), 2_300),
          Map.entry(Set.of("Gulshan", "Mirpur"), 9_100),
          Map.entry(Set.of("Gulshan", "Uttara"), 10_000),
          Map.entry(Set.of("Banani", "Mirpur"), 7_600),
          Map.entry(Set.of("Banani", "Uttara"), 10_900),
          Map.entry(Set.of("Mirpur", "Uttara"), 9_600));

  @Override
  public int roadMetres(String fromArea, String toArea) {
    String from = served(fromArea);
    String to = served(toArea);
    if (from.equals(to)) {
      return SAME_AREA_METRES;
    }
    return METRES.get(Set.of(from, to));
  }

  /** The area's name as the table spells it ("dhanmondi " becomes "Dhanmondi"). */
  private static String served(String area) {
    return AREAS.stream()
        .filter(name -> name.equalsIgnoreCase(area.strip()))
        .findFirst()
        .orElseThrow(() -> new DeliveryAreaNotServedException(area));
  }
}
