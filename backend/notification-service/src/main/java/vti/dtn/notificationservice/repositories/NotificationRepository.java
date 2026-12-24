package vti.dtn.notificationservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import vti.dtn.notificationservice.entities.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    boolean existsByEventId(UUID eventId);

    List<Notification> findTop30ByUserIdOrderByCreatedAtDesc(String userId);
}
