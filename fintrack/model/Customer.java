package fintrack.model;

import java.io.Serializable;

// Encapsulation: customer details are private and read through getters.
public class Customer implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private final String phone;

    public Customer(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public String getName() { return name; }
    public String getPhone() { return phone; }
}
