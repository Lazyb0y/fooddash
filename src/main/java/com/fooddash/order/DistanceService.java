package com.fooddash.order;

/**
 * Road distances for the delivery fee. A maps API would answer this in production: slow, paid per
 * call and needing a key, which is why unit tests replace it with a stub.
 */
public interface DistanceService {

  /**
   * Road metres from the centre of one area to the centre of another.
   *
   * @throws DeliveryAreaNotServedException if FoodDash doesn't serve one of the areas
   */
  int roadMetres(String fromArea, String toArea);
}
