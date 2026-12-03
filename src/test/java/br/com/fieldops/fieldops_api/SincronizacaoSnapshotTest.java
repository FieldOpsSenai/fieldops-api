package br.com.fieldops.fieldops_api;

import br.com.fieldops.api.domain.entity.*;
import br.com.fieldops.api.domain.repository.*;
import br.com.fieldops.api.domain.service.SincronizacaoService;
import br.com.fieldops.api.presentation.dto.SincronizacaoLoteRequestDTO;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SincronizacaoSnapshotTest {
    @Test void usesSnapshotIdAndRejectsForeignItems() {
        var inspections = mock(InspecaoRepository.class);
        var answers = mock(RespostaInspecaoRepository.class);
        var snapshots = mock(InspecaoSnapshotItemRepository.class);
        var service = new SincronizacaoService(mock(ModeloInspecaoRepository.class), mock(LocalRepository.class),
                mock(EquipamentoRepository.class), inspections, answers,
                mock(RegistroSincronizacaoRepository.class), snapshots);
        var inspection = new Inspecao(); inspection.setId(42L);
        when(inspections.findById(42L)).thenReturn(Optional.of(inspection));
        var snapshot = new InspecaoSnapshotItem(); snapshot.setId(701L);
        when(snapshots.findByIdAndInspecaoId(701L, 42L)).thenReturn(Optional.of(snapshot));
        var answer = new SincronizacaoLoteRequestDTO.RespostaItemDTO(12L, "true", null, 701L);
        service.processarLoteOffline(null, new SincronizacaoLoteRequestDTO(42L, 2L, LocalDateTime.now(), null, List.of(answer)));
        verify(answers).save(argThat(saved -> saved.getItemModeloId().equals(701L)));

        clearInvocations(answers);
        var invalid = new SincronizacaoLoteRequestDTO.RespostaItemDTO(12L, "true", null, 999L);
        assertThrows(IllegalArgumentException.class, () -> service.processarLoteOffline(null,
                new SincronizacaoLoteRequestDTO(42L, 2L, LocalDateTime.now(), null, List.of(invalid))));
        verifyNoInteractions(answers);
    }
}
