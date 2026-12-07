package co.edu.unicauca.saberpro.reviews.application.port.out;

import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;

import java.util.List;
import java.util.UUID;

/** Bitácora de acciones sobre las revisiones (táctica de seguridad: registrar y auditar). */
public interface ReviewAuditLog {

    void record(AuditEntry entry);

    List<AuditEntry> entriesOf(UUID reviewId);
}
