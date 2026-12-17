package model;

// Safe customer representation: never contains the password hash.
public class Customer {
    private final int customerId;
    private final String firstName, lastName, email, phone, role;

    public Customer(int customerId, String firstName, String lastName,
                    String email, String phone, String role) {
        this.customerId = customerId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.role = role;
    }
    public int getCustomerId() { return customerId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getRole() { return role; }
}
