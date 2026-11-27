package com.gigged.identity.auth;

import com.gigged.identity.model.Role;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RoleAreaController {
    @GetMapping("/host/area")
    @PreAuthorize("hasRole('HOST')")
    public AuthDtos.DashboardResponse hostArea() {
        return new AuthDtos.DashboardResponse("Host account authenticated.", Role.HOST);
    }

    @GetMapping("/artist/area")
    @PreAuthorize("hasRole('ARTIST')")
    public AuthDtos.DashboardResponse artistArea() {
        return new AuthDtos.DashboardResponse("Artist account authenticated.", Role.ARTIST);
    }
}