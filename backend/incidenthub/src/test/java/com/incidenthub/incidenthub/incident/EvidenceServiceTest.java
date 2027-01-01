package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.security.CurrentUser;
import com.incidenthub.incidenthub.user.Role;
import com.incidenthub.incidenthub.user.UserRepository;
import java.nio.file.Path;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;

/** Si la base de datos falla al guardar, no quedan archivos sueltos en disco. */
class EvidenceServiceTest {

    @TempDir
    Path folder;

    @Test
    @DisplayName("Si falla la base de datos, el archivo se borra del disco")
    void databaseFailureLeavesNoFile() throws Exception {
        EvidenceRepository evidences = mock(EvidenceRepository.class);
        when(evidences.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("fallo simulado"));
        EvidenceService service = new EvidenceService(mock(IncidentService.class), evidences,
                new FileStorage(folder, Base64.getEncoder().encodeToString(new byte[32])), mock(UserRepository.class), mock(AuditService.class));

        MockMultipartFile file = new MockMultipartFile("file", "informe.pdf", null, "%PDF-1.7".getBytes());
        assertThatThrownBy(() -> service.upload(new CurrentUser(1L, Role.EMPLOYEE), 1L, () -> file))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(folder).isEmptyDirectory();
    }
}
