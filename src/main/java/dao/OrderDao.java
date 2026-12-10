package dao;

import java.util.List;
import java.util.Map;

import model.Order;

public interface OrderDao {
    // any filter may be null
    List<Order> getOrders(Integer userId, Integer productId, String fromDate, String toDate);
    Order getOrderById(int orderId);
    Map<String, Object> getSalesSummary();
    int countOrdersForProduct(int productId);
}
