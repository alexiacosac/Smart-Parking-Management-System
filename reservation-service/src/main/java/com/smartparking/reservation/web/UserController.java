package com.smartparking.reservation.web;

import com.smartparking.reservation.domain.ChannelType;
import com.smartparking.reservation.domain.User;
import com.smartparking.reservation.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    public record UserRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 100) String email,
                              @NotBlank @Size(max = 20) String phone, @NotNull ChannelType preferredChannel) {
    }

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<User> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public User get(@PathVariable String id) {
        return service.getUser(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public User register(@Valid @RequestBody UserRequest body) {
        return service.register(body.name(), body.email(), body.phone(), body.preferredChannel());
    }

    @PutMapping("/{id}")
    public User update(@PathVariable String id, @Valid @RequestBody UserRequest body) {
        return service.update(id, body.name(), body.email(), body.phone(), body.preferredChannel());
    }
}
