package br.com.fieldops.fieldops_api;

import br.com.fieldops.api.domain.entity.*;
import br.com.fieldops.api.domain.repository.*;
import br.com.fieldops.api.domain.service.FotoInspecaoService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.file.Path;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FotoInspecaoServiceTest {
    @TempDir Path directory;
    FotoInspecaoService service;
    FotoInspecaoRepository photos;
    InspecaoSnapshotItemRepository snapshots;

    @BeforeEach void setup() {
        service = new FotoInspecaoService();
        photos = mock(FotoInspecaoRepository.class);
        snapshots = mock(InspecaoSnapshotItemRepository.class);
        var inspections = mock(InspecaoRepository.class);
        var users = mock(UsuarioRepository.class);
        ReflectionTestUtils.setField(service, "diretorioUpload", directory);
        ReflectionTestUtils.setField(service, "fotoInspecaoRepository", photos);
        ReflectionTestUtils.setField(service, "snapshotItemRepository", snapshots);
        ReflectionTestUtils.setField(service, "inspecaoRepository", inspections);
        ReflectionTestUtils.setField(service, "usuarioRepository", users);
        var user = new Usuario();
        user.setId(2L); user.setAtivo(true); user.setPerfil(Perfil.TECNICO);
        var inspection = new Inspecao();
        inspection.setId(42L); inspection.setUsuario(user);
        when(inspections.findById(42L)).thenReturn(Optional.of(inspection));
        when(users.findByEmail("test@example.test")).thenReturn(Optional.of(user));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("test@example.test", "unused"));
        when(photos.save(any())).thenAnswer(call -> {
            FotoInspecao photo = call.getArgument(0); photo.setId(8L); return photo;
        });
    }

    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }

    @Test void preservesItemAndFile() throws Exception {
        var snapshot = new InspecaoSnapshotItem(); snapshot.setId(701L);
        when(snapshots.findByIdAndInspecaoId(701L, 42L)).thenReturn(Optional.of(snapshot));
        var file = new MockMultipartFile("arquivo", "evidence.jpg", "image/jpeg", new byte[]{1, 2, 3});
        service.salvarFoto(42L, 701L, file);
        var saved = org.mockito.ArgumentCaptor.forClass(FotoInspecao.class);
        verify(photos).save(saved.capture());
        when(photos.findById(8L)).thenReturn(Optional.of(saved.getValue()));
        assertEquals(701L, saved.getValue().getSnapshotItem().getId());
        assertArrayEquals(file.getBytes(), service.carregarArquivo(42L, 8L).resource().getContentAsByteArray());
    }

    @Test void rejectsItemFromAnotherInspectionBeforeSaving() {
        when(snapshots.findByIdAndInspecaoId(999L, 42L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.salvarFoto(42L, 999L,
                new MockMultipartFile("arquivo", "photo.jpg", "image/jpeg", new byte[]{1})));
        verify(photos, never()).save(any());
    }
}
