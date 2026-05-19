package cz.cvut.fel.mars.serviceweb.controller;

import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.UserProfileResponse;
import cz.cvut.fel.mars.serviceweb.security.AppUserPrincipal;
import cz.cvut.fel.mars.serviceweb.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserProfileResponse getMe(
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return userService.getProfile(principal.getId());
    }
}
