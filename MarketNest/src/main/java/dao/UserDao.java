package dao;

import java.util.List;

import model.User;

public interface UserDao {
    List<User> getCustomers(String search);
    User getUserById(int userId);
    User authenticate(String email, String password);
    boolean updateUser(User user);
    boolean setActive(int userId, boolean active);
    boolean emailTaken(String email, int exceptUserId);
}
