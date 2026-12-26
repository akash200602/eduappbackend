package in.eduintern.service;

import in.eduintern.model.ActivityLog;
import in.eduintern.model.User;
import in.eduintern.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {

    private final ActivityLogRepository repo;

    public ActivityLogService(ActivityLogRepository repo) {
        this.repo = repo;
    }

    public void log(User actor, String action, String entityType, String entityId, String details) {
        ActivityLog entry = new ActivityLog();
        if (actor != null) {
            entry.setActorId(actor.getId());
            entry.setActorName(actor.getName());
            entry.setActorRole(actor.getRole().name());
        } else {
            entry.setActorName("SYSTEM");
            entry.setActorRole("SYSTEM");
        }
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details != null && details.length() > 590 ? details.substring(0, 590) : details);
        repo.save(entry);
    }
}
