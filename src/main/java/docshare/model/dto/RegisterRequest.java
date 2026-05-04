package docshare.model.dto;

import docshare.model.Role;

public class RegisterRequest {
    private String username;
    private String email;
    private String password;
    private Role role;
    private String phone;
    
    public RegisterRequest() {}
    
    // Getters/Setters
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}