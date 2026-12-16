package com.incidenthub.incidenthub.admin;

import com.incidenthub.incidenthub.audit.AuditEventView;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.user.UserRepository;
import com.incidenthub.incidenthub.user.UserSummary;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository users;
    private final AuditService audit;

    public AdminController(UserRepository users, AuditService audit) {
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/users")
    public List<UserSummary> users() {
        return users.findAll().stream().map(UserSummary::from).toList();
    }

    @GetMapping("/audit")
    public List<AuditEventView> audit() {
        return audit.latest(100);
    }
}
