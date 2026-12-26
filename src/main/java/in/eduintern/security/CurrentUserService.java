package in.eduintern.security;

import in.eduintern.exception.ApiException;
import in.eduintern.model.Role;
import in.eduintern.model.User;
import in.eduintern.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserPrincipal getPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw ApiException.unauthorized("Authentication required.");
        }
        return principal;
    }

    public User getCurrentUser() {
        UserPrincipal principal = getPrincipal();
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> ApiException.unauthorized("User account not found."));
    }

    public void assertCanAccessStudent(User actor, User targetStudent) {
        if (actor.getRole() == Role.SUPER_ADMIN) {
            return;
        }
        if (actor.getRole() == Role.STUDENT && actor.getId().equals(targetStudent.getId())) {
            return;
        }
        if (actor.getRole() == Role.COLLEGE_COORDINATOR
                && actor.getCollege() != null
                && targetStudent.getCollege() != null
                && actor.getCollege().getId().equals(targetStudent.getCollege().getId())) {
            return;
        }
        throw ApiException.forbidden("You do not have permission to access this student's record.");
    }
}
