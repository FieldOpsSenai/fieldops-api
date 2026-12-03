package br.com.fieldops.fieldops_api;

import br.com.fieldops.api.domain.service.FotoInspecaoService;
import br.com.fieldops.api.presentation.controller.FotoInspecaoController;
import br.com.fieldops.api.presentation.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = FotoUploadLimitTest.App.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"springdoc.api-docs.enabled=false"})
class FotoUploadLimitTest {
    @Configuration
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, SecurityAutoConfiguration.class,
            UserDetailsServiceAutoConfiguration.class})
    @Import({FotoInspecaoController.class, GlobalExceptionHandler.class})
    static class App {}

    @Autowired TestRestTemplate http;
    @MockBean FotoInspecaoService service;

    private ResponseEntity<String> upload(int size) {
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("snapshotItemId", "701");
        parts.add("arquivo", new ByteArrayResource(new byte[size]) {
            @Override public String getFilename() { return "photo.jpg"; }
        });
        var headers = new HttpHeaders(); headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return http.postForEntity("/api/v1/inspecoes/42/fotos", new HttpEntity<>(parts, headers), String.class);
    }

    @Test void acceptsPhotoLargerThanOneMegabyte() {
        var receivedSize = new java.util.concurrent.atomic.AtomicLong();
        when(service.salvarFoto(eq(42L), eq(701L), any())).thenAnswer(call -> {
            org.springframework.web.multipart.MultipartFile file = call.getArgument(2);
            // O servlet remove o arquivo temporário ao terminar a requisição.
            receivedSize.set(file.getSize());
            return null;
        });
        assertEquals(HttpStatus.CREATED, upload(2 * 1024 * 1024).getStatusCode());
        assertEquals(2 * 1024 * 1024, receivedSize.get());
    }

    @Test void rejectsPhotoAboveTenMegabytesWith413() {
        var response = upload(11 * 1024 * 1024);
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
        assertTrue(response.getBody().contains("10MB por arquivo / 20MB por requisição"));
        verifyNoInteractions(service);
    }
}
