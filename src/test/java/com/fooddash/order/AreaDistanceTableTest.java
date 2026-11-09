package com.fooddash.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AreaDistanceTableTest {

  private final AreaDistanceTable table = new AreaDistanceTable();

  @Test
  void distance_isTheSameBothWays() {
    assertEquals(table.roadMetres("Gulshan", "Mirpur"), table.roadMetres("Mirpur", "Gulshan"));
  }

  @Test
  void deliveryInsideOneArea_isOneAndAHalfKilometres() {
    assertEquals(1_500, table.roadMetres("Dhanmondi", "dhanmondi "));
  }

  @Test
  void areaOutsideDhaka_isNotServed() {
    assertThrows(
        DeliveryAreaNotServedException.class, () -> table.roadMetres("Dhanmondi", "Narayanganj"));
  }
}
