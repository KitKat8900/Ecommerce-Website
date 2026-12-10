package dao;

import java.sql.SQLException;
import model.Customer;

public interface CustomerDao {
    boolean register(String firstName, String lastName, String email,
                     String passwordHash) throws SQLException;
    Customer authenticate(String email, String password) throws SQLException;
    boolean updateProfile(int customerId, String firstName, String lastName,
                          String email, String phone) throws SQLException;
    Customer findById(int customerId) throws SQLException;
}
