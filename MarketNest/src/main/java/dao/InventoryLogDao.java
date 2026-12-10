package dao;

import java.util.List;

import model.InventoryChange;

public interface InventoryLogDao {
    boolean log(int productId, String productName, int change, int quantityAfter, String reason);
    List<InventoryChange> getHistory(Integer productId, int limit);
}
