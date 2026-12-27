package com.smartparking.reservation.service;

import com.smartparking.reservation.domain.ChannelType;
import com.smartparking.reservation.domain.User;
import com.smartparking.reservation.domain.UserRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;
    private final IdGenerator ids;

    public UserService(UserRepository users, IdGenerator ids) {
        this.users = users;
        this.ids = ids;
    }

    public List<User> findAll() {
        return users.findAll(Sort.by("name"));
    }

    public User getUser(String id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    public User register(String name, String email, String phone, ChannelType preferredChannel) {
        return users.save(new User(ids.nextUserId(), name, email, phone, preferredChannel));
    }

    @Transactional
    public User update(String id, String name, String email, String phone, ChannelType preferredChannel) {
        User user = getUser(id);
        user.update(name, email, phone, preferredChannel);
        return user;
    }
}
