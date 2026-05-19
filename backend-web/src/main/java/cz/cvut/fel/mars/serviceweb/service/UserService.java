package cz.cvut.fel.mars.serviceweb.service;

import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.UserProfileResponse;
import cz.cvut.fel.mars.serviceweb.domain.AppUser;
import cz.cvut.fel.mars.serviceweb.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class UserService {

    private final AppUserRepository appUserRepository;

    public UserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "User not found"));

        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getCreatedAt()
        );
    }
}
