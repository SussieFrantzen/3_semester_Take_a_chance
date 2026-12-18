
package app.dtos;

public class UserDTO {

    private Integer id;
    private String username;
    private String email;
    private Integer age;

    public UserDTO(Integer id, String username, String email, Integer age) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.age = age;
    }

    public Integer getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public Integer getAge() {
        return age;
    }
}

